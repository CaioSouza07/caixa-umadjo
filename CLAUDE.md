# caixa-umadjo

Monorepo com API (Spring Boot) e front web (React).

Documentação completa em `docs/` (índice: `docs/README.md`). Mudou comportamento, configuração ou
convenção? Atualizar o doc correspondente, o `CHANGELOG.md` e, se for decisão de arquitetura, criar um ADR
em `docs/adr/`, tudo no mesmo PR.

## Estrutura
- `apps/api` — Spring Boot 4, Java 21, Maven, PostgreSQL, Flyway, Spring Security, Lombok
- `apps/web` — React 19 + Vite, JavaScript (JSX), Tailwind CSS 4, React Router, React Hook Form + Zod, ESLint
  (Node 20.19+, 22.13+ ou 24+; CI e Docker usam 24)

## Comandos
### API (em `apps/api`)
- Rodar: `mvn spring-boot:run`
- Testes: `mvn test` (unitários + `@WebMvcTest`; não precisam de banco nem de `.env`)
- Sem Maven instalado: `./mvnw` (ou `mvnw.cmd` no Windows) no lugar de `mvn`. Wrapper versionado: baixa o
  Maven 3.10.0 na primeira execução (precisa de internet). A CI usa o `mvn` do runner e o `apps/api/Dockerfile`, `maven:3.9`
### Web (em `apps/web`)
- Dev: `npm run dev`
- Build: `npm run build`
- Lint: `npm run lint`

### Docker (na raiz do repo)
- `infra/docker-compose.yml` → só o Postgres (uso normal de dev: API e web rodam localmente).
- `infra/docker-compose.app.yml` → API (:8080) + web (:3000); sempre combinado com o de cima.
- Scripts em `scripts/` (bash; rodar no WSL, de qualquer pasta):
  - `up.sh` → sobe API + front (e o banco, se preciso) · `down.sh` → para API + front, banco segue
  - `db-up.sh` → sobe só o banco · `db-down.sh` → para tudo, mantém os dados
  - `db-purge.sh` → para tudo e apaga os volumes do banco e dos comprovantes (`uploads-data`), o que é esperado;
    pede confirmação (`-y` pula). Não apaga `apps/api/data/uploads` (comprovantes da API rodando local)
  - `logs.sh [api|web|postgres]` → segue os logs (sem argumento: todos)
  - `status.sh` → containers do projeto e se estão healthy
  - `db-psql.sh [args do psql]` → psql dentro do container (ex.: `-c "select ..."`)
  - `db-create-admin.sh <senha>` → cria/atualiza o admin `admin@email.com` (hash BCrypt via pgcrypto)
  - `clean.sh` → remove imagens `<none>` e cache de build sem uso
- Documentação de uso: `scripts/README.md`. Script novo: `git add --chmod=+x`.
- `scripts/_common.sh` centraliza o `docker compose` com os dois arquivos + `--env-file .env`.
- Dockerfiles ficam em cada app (`apps/api/Dockerfile`, `apps/web/Dockerfile`).

### CI (`.github/workflows/ci.yml`)
- Roda em todo PR, push na `main` e manual. Jobs: API (`mvn verify`), Web (lint + build),
  Scripts (`shellcheck --exclude=SC1091`), Smoke test (`up.sh` + health `UP` + front 200).
- O smoke cria o `.env` a partir do `.env.example` e falha se sobrar variável vazia:
  variável nova no `.env.example` sem valor padrão precisa ser preenchida no step "Criar .env de CI".
- Smoke é só "sobe e responde": não adicionar testes de funcionalidade nele.
- `.github/workflows/claude.yml` roda o Claude Code quando alguém menciona `@claude` em issue/PR.

## Ambiente
- A API lê o `.env` da raiz do repo (`../../.env`). Variáveis obrigatórias:
  `DATASOURCE_URL`, `DATASOURCE_USERNAME`, `DATASOURCE_PASSWORD`,
  `SECURITY_TOKEN_JWT_API`, `SECURITY_CORS_ORIGINS`
  (+ `POSTGRES_DB`, `POSTGRES_PORT`, usadas pelos compose de `infra/`)
