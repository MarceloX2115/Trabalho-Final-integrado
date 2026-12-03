# Governança de Dados — NIP · Apoio à decisão

Documento de governança do sistema que estima o risco de uma reclamação registrada na ANS **não ser resolvida na mediação (NIP)**. Reúne o catálogo, a classificação, as medidas de proteção, as regras de qualidade, os papéis e os controles de segurança.

| | |
| --- | --- |
| **Base** | Demandas dos Consumidores — NIP 2025 (ANS, Portal Brasileiro de Dados Abertos) |
| **Volume** | 325.101 demandas · 27 colunas |
| **Finalidade do tratamento** | Priorizar, no registro, as reclamações com maior risco de não resolução na mediação |
| **Modelo** | v1.1.0 · 11 atributos de entrada |
| **Diagnóstico de qualidade** | [`notebooks/analise_qualidade_2025.ipynb`](../notebooks/analise_qualidade_2025.ipynb) |

## Sumário

1. [Catálogo e dicionário de dados](#1-catálogo-e-dicionário-de-dados)
2. [Classificação dos dados](#2-classificação-dos-dados)
3. [Proteção dos dados pessoais](#3-proteção-dos-dados-pessoais)
4. [Qualidade de dados](#4-qualidade-de-dados)
5. [Papéis e responsabilidades](#5-papéis-e-responsabilidades)
6. [Segurança e controle de acesso](#6-segurança-e-controle-de-acesso)
7. [Linhagem dos dados](#7-linhagem-dos-dados)
8. [Direitos do titular e retenção](#8-direitos-do-titular-e-retenção)

---

## 1. Catálogo e dicionário de dados

### 1.1 Atributos de entrada do modelo

Origem de todos: ANS, Dados Abertos (arquivo `pda-013-demandas_dos_consumidores_nip-2025.csv`). Responsável pela qualidade: Data Steward (seção 5).

| Coluna | Descrição | Tipo | Valores válidos | Faltantes |
| --- | --- | --- | --- | --- |
| `DT_ABERTURA_DEMANDA` | Data de abertura da demanda | Data (AAAA-MM-DD) | Datas de 2025; no modelo, usada só como **mês** (1–12) | 0,00% |
| `FORMA_CONTATO_ANS` | Canal usado pelo consumidor para registrar a demanda | Texto categórico | 12 categorias usadas pelo modelo | 0,00% |
| `ASSUNTO` | Tema da reclamação | Texto categórico | 20 categorias (40 valores brutos antes de remover espaços) | 0,00% |
| `REGISTRO_OPERADORA` | Registro da operadora na ANS | Código (texto, 6 dígitos) | 901 operadoras | 0,02% |
| `MODALIDADE_OPERADORA` | Modalidade da operadora (ex.: medicina de grupo, cooperativa) | Texto categórico | 9 categorias | 0,02% |
| `TIPO_PLANO_CONTRATADO` | Tipo de contratação do plano | Texto categórico | 3 categorias | 1,56% |
| `EPOCA_ADESAO_PLANO` | Época de adesão em relação à Lei 9.656/98 | Texto categórico | 3 categorias: ANTERIOR A 1999, POSTERIOR A 1999 e NÃO INFORMADO ("-" na base bruta é tratado como ausente) | 0,00% |
| `TIPOS_COBERTURAS_CONTRATADAS` | Segmentação de cobertura do plano | Texto categórico | 14 categorias | 1,56% |
| `UF_BENEFICIARIO` | UF de residência do beneficiário | Sigla | 27 siglas | 0,00% |
| `UF_LOCAL_ATENDIMENTO` | UF onde o atendimento foi ou seria prestado | Sigla | 27 siglas | 20,25% |
| `NATUREZA_NIP` | Natureza da notificação | Texto categórico | Assistencial · Não Assistencial | 0,00% |

### 1.2 Campos usados só para construir o alvo

Não entram no modelo, porque só existem **depois** da mediação (vazamento).

| Coluna | Descrição | Faltantes |
| --- | --- | --- |
| `CLASSIFICACAO_NIP` | Classificação final da NIP (ex.: RVE, INATIVA, NA, EXCEÇÃO) | 1,40% |
| `SITUACAO_NIP` | Situação/andamento da NIP | 0,00% |
| `RESPOSTA_BENEFICIARIO` | Resposta do consumidor sobre a solução | 65,35% |

### 1.3 Campos descartados

| Coluna(s) | Motivo |
| --- | --- |
| `SITUACAO_DEMANDA`, `DT_AUTO`, `STATUS_AUTO`, `NR_PROCESSO` | Vazamento: só existem após a mediação (95,6% vazios em DT_AUTO, STATUS_AUTO e NR_PROCESSO) |
| `NR_DEMANDA` | Identificador da demanda; sem valor preditivo |
| `ANO_REFERENCIA`, `MES_REFERENCIA` | Constante (2025) e redundante com a data de abertura |
| `RAZÃO_SOCIAL_OPERADORA`, `MUNICIPIO_LOCAL_ATENDIMENTO` | Redundantes com o registro da operadora e o código do município |
| `IDADE_BENEFICIARIO`, `SEXO_BENEFICIARIO`, `MUNICIPIO_BENEFICIARIO`, `CD_MUNICIPIO_LOCAL_ATENDIMENTO` | Proteção de dados pessoais (seção 3) |

### 1.4 Dados gerados pelo sistema

| Tabela | Conteúdo | Observação |
| --- | --- | --- |
| `usuario` | Nome, e-mail, hash da senha (BCrypt), perfil | Senha nunca armazenada em texto |
| `demanda_analise` | Os 11 atributos informados pelo operador + responsável | Exclusão lógica (`excluida_em`, `excluida_por`) |
| `predicao` | Probabilidade, resultado, faixa, principais fatores, versão do modelo, usuário, data/hora | Imutável: cada execução gera uma linha nova |
| `pedido_revisao` | Motivo, status, quem pediu, quem decidiu e quando | Atende ao art. 20 da LGPD |
| `registro_operacao` | Usuário, operação, entidade, id, data/hora | Trilha de auditoria |

---

## 2. Classificação dos dados

Classificação considerando o **sistema em uso**, em que cada registro está ligado a uma reclamação concreta.

**LGPD:** pessoal · pessoal sensível · não pessoal.
**Confidencialidade:** público · interno · confidencial · restrito.

| Dado | LGPD | Confidencialidade | Justificativa |
| --- | --- | --- | --- |
| `DT_ABERTURA_DEMANDA` | Pessoal (indireto) | Interno | Quase-identificador quando combinada com UF e operadora |
| `FORMA_CONTATO_ANS` | Não pessoal | Interno | Canal de atendimento |
| `ASSUNTO` | **Potencialmente sensível** | Confidencial | Pode revelar condição de saúde do titular (art. 5º, II) quando ligado a uma pessoa |
| `REGISTRO_OPERADORA` | Não pessoal | Público | Dado de pessoa jurídica, publicado pela ANS |
| `MODALIDADE_OPERADORA` | Não pessoal | Público | Característica da operadora |
| `TIPO_PLANO_CONTRATADO` | Pessoal (indireto) | Interno | Descreve o contrato do beneficiário |
| `EPOCA_ADESAO_PLANO` | Pessoal (indireto) | Interno | Descreve o contrato do beneficiário |
| `TIPOS_COBERTURAS_CONTRATADAS` | Pessoal (indireto) | Interno | Descreve o contrato do beneficiário |
| `UF_BENEFICIARIO` | Pessoal (indireto) | Interno | Localização em nível estadual |
| `UF_LOCAL_ATENDIMENTO` | Pessoal (indireto) | Interno | Localização do serviço, em nível estadual |
| `NATUREZA_NIP` | Não pessoal | Interno | Classificação da demanda |
| `RESPOSTA_BENEFICIARIO`, `CLASSIFICACAO_NIP`, `SITUACAO_NIP` | Pessoal | Confidencial | Manifestação e desfecho da demanda do titular |
| `IDADE`, `SEXO`, `MUNICIPIO_BENEFICIARIO` (descartados) | Pessoal | Confidencial | Quase-identificadores; sexo com risco de discriminação |
| `usuario.email`, `usuario.nome` | Pessoal | Confidencial | Dados dos usuários do sistema |
| `usuario.senha_hash`, segredo do JWT, credenciais do banco | — | **Restrito** | Comprometem o acesso ao sistema |
| `predicao`, `pedido_revisao` | Pessoal (indireto) | Confidencial | Decisões ligadas a demandas de titulares; o motivo da revisão é texto livre |
| `registro_operacao` | Pessoal | Restrito | Trilha de auditoria; acesso só do gestor |

---

## 3. Proteção dos dados pessoais

### 3.1 Identificação de risco

Nenhum atributo identifica o titular diretamente. O risco está na **combinação de quase-identificadores**: data de abertura + município + idade + sexo + operadora pode isolar uma pessoa, principalmente em municípios pequenos. O assunto, ligado a uma pessoa, pode revelar uma condição de saúde.

### 3.2 Medidas aplicadas

| Atributo | Medida | Princípio da LGPD (art. 6º) |
| --- | --- | --- |
| `SEXO_BENEFICIARIO` | **Remoção** | Necessidade e não discriminação (III e IX) |
| `IDADE_BENEFICIARIO` | **Remoção** | Necessidade e não discriminação |
| `MUNICIPIO_BENEFICIARIO` | **Remoção** (mantida só a UF) | Necessidade e segurança (III e VII) |
| `CD_MUNICIPIO_LOCAL_ATENDIMENTO` | **Remoção** (mantida só a UF) | Necessidade e segurança |
| `DT_ABERTURA_DEMANDA` | **Generalização** para mês | Necessidade |
| `REGISTRO_OPERADORA` | **Agrupamento** de operadoras com menos de 100 demandas | Segurança e qualidade |
| `NR_DEMANDA` | **Remoção** do conjunto de treino | Necessidade |

**Justificativa da remoção.** A finalidade do modelo é prever o desfecho da mediação, que depende sobretudo de características da própria demanda e do contrato: assunto, operadora, modalidade, tipo de plano e época de adesão. Atributos demográficos não são necessários para esse objetivo, e mantê-los significaria tratar dados pessoais sem justificativa funcional.

A remoção também **reduz o risco de viés**: com sexo, idade ou município, o modelo poderia reproduzir desigualdades presentes nos dados históricos e estimar resultados diferentes para grupos diferentes por critérios que não deveriam influenciar a análise. Além disso, o município tem cardinalidade muito alta (3.437 valores), o que aumenta a complexidade e o risco de sobreajuste sem ganho proporcional.

> **Limitação reconhecida.** A medida reduz o risco de viés, mas não o elimina: atributos mantidos, como UF, operadora e época de adesão, podem se correlacionar indiretamente com idade, sexo ou região. As métricas da v1.1.0 são comparadas com as da v1.0.0 (com os atributos pessoais) e documentadas no model card.

### 3.3 Justificativa de cada atributo mantido

| Atributo | Por que é necessário à finalidade |
| --- | --- |
| Mês de abertura | Captura sazonalidade e carga de demandas ao longo do ano |
| Forma de contato | O canal de registro está associado ao tipo e ao andamento da demanda |
| Assunto | É o núcleo da reclamação; o tipo de problema determina a complexidade da solução |
| Operadora e modalidade | O desempenho na mediação varia entre operadoras e modalidades |
| Tipo de plano, época de adesão e coberturas | Definem as regras contratuais e regulatórias aplicáveis |
| UF do beneficiário e do atendimento | Diferenças regionais de rede, em nível estadual (sem município) |
| Natureza da NIP | Assistencial e não assistencial seguem fluxos e prazos diferentes |

### 3.4 No sistema

- O formulário coleta **só os 11 atributos**; não há campo de nome, CPF, idade ou sexo do beneficiário.
- A exportação em CSV não inclui e-mail nem senha e é protegida contra injeção de fórmulas.
- A base pública não é carregada no sistema: o modelo é treinado fora dele, e só o artefato (`.joblib`) é usado.

---

## 4. Qualidade de dados

### 4.1 Regras por dimensão

| Dimensão | Regra | Onde é aplicada |
| --- | --- | --- |
| **Acurácia** | UF e UF do atendimento entre as 27 siglas | API (entrada) |
| | Registro da operadora com 6 dígitos, tratado como texto | API · pipeline |
| | Natureza da NIP: só "Assistencial" ou "Não Assistencial" | API |
| | Idades implausíveis (8 valores entre 822 e 2022 anos) | Base (atributo descartado na v1.1.0) |
| **Completude** | Campos obrigatórios: assunto, natureza, tipo de plano, operadora, UF, data e forma de contato | API |
| | Ausências mantidas sem imputação na base; no modelo, viram a categoria "AUSENTE" | Pipeline |
| | Demandas sem desfecho (em andamento sem resposta) fora do treino | Preparação do alvo |
| **Consistência** | Remoção de espaços no início e no fim dos textos | API · pipeline |
| | "-" na época de adesão padronizado como ausente | Pipeline |
| | Siglas de UF gravadas em maiúsculas | API |
| | `NR_DEMANDA` único, sem linhas duplicadas | Base (verificado) |
| **Tempestividade** | Data de abertura não pode ser futura | API |
| | Base restrita a 2025, com datas válidas e coerentes com ano/mês de referência | Base (verificado) |
| | Cada predição registra data/hora e versão do modelo | API |

As regras que valem para **um caso individual** são verificadas na entrada da API, que responde **400** com o campo e a mensagem do erro.

### 4.2 Relatório antes e depois

| Problema | Antes | Tratamento | Depois |
| --- | --- | --- | --- |
| Textos de `ASSUNTO` com espaços nas pontas | 4.099 | Remoção dos espaços | 0 |
| Categorias de `ASSUNTO` | 40 | Remoção de espaços | 20 |
| Codificação incorreta em `ASSUNTO` | 1 | Correção para "Prazos Máximos para Atendimento" | 0 |
| "-" em `EPOCA_ADESAO_PLANO` | 5.077 | Padronizado como ausente | 0 |
| Idades implausíveis | 8 | Atributo removido na v1.1.0 | — |
| Sexo com valor inválido ("S") | 2 | Atributo removido na v1.1.0 | — |
| Demandas com classificação inválida (NA, exceção, duplicidade) | ≈ 3.192 | Excluídas do treino | 0 |
| Demandas em andamento sem resposta | 4.271 | Excluídas do treino | 0 |
| Linhas duplicadas / `NR_DEMANDA` repetido | 0 | — | 0 |

Os valores de "antes" vêm do diagnóstico no notebook de qualidade; os de "depois", da aplicação dos tratamentos no pipeline de IA (`notebooks/transformadores.py`).

---

## 5. Papéis e responsabilidades

Cenário de uso real: o sistema operado pela fiscalização da ANS.

### 5.1 Governança de dados

| Papel | Quem | Responsabilidades |
| --- | --- | --- |
| **Data Owner** | Diretoria de Fiscalização da ANS | Decide finalidade, acesso e uso dos dados; aprova mudanças no modelo |
| **Data Steward** | Analista de dados da área de fiscalização | Mantém catálogo, regras de qualidade e classificação; valida cada versão do modelo |
| **Data Custodian** | Equipe de TI / infraestrutura (e o provedor de banco) | Opera banco, backups, credenciais e controles técnicos de segurança |

### 5.2 Agentes de tratamento (LGPD)

| Agente | Quem | Responsabilidades |
| --- | --- | --- |
| **Controlador** | ANS | Decide sobre o tratamento; responde pela base legal (execução de políticas públicas e fiscalização, art. 7º, III) |
| **Operador** | Empresa que desenvolve e hospeda o sistema | Trata os dados conforme as instruções do controlador; aplica as medidas de segurança |
| **Encarregado (DPO)** | Encarregado de dados da ANS | Canal com titulares e com a ANPD; recebe pedidos de revisão e reclamações |

---

## 6. Segurança e controle de acesso

### 6.1 Matriz de papéis × recursos

| Recurso | Operador | Gestor/auditor |
| --- | --- | --- |
| Cadastrar, editar e excluir demanda | Só as próprias | Não |
| Gerar predição | Só nas próprias demandas | Não |
| Ver resultado e histórico de uma demanda | Só as próprias | Todas |
| Solicitar revisão humana | Sim | Não |
| Decidir pedido de revisão | Não | Sim |
| Auditoria de predições (com filtros) | Não | Sim |
| Registro de operações | Não | Sim |
| Exportar histórico (CSV) | Não | Sim |
| Transparência (model card) e Privacidade | Sim | Sim |

O gestor audita, mas não altera demandas nem gera predições (**segregação de funções**). Todas as permissões são verificadas **no back-end**; a interface apenas esconde o que o perfil não pode usar.

### 6.2 Controles adotados

| Controle | Implementação |
| --- | --- |
| **Autenticação** | E-mail e senha; senha com hash **BCrypt** |
| **Sessão** | Token **JWT** assinado, com expiração de 1 hora |
| **Autorização** | Perfil verificado em cada requisição (401 sem token, 403 sem permissão) |
| **Criptografia em trânsito** | Conexão com o banco via SSL (`sslmode=require`) |
| **Exposição do banco** | Data API do Supabase desativada; só a API do sistema acessa o banco; RLS ativo |
| **Gestão de segredos** | Credenciais em arquivo local e variáveis de ambiente, fora do repositório |
| **Registro de operações** | Tabela `registro_operacao`: quem criou, alterou ou excluiu dados, gerou predições ou decidiu revisões, e quando |
| **Histórico imutável** | Cada predição gera uma linha nova; resultados anteriores nunca são sobrescritos nem apagados |
| **Preservação** | Exclusão lógica de demandas: nada usado em uma decisão é apagado |
| **Validação de entrada** | Regras de qualidade na API, com mensagens padronizadas |

**Incidente tratado.** Durante o desenvolvimento, um arquivo com credenciais foi enviado por engano ao repositório público e removido em seguida. Como o histórico do Git preserva o conteúdo, a senha do banco e o segredo do JWT foram **trocados**, invalidando as credenciais expostas.

### 6.3 Prevenção de vazamento de dados (DLP) e controles propostos

| Medida | Situação |
| --- | --- |
| Exportação só para o gestor, sem e-mail nem senha, com proteção contra injeção de fórmulas | Adotada |
| Formulário sem campos de identificação do beneficiário | Adotada |
| Dados brutos fora do repositório (`data/` e `*.csv` no `.gitignore`) | Adotada |
| HTTPS obrigatório em produção | Proposta |
| Autenticação em dois fatores para gestores | Proposta |
| Varredura automática de segredos no repositório antes de cada envio | Proposta |
| Mascaramento do motivo da revisão em exportações | Proposta |
| Registro de logins (sucesso e falha), com usuário, data/hora e origem | Proposta |

---

## 7. Linhagem dos dados

```mermaid
flowchart LR
    A["CSV NIP 2025<br/>ANS · Dados Abertos<br/>325.101 linhas"] --> B["Diagnóstico de qualidade<br/>analise_qualidade_2025.ipynb"]
    A --> C["Preparação e alvo<br/>modelos_ia.ipynb"]
    B -. regras .-> C
    C --> D["Treino e avaliação<br/>Regressão Logística balanceada"]
    D --> E["Artefatos v1.1.0<br/>modelo .joblib · metadados · esquema"]
    E --> F["Serviço do modelo<br/>POST /predict"]
    G["Operador<br/>demanda (11 campos)"] --> H["NIP API<br/>validação + perfil"]
    H --> F
    F --> H
    H --> I["Histórico<br/>predicao (com versão do modelo)"]
```

| Etapa | Artefato | Versão |
| --- | --- | --- |
| Dado bruto | `pda-013-demandas_dos_consumidores_nip-2025.csv` | 2025 |
| Diagnóstico | `notebooks/analise_qualidade_2025.ipynb` | — |
| Preparação e treino | `notebooks/modelos_ia.ipynb` + `transformadores.py` | — |
| Modelo | `modelo_nip_v1.joblib` + `metadados_modelo.json` | 1.1.0 |
| Predição | Tabela `predicao`, campo `versao_modelo` | Gravada por registro |

Toda predição guarda a versão do modelo que a gerou. Se o modelo for retreinado, as predições antigas continuam rastreáveis à versão anterior.

---

## 8. Direitos do titular e retenção

### 8.1 Revisão de decisão automatizada (LGPD, art. 20)

1. O operador, ou o titular por meio dele, clica em **"Solicitar revisão humana"** no resultado e informa o motivo.
2. O pedido é gravado como **pendente**, ligado à predição, com quem pediu e quando.
3. Um **gestor** analisa o caso e marca o pedido como **aprovado** ou **rejeitado**.
4. O sistema registra **quem decidiu e quando**; a predição original não é alterada.

| | |
| --- | --- |
| **Quem analisa** | Gestor/auditor da área (com apoio do encarregado, se o pedido vier do titular) |
| **Prazo** | Até 15 dias corridos a partir do pedido |
| **Registro** | Tabela `pedido_revisao` + `registro_operacao` |

Outros direitos (acesso, correção, informação) são atendidos pelo encarregado do controlador; a tela **Privacidade** informa quais dados o sistema coleta, para quê, por quanto tempo e quem acessa.

### 8.2 Retenção

| Dado | Prazo | Justificativa |
| --- | --- | --- |
| Demandas, predições e pedidos de revisão | 5 anos | Prazo da ação punitiva da administração pública federal (Lei 9.873/1999); permite auditar decisões que originem processos |
| Registro de operações | 5 anos | Mesmo prazo, para rastrear quem fez cada ação |
| Usuários desativados | Enquanto houver registros ligados a eles | Preserva a autoria das operações |

Ao fim do prazo, os registros são eliminados ou anonimizados.
