# Changelog

Todas as mudanças relevantes do projeto ficam registradas aqui.

O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/). O projeto ainda não tem versões publicadas; por isso, tudo fica em `[Unreleased]`, com o número do PR de cada item.

## [Unreleased]

### Added

- Documentação em `docs/`: primeiros passos, configuração, arquitetura, referência da API, banco de dados, testes e CI, guia de contribuição e ADRs. Este CHANGELOG.
- CI no GitHub Actions (`.github/workflows/ci.yml`), rodando em todo PR, em push na `main` e manualmente, com 4 jobs em paralelo: API (`mvn verify`), Web (lint + build), Scripts (`shellcheck`) e Smoke test em Docker. (#4)
- Smoke test que sobe banco, API e front com `./scripts/up.sh` e confere o health da API e a resposta do front. Ele falha se o `.env.example` tiver variável sem valor que não foi preenchida na CI. (#4)
- Docker Compose em `infra/`: Postgres 17 com volume persistente (`docker-compose.yml`) e API e front em containers (`docker-compose.app.yml`). (#3)
- Dockerfiles multi-stage: API com JRE 21 rodando sem root e front servido por nginx com fallback de rotas. (#3)
- Endpoint público `GET /actuator/health`, sem detalhes, usado pelos healthchecks. (#3)
- Scripts de desenvolvimento em `scripts/`: `up.sh`, `down.sh`, `db-up.sh`, `db-down.sh`, `db-purge.sh`, `logs.sh`, `status.sh`, `db-psql.sh`, `db-create-admin.sh` e `clean.sh`, documentados em `scripts/README.md`. (#3)
- `README.md` na raiz, `.env.example` com `POSTGRES_DB` e `POSTGRES_PORT` e `.gitattributes` normalizando quebras de linha (`.sh` sempre LF). (#3)
- Entidade `User` com roles `ADMIN` e `COMMON`, e migrations `V1` (tabela `users`) e `V2` (coluna `role`). (#1)
- `POST /auth/login`, público, que devolve um JWT HS256 válido por 15 dias junto com os dados do usuário. (#1)
- `POST /auth/register`, restrito a `ADMIN`, com `role` opcional (padrão `COMMON`). (#1)
- Filtro JWT stateless: usuário desativado perde o acesso na hora, mesmo com token válido. CORS configurável pelo `.env`. (#1)
- Validação de senha de 6 caracteres a 72 bytes, com a anotação `@MaxBytes`. (#1)
- Respostas de erro padronizadas em `{ message, details, code }`, inclusive os 401/403 do Spring Security e os 404/405/415. (#1)
- Testes unitários e `@WebMvcTest` da autenticação, sem dependência de banco. (#1)
- Workflow do Claude Code (`.github/workflows/claude.yml`), acionado por menção ao `@claude` em issues e PRs. (#2)

### Changed

- `README.md` reduzido a resumo e quickstart, com o detalhe movido para `docs/`. `apps/web/README.md` passa a apontar para `docs/`.

### Fixed

- Cadastros simultâneos com o mesmo e-mail retornam `409` em vez de `500`. (#1)

### Removed

- Review automático do Claude em todo PR; o Claude só roda quando é mencionado. (#2)
