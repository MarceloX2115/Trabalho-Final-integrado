# Serviço do modelo NIP

Serviço em FastAPI que carrega o modelo treinado em `notebooks/modelos_ia.ipynb` e responde às predições da NIP API.

## Executar

```bash
pip install -r requirements.txt
uvicorn main:app --port 8000
```

Documentação interativa: `http://localhost:8000/docs`.

## Endpoints

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/health` | Versão do modelo e atributos esperados |
| POST | `/predict` | Probabilidade, resultado, faixa de risco e principais fatores |

## Contrato do `/predict`

Entrada (enviada pela NIP API):

```json
{
  "assunto": "Produto ou Plano >> Cobertura >> Carência",
  "natureza_nip": "Assistencial",
  "tipo_plano": "Coletivo Empresarial",
  "registro_operadora": "326305",
  "uf": "SP",
  "mes_abertura": 10,
  "forma_contato_ans": "Telefone",
  "modalidade_operadora": "Medicina de Grupo",
  "epoca_adesao_plano": "POSTERIOR A 1999",
  "tipos_coberturas_contratadas": "Ambulatorial + Hospitalar c/ Obstetrícia (A) + (H) + (OB)",
  "uf_local_atendimento": "SP"
}
```

Saída:

```json
{
  "probabilidade": 0.4196,
  "resultado": 0,
  "faixa": "MEDIO",
  "fatores": [
    { "atributo": "assunto", "contribuicao": -1.4426 },
    { "atributo": "forma_contato_ans", "contribuicao": -0.4552 },
    { "atributo": "natureza_nip", "contribuicao": 0.3462 }
  ],
  "versao_modelo": "1.1.0"
}
```

- `resultado`: 1 quando a probabilidade é maior ou igual ao limiar de decisão (0,45).
- `faixa`: BAIXO (< 0,35), MEDIO (0,35 a < 0,60) ou ALTO (≥ 0,60).
- `fatores`: os três atributos de maior contribuição (coeficiente × valor) para esta predição.

Limiar, faixas, versão e atributos são lidos de `metadados_modelo.json`; os valores aceitos por campo estão em `valores_validos.json`.

## Arquivos

| Arquivo | Origem |
| --- | --- |
| `modelo_nip_v1.joblib` | Exportado pelo notebook de IA |
| `metadados_modelo.json` | Exportado pelo notebook de IA |
| `transformadores.py` | Necessário para carregar o pipeline |
| `valores_validos.json` | Categorias conhecidas pelo modelo |

O modelo foi serializado com scikit-learn 1.6.1; use essa versão.
