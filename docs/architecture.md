# Arquitetura

## Visão geral

Monorepo com duas aplicações e a infraestrutura de desenvolvimento ([ADR 0001](adr/0001-monorepo-api-web.md)):

```
apps/
  api/        API REST (Spring Boot 4, Java 21)
  web/        Front (React 19 + Vite)
infra/        Docker Compose: banco (docker-compose.yml) e apps (docker-compose.app.yml)
scripts/      Atalhos bash para o ambiente Docker
docs/         Esta documentação
```

```mermaid
flowchart LR
    web["Front (React)"] -- "HTTP + JWT" --> api["API (Spring Boot)"]
    api -- "JPA / Flyway" --> db[("PostgreSQL 17")]
```

Hoje a API implementa cadastro de usuários, login, controle de acesso por role, lançamentos (CRUD, lista com busca e resumo por período) e o saldo de abertura do caixa ([API: lançamentos](api/transactions.md)). O front tem a tela de login, com sessão no navegador e rotas protegidas, e a área logada com dashboard, Extrato (período, tipo e busca na URL), Relatório do período (com layout de impressão), seletor de período compartilhado, detalhe do lançamento (editar e excluir, com desfazer) e modal de lançamento. Essas telas usam a API de lançamentos ([ADR 0009](adr/0009-telas-buscam-os-proprios-dados-pela-versao.md)). Fiados (cantina) ainda não existem na API: no front, são mock em memória e não são persistidos ([ADR 0006](adr/0006-dados-mock-no-front-ate-existir-a-api.md)).

## API

Pacote base `com.umadjo.api`, organizado em domínio e infraestrutura:

```
domain/
  settings/
    controller/   CashSettingsController (/settings/cash)
    dto/          CashSettingsResponse, UpdateCashSettingsRequest
    entity/       entidade JPA CashSettings (linha única)
    mapper/       conversão entidade -> DTO
    repository/   Spring Data JPA
    service/      leitura e atualização do saldo de abertura
  transaction/
    controller/   TransactionController (/transactions)
    dto/          TransactionRequest, TransactionResponse, TransactionPageResponse, TransactionSummaryResponse
    entity/       entidade JPA Transaction e enums TransactionType e TransactionOrigin
    mapper/       conversão DTO <-> entidade e normalização da descrição (DescriptionNormalizer)
    repository/   Spring Data JPA, filtros (TransactionSpecifications) e somas agregadas no banco
    service/      regras de negócio, período (MonthRange), busca (SearchQuery) e montagem do resumo
  user/
    dto/          records de entrada e saída (CreateUserRequest, LoginUserRequest, UserResponse)
    entity/       entidade JPA User e enum UserRole
    mapper/       conversão DTO <-> entidade e normalização de e-mail
    repository/   Spring Data JPA
    service/      regras de negócio (cadastro e login)
infra/
  authentication/
    config/       SecurityConfig, SecurityFilter (JWT) e SecurityErrorHandler (401/403)
    controller/   AuthController (/auth)
    dto/          AuthResponse
    service/      TokenService (JWT) e AuthorizationService (UserDetailsService)
  exception/
    GlobalExceptionHandler, dto/ (ErrorResponse, FieldErrorResponse)
    exceptions/   exceções customizadas
  time/           TimeConfig: bean Clock em America/Sao_Paulo, usado também pelo Bean Validation
  validation/     validações customizadas (MaxBytes)
```

- `domain/<entidade>/` reúne tudo de uma entidade de negócio: `controller`, `dto`, `entity`, `mapper`, `repository`, `service`.
- **Controllers de domínio ficam em `domain/<entidade>/controller`** (`TransactionController`, `CashSettingsController`). A exceção é o `AuthController`, que continua em `infra/authentication/controller`, porque login e cadastro fazem parte do fluxo de autenticação ([ADR 0007](adr/0007-controllers-no-dominio.md)).
- `infra/` guarda as preocupações transversais: autenticação, tratamento de erros, validação e o relógio da aplicação.
- "Hoje" e "mês atual" vêm do bean `Clock` (`infra/time/TimeConfig`, fuso `America/Sao_Paulo`). Services recebem o `Clock` por injeção e o Bean Validation usa o mesmo relógio (`@PastOrPresent`), o que permite testar com data fixa. Valores em dinheiro são centavos inteiros (`long`/`BIGINT`) ([ADR 0008](adr/0008-centavos-e-fuso-de-sao-paulo.md)).
- Exceções customizadas ficam em `infra/exception/exceptions` e são convertidas em resposta HTTP pelo `GlobalExceptionHandler` ([API: erros](api/errors.md)).
- Migrations do Flyway ficam em `src/main/resources/db/migration` ([Banco de dados](database.md)).

