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
    api -- "disco local ou protocolo S3" --> files[("Comprovantes")]
```

Hoje a API implementa cadastro de usuários, login, controle de acesso por role, perfil e troca de senha do usuário logado ([API: usuário logado](api/users.md)), lançamentos (CRUD, lista com busca e resumo por período), comprovantes dos lançamentos (envio, troca, download e remoção, no disco ou num bucket S3, com cota; e, só para `ADMIN`, backup ZIP conferido e limpeza dos comprovantes antigos; [API: comprovantes](api/attachments.md)), o saldo de abertura do caixa ([API: lançamentos](api/transactions.md)) e a Cantina: cantinas, fiados por pessoa e receber ou perdoar, gerando os lançamentos `CANTINA` e `FIADO` ([API: cantinas](api/canteens.md)). O front tem a tela de login, com sessão no navegador e rotas protegidas, e a área logada com dashboard, Extrato (período, tipo e busca na URL), Relatório do período (com layout de impressão), seletor de período compartilhado, detalhe do lançamento (editar e excluir, com desfazer), modal de lançamento e comprovantes (anexar, trocar, remover, ver e baixar). Essas telas usam a API de lançamentos ([ADR 0009](adr/0009-telas-buscam-os-proprios-dados-pela-versao.md)). A tela da Cantina (cantinas, fiados por pessoa, receber e perdoar, ajudas "?") e o card de fiados do dashboard usam a API da Cantina; não há mais dados mock no front ([ADR 0013](adr/0013-cantina-recarrega-pela-versao-dos-lancamentos.md)). A tela Minha conta troca o nome de exibição e a senha pela API do usuário logado.

## API

Pacote base `com.umadjo.api`, organizado em domínio e infraestrutura:

```
domain/
  canteen/
    controller/   CanteenController (/canteens), DebtorController (/debtors, inclusive receive-all e forgive-all) e FiadoController (/fiados)
    dto/          CanteenRequest, FiadoRequest e as respostas de cantina, pessoa e resolução (receber/perdoar)
    entity/       entidades JPA Canteen, Debtor e Fiado e enum FiadoStatus
    mapper/       conversão para DTO, normalização dos nomes (CanteenText) e descrições dos lançamentos gerados (CanteenDescriptions)
    repository/   Spring Data JPA, somas agregadas no banco, travas (FOR UPDATE) e o insert idempotente de pessoa
    service/      CanteenService (cantinas e fiados novos), DebtorService (pessoas, sugestões e totais) e FiadoService (receber e perdoar)
  attachment/
    backup/       montagem do backup, sem Spring nem banco: BackupZipWriter (ZIP em streaming pelo AttachmentStorage), BackupZipVerifier
                  (conferência), BackupCsvWriter, BackupPdfWriter (OpenPDF), BackupEntryNames (nomes no ZIP), BackupFormat e os records do snapshot
    controller/   AttachmentController (GET /attachments/{id}/content) e AttachmentAdminController (/admin/attachments, só ADMIN)
    dto/          AttachmentContent (metadados + stream do arquivo), GeneratedBackup e as requisições e respostas da limpeza
    entity/       entidades JPA Attachment (metadados e chave relativa no storage), AttachmentBackup (com os itens) e AttachmentCleanup
    repository/   Spring Data JPA, somas no banco, travas da limpeza (FOR NO KEY UPDATE, advisory lock) e o UPDATE que arquiva
    service/      AttachmentService (validação, cota, envio com compensação, remoção depois do commit, download), AttachmentFileType
                  (tipo pela assinatura), AttachmentAdminService (uso e preview), AttachmentBackupService e AttachmentBackupData (snapshot,
                  geração e registro do backup), AttachmentCleanupService (limpeza e histórico), CleanupMonth e CleanupConfirmation
  settings/
    controller/   CashSettingsController (/settings/cash)
    dto/          CashSettingsResponse, UpdateCashSettingsRequest
    entity/       entidade JPA CashSettings (linha única)
    mapper/       conversão entidade -> DTO
    repository/   Spring Data JPA
    service/      leitura e atualização do saldo de abertura
  transaction/
    controller/   TransactionController (/transactions, inclusive /transactions/{id}/receipt)
    dto/          TransactionRequest, TransactionResponse (com receipt e canteenId), ReceiptResponse, TransactionPageResponse, TransactionSummaryResponse
    entity/       entidade JPA Transaction e enums TransactionType e TransactionOrigin
    mapper/       conversão DTO <-> entidade e normalização da descrição (DescriptionNormalizer)
    repository/   Spring Data JPA, filtros (TransactionSpecifications) e somas agregadas no banco
    service/      regras de negócio, período (MonthRange), busca (SearchQuery), montagem do resumo e criação dos lançamentos gerados pela Cantina (createGenerated)
  user/
    controller/   UserController (/users/me e /users/me/password; o usuário vem do token)
    dto/          records de entrada e saída (CreateUserRequest, LoginUserRequest, UpdateProfileRequest, ChangePasswordRequest, UserResponse)
    entity/       entidade JPA User e enum UserRole
    mapper/       conversão DTO <-> entidade, normalização de e-mail e do nome (UserNameNormalizer)
    repository/   Spring Data JPA
    service/      regras de negócio (cadastro, login, perfil e troca de senha)
