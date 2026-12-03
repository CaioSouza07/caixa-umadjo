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

Hoje a API implementa cadastro de usuários, login e controle de acesso por role. O front tem a tela de login, com sessão no navegador e rotas protegidas, e a área logada com dashboard e modal "Novo lançamento". Lançamentos e fiados ainda não existem na API: no front, eles são mock em memória e não são persistidos ([ADR 0006](adr/0006-dados-mock-no-front-ate-existir-a-api.md)).

## API

Pacote base `com.umadjo.api`, organizado em domínio e infraestrutura:

```
domain/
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
  validation/     validações customizadas (MaxBytes)
```

- `domain/<entidade>/` reúne tudo de uma entidade de negócio: `dto`, `entity`, `mapper`, `repository`, `service`.
- `infra/` guarda as preocupações transversais: autenticação, tratamento de erros e validação.
- O único controller atual, `AuthController`, fica em `infra/authentication/controller`, porque login e cadastro fazem parte do fluxo de autenticação.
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

Hoje o login é a única chamada do front à API. O dashboard (`features/dashboard`) lê lançamentos e fiados de providers (`TransactionsProvider` e `useFiados`) que geram dados mock em memória; os cálculos ficam em funções puras em `utils/`, e os componentes só recebem valores prontos. Quando existirem os endpoints, a troca acontece só nessa camada de dados ([Front: dados mockados](frontend.md#dados-mockados)).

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
- [Front](frontend.md)
- [Banco de dados](database.md)
- [Configuração](configuration.md)
- [Decisões de arquitetura](adr/README.md)
- [Índice da documentação](README.md)
