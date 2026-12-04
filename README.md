# NIP · Apoio à decisão

Sistema que estima, no momento do registro, o risco de uma reclamação contra plano de saúde **não ser resolvida na mediação da ANS** (Notificação de Intermediação Preliminar), para que a ouvidoria ou a fiscalização priorize os casos de maior risco.

Trabalho Final Integrado — Inteligência Artificial · Governança de Dados · Desenvolvimento Back-end (UNIFSA, 2026). Contexto 6, Variante A.

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F) ![React](https://img.shields.io/badge/React-19-61DAFB) ![Python](https://img.shields.io/badge/Python-3.12-3776AB) ![scikit--learn](https://img.shields.io/badge/scikit--learn-1.6.1-F7931E) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Supabase-336791)

| Documento | Conteúdo |
| --- | --- |
| [Model card](docs/model_card.md) | Finalidade, dados, métricas, limitações e usos indevidos do modelo |
| [Governança de dados](docs/governanca.md) | Catálogo, classificação LGPD, proteção, qualidade, papéis, segurança, linhagem e direitos do titular |
| [Back-end](backend/README.md) | API REST: arquitetura, endpoints, autenticação e configuração |
| [Front-end](frontend/README.md) | Aplicação web |
| [Serviço do modelo](model-service/README.md) | Contrato do `/predict` |

**Demonstração em vídeo:** [https://youtu.be/waIPEJMdohM](https://youtu.be/waIPEJMdohM)

---

## Problema e usuário

Quando um beneficiário reclama do plano de saúde, a ANS encaminha a demanda à operadora pela NIP. Parte dessas demandas não é resolvida na mediação e pode seguir para processo administrativo.

O sistema atende a **ouvidoria da operadora ou a equipe de fiscalização da ANS**. Ao registrar uma demanda, o usuário recebe a faixa de risco (baixo, médio ou alto), os fatores que mais pesaram e pode pedir revisão humana. O resultado é apoio à decisão: quem decide é sempre uma pessoa.

## Arquitetura

```mermaid
flowchart LR
    U["Operador / Gestor"] --> F["Front-end<br/>React + Vite"]
    F -->|"HTTP + JWT"| A["NIP API<br/>Spring Boot"]
    A -->|"POST /predict"| M["Serviço do modelo<br/>FastAPI + scikit-learn"]
    A --> D[("PostgreSQL<br/>Supabase")]
```

| Pasta | Conteúdo |
| --- | --- |
| `backend/` | API REST: autenticação JWT, perfis, CRUD de demandas, predições, revisão humana e auditoria |
| `frontend/` | Telas de login, predição, resultado, auditoria, transparência e privacidade |
| `model-service/` | Serviço que carrega o modelo e responde às predições |
| `notebooks/` | Análise de qualidade, treino do modelo e artefatos exportados |
| `docs/` | Model card e documento de governança |

## Dados

Base **Demandas dos Consumidores — NIP 2025**, da ANS, publicada no Portal Brasileiro de Dados Abertos: 325.101 demandas e 27 colunas. Os dados brutos não estão no repositório; os notebooks leem o arquivo `pda-013-demandas_dos_consumidores_nip-2025.csv` de uma pasta local.

## Modelo

| | |
| --- | --- |
| **Alvo** | 1 = demanda não resolvida na mediação · 0 = resolvida |
| **Modelo** | Regressão Logística com `class_weight='balanced'`, em um `Pipeline` com `ColumnTransformer` |
| **Comparação** | DummyClassifier, Regressão Logística, Árvore de Decisão e Random Forest, com validação cruzada estratificada (5 dobras) |
| **Métrica principal** | Recall da classe 1: o erro mais grave é não sinalizar uma demanda que não será resolvida |
| **Limiar de decisão** | 0,45 |
| **Faixas de risco** | Baixo < 0,35 · Médio 0,35 a < 0,60 · Alto ≥ 0,60 |
| **Explicabilidade** | Global pelos coeficientes; local por coeficiente × valor (três principais fatores por predição) |
| **Versão** | 1.1.0 |

**Entradas (11):** mês de abertura, forma de contato com a ANS, assunto, registro da operadora, modalidade da operadora, tipo de plano, época de adesão, coberturas contratadas, UF do beneficiário, UF do local de atendimento e natureza da NIP.

**Removidas:** colunas que só existem depois da mediação (situação e classificação da NIP, resposta do beneficiário, auto de infração e processo), por vazamento; idade, sexo, município do beneficiário e código do município do atendimento, por proteção de dados.

### Resultados no conjunto de teste

| Métrica | v1.0.0 (com dados pessoais) | v1.1.0 (versão final) |
| --- | --- | --- |
| Recall | 0,7062 | **0,7138** |
| Precisão | 0,2490 | 0,2471 |
| F1 | 0,3682 | 0,3671 |
| ROC-AUC | 0,6411 | 0,6395 |
| PR-AUC | 0,3591 | 0,3572 |

A remoção dos atributos pessoais não reduziu o desempenho. O modelo sinaliza cerca de 7 em cada 10 demandas que não serão resolvidas, ao custo de alertas falsos (precisão de 0,25). Detalhes no [model card](docs/model_card.md).

## Governança e LGPD

- **Minimização:** o formulário não coleta nome, CPF, idade, sexo ou município do beneficiário. A data de abertura entra no modelo apenas como mês.
- **Qualidade:** regras de acurácia, completude, consistência e tempestividade aplicadas no tratamento dos dados e também na entrada da API, que só aceita os valores conhecidos pelo modelo.
- **Acesso:** o operador analisa apenas as próprias demandas; o gestor audita o histórico e decide os pedidos de revisão, sem alterar demandas.
- **Rastreabilidade:** cada predição é gravada com entrada, resultado, fatores, versão do modelo, usuário e data/hora, sem sobrescrever registros anteriores.
- **Revisão humana (art. 20):** qualquer resultado pode ser levado à análise de um gestor, com registro de quem pediu, quem decidiu e quando.

O documento completo está em [docs/governanca.md](docs/governanca.md).

## Sistema

| Perfil | Pode |
| --- | --- |
| Operador | Cadastrar demandas, gerar predições, ver os próprios resultados e pedir revisão humana |
| Gestor/auditor | Consultar todo o histórico com filtros, decidir pedidos de revisão, ver o registro de operações e exportar CSV |

Telas: Login · Nova análise · Resultado · Minhas análises · Auditoria · Transparência · Privacidade.

## Como executar

Pré-requisitos: Java 21, Python 3.12 (até 3.13), Node.js 20+ e um banco PostgreSQL.

```bash
# 1. Serviço do modelo (porta 8000)
cd model-service
pip install -r requirements.txt
uvicorn main:app --port 8000

# 2. API (porta 8080) — configure antes o application-local.properties (ver backend/README.md)
cd backend
./mvnw spring-boot:run

# 3. Front-end (porta 5173)
cd frontend
npm install
npm run dev
```

Documentação interativa da API: `http://localhost:8080/swagger-ui.html`.

Se o modelo for retreinado, copie `modelo_nip_v1.joblib`, `metadados_modelo.json` e `transformadores.py` de `notebooks/` para `model-service/`, e `valores_validos.json` de `model-service/` para `backend/src/main/resources/` e `frontend/src/conteudo/`.

## Limitações

- Desempenho modesto (ROC-AUC de 0,64): o modelo prioriza o recall e por isso gera alertas falsos.
- Base de um único ano (2025).
- Demandas encerradas sem resposta do consumidor são contadas como resolvidas, conforme a regra da ANS, o que pode subestimar o risco.
- No treino, variantes do assunto com espaço no fim foram tratadas como categorias diferentes; a API e o serviço removem os espaços antes da predição.
- O cadastro de usuários permite criar perfil de gestor sem aprovação.
- A política de retenção (5 anos) está definida, mas a eliminação ao fim do prazo não é automática.
- A tela de auditoria exibe até 200 predições por consulta; a API já oferece paginação.

## Equipe

| Integrante | Responsabilidade |
| --- | --- |
| Larissa Brandim | Back-end e integração |
| Marcelo Sampaio | Dados e governança |
| Petrick Soares | IA — modelagem |
| Vithor Oliveira | IA — limiar, explicabilidade e entrega do modelo |
| Letícia Moura | Front-end |

## Uso de IA generativa

Conforme a Resolução nº 005/2026 (CONSUP) da UNIFSA, declaramos as ferramentas de IA generativa usadas no projeto.

As decisões do projeto foram tomadas pela equipe: a escolha do contexto e da variante, a definição do alvo, a métrica principal, os atributos mantidos e removidos, o limiar e as faixas de risco, as regras de qualidade, os perfis de acesso e a arquitetura do sistema. As ferramentas foram usadas como apoio para gerar, revisar e documentar o que a equipe definiu. Todo o conteúdo foi revisado pela equipe, que é responsável por ele e é capaz de explicá-lo.

| Integrante | Ferramentas | Uso |
| --- | --- | --- |
| Larissa Brandim | Claude e Claude Code | Geração do código do back-end a partir das especificações definidas pela equipe; apoio na integração entre a API, o serviço do modelo e o front-end; revisão de código e testes; redação inicial da documentação (READMEs, documento de governança e model card), revisada e ajustada pela equipe |
| Marcelo Sampaio | ChatGPT | Apoio na interpretação dos resultados da análise de qualidade, na identificação de inconsistências e valores ausentes, na documentação das regras de tratamento e dos registros de governança, e na revisão dos códigos em Python |
| Petrick Soares | ChatGPT | Apoio na análise e preparação dos dados, na identificação de colunas redundantes, na construção da variável-alvo, no desenvolvimento dos modelos e na organização do código; apoio na avaliação dos resultados e na interpretação das métricas |
| Vithor Oliveira | Antigravity e Claude | Antigravity na correção de erros e na organização das células do notebook; Claude no apoio à criação do serviço em FastAPI |
| Letícia Moura | Claude | Apoio na montagem da estrutura do projeto em React com Vite, na primeira versão das telas a partir do estilo visual definido por ela e na revisão do código, incluindo a correção da criação duplicada de demandas quando a predição falhava. A integração com a API, os testes, os ajustes de layout e de textos e a escolha das tecnologias foram feitos por ela |

## Referências

- ANS. *Demandas dos Consumidores — NIP*. Portal Brasileiro de Dados Abertos.
- Brasil. Lei nº 13.709/2018 (Lei Geral de Proteção de Dados Pessoais).
- Pedregosa et al. *Scikit-learn: Machine Learning in Python*. JMLR 12, 2011.
- Spring Boot, React, Vite, FastAPI, springdoc-openapi e jjwt — documentação oficial de cada projeto.
