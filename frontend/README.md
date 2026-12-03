# NIP · Front-end

Front-end do sistema de apoio à decisão do **Contexto 6, variante A**. Ele estima, no momento do registro, se uma reclamação contra plano de saúde (NIP/ANS) vai deixar de ser resolvida na mediação.

Fiz o front em **React + Vite**, com **React Router** para a navegação e `fetch` para chamar a API REST do back-end (Spring Boot).

## Telas

| Tela | Rota | Quem vê | O que tem |
|---|---|---|---|
| Login | `/login` | Todos | E-mail e senha. Cada perfil vai para a sua tela inicial |
| Predição | `/predicao` | Operador | Formulário da demanda com validação antes de enviar |
| Resultado | `/demandas/:id/resultado` | Operador (as próprias) e gestor | Faixa de risco em linguagem simples, principais fatores, aviso de apoio à decisão e botão "Solicitar revisão humana" |
| Minhas análises | `/minhas-analises` | Operador | Demandas cadastradas, última faixa de cada uma, opção de excluir |
| Auditoria | `/auditoria` | Gestor | Histórico com filtros por período, usuário, faixa e revisão; aprovar ou rejeitar pedidos de revisão |
| Transparência | `/transparencia` | Todos | Versão do model card para o usuário: dados usados, métricas e limitações |
| Privacidade | `/privacidade` | Todos | O que o sistema coleta, para quê, por quanto tempo e quem acessa |

## Como rodar

Pré-requisitos: Node 20 ou mais novo e o back-end rodando em `http://localhost:8080`.

```bash
npm install
npm run dev
```

O front abre em `http://localhost:5173`. Ele chama `/api/...` e o Vite repassa a chamada para o back-end. Se a API estiver em outra porta, crie um `.env` a partir do `.env.example` e mude `API_PROXY_TARGET`.

Com Docker: `docker build -t nip-front .` e depois `docker run -p 3000:80 nip-front`. O nginx serve o build e repassa `/api` para o serviço `backend`.

## Como funciona

- **Login e token:** depois do login, guardo o token JWT no `localStorage` e mando ele em toda requisição no cabeçalho `Authorization: Bearer <token>` (`src/api/cliente.js`). Se a API responde 401, ou se o token chega na hora de expirar, a sessão é limpa e o usuário volta para o Login.
- **Perfis:** a Auditoria nem aparece no menu do operador. Se ele tentar abrir pelo endereço, cai na tela de acesso negado (`src/auth/RotaProtegida.jsx`). Isso é só navegação: quem protege os dados de verdade é o back-end, que confere o perfil no token e responde 403.
- **Validação:** o formulário usa as mesmas regras e mensagens do `DemandaRequest` do back-end (`src/conteudo/opcoes.js`). Valido no front para o usuário corrigir na hora, mas a validação que vale é a da API. Os erros que a API devolve aparecem embaixo de cada campo.
- **Resultado:** a faixa (BAIXO, MEDIO ou ALTO) vira texto para o usuário (`src/conteudo/rotulos.js`). A probabilidade fica escondida em "Detalhes técnicos", porque quem usa é a ouvidoria e não um estatístico.
- **Revisão humana (LGPD, art. 20):** o pedido é gravado ligado à predição e aparece para o gestor na Auditoria. A predição original não é alterada.

## Estrutura

```
src/
  api/         cliente HTTP (token, erros) e uma função por endpoint
  auth/        contexto de login e proteção de rotas por perfil
  components/  layout e componentes reaproveitados (alertas, selos, fatores)
  conteudo/    textos e regras: validação, rótulos, transparência, privacidade
  pages/       uma tela por arquivo
```

## Pendências

- `src/conteudo/transparencia.js`: métricas, versão do modelo, cortes das faixas e período dos dados, conforme o model card.
- `src/conteudo/privacidade.js`: controlador, encarregado e prazos de retenção, conforme o documento de governança.
- `src/conteudo/opcoes.js`: sugestões de assunto e tipo de plano iguais às categorias do `input_schema.json`.

## Dependências do back-end

Além dos endpoints de autenticação, demandas e predições, o front usa:

- `POST` e `GET /predicoes/{id}/revisoes`
- `PUT /revisoes/{id}/status`
- `GET /auditoria/predicoes`, com os filtros `inicio`, `fim`, `usuarioId`, `faixa` e `comRevisao`

## Uso de IA generativa

<!-- Ajustar com o que foi realmente usado (exigência da Resolução nº 005/2026 - CONSUP/UNIFSA) -->
Usei o Claude (Anthropic) como apoio no front-end para: estruturar o projeto React, gerar a primeira versão dos componentes e do CSS, e revisar o código procurando bugs. Revisei, testei e ajustei todo o código gerado, e consigo explicar cada parte.

## Referências

- [React](https://react.dev/learn)
- [Vite](https://vite.dev/guide/)
- [React Router](https://reactrouter.com/)
- [Introdução ao JWT](https://jwt.io/introduction)
