# Model Card — Risco de não resolução de demandas NIP

## Identificação

- Modelo: Regressão Logística com `class_weight='balanced'` (scikit-learn), em pipeline com limpeza, imputação e one-hot encoding.
- Versão: v1.1.0. Treino registrado em `notebooks/metadados_modelo.json` em 2026-12-03 16:37:20.
- Artefatos: `modelo_nip_v1.joblib`, `metadados_modelo.json`, `schema_entrada.json` e `valores_validos.json`, servidos pelo `model-service`.
- Origem: `notebooks/modelos_ia.ipynb`, seções 5 a 8.

## Finalidade

Estimar, no cadastro de uma demanda NIP, a probabilidade de ela não ser resolvida na fase de mediação. A saída é usada para priorizar a análise. O modelo apoia a decisão e não a substitui.

## Usuários

- Operadores: cadastram demandas e consultam o risco estimado.
- Gestores: acompanham as predições na auditoria e decidem os pedidos de revisão.

O resultado é sempre lido por uma pessoa antes de qualquer ação.

## Dados

- Fonte: base pública Demandas dos Consumidores — NIP 2025 (ANS, Dados Abertos).
- Volume: 325.101 demandas, 27 colunas, aberturas de 01/01/2025 a 31/12/2025, sem duplicidade de `NR_DEMANDA`.
- Exclusões feitas na construção do alvo:
  - `CLASSIFICACAO_NIP` igual a `NA` ou `EXCEÇÃO`;
  - finalizações administrativas sem mediação: duplicidade, agente regulado não responsável, insuficiência de dados e beneficiário não pertencente à operadora;
  - demandas `EM ANDAMENTO` sem resposta do beneficiário;
  - demandas com evento de reabertura que seriam rotuladas como resolvidas.
- Restaram 315.770 demandas rotuladas: 253.130 resolvidas (80,16%) e 62.640 não resolvidas (19,84%).
- Divisão estratificada: 252.616 para treino (80%) e 63.154 para teste (20%), com `random_state=42`.

## Entradas

O modelo recebe 11 atributos, todos disponíveis no momento do cadastro:

1. `DT_ABERTURA_DEMANDA` (o pipeline usa apenas o mês, `MES_ABERTURA`)
2. `ASSUNTO`
3. `NATUREZA_NIP`
4. `TIPO_PLANO_CONTRATADO`
5. `REGISTRO_OPERADORA`
6. `UF_BENEFICIARIO`
7. `FORMA_CONTATO_ANS`
8. `MODALIDADE_OPERADORA`
9. `EPOCA_ADESAO_PLANO` (`-` é tratado como ausente)
10. `TIPOS_COBERTURAS_CONTRATADAS`
11. `UF_LOCAL_ATENDIMENTO`

Os campos categóricos aceitam apenas os valores de `valores_validos.json`. A API valida esses valores antes de chamar o modelo. `ASSUNTO` e `REGISTRO_OPERADORA` agrupam categorias com menos de 100 ocorrências no treino.

## Colunas removidas

Por vazamento de dados (descrevem o andamento ou o desfecho da demanda, posterior ao cadastro):

- `SITUACAO_DEMANDA`, `SITUACAO_NIP`, `CLASSIFICACAO_NIP` e `RESPOSTA_BENEFICIARIO`, usadas apenas para construir o alvo;
- `DT_AUTO` e `STATUS_AUTO`, que só existem quando há autuação;
- `NR_PROCESSO`, que só existe quando há processo administrativo.

Por proteção de dados (v1.1.0):

- `IDADE_BENEFICIARIO` e `SEXO_BENEFICIARIO`: não discriminação (LGPD, art. 6º, IX) e minimização (art. 6º, III);
- `MUNICIPIO_BENEFICIARIO` e `CD_MUNICIPIO_LOCAL_ATENDIMENTO`: minimização (art. 6º, III).

Também foram removidas colunas sem valor preditivo ou redundantes: `NR_DEMANDA` (identificador), `ANO_REFERENCIA` (constante), `MES_REFERENCIA` (repete o mês da abertura), `RAZÃO_SOCIAL_OPERADORA` (repete `REGISTRO_OPERADORA`) e `MUNICIPIO_LOCAL_ATENDIMENTO` (repete o código do município).

## Alvo

`ALVO = 1` (não resolvida na mediação) quando:

- o beneficiário respondeu "Não resolvido" ou "Cobertura fora do prazo";
- não houve resposta e a NIP foi classificada como `NÚCLEO` ou `NP`.

`ALVO = 0` (resolvida) quando:

- o beneficiário respondeu "Sim, resolvido" ou "Cobertura dentro do prazo";
- não houve resposta e a NIP foi classificada como `INATIVA` ou `RVE`.

