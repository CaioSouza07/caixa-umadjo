# Configuração

Toda a configuração vem do `.env` na raiz do repositório, criado a partir do `.env.example`.

## Como a API lê o `.env`

O `application.yaml` importa `../../.env` como arquivo de propriedades (`optional:file:../../.env[.properties]`). Por isso o `mvn spring-boot:run` (ou `./mvnw spring-boot:run`) precisa ser executado dentro de `apps/api`. Variáveis de ambiente do sistema têm precedência sobre o arquivo, e é assim que o compose sobrescreve valores no modo Docker.

Os testes (`mvn test`) não usam o `.env`.

## Variáveis

| Variável | Usada por | Descrição |
|---|---|---|
| `DATASOURCE_URL` | API | URL JDBC do banco. Padrão: `jdbc:postgresql://localhost:5432/umadjo_caixa` |
| `DATASOURCE_USERNAME` | API, Postgres | Usuário do banco. O container do Postgres é criado com ele |
| `DATASOURCE_PASSWORD` | API, Postgres | Senha do banco |
| `SECURITY_TOKEN_JWT_API` | API | Segredo HMAC para assinar e validar os tokens JWT. Gere com `openssl rand -base64 48` |
| `SECURITY_CORS_ORIGINS` | API | Origens liberadas no CORS, separadas por vírgula. Padrão: `http://localhost:5173` |
| `POSTGRES_DB` | Postgres, scripts | Nome do banco criado no container. Padrão: `umadjo_caixa` |
| `POSTGRES_PORT` | Postgres, scripts | Porta do banco na máquina. Padrão: `5432` |

`POSTGRES_PORT` e `POSTGRES_DB` não são lidos pela API, que usa só o `DATASOURCE_URL`. Para trocar a porta ou o nome do banco, altere os dois lugares:

```bash
POSTGRES_PORT=5433
DATASOURCE_URL=jdbc:postgresql://localhost:5433/umadjo_caixa
```

No modo Docker isso não é necessário, porque o compose monta a URL interna sozinho (ver abaixo).

## Modo Docker

O `infra/docker-compose.app.yml` lê o mesmo `.env`, mas ajusta alguns valores para dentro da rede do Docker:

| O quê | Valor no container | Por quê |
|---|---|---|
| `DATASOURCE_URL` | `jdbc:postgresql://postgres:5432/${POSTGRES_DB}` | A API acessa o banco pelo nome do serviço, não por `localhost` |
| `SECURITY_CORS_ORIGINS` | o valor do `.env` + `,http://localhost:3000` | Libera o front servido pelo nginx na porta 3000 |
| `VITE_API_URL` (build do front) | `http://localhost:8080` | Endereço da API embutido no build do front |

`VITE_API_URL` é lido pelo front, mas não fica no `.env` da raiz: no Docker ele só existe como argumento de build da imagem do front (ver [VITE_API_URL](#vite_api_url)).

O container do Postgres roda com `TZ` e `PGTZ` em `America/Sao_Paulo`.

## Fuso horário

"Hoje" e "mês atual" vêm do bean `Clock` da API, fixo em `America/Sao_Paulo` (`infra/time/TimeConfig`, [ADR 0008](adr/0008-centavos-e-fuso-de-sao-paulo.md)). Ele decide se uma data de lançamento está no futuro, se um período passa do mês atual e qual é o mês atual do resumo.

- O fuso é definido no código: não há variável de ambiente para ele, e ele não depende do fuso da JVM nem da máquina. Rodando localmente ou no Docker, a virada do dia acontece à meia-noite de São Paulo.
- A data do lançamento é `DATE`, sem fuso. `createdAt` e `updatedAt` são instantes (`TIMESTAMPTZ`) e a API os devolve em UTC (`...Z`).
- Testes usam um `Clock` fixo em vez do relógio do sistema ([Testes e CI](testing-and-ci.md#api)).

## VITE_API_URL

Endereço da API usado pelo front, lido em `apps/web/src/config/env.js`. Sem valor, o front usa `http://localhost:8080`, sem aviso.

| Onde | Como definir |
|---|---|
| Desenvolvimento local | Não precisa: o padrão já aponta para a API local. Para outra API, crie `apps/web/.env.local` (ignorado pelo Git) com `VITE_API_URL=<url>` ou defina a variável no terminal antes do `npm run dev` |
| Docker | Argumento de build no `infra/docker-compose.app.yml`, com `http://localhost:8080` |

- O Vite lê os arquivos `.env` de `apps/web`. O `.env` da raiz não afeta o front.
- O valor é embutido no JavaScript gerado: trocar a URL exige um build novo (no Docker, `./scripts/up.sh` já reconstrói a imagem).
- Por isso a variável não entra no `.env.example` nem no step "Criar .env de CI".

Mais sobre o uso no front em [Front](frontend.md#configuração).

## Portas

| Serviço | Desenvolvimento local | Docker |
|---|---|---|
| Front | 5173 (Vite) | 3000 (nginx) |
| API | 8080 | 8080 |
| Banco | `POSTGRES_PORT` | `POSTGRES_PORT` |

## CORS

As origens vêm de `SECURITY_CORS_ORIGINS`. Para todas as rotas a API aceita os métodos `GET`, `POST`, `PUT`, `PATCH`, `DELETE` e `OPTIONS` e os cabeçalhos `Authorization` e `Content-Type`.

## Actuator

Só o endpoint `health` é exposto (`/actuator/health`), sem detalhes (`show-details: never`). Ele responde `{"status":"UP"}` quando a API está de pé e conectada ao banco, e é usado pelo healthcheck do compose e pelo smoke test da CI.

## Variáveis novas

O smoke test da CI cria o `.env` a partir do `.env.example` e falha se sobrar variável sem valor. Ao adicionar uma variável sem valor padrão no `.env.example`, preencha-a também no step "Criar .env de CI" de `.github/workflows/ci.yml` (ver [Testes e CI](testing-and-ci.md#smoke-test)).

## Veja também

- [Primeiros passos](getting-started.md)
- [Arquitetura](architecture.md)
- [Front](frontend.md)
- [API: autenticação](api/auth.md)
- [Índice da documentação](README.md)
