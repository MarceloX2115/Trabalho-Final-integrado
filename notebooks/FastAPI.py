from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import Optional
import pandas as pd
import joblib

app = FastAPI(title="API de Predição de Risco NIP - ANS")

try:
    modelo_pipeline = joblib.load("modelo_nip_v1.joblib")
    
    LIMIAR_ESCOLHIDO = 0.45 
except Exception as e:
    raise RuntimeError(f"Erro ao carregar o arquivo do modelo: {e}")

class DemandaNIPInput(BaseModel):
    DT_ABERTURA_DEMANDA: str
    FORMA_CONTATO_ANS: str
    ASSUNTO: str
    REGISTRO_OPERADORA: Optional[str] = None
    MODALIDADE_OPERADORA: Optional[str] = None
    TIPO_PLANO_CONTRATADO: Optional[str] = None
    EPOCA_ADESAO_PLANO: Optional[str] = None
    TIPOS_COBERTURAS_CONTRATADAS: Optional[str] = None
    UF_BENEFICIARIO: Optional[str] = None
    UF_LOCAL_ATENDIMENTO: Optional[str] = None
    NATUREZA_NIP: Optional[str] = None

# Função auxiliar para classificar as faixas de risco geradas no seu notebook
def classificar_faixa_risco(prob: float) -> str:
    if prob < 0.35:
        return 'Baixo'
    elif prob < 0.60:
        return 'Médio'
    else:
        return 'Alto'

@app.post("/api/v1/analisar-risco")
def analisar_risco(dados: DemandaNIPInput):
    try:
        # Conversão do objeto JSON em um DataFrame do Pandas (formato que o Sklearn espera)
        dados_dict = dados.model_dump()
        df_caso = pd.DataFrame([dados_dict])
        
        # Probabilidade da classe 1 (Não resolvido)
        probabilidade = float(modelo_pipeline.predict_proba(df_caso)[0, 1])
        
        # Classifica com base no limiar e na regra de negócio estipulada
        resultado_ia = 1 if probabilidade >= LIMIAR_ESCOLHIDO else 0
        faixa_risco = classificar_faixa_risco(probabilidade)
        
        # Retorna a resposta estruturada para o Java
        return {
            "demanda_resolvida_na_mediacao": "Não" if resultado_ia == 1 else "Sim",
            "alvo_ia": resultado_ia,
            "probabilidade_nao_resolucao": round(probabilidade, 4),
            "faixa_risco": faixa_risco,
            "status": "sucesso"
        }
        
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Erro interno no processamento do modelo: {str(e)}")

# Endpoint simples para verificar a saúde da API
@app.get("/health")
def health_check():
    return {"status": "online"}
