# Testes e CI

## Testes locais

```bash
cd apps/api && mvn test          # não precisa de banco nem de .env
cd apps/api && ./mvnw test        # o mesmo, sem Maven instalado (mvnw.cmd no Windows)
cd apps/web && npm run lint
cd apps/web && npm run build
```

### API

Os testes ficam em `apps/api/src/test`, no mesmo pacote da classe testada. São unitários, mais `@WebMvcTest` para os controllers e as regras de acesso. Nenhum usa banco real. Por isso as consultas nativas do resumo (`sumBalance`, `sumBalanceBefore`, `sumByMonth`, `sumByDay`) e os filtros da lista (`TransactionSpecifications`, com o `LIKE` escapado e o `OR` por valor) aparecem só mockados nos testes: um erro de SQL ou de nome de propriedade nelas só aparece em execução, num teste manual contra o Postgres. O smoke test aplica as migrations, mas não chama esses endpoints. Testes que dependem de "hoje" usam um `Clock` fixo em `America/Sao_Paulo` (no `@WebMvcTest`, via `@TestBean`).

| Área | Classe de teste | O que cobre |
|---|---|---|
| Usuário | `CreateUserRequestValidationTest` | Regras de validação do cadastro, incluindo o limite de 72 bytes da senha com acentos e emojis |
| Usuário | `UserTest`, `UserMapperTest` | Authorities por role, conversões e normalização de e-mail |
| Usuário | `UserServiceTest` | Cadastro, e-mail duplicado (inclusive concorrente) e login |
| Autenticação | `TokenServiceTest` | Geração e validação do JWT |
| Autenticação | `SecurityFilterTest` | Leitura do `Bearer`, token inválido, usuário inativo ou removido |
| Autenticação | `SecurityErrorHandlerTest` | Respostas 401 e 403 do Spring Security |
| Autenticação | `AuthControllerSecurityTest` | Regras de acesso das rotas (`@WebMvcTest`) |
| Lançamentos | `TransactionRequestValidationTest` | Mensagens de cada campo, data futura com `ClockProvider` fixo, limite de 120 caracteres depois de normalizar, `CANTINA` recusado |
| Lançamentos | `DescriptionNormalizerTest`, `TransactionMapperTest` | Normalização da descrição e chave de busca sem acento; conversões |
| Lançamentos | `MonthRangeTest` | Validação de período: formato, mês ausente, ordem, mês atual no fuso de São Paulo, limite de 36 meses |
| Lançamentos | `SearchQueryTest` | `q` como valor em formato brasileiro (`86`, `86,4`, `1.234,56`) e o que não é valor |
| Lançamentos | `TransactionSummaryCalculatorTest` | Saldo mês a mês, meses sem movimento, período e semanas (inclusive fevereiro bissexto) |
| Lançamentos | `TransactionServiceTest` | Criação, `404`, `409` para `CANTINA`/`FIADO`, paginação e ordem, resumo |
| Lançamentos | `TransactionControllerTest` | `201`, `400` com `details`, `404`, `409`, `204`, `401` sem token e parâmetros inválidos (`@WebMvcTest`) |
| Saldo de abertura | `CashSettingsServiceTest`, `CashSettingsControllerTest` | Leitura e atualização; `403` no `PUT` como `COMMON`, `401` e validação (`@WebMvcTest`) |
| Relógio | `TimeConfigTest` | `Clock` no fuso `America/Sao_Paulo` |
| Erros | `GlobalExceptionHandlerTest` | Status e mensagens de cada tipo de erro |
| Validação | `MaxBytesValidatorTest` | Limite de bytes em UTF-8 |

### Web

O front ainda não tem testes automatizados. A verificação é o lint (ESLint) e o build (Vite).

## CI

O workflow `.github/workflows/ci.yml` roda a cada PR (abertura e cada push), a cada push na `main` e manualmente pela aba Actions. Num novo push no mesmo PR, a execução anterior é cancelada. Os jobs rodam em paralelo:

| Job | O que verifica |
|---|---|
| API (build + testes) | `mvn -B verify` com Java 21, usando o Maven do runner (não o wrapper): compila, roda os testes e gera o `.jar`. Se falhar, anexa os relatórios do Surefire ao run |
| Web (lint + build) | `npm ci`, `npm run lint` e `npm run build` com Node 24 |
| Scripts (shellcheck) | `shellcheck --exclude=SC1091 scripts/*.sh` |
| Smoke test (Docker) | Sobe banco, API e front com `./scripts/up.sh` e confere a API e o front |

### Smoke test

1. Cria o `.env` de CI a partir do `.env.example`, preenchendo usuário, senha e um segredo JWT aleatório.
2. Falha se sobrar alguma variável sem valor. Variável nova no `.env.example` sem valor padrão precisa ser preenchida nesse step.
3. Valida o compose, roda `./scripts/up.sh` e confere se `/actuator/health` responde `"status":"UP"` e se o front responde em `:3000`.
4. Se algo falhar, mostra o estado e os logs dos containers.

O smoke test é só "sobe e responde": o `UP` já garante que a API conectou no Postgres e aplicou as migrations, coisa que os testes unitários não cobrem. Testes de funcionalidade não entram nele; ficam nos testes da API ([ADR 0005](adr/0005-smoke-so-sobe-e-responde.md)).

## Workflow do Claude

O `.github/workflows/claude.yml` roda o Claude Code quando um comentário, review ou issue menciona `@claude`. Ele lê o contexto do PR ou da issue, incluindo os resultados da CI, e executa o que foi pedido no comentário. Depende do secret `CLAUDE_CODE_OAUTH_TOKEN` configurado no repositório. Não há review automático em todo PR: o Claude só roda quando é mencionado.

## Veja também

- [Contribuindo](contributing.md)
- [Configuração](configuration.md#variáveis-novas)
- [Decisões de arquitetura](adr/README.md)
- [Índice da documentação](README.md)
