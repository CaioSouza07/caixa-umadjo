# Testes e CI

## Testes locais

```bash
cd apps/api && mvn test          # não precisa de banco nem de .env
cd apps/api && ./mvnw test        # o mesmo, sem Maven instalado (mvnw.cmd no Windows)
cd apps/web && npm run lint
cd apps/web && npm run build
```

### API

Os testes ficam em `apps/api/src/test`, no mesmo pacote da classe testada. São unitários, mais `@WebMvcTest` para os controllers e as regras de acesso. Nenhum usa banco real. Por isso as consultas nativas do resumo (`sumBalance`, `sumBalanceBefore`, `sumByMonth`, `sumByDay`) e os filtros da lista (`TransactionSpecifications`, com o `LIKE` escapado e o `OR` por valor) aparecem só mockados nos testes: um erro de SQL ou de nome de propriedade nelas só aparece em execução, num teste manual contra o Postgres. O smoke test aplica as migrations, mas não chama esses endpoints. Testes que dependem de "hoje" usam um `Clock` fixo em `America/Sao_Paulo` (no `@WebMvcTest`, via `@TestBean`). O storage S3 é testado com um `S3Client` mockado: nenhum teste fala com um provedor real, e o caminho S3 contra um bucket de verdade é um teste manual (ver [Configuração](configuration.md#armazenamento-de-anexos)). A ordem banco + storage (compensação e remoção depois do commit) é testada disparando à mão os callbacks de `TransactionSynchronization`; a migration `V4` só roda contra o Postgres no smoke (que aplica as migrations) e o `@EntityGraph` da lista, que traz o `receipt` sem N+1, só num teste manual. Na Cantina vale o mesmo: as somas agregadas (`findTotalsBetween`, `sumYear`, `findOpenTotals`, `findSuggestions`, `sumByStatusForDebtor`, `sumOpen`), o `canteenId` da lista (`findCanteenLinks`), as travas (`FOR UPDATE`), o `UPDATE` atômico do Recebido e o `INSERT … ON CONFLICT` da pessoa só aparecem mockados; a `V5` roda no smoke, e o comportamento com pedidos simultâneos só num teste manual contra o Postgres (ver [API: cantinas](api/canteens.md#pedidos-simultâneos)).

| Área | Classe de teste | O que cobre |
|---|---|---|
| Usuário | `CreateUserRequestValidationTest` | Regras de validação do cadastro, incluindo a regra de senha (8 caracteres, letras e números) e o limite de 72 bytes com acentos e emojis |
| Usuário | `UserTest`, `UserMapperTest` | Authorities por role, conversões e normalização de e-mail |
| Usuário | `UserServiceTest` | Cadastro, e-mail duplicado (inclusive concorrente), login, perfil (nome normalizado, usuário sumido ou inativo) e troca de senha (atual errada, atual com mais de 72 bytes sem chamar o BCrypt, nova igual à atual, hash novo gravado, inclusive com BCrypt de verdade) |
| Usuário | `UpdateProfileRequestValidationTest`, `ChangePasswordRequestValidationTest` | Nome normalizado e limites de 2 e 40 caracteres; mensagens da troca de senha, senha atual sem regra de força e limites de 8 caracteres e 72 bytes |
| Usuário | `UserControllerTest` | `/users/me` (`@WebMvcTest`): `200`, `204`, `400` com `details`, `401` sem token ou com usuário sumido, e-mail e role do corpo ignorados, nada de senha ou hash na resposta |
| Autenticação | `TokenServiceTest` | Geração e validação do JWT |
| Autenticação | `SecurityFilterTest` | Leitura do `Bearer`, token inválido, usuário inativo ou removido |
| Autenticação | `SecurityErrorHandlerTest` | Respostas 401 e 403 do Spring Security |
| Autenticação | `AuthControllerSecurityTest` | Regras de acesso das rotas (`@WebMvcTest`), regra de senha no cadastro e login aceitando senha antiga fora da regra |
| Lançamentos | `TransactionRequestValidationTest` | Mensagens de cada campo, data futura com `ClockProvider` fixo, limite de 120 caracteres depois de normalizar, `CANTINA` recusado |
| Lançamentos | `DescriptionNormalizerTest`, `TransactionMapperTest` | Normalização da descrição e chave de busca sem acento; conversões |
| Lançamentos | `MonthRangeTest` | Validação de período: formato, mês ausente, ordem, mês atual no fuso de São Paulo, limite de 36 meses |
| Lançamentos | `SearchQueryTest` | `q` como valor em formato brasileiro (`86`, `86,4`, `1.234,56`) e o que não é valor |
| Lançamentos | `TransactionSummaryCalculatorTest` | Saldo mês a mês, meses sem movimento, período e semanas (inclusive fevereiro bissexto) |
| Lançamentos | `TransactionServiceTest` | Criação, `404`, `409` para `CANTINA`/`FIADO`, paginação e ordem, resumo |
| Lançamentos | `TransactionControllerTest` | `201`, `400` com `details`, `404`, `409`, `204`, `401` sem token e parâmetros inválidos; `PUT`/`DELETE /receipt` com `200`, `400` em `file`, `413`, `404` e `receipt` na lista (`@WebMvcTest`) |
| Comprovantes | `TransactionServiceTest`, `TransactionReceiptFlowTest` | Envio em qualquer `origin`, substituição (o antigo só sai depois do commit), rollback que apaga o arquivo novo, remoção, `404` sem comprovante e exclusão do lançamento apagando o arquivo depois do commit |
| Comprovantes | `AttachmentServiceTest` | Validação (vazio, tipo pelo conteúdo, 5 MB), chave `AAAA/MM/<uuid>.<ext>` no fuso de São Paulo, compensação quando o banco falha, remoção só depois do commit, falhas do storage só no log, download (`404`, `410`, arquivo sumido) e limpeza do nome |
| Comprovantes | `AttachmentFileTypeTest` | PDF, JPEG e PNG pela assinatura; `.exe` renomeado, texto, GIF e assinatura cortada recusados |
| Comprovantes | `AttachmentControllerTest` | Download com `Content-Type`, `Content-Length`, `Content-Disposition` inline/attachment em UTF-8 e stream fechado; `404`, `404` de arquivo sumido, `410`, `500` e `401` (`@WebMvcTest`) |
| Storage | `LocalAttachmentStorageTest` | Com `@TempDir`: salvar, abrir, apagar, apagar o que não existe, abrir o que não existe, chave com `..` ou absoluta recusada, sem arquivo pela metade |
| Storage | `S3AttachmentStorageTest` | Com `S3Client` mockado: `PutObject`/`GetObject`/`DeleteObject` com bucket, chave e `Content-Type`; `NoSuchKeyException` vira `StorageObjectNotFoundException`; erro do SDK vira `StorageException`; `HeadBucket` da subida |
| Storage | `StorageConfigTest` | `type` ausente, vazio ou `local` cria o disco; `type=s3` sem variáveis falha listando as que faltam; endpoint inválido e `type` desconhecido |
| Storage | `StorageIsolationTest` | Nenhuma classe fora de `infra/storage` importa o AWS SDK e nenhum código cita o Supabase |
| Lançamentos | `TransactionGeneratedTest` | `createGenerated`: `CANTINA`/`FIADO` com descrição normalizada e chave de busca, `MANUAL` recusado; `canteenId` na lista e no detalhe sem consulta extra para manuais |
| Cantina | `CanteenRequestValidationTest` | Mensagens de cada campo da cantina e do fiado, data futura com `Clock` fixo, limites de 80 caracteres e do valor máximo, recebido zero sem fiados, descrição vazia virando "Itens da cantina" |
| Cantina | `CanteenTextTest`, `CanteenDescriptionsTest`, `FiadoTest` | Normalização e chave do nome (espaços Unicode, acento, caixa); descrições geradas, inclusive o maior caso (189 caracteres) cabendo na coluna da `V5`; fiado só sai de `OPEN` uma vez |
| Cantina | `CanteenServiceTest`, `DebtorServiceTest`, `FiadoServiceTest` | Criação com e sem recebido, pessoa reaproveitada e repetida no mesmo pedido, `INSERT` idempotente, ano padrão pelo `Clock`, `404`, `409`, receber e perdoar (um e todos), descrição singular e plural, data de hoje, Recebido somado por cantina em ordem de id, `LIKE` escapado nas sugestões |
| Cantina | `CanteenControllerTest`, `DebtorControllerTest`, `FiadoControllerTest` | `201`/`200`, `400` com `details` (inclusive `year` e `status` inválidos), `404`, `409` e `401` sem token (`@WebMvcTest`) |
| Saldo de abertura | `CashSettingsServiceTest`, `CashSettingsControllerTest` | Leitura e atualização; `403` no `PUT` como `COMMON`, `401` e validação (`@WebMvcTest`) |
| Relógio | `TimeConfigTest` | `Clock` no fuso `America/Sao_Paulo` |
| Erros | `GlobalExceptionHandlerTest` | Status e mensagens de cada tipo de erro, inclusive `413` do multipart, `410` e falhas do storage |
| Validação | `MaxBytesValidatorTest` | Limite de bytes em UTF-8 |
| Validação | `StrongPasswordValidatorTest` | Regra de senha: 7 e 8 caracteres (emoji conta 1), letras e números (acentuadas contam), 72 e 73 bytes com caracteres de 1, 2 e 4 bytes, uma mensagem por vez e mensagens trocáveis |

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
