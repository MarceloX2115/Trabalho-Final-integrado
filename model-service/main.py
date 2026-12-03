import json
import re
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from fastapi import FastAPI
from pydantic import BaseModel, ConfigDict

import transformadores

BASE = Path(__file__).parent
modelo = joblib.load(BASE / "modelo_nip_v1.joblib")
meta = json.loads((BASE / "metadados_modelo.json").read_text(encoding="utf-8"))

LIMIAR = float(meta["limiar_decisao"])
COLUNAS = meta["atributos_esperados"]
CORTE_BAIXO = float(re.findall(r"[\d.]+", meta["faixas_risco"]["Baixo"])[0])
CORTE_ALTO = float(re.findall(r"[\d.]+", meta["faixas_risco"]["Alto"])[0])

PARA_API = {
    "MES_ABERTURA": "mes_abertura",
    "FORMA_CONTATO_ANS": "forma_contato_ans",
    "ASSUNTO": "assunto",
    "REGISTRO_OPERADORA": "registro_operadora",
    "MODALIDADE_OPERADORA": "modalidade_operadora",
    "TIPO_PLANO_CONTRATADO": "tipo_plano",
    "EPOCA_ADESAO_PLANO": "epoca_adesao_plano",
    "TIPOS_COBERTURAS_CONTRATADAS": "tipos_coberturas_contratadas",
    "UF_BENEFICIARIO": "uf",
    "UF_LOCAL_ATENDIMENTO": "uf_local_atendimento",
    "NATUREZA_NIP": "natureza_nip",
}
ORIGINAIS = sorted(PARA_API, key=len, reverse=True)

app = FastAPI(title="Serviço do modelo NIP")


class Entrada(BaseModel):
    model_config = ConfigDict(extra="allow")
    mes_abertura: int


def montar_linha(e: Entrada) -> pd.DataFrame:
    dados = e.model_dump()
    linha = {}
    for col in COLUNAS:
        if col == "DT_ABERTURA_DEMANDA":
            linha[col] = f"2025-{int(dados['mes_abertura']):02d}-01"
            continue
        valor = dados.get(PARA_API.get(col, col.lower()))
        if isinstance(valor, str):
            valor = valor.strip()
        linha[col] = valor if valor not in (None, "") else np.nan
    return pd.DataFrame([linha], columns=COLUNAS)


def principais_fatores(X: pd.DataFrame, quantidade: int = 3) -> list:
    pre = modelo.named_steps["preprocessamento"]
    clf = modelo.named_steps["modelo"]
    if not hasattr(clf, "coef_"):
        return []
    Xt = pre.transform(modelo.named_steps["limpeza"].transform(X))
    valores = Xt.toarray()[0] if hasattr(Xt, "toarray") else np.asarray(Xt)[0]
    contribuicoes = valores * clf.coef_[0]
    soma = {}
    for nome, c, v in zip(pre.get_feature_names_out(), contribuicoes, valores):
        if v == 0:
            continue
        bruto = nome.split("__", 1)[-1]
        coluna = next((o for o in ORIGINAIS if bruto == o or bruto.startswith(o + "_")), bruto)
        chave = PARA_API.get(coluna, coluna.lower())
        soma[chave] = soma.get(chave, 0.0) + float(c)
    maiores = sorted(soma.items(), key=lambda kv: abs(kv[1]), reverse=True)[:quantidade]
    return [{"atributo": k, "contribuicao": round(v, 4)} for k, v in maiores]


@app.get("/health")
def health():
    return {"status": "ok", "versao_modelo": meta["versao"], "atributos": COLUNAS}


@app.post("/predict")
def predict(e: Entrada):
    X = montar_linha(e)
    p = float(modelo.predict_proba(X)[0, 1])
    faixa = "BAIXO" if p < CORTE_BAIXO else ("MEDIO" if p < CORTE_ALTO else "ALTO")
    return {
        "probabilidade": round(p, 4),
        "resultado": int(p >= LIMIAR),
        "faixa": faixa,
        "fatores": principais_fatores(X),
        "versao_modelo": meta["versao"],
    }
