# caixa-umadjo

Projeto de caixa do departamento de jovens. Monorepo com a API (Spring Boot) e o front web (React).

Hoje a API tem cadastro de usuários, login com JWT, controle de acesso por role (`ADMIN` / `COMMON`), lançamentos com resumo por período e saldo de abertura ([API: lançamentos](docs/api/transactions.md)), comprovantes dos lançamentos (foto ou PDF, no disco ou num bucket compatível com S3, com cota e limpeza dos antigos por backup ZIP, só para `ADMIN`; [API: comprovantes](docs/api/attachments.md)) e a Cantina, com fiados por pessoa e receber ou perdoar ([API: cantinas](docs/api/canteens.md)). O front tem a tela de login, com rotas protegidas, e a área logada com dashboard, Extrato (com seletor de período, busca e filtros), Relatório do período (pronto para imprimir ou salvar em PDF), detalhe do lançamento (editar e excluir, com desfazer), modal "Novo lançamento", comprovantes (anexar com compressão das fotos, trocar, remover, ver e baixar), Cantina (cantinas do ano, fiados por pessoa, receber e perdoar com confirmação em dois cliques), Minha conta (trocar o nome de exibição e a senha) e páginas "Em construção" para as demais telas. Tudo vem da API, sem dados mock ([Front: dados da área logada](docs/frontend.md#dados-da-área-logada)).

## Stack

- **API** (`apps/api`): Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Flyway, PostgreSQL, Maven
- **Web** (`apps/web`): React 19, Vite, JavaScript (JSX), Tailwind CSS 4, React Router, React Hook Form + Zod, ESLint
- **Infra**: Docker Compose (PostgreSQL 17, e opcionalmente API e web em containers)

## Quickstart

Pré-requisitos: Java 21, Maven 3.9+ (ou o wrapper `./mvnw` de `apps/api`, que dispensa o Maven instalado e baixa o Maven 3.10.0 na primeira execução), Node.js 20.19+, 22.13+ ou 24+, e Docker com Compose (no Windows, pelo WSL).

1. `cp .env.example .env` e preencha usuário e senha do banco e o `SECURITY_TOKEN_JWT_API`.
2. Suba o banco: `./scripts/db-up.sh`.
3. Num terminal, a API: `cd apps/api && mvn spring-boot:run`, ou `./mvnw spring-boot:run` sem Maven instalado (http://localhost:8080).
4. Em outro, o front: `cd apps/web && npm install && npm run dev` (http://localhost:5173).
5. No primeiro acesso, crie o admin: `./scripts/db-create-admin.sh <senha>` e entre no front com `admin@email.com`.

Para subir tudo no Docker: `./scripts/up.sh` (front em http://localhost:3000).

## Documentação

Comece pelo [índice da documentação](docs/README.md):

- [Primeiros passos](docs/getting-started.md) e [Configuração](docs/configuration.md)
- [Arquitetura](docs/architecture.md), [Front](docs/frontend.md) e [Decisões de arquitetura](docs/adr/README.md)
- [API: autenticação](docs/api/auth.md), [API: lançamentos](docs/api/transactions.md), [API: comprovantes](docs/api/attachments.md) e [API: erros](docs/api/errors.md)
- [Banco de dados](docs/database.md) e [Scripts](scripts/README.md)
- [Testes e CI](docs/testing-and-ci.md) e [Contribuindo](docs/contributing.md)
- [CHANGELOG](CHANGELOG.md)

## Licença

[MIT](LICENSE).