infra/
  authentication/
    config/       SecurityConfig, SecurityFilter (JWT) e SecurityErrorHandler (401/403)
    controller/   AuthController (/auth)
    dto/          AuthResponse
    service/      TokenService (JWT) e AuthorizationService (UserDetailsService)
  exception/
    GlobalExceptionHandler, dto/ (ErrorResponse, FieldErrorResponse)
    exceptions/   exceções customizadas
  storage/        AttachmentStorage (save, open, delete), LocalAttachmentStorage (disco), S3AttachmentStorage (qualquer provedor S3),
                  StorageProperties (storage.*) e StorageConfig (cria a implementação pelo storage.type)
  time/           TimeConfig: bean Clock em America/Sao_Paulo, usado também pelo Bean Validation
  validation/     validações customizadas (StrongPassword, a regra de senha do cadastro e da troca; MaxBytes, hoje sem campo que a use)
```

- `domain/<entidade>/` reúne tudo de uma entidade de negócio: `controller`, `dto`, `entity`, `mapper`, `repository`, `service`.
- **Controllers de domínio ficam em `domain/<entidade>/controller`** (`TransactionController`, `CashSettingsController`, `CanteenController`...). A exceção é o `AuthController`, que continua em `infra/authentication/controller`, porque login e cadastro fazem parte do fluxo de autenticação ([ADR 0007](adr/0007-controllers-no-dominio.md)).
- `infra/` guarda as preocupações transversais: autenticação, tratamento de erros, storage de arquivos, validação e o relógio da aplicação.
- Todo acesso a arquivo passa pela interface `AttachmentStorage` (`infra/storage`): services e controllers não sabem se o arquivo está no disco ou num bucket. `STORAGE_TYPE` escolhe a implementação (`local`, padrão, ou `s3`, pelo AWS SDK for Java v2, sem SDK de provedor). Só `infra/storage` importa classes da AWS, e o banco guarda só a chave relativa ([ADR 0011](adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md), [Configuração](configuration.md#armazenamento-de-anexos)).
- O backup da limpeza de anexos é montado em classes puras de `domain/attachment/backup`, que recebem `OutputStream`/`AttachmentStorage` e são testadas sem disco de provedor nem banco. O ZIP vai direto para o usuário, montado num temporário apagado no fim da requisição, e o PDF é gerado com OpenPDF ([ADR 0015](adr/0015-backup-zip-direto-para-o-usuario-com-openpdf.md)).
- `spring.jpa.open-in-view` está desligado: a conexão com o banco vale só dentro dos métodos `@Transactional` dos services, e controllers e mappers chamados depois do service não podem ler relações `LAZY` ([Configuração](configuration.md#conexão-com-o-banco-por-requisição)).
- "Hoje" e "mês atual" vêm do bean `Clock` (`infra/time/TimeConfig`, fuso `America/Sao_Paulo`). Services recebem o `Clock` por injeção e o Bean Validation usa o mesmo relógio (`@PastOrPresent`), o que permite testar com data fixa. Valores em dinheiro são centavos inteiros (`long`/`BIGINT`) ([ADR 0008](adr/0008-centavos-e-fuso-de-sao-paulo.md)).
- O domínio `canteen` reúne cantinas, pessoas e fiados, que só existem juntos. Ele cria lançamentos pelo `TransactionService.createGenerated` (exige uma transação aberta); o `transaction` não importa nada da Cantina e lê o `canteenId` dos lançamentos por uma consulta nativa às tabelas `canteens` e `fiados`.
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

O front (`apps/web`) é um projeto React 19 + Vite em JavaScript (JSX), com Tailwind CSS 4, React Router, React Hook Form + Zod e ESLint. O código é organizado por responsabilidade: `app/` (App e rotas), `features/<feature>/` (tudo de uma funcionalidade, como `features/auth`), `components/ui` (componentes reutilizáveis), `layouts/` (`AuthLayout` e `AppLayout`, o layout da área logada), `pages/` (`ComingSoonPage`, das telas "Em construção") e `lib/` (cliente HTTP, `localStorage`, formatação, datas e compressão de imagem).

O login chama `POST /auth/login` e guarda o token e o usuário no `localStorage`. As chamadas seguintes enviam o token no cabeçalho `Authorization`. `/login` só abre para quem está deslogado, e `/` e as demais rotas da área logada exigem login. O endereço da API vem de `VITE_API_URL`, fixado no build.

Além do login, o front chama a API de lançamentos: as funções ficam em `features/transactions/api`. O dashboard (`features/dashboard`) busca o resumo do mês, o do período do Fechamento, os últimos lançamentos e as pessoas devendo (`GET /debtors?status=open`) pelo hook `useDashboardData`, o Extrato (`features/statement`) busca os totais e a lista paginada do período pelo `useStatementData` e o Relatório (`features/report`) busca o resumo e todas as páginas de lançamentos do período pelo `useReportData`. O período escolhido fica no `PeriodProvider` (`features/period`) e, no Extrato e no Relatório, também na URL (`usePeriodSearchParams`) ([ADR 0010](adr/0010-periodo-compartilhado-e-url-do-extrato.md)). O `TransactionsProvider` não guarda a lista: expõe as ações (`create`, `update`, `remove`, `attachReceipt`, `removeReceipt`) e um contador `version`, e cada tela refaz a própria busca quando ele muda ([ADR 0009](adr/0009-telas-buscam-os-proprios-dados-pela-versao.md)). A Cantina (`features/cantina`) busca as cantinas, a cantina aberta, as pessoas devendo e a pessoa da janela com `useVersionedFetch`, e as ações passam por `useCanteenActions`, que sobe o mesmo `version` (`refresh`), então Cantina, Dashboard e Extrato recarregam juntos; as janelas "Nova cantina" e "Adicionar fiado" ficam no `CanteenDialogsProvider`, para o botão "Novo" da navegação abri-las ([ADR 0013](adr/0013-cantina-recarrega-pela-versao-dos-lancamentos.md)). A tela Minha conta (`features/account`) chama `PATCH /users/me` e `PUT /users/me/password` e grava o nome novo na sessão pelo `updateUser` do `AuthProvider` ([Front: Minha conta](frontend.md#minha-conta-conta)). Os componentes só recebem valores prontos ([Front: dados da área logada](frontend.md#dados-da-área-logada)).

No Docker, ele é compilado com Node 24 e servido por nginx, com fallback de rotas para o `index.html` (`apps/web/nginx.conf`). Detalhes em [Front](frontend.md).

## Infraestrutura

| Arquivo | Serviços | Uso |
|---|---|---|
| `infra/docker-compose.yml` | `postgres` (Postgres 17, volume `postgres-data`) | Banco para desenvolvimento |
| `infra/docker-compose.app.yml` | `api` (:8080, volume `uploads-data` para os comprovantes), `web` (:3000) | API e front em containers, sempre junto com o arquivo acima |

Os dois arquivos formam um único projeto do Compose (`caixa-umadjo`) e são sempre usados juntos pelos scripts ([ADR 0004](adr/0004-compose-separado-banco-e-app.md)). A ordem de subida segue os healthchecks: banco saudável, depois a API (`/actuator/health`), depois o front.

As imagens são multi-stage: a da API compila com Maven e roda só com o JRE 21, sem root; a do front compila com Node e serve os arquivos estáticos com nginx.

## Veja também

- [API: autenticação](api/auth.md)
- [API: lançamentos](api/transactions.md)
- [API: comprovantes](api/attachments.md)
- [API: cantinas](api/canteens.md)
- [Front](frontend.md)
- [Banco de dados](database.md)
- [Configuração](configuration.md)
- [Decisões de arquitetura](adr/README.md)
- [Índice da documentação](README.md)