- A API não lê `POSTGRES_PORT`: trocar a porta exige ajustar também a porta no `DATASOURCE_URL`.
- No Docker, o compose sobrescreve `DATASOURCE_URL` (host `postgres`), soma `http://localhost:3000` ao CORS
  e passa o build-arg `VITE_API_URL` ao front. Detalhes em `docs/configuration.md`.
- Precisa de um PostgreSQL rodando: usar o compose de `infra/` (ver Docker acima).

## Arquitetura da API
- `domain/<entidade>/` → `controller`, `dto`, `entity`, `mapper`, `repository`, `service`
  (hoje: `user`, `transaction`, `attachment`, `settings` e `canteen`, que reúne cantinas, pessoas e fiados)
- `infra/` → preocupações transversais (`authentication`, `exception`, `storage`, `time`, `validation`)
- Controllers de domínio ficam em `domain/<entidade>/controller`; só o de autenticação (`AuthController`)
  fica em `infra/authentication/controller` (ADR 0007)
- "Hoje"/"mês atual" sempre pelo bean `Clock` (`infra/time/TimeConfig`, `America/Sao_Paulo`), também usado
  pelo Bean Validation; dinheiro em centavos inteiros (`long`/`BIGINT`, `amountCents`). Ver ADR 0008
- Lançamentos e saldo de abertura: `/transactions` e `/settings/cash` (ver `docs/api/transactions.md`, inclusive as
  limitações conhecidas). As queries nativas do resumo e as `Specifications` da lista não rodam em nenhum teste
  automatizado (só mockadas): mudou SQL ou filtro, testar à mão contra o Postgres
- Cantina: `/canteens`, `/debtors` e `/fiados` (ver `docs/api/canteens.md`). Os lançamentos `CANTINA`/`FIADO` nascem pelo
  `TransactionService.createGenerated`; receber/perdoar travam os fiados (`FOR UPDATE`) e somam o Recebido com `UPDATE` atômico,
  sempre em ordem de id; pessoa nova por `name_key` com `INSERT … ON CONFLICT DO NOTHING`. As consultas agregadas e as travas
  também só rodam mockadas nos testes: mudou, testar à mão contra o Postgres (inclusive pedidos simultâneos)
- Exceções customizadas ficam em `infra/exception/exceptions`, tratadas no `GlobalExceptionHandler`
  (formato de erro `{ message, details, code }`, ver `docs/api/errors.md`)
- Validações customizadas (ex.: `@MaxBytes`, `@StrongPassword`) ficam em `infra/validation`. Senha nova (cadastro e troca) usa
  `@StrongPassword`; login e senha atual só exigem preenchimento (ADR 0014)
- Usuário logado: `/users/me` (`GET`/`PATCH`) e `PUT /users/me/password` (ver `docs/api/users.md`); o usuário vem sempre
  do token (`@AuthenticationPrincipal`), nunca do corpo ou da URL
- Comprovantes: `PUT`/`DELETE /transactions/{id}/receipt` e `GET /attachments/{id}/content` (ver `docs/api/attachments.md`).
  Todo acesso a arquivo passa por `AttachmentStorage` (`infra/storage`): `STORAGE_TYPE=local` (padrão, disco em
  `STORAGE_PATH`) ou `s3` (AWS SDK v2, qualquer provedor; nada de SDK do Supabase). Só `infra/storage` importa
  `software.amazon.awssdk`; o banco guarda só a chave relativa; arquivo removido/substituído só sai do storage depois
  do commit (ADR 0011). Variáveis de storage são opcionais e ficam comentadas no `.env.example`
