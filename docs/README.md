# Documentação

Índice da documentação do caixa-umadjo. O [README da raiz](../README.md) tem só o resumo e o quickstart; o detalhe fica aqui.

## Começando

| Documento | Conteúdo |
|---|---|
| [Primeiros passos](getting-started.md) | Pré-requisitos, `.env`, rodar em desenvolvimento ou tudo no Docker, criar o admin |
| [Configuração](configuration.md) | Todas as variáveis de ambiente, o que muda no modo Docker, armazenamento de anexos (disco ou S3, provedores e passo a passo do Supabase), fuso horário, portas e CORS |
| [Scripts](../scripts/README.md) | Cada script de `scripts/` em detalhe e problemas comuns |

## Referência

| Documento | Conteúdo |
|---|---|
| [Arquitetura](architecture.md) | Visão do monorepo, camadas da API (inclusive onde ficam os controllers), fluxo de autenticação e organização do front |
| [Front](frontend.md) | Estrutura do `apps/web`, rotas protegidas, sessão, área logada (layout, dashboard, modal de lançamento, período compartilhado e seletor, Extrato e seus parâmetros de URL, Relatório e o CSS de impressão, detalhe do lançamento, comprovantes com compressão de imagem, Cantina com fiados e ajudas "?", Minha conta com nome e senha, toast e limitações conhecidas), dados da área logada (lançamentos e Cantina pela API), cliente HTTP, formulário de login, estilo e `VITE_API_URL` |
| [API: autenticação](api/auth.md) | `POST /auth/login`, `POST /auth/register` (regra de senha), JWT e roles |
| [API: usuário logado](api/users.md) | Perfil e troca de senha do próprio usuário (`/users/me`), regras e mensagens, token válido depois da troca e limitações conhecidas |
| [API: lançamentos](api/transactions.md) | CRUD de `/transactions`, lista com período, tipo e busca, `origin` e `canteenId`, resumo por período (`/transactions/summary`), saldo de abertura (`/settings/cash`) e limitações conhecidas |
| [API: cantinas](api/canteens.md) | Cantinas, fiados e pessoas (`/canteens`, `/debtors`, `/fiados`): valores da cantina, lançamentos gerados, receber e perdoar (um ou todos), sugestões de nome, `canteenId` nos lançamentos, pedidos simultâneos e limitações conhecidas |
| [API: comprovantes](api/attachments.md) | Envio, troca e remoção do comprovante (`/transactions/{id}/receipt`), download (`/attachments/{id}/content`), tipos e limites aceitos, cota, limpeza de anexos antigos com backup ZIP (`/admin/attachments`, só `ADMIN`) e limitações conhecidas |
| [API: erros](api/errors.md) | Formato padrão das respostas de erro, tabela de status e mensagens de validação |
| [Banco de dados](database.md) | Tabelas `users`, `transactions`, `attachments`, `canteens`, `debtors`, `fiados` e `cash_settings`, migrations do Flyway e scripts do banco |

## Processo

| Documento | Conteúdo |
|---|---|
| [Testes e CI](testing-and-ci.md) | Testes da API e do front, jobs da CI, smoke test e workflow do Claude |
| [Contribuindo](contributing.md) | Branches, commits, pull requests, migrations e scripts novos |
| [Decisões de arquitetura (ADRs)](adr/README.md) | Registro das decisões técnicas e do porquê |
| [CHANGELOG](../CHANGELOG.md) | O que mudou em cada entrega |

## Veja também

- [README da raiz](../README.md)
- [Front](frontend.md)
- [Scripts](../scripts/README.md)
- [CHANGELOG](../CHANGELOG.md)
- [Licença (MIT)](../LICENSE)