## Autenticação

A API é stateless: não há sessão no servidor e cada requisição autenticada traz um JWT no cabeçalho `Authorization` ([ADR 0002](adr/0002-jwt-stateless-hs256.md)).

```mermaid
sequenceDiagram
    participant C as Cliente
    participant F as SecurityFilter
    participant T as TokenService
    participant R as UserRepository
    participant A as Controller

    C->>F: requisição com Authorization: Bearer <token>
    F->>T: valida assinatura, issuer e expiração
    T-->>F: e-mail (subject)
    F->>R: busca o usuário pelo e-mail
    R-->>F: usuário (ignorado se inativo)
    F->>A: segue autenticado, com as roles do banco
```

- Token inválido, expirado ou de usuário inativo não autentica a requisição. Em rota protegida, o `SecurityErrorHandler` responde `401`.
- As roles vêm do banco a cada requisição, não do token. Desativar um usuário ou trocar a role vale na hora, mesmo com um token já emitido.
- Detalhes dos endpoints, do token e das roles em [API: autenticação](api/auth.md).

## Front

O front (`apps/web`) é um projeto React 19 + Vite em JavaScript (JSX), com Tailwind CSS 4, React Router, React Hook Form + Zod e ESLint. O código é organizado por responsabilidade: `app/` (App e rotas), `features/<feature>/` (tudo de uma funcionalidade, como `features/auth`), `components/ui` (componentes reutilizáveis), `layouts/` (`AuthLayout` e `AppLayout`, o layout da área logada), `pages/` (`ComingSoonPage`, das telas "Em construção") e `lib/` (cliente HTTP, `localStorage`, formatação e datas).

O login chama `POST /auth/login` e guarda o token e o usuário no `localStorage`. As chamadas seguintes enviam o token no cabeçalho `Authorization`. `/login` só abre para quem está deslogado, e `/` e as demais rotas da área logada exigem login. O endereço da API vem de `VITE_API_URL`, fixado no build.

Além do login, o front chama a API de lançamentos: as funções ficam em `features/transactions/api`. O dashboard (`features/dashboard`) busca o resumo do mês, o do período do Fechamento e os últimos lançamentos pelo hook `useDashboardData`, o Extrato (`features/statement`) busca os totais e a lista paginada do período pelo `useStatementData` e o Relatório (`features/report`) busca o resumo e todas as páginas de lançamentos do período pelo `useReportData`. O período escolhido fica no `PeriodProvider` (`features/period`) e, no Extrato e no Relatório, também na URL (`usePeriodSearchParams`) ([ADR 0010](adr/0010-periodo-compartilhado-e-url-do-extrato.md)). O `TransactionsProvider` não guarda a lista: expõe as ações (`create`, `update`, `remove`) e um contador `version`, e cada tela refaz a própria busca quando ele muda ([ADR 0009](adr/0009-telas-buscam-os-proprios-dados-pela-versao.md)). Os fiados continuam mock em memória (`useFiados`). Os componentes só recebem valores prontos ([Front: dados da área logada](frontend.md#dados-da-área-logada)).

No Docker, ele é compilado com Node 24 e servido por nginx, com fallback de rotas para o `index.html` (`apps/web/nginx.conf`). Detalhes em [Front](frontend.md).

## Infraestrutura

| Arquivo | Serviços | Uso |
|---|---|---|
| `infra/docker-compose.yml` | `postgres` (Postgres 17, volume `postgres-data`) | Banco para desenvolvimento |
| `infra/docker-compose.app.yml` | `api` (:8080), `web` (:3000) | API e front em containers, sempre junto com o arquivo acima |

Os dois arquivos formam um único projeto do Compose (`caixa-umadjo`) e são sempre usados juntos pelos scripts ([ADR 0004](adr/0004-compose-separado-banco-e-app.md)). A ordem de subida segue os healthchecks: banco saudável, depois a API (`/actuator/health`), depois o front.

As imagens são multi-stage: a da API compila com Maven e roda só com o JRE 21, sem root; a do front compila com Node e serve os arquivos estáticos com nginx.

## Veja também

- [API: autenticação](api/auth.md)
- [API: lançamentos](api/transactions.md)
- [Front](frontend.md)
- [Banco de dados](database.md)
- [Configuração](configuration.md)
- [Decisões de arquitetura](adr/README.md)
- [Índice da documentação](README.md)