- Limpeza de anexos (só `ADMIN`): `/admin/attachments` (`usage`, `cleanup-preview`, `backups`, `cleanups`). O ZIP vai direto na resposta,
  montado num temporário apagado no `finally`, nunca no storage; ZIP, CSV e PDF (OpenPDF) em classes puras de `domain/attachment/backup`;
  a limpeza só arquiva os itens do backup (`attachment_backup_items`, sem FK para `attachments`) e apaga do storage depois do commit
  (ADR 0015). Cota no upload por `STORAGE_QUOTA_BYTES` (fora do `.env.example`). `spring.jpa.open-in-view` desligado: relação `LAZY`
  só dentro do service. As consultas nativas e as travas da limpeza só rodam mockadas nos testes: mudou, testar à mão contra o Postgres

## Arquitetura do front
- `src/app/` → App e rotas (`router.jsx`); rota que exige login entra como filha do `AppLayout`
  (dentro do `ProtectedRoute`)
- `src/layouts/AppLayout.jsx` → layout da área logada (header, menu do usuário, navegação lateral no desktop e
  inferior abaixo de 900px) e providers da área logada (toast, lançamentos, período, modal de lançamento e detalhe)
- `src/features/<feature>/` → `api`, `components`, `context`, `hooks`, `pages`, `schemas`, `utils` (sem mocks: tudo vem da API)
- Lançamentos vêm da API (`features/transactions/api/transactionsApi.js`). O `TransactionsProvider` não guarda
  lista: expõe `create`, `update`, `remove`, `attachReceipt`, `removeReceipt`, `refresh` e um contador `version`; cada tela busca os próprios dados num hook
  (ex.: `useDashboardData`, `useStatementData`) e refaz a busca quando `version` muda. Sem biblioteca de cache
  (ADR 0009). Período compartilhado (Extrato, Relatório e Fechamento) no `PeriodProvider`; no Extrato e no Relatório, o
  período também fica na URL, que manda (`usePeriodSearchParams`, ADR 0010); tipo e busca só na URL do Extrato. Cantina (`features/cantina`: `/cantina`, `?aba=fiados` e `/cantina/:id`) pela API: as ações passam por
  `useCanteenActions`, que sobe o mesmo `version` (`refresh`), e as janelas Nova cantina/Adicionar fiado ficam no `CanteenDialogsProvider`,
  também abertas pelo botão "Novo" contextual da navegação (ADR 0013). Minha conta (`features/account`, `/conta`): nome e senha pela
  API de `/users/me`; o nome salvo vai para a sessão pelo `updateUser(user)` do `AuthProvider`, que mantém o token e não recria sessão
  depois do logout. Dinheiro e ações sem volta: guarda contra envio repetido e
  confirmação em dois cliques (`useConfirmAction`).
  Valores em centavos inteiros; conversões e cálculos em `utils/` (funções puras). "Hoje"/mês atual sempre por
  `todayISO()`/`currentMonth()` de `lib/date.js` (fuso `America/Sao_Paulo`, igual à API)
- `src/components/ui` → componentes reutilizáveis sem regra de negócio (inclui `Modal`, `Skeleton`, `Pill`, `Breadcrumb`, `Tag`, `InfoButton` e `toast/`);
  `src/lib/` → `http.js`, `storage.js`, `format.js`, `date.js` e `image.js` (compressão da foto antes do upload, ADR 0012)
- Sessão (token + usuário) no `localStorage`; API em `VITE_API_URL` (fallback `http://localhost:8080`),
  lido de `apps/web/.env*`, não do `.env` da raiz. Tokens visuais no `@theme` de `src/styles/index.css`
  (cor nova vira token novo; breakpoint `desktop` = 900px)
- Sem testes automatizados no front: verificação é `npm run lint` + `npm run build`. Detalhes em `docs/frontend.md`

## Convenções
- Migrations Flyway em `src/main/resources/db/migration`, formato `V<n>__descricao.sql`.
  Nunca editar uma migration já aplicada: criar uma nova.
- Commits no estilo Conventional Commits (`feat:`, `fix:`...), de preferência em inglês
- Branches: `feature/<descricao>`
- Título de PR: `AREA - tipo(escopo): descrição` (ex.: `BACKEND - feat(auth): ...`); corpo com
  Escopo / Alterações / Como testar (ver `docs/contributing.md`)
