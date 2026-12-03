# NIP API

API REST que estima o risco de uma reclamação NIP (ANS) não ser resolvida na mediação e registra cada análise para auditoria.

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Supabase-4169E1?logo=postgresql&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-OpenAPI_3-85EA2D?logo=swagger&logoColor=black)

## Sumário

- [Visão geral](#visão-geral)
- [Arquitetura](#arquitetura)
- [Início rápido](#início-rápido)
- [Configuração](#configuração)
- [Autenticação e perfis](#autenticação-e-perfis)
- [Endpoints](#endpoints)
- [Fluxo de uma predição](#fluxo-de-uma-predição)
- [Modelo de dados](#modelo-de-dados)
- [Erros](#erros)
- [Segurança e privacidade](#segurança-e-privacidade)
- [Limitações conhecidas](#limitações-conhecidas)

## Visão geral

A API recebe os dados de uma demanda NIP e consulta um modelo de machine learning.
O modelo devolve a probabilidade de a reclamação não ser resolvida na mediação, uma faixa de risco e os fatores que mais pesaram.
Ouvidoria e fiscalização usam essa faixa para priorizar o acompanhamento.
O resultado é apoio à decisão: toda predição pode ser revisada por uma pessoa.

## Arquitetura

```mermaid
flowchart LR
    FE["Front-end React"] -->|"HTTPS + JWT"| API["NIP API<br/>Spring Boot"]
    API -->|"POST /predict"| ML["Serviço do modelo<br/>Python"]
    API -->|"JDBC + SSL"| DB[("PostgreSQL<br/>Supabase")]
```

O código fica em `src/main/java/com/unifsa/nipapi`, organizado em camadas:

| Pasta | Responsabilidade |
|---|---|
| `controller` | Rotas REST, códigos HTTP e documentação Swagger |
| `service` | Regras de negócio, permissões, chamada ao modelo e registro de operações |
| `repository` | Acesso ao banco com Spring Data JPA e filtros dinâmicos (Specification) |
| `entity` | Tabelas e relacionamentos (JPA) e enums de domínio |
| `dto` | Contratos de entrada e saída, com Bean Validation |
| `security` | JWT, filtro de autenticação, regras de acesso e configuração do OpenAPI |
| `exception` | Exceções da aplicação e tratador global no formato de erro padrão |

## Início rápido

### Pré-requisitos

| Item | Versão ou observação |
|---|---|
| JDK | 21 |
| PostgreSQL | Supabase (session pooler, porta 5432, SSL) ou instância local |
| Serviço do modelo | Opcional: com `MODEL_MOCK=true` a API gera predições simuladas |

O Maven não precisa ser instalado: o projeto traz o Maven Wrapper (`mvnw`).

### Configuração local

Crie `src/main/resources/application-local.properties`. O perfil `local` é ativado por padrão e o arquivo já está no `.gitignore`.

```properties
DB_URL=jdbc:postgresql://seu-host.pooler.supabase.com:5432/postgres?sslmode=require
DB_USER=postgres.seu-projeto
DB_PASSWORD=troque-esta-senha
JWT_SECRET=gere-com-openssl-rand-base64-48
JWT_EXPIRATION=3600000
MODEL_SERVICE_URL=http://localhost:8000
MODEL_MOCK=true
```

Para gerar o `JWT_SECRET`:

```bash
openssl rand -base64 48
```

As tabelas são criadas e atualizadas na primeira execução (`spring.jpa.hibernate.ddl-auto=update`).

### Executar

Windows (PowerShell):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
cd backend
./mvnw spring-boot:run
```

Para usar outra porta, acrescente `"-Dspring-boot.run.arguments=--server.port=8090"`.

### Swagger

Com a aplicação no ar, acesse:

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8080/v3/api-docs |

1. Cadastre um usuário em `POST /auth/register`.
2. Faça login em `POST /auth/login` e copie o `token`.
3. Clique em **Authorize**, cole o token e confirme.

## Configuração

| Variável | Descrição | Obrigatória | Padrão |
|---|---|---|---|
| `DB_URL` | URL JDBC do PostgreSQL | Sim | — |
| `DB_USER` | Usuário do banco | Sim | — |
| `DB_PASSWORD` | Senha do banco | Sim | — |
| `JWT_SECRET` | Chave de assinatura do JWT, em Base64, com pelo menos 32 bytes | Sim | — |
| `JWT_EXPIRATION` | Validade do token, em milissegundos | Sim | — |
| `MODEL_SERVICE_URL` | URL base do serviço do modelo | Não | `http://localhost:8000` |
| `MODEL_MOCK` | `true` gera predições simuladas, sem chamar o modelo | Não | `false` |
| `MODEL_METADATA_PATH` | Caminho do arquivo de metadados do modelo, usado em `GET /modelo/info` | Não | `../notebooks/metadados_modelo.json` |

Os valores vêm de variáveis de ambiente ou do `application-local.properties`. Variáveis de ambiente têm prioridade.
O caminho de `MODEL_METADATA_PATH` é relativo à pasta onde a API é executada.

> [!WARNING]
> Credenciais nunca vão para o repositório. Use variáveis de ambiente ou o `application-local.properties`, que é ignorado pelo Git.

## Autenticação e perfis

```mermaid
sequenceDiagram
    actor U as Usuário
    participant API as NIP API
    participant DB as PostgreSQL
    U->>API: POST /auth/login {email, senha}
    API->>DB: Busca o usuário pelo e-mail
    API->>API: Compara a senha com o hash BCrypt
    API-->>U: 200 {token, tipo, expiraEmSegundos, usuario}
    U->>API: GET /demandas<br/>Authorization: Bearer token
    API->>API: Valida assinatura e expiração do JWT
    alt Token válido
        API-->>U: 200 com os dados permitidos ao perfil
    else Token ausente, inválido ou expirado
        API-->>U: 401 no formato de erro padrão
    end
```

O token carrega o id do usuário, o e-mail e o perfil. Toda permissão é verificada no back-end.

| Ação | OPERADOR | GESTOR |
|---|---|---|
| Cadastrar demanda | Sim | Sim |
| Listar e consultar demandas | Só as próprias | Todas |
| Alterar e excluir demanda | Só as próprias | Só as próprias |
| Gerar predição | Só nas próprias demandas | Não |
| Consultar histórico de predições | Só das próprias demandas e do próprio id | Todos |
| Pedir revisão humana | Só nas próprias demandas | Não |
| Consultar pedidos de revisão | Só das próprias demandas | Todos |
| Decidir pedido de revisão | Não | Sim |
| Auditoria, exportação CSV e registro de operações | Não | Sim |
| Listar usuários | Não | Sim |

Segregação de funções: quem gera a predição e pede a revisão (OPERADOR) não é quem decide a revisão (GESTOR).

## Endpoints

Todas as rotas exigem `Authorization: Bearer <token>`, exceto as de autenticação.

### Autenticação

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| POST | `/auth/register` | Público | Cadastra usuário (`nome`, `email`, `senha`, `perfil`); responde 201 |
| POST | `/auth/login` | Público | Autentica com e-mail e senha e devolve o JWT |

### Usuários

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/usuarios/me` | Logado | Dados do usuário do token |
| GET | `/usuarios` | GESTOR | Lista todos os usuários |

### Demandas

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| POST | `/demandas` | Logado | Cadastra demanda; o responsável é o usuário do token; responde 201 |
| GET | `/demandas` | Logado | Lista demandas não excluídas (OPERADOR: só as próprias) |
| GET | `/demandas/{id}` | Logado | Consulta uma demanda |
| PUT | `/demandas/{id}` | Autor | Altera a demanda |
| DELETE | `/demandas/{id}` | Autor | Exclusão lógica; responde 204 |

Campos de `DemandaRequest`:

| Campo | Regra |
|---|---|
| `assunto` | Obrigatório, até 150 caracteres |
| `naturezaNip` | Obrigatório: `Assistencial` ou `Não Assistencial` |
| `tipoPlano` | Obrigatório, até 60 caracteres |
| `registroOperadora` | Obrigatório, exatamente 6 dígitos |
| `uf` | Obrigatório, uma das 27 siglas |
| `dataAbertura` | Obrigatório, `AAAA-MM-DD`, não pode ser futura |
| `formaContatoAns` | Obrigatório, até 100 caracteres |
| `modalidadeOperadora` | Opcional, até 100 caracteres |
| `epocaAdesaoPlano` | Opcional, até 100 caracteres |
| `tiposCoberturasContratadas` | Opcional, até 100 caracteres |
| `ufLocalAtendimento` | Opcional, uma das 27 siglas |

### Predições

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| POST | `/demandas/{id}/predicoes` | OPERADOR (autor) | Chama o modelo e grava uma nova predição; responde 201 |
| GET | `/demandas/{id}/predicoes` | Logado | Histórico de predições da demanda |
| GET | `/usuarios/{id}/predicoes` | GESTOR ou o próprio usuário | Predições feitas pelo usuário |

### Revisões

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| POST | `/predicoes/{id}/revisoes` | OPERADOR (autor da demanda) | Pede revisão humana (`motivo`); cria pedido `PENDENTE` |
| GET | `/predicoes/{id}/revisoes` | Logado | Pedidos de revisão da predição |
| PUT | `/revisoes/{id}/status` | GESTOR | Decide o pedido (`status`: `APROVADO` ou `REJEITADO`) e registra quem decidiu e quando |

### Auditoria

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/auditoria/predicoes` | GESTOR | Predições com usuário, demanda e pedido de revisão mais recente; paginada |
| GET | `/auditoria/predicoes/exportar` | GESTOR | Mesmos filtros, sem paginação, em CSV (UTF-8 com BOM, separador `;`) |
| GET | `/auditoria/operacoes` | GESTOR | Registro de operações dos usuários; paginado |

| Parâmetro | Rotas | Descrição |
|---|---|---|
| `dataInicio`, `dataFim` | Todas | Período inclusivo, `AAAA-MM-DD` |
| `usuarioId` | Todas | Usuário que executou a ação |
| `faixa` | Predições e exportação | `BAIXO`, `MEDIO` ou `ALTO` |
| `comRevisao` | Predições e exportação | `true`: só com pedido de revisão; `false`: só sem |
| `operacao` | Operações | `CRIAR`, `ATUALIZAR`, `EXCLUIR`, `PREDIZER`, `SOLICITAR_REVISAO`, `DECIDIR_REVISAO` |
| `page`, `size` | Predições e operações | Página a partir de 0; tamanho de 1 a 200 (padrão 20) |

As listagens paginadas respondem `{itens, pagina, tamanho, totalItens, totalPaginas}`, da mais recente para a mais antiga.

### Modelo

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/modelo/info` | Logado | Versão, data de treino, métricas, limiar e faixas, lidos de `MODEL_METADATA_PATH` |

## Fluxo de uma predição

```mermaid
sequenceDiagram
    actor O as Operador
    participant API as NIP API
    participant ML as Serviço do modelo
    participant DB as PostgreSQL
    O->>API: POST /demandas/{id}/predicoes
    API->>DB: Carrega a demanda e confere perfil e autoria
    API->>ML: POST /predict
    alt Modelo fora do ar
        API-->>O: 503
    else Resposta fora do contrato
        API-->>O: 502
    else Resposta válida
        API->>DB: INSERT em predicao (sempre uma nova linha)
        API->>DB: INSERT em registro_operacao (PREDIZER)
        API-->>O: 201 com resultado, faixa, fatores e aviso
    end
    O->>API: GET /demandas/{id}/predicoes
    API-->>O: Histórico, mais recentes primeiro
```

### Contrato do `POST /predict`

Entrada enviada pela API (o mês vem de `dataAbertura`; opcionais não preenchidos vão como `null`):

```json
{
  "assunto": "Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual",
  "natureza_nip": "Assistencial",
  "tipo_plano": "Coletivo Empresarial",
  "registro_operadora": "326305",
  "uf": "SP",
  "mes_abertura": 10,
  "forma_contato_ans": "Telefone",
  "modalidade_operadora": "Medicina de Grupo",
  "epoca_adesao_plano": "POSTERIOR A 1999",
  "tipos_coberturas_contratadas": "Ambulatorial + Hospitalar c/ Obstetrícia (A) + (H) + (OB)",
  "uf_local_atendimento": "PI"
}
```

Saída esperada do modelo:

```json
{
  "probabilidade": 0.7342,
  "resultado": 1,
  "faixa": "ALTO",
  "fatores": [
    { "atributo": "forma_contato_ans", "contribuicao": 0.21 },
    { "atributo": "tipo_plano", "contribuicao": -0.12 }
  ],
  "versao_modelo": "1.0.0"
}
```

| Campo | Regra validada pela API |
|---|---|
| `resultado` | `1` é gravado como `NAO_RESOLVIDA` e `0` como `RESOLVIDA`; outro valor responde 502 |
| `faixa` | `BAIXO`, `MEDIO` ou `ALTO`; outro valor responde 502 |
| `probabilidade` | Entre 0 e 1 |
| `versao_modelo` | Obrigatória, até 40 caracteres |

A resposta da API inclui `resultadoDescricao` e o aviso "Este resultado é apoio à decisão e não substitui a análise humana".

## Modelo de dados

```mermaid
erDiagram
    usuario ||--o{ demanda_analise : cadastra
    usuario |o--o{ demanda_analise : exclui
    demanda_analise ||--o{ predicao : possui
    usuario ||--o{ predicao : solicita
    predicao ||--o{ pedido_revisao : recebe
    usuario ||--o{ pedido_revisao : pede
    usuario |o--o{ pedido_revisao : decide
    usuario ||--o{ registro_operacao : executa

    usuario {
        bigint id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        varchar perfil
        boolean ativo
        timestamp criado_em
    }
    demanda_analise {
        bigint id PK
        bigint usuario_id FK
        varchar assunto
        varchar natureza_nip
        varchar tipo_plano
        varchar registro_operadora
        varchar uf
        date data_abertura
        varchar forma_contato_ans
        varchar modalidade_operadora
        varchar epoca_adesao_plano
        varchar tipos_coberturas_contratadas
        varchar uf_local_atendimento
        timestamp criado_em
        timestamp atualizado_em
        timestamp excluida_em
        bigint excluida_por_id FK
    }
    predicao {
        bigint id PK
        bigint demanda_id FK
        bigint usuario_id FK
        varchar resultado
        numeric probabilidade
        varchar faixa_risco
        text principais_fatores
        varchar versao_modelo
        timestamp data_hora
    }
    pedido_revisao {
        bigint id PK
        bigint predicao_id FK
        bigint usuario_id FK
        text motivo
        varchar status
        timestamp data_solicitacao
        bigint decidido_por_id FK
        timestamp data_decisao
    }
    registro_operacao {
        bigint id PK
        bigint usuario_id FK
        varchar operacao
        varchar entidade
        bigint entidade_id
        timestamp data_hora
    }
```

## Erros

Todos os erros seguem o mesmo formato. `campos` aparece só em erros de validação.

```json
{
  "timestamp": "2026-12-03T10:24:03.481-03:00",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Dados inválidos",
  "caminho": "/demandas",
  "campos": [
    { "campo": "uf", "mensagem": "A UF deve ser uma das 27 siglas de unidades federativas do Brasil" }
  ]
}
```

| Código | Quando acontece |
|---|---|
| 400 | Campo inválido ou ausente, JSON mal formado, parâmetro com tipo errado, filtro ou paginação inválidos |
| 401 | Token ausente, inválido ou expirado; e-mail ou senha incorretos no login |
| 403 | Perfil sem permissão ou recurso de outro usuário |
| 404 | Recurso inexistente, inclusive demanda excluída |
| 409 | E-mail já cadastrado; pedido de revisão já pendente ou já decidido; revisão em demanda excluída; demanda sem `formaContatoAns` ao gerar predição |
| 502 | O serviço do modelo respondeu fora do contrato |
| 503 | Serviço do modelo fora do ar; arquivo de metadados do modelo indisponível |

## Segurança e privacidade

| Medida | Como é aplicada |
|---|---|
| Senhas | Armazenadas apenas como hash BCrypt |
| Sessão | JWT assinado, com expiração definida em `JWT_EXPIRATION`; API sem estado |
| Autorização | Perfil e autoria verificados no back-end em toda operação |
| Banco | O front-end não acessa o banco: só a API se conecta, via JDBC com SSL |
| Credenciais | Fora do Git: variáveis de ambiente ou `application-local.properties` ignorado |
| Histórico | Predições nunca são alteradas: cada execução grava uma nova linha, com colunas não atualizáveis |
| Exclusão | Lógica (`excluida_em`, `excluida_por_id`); predições e revisões continuam auditáveis |
| Rastreabilidade | `registro_operacao` guarda quem fez cada operação, em qual registro e quando |
| Exportação | CSV sem e-mail nem senha; células que começam com `=`, `+`, `-` ou `@` são neutralizadas |
| Dados do beneficiário | A demanda não tem campos de nome, CPF ou contato |

## Limitações conhecidas

| Limitação | Impacto |
|---|---|
| Cadastro aberto para o perfil GESTOR | Qualquer pessoa pode se registrar como GESTOR em `POST /auth/register` |
| Tela de auditoria limitada a 200 predições por consulta | Consultas maiores devem usar filtros ou a exportação CSV |
| Campos categóricos sem lista de valores | Só `naturezaNip` e as UFs são validados por lista; os demais aceitam texto livre |

<details>
<summary>Requisitos do projeto atendidos</summary>

Itens da seção 7.4 do enunciado (Desenvolvimento Back-end).

| Item | Requisito | Onde está |
|---|---|---|
| 1 | API REST e arquitetura em camadas | `controller/`, `service/`, `repository/`; códigos HTTP em `exception/GlobalExceptionHandler.java` |
| 2 | Modelagem e persistência | `entity/Usuario`, `DemandaAnalise`, `Predicao`, `PedidoRevisao`, `RegistroOperacao` |
| 3 | CRUD de registros de análise | `controller/DemandaController.java`, `service/DemandaService.java` |
| 4 | Relacionamentos e consultas | `GET /demandas/{id}/predicoes`, `GET /usuarios/{id}/predicoes`, `usuarioNome` em `DemandaResponse`; `repository/PredicaoRepository.java` |
| 5 | Autenticação com JWT e BCrypt | `service/AuthService.java`, `security/JwtService.java`, `security/JwtAuthenticationFilter.java`, `security/SecurityConfig.java` |
| 6 | Autorização por perfil | `security/SecurityConfig.java`, `@PreAuthorize` em `UsuarioController`, verificações em `DemandaService`, `PredicaoService`, `RevisaoService` e `AuditoriaService` |
| 7 | Histórico de predições | `entity/Predicao.java` (colunas não atualizáveis), `service/PredicaoService.java` |
| 8 | Validação e tratamento de exceções | Bean Validation em `dto/*Request.java`; `exception/GlobalExceptionHandler.java`; `dto/ErroResposta.java` |
| 9 | Documentação Swagger/OpenAPI | `security/OpenApiConfig.java`; `@Operation` e `@ApiResponse` com exemplos nos controllers |
| 10 | Repositório e README | Este README; `application-local.properties` no `.gitignore` |
| 11 | Paginação e filtros | `GET /auditoria/predicoes` e `GET /auditoria/operacoes` em `service/AuditoriaService.java`; `dto/PaginaResponse.java` |
| 13 | Auditoria de operações | `entity/RegistroOperacao.java`, `service/RegistroOperacaoService.java`, `GET /auditoria/operacoes` |
| 14 | Exclusão lógica | `excluidaEm` e `excluidaPor` em `entity/DemandaAnalise.java`; `service/DemandaService.java`; `repository/DemandaAnaliseRepository.java` |
| 16 | Exportação de relatórios | `service/GeradorCsvPredicoes.java`, `GET /auditoria/predicoes/exportar` |

</details>