## Métrica principal

Recall da classe 1. Deixar de sinalizar uma demanda que não será resolvida custa mais do que analisar um alerta falso. F1, PR-AUC e ROC-AUC são acompanhados para controlar o volume de alertas falsos. A acurácia é apenas referência: com 80,16% de resolvidas, o `DummyClassifier` atinge 0,8016 sem identificar nenhuma demanda não resolvida.

O modelo foi escolhido por validação cruzada estratificada com 5 partições no treino. A Regressão Logística teve a maior ROC-AUC média (0,6425), contra 0,6419 da Random Forest.

## Limiar e faixas de risco

O limiar de decisão é 0,45. Ele foi escolhido com probabilidades out-of-fold no treino, maximizando o F1 entre os limiares com recall ≥ 0,65. Nesse ponto, o treino teve recall 0,7194 e precisão 0,2481.

As faixas usam cortes derivados do limiar (limiar − 0,10 e limiar + 0,15). Distribuição no conjunto de teste:

| Faixa | Probabilidade | Demandas no teste | Taxa real de não resolução |
| :--- | :--- | ---: | ---: |
| Baixo | < 0,35 | 13,98% | 9,93% |
| Médio | 0,35 a < 0,60 | 73,13% | 18,58% |
| Alto | ≥ 0,60 | 12,89% | 37,74% |

## Métricas da v1.1.0

Conjunto de teste, limiar 0,45, conforme `notebooks/metadados_modelo.json`:

| Métrica | Valor |
| :--- | ---: |
| Recall (classe 1) | 0,7138 |
| Precisão (classe 1) | 0,2471 |
| F1-Score | 0,3671 |
| ROC-AUC | 0,6395 |
| PR-AUC | 0,3572 |
| Acurácia (referência) | 0,5117 |

## Comparação com a v1.0.0

A v1.0.0 usava 15 atributos, incluindo os quatro removidos por proteção de dados. Algoritmo, limiar e faixas são os mesmos nas duas versões.

| Métrica | v1.0.0 | v1.1.0 |
| :--- | ---: | ---: |
| Recall (classe 1) | 0,7062 | 0,7138 |
| Precisão (classe 1) | 0,2490 | 0,2471 |
| F1-Score | 0,3682 | 0,3671 |
| ROC-AUC | 0,6411 | 0,6395 |
| PR-AUC | 0,3591 | 0,3572 |

A maior variação é a do recall (+0,0076). As demais métricas caíram menos de 0,002.

## Explicabilidade

- Global: magnitude dos coeficientes da regressão logística, por categoria após o one-hot encoding. As maiores magnitudes são de categorias de `REGISTRO_OPERADORA` (por exemplo, 420751, com 4,15) e de `ASSUNTO`, incluindo o grupo de assuntos pouco frequentes (3,62).
- Local: para cada predição, a contribuição de cada atributo é o coeficiente multiplicado pelo valor transformado do caso. O serviço devolve os 3 atributos com maior contribuição em valor absoluto. Contribuição positiva aumenta o risco; negativa reduz.

## Limitações

- Desempenho modesto: ROC-AUC de 0,6395 e PR-AUC de 0,3572, para uma taxa de não resolução de 19,84%. A faixa Médio concentra 73,13% das demandas do teste.
- Alertas falsos: com precisão 0,2471, cerca de três em cada quatro demandas sinalizadas como não resolvidas foram resolvidas.
- Apenas um ano de dados (2025). Mudanças de regulação, de operadoras ou de padrões de reclamação nos anos seguintes podem degradar o modelo.
- Demandas encerradas sem resposta do beneficiário (`INATIVA` ou `RVE`) são contadas como resolvidas. O encerramento por falta de manifestação não confirma a resolução. Só as `INATIVA` sem resposta somam 204.917 demandas na base.
- No treino, variantes de `ASSUNTO` que diferem só por espaços foram tratadas como categorias diferentes. O diagnóstico de `notebooks/analise_qualidade_2025.ipynb` encontrou 4.099 registros com espaço no início ou no fim, e 40 valores brutos que correspondem a 20 assuntos. Um desses 20 é a grafia com erro de codificação "Prazos M¿ximos para Atendimento"; corrigida, restam os 19 assuntos de `valores_validos.json`. A API envia o assunto sem espaços nas pontas, então só a variante sem espaço é usada nas predições.

## Usos indevidos

- Decidir sobre uma demanda sem análise humana (LGPD, art. 20).
- Punir operadoras ou pessoas com base no risco estimado. O coeficiente de uma operadora reflete o histórico de 2025, não uma infração.
- Tentar identificar o beneficiário, sozinho ou combinando as entradas com outras bases.
