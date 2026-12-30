# Banco de dados

PostgreSQL 17, com o schema versionado pelo Flyway.

## Tabelas

### `users`

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `name` | `VARCHAR(150)` | `NOT NULL` |
| `email` | `VARCHAR(254)` | `NOT NULL`, `UNIQUE`. Salvo em minúsculas e sem espaços nas pontas |
| `password` | `TEXT` | `NOT NULL`. Hash BCrypt, nunca a senha em texto |
| `active` | `BOOLEAN` | `NOT NULL`, padrão `true`. Usuário inativo não faz login e perde o acesso na hora |
| `role` | `VARCHAR(20)` | `NOT NULL`, padrão `COMMON`. Constraint `users_role_check`: `ADMIN` ou `COMMON` |

A entidade JPA correspondente é `domain/user/entity/User.java`.

### `transactions`

Lançamentos do caixa ([API: lançamentos](api/transactions.md)). Valores em centavos inteiros ([ADR 0008](adr/0008-centavos-e-fuso-de-sao-paulo.md)).

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `date` | `DATE` | `NOT NULL`. Data do lançamento; a API recusa data depois de hoje (fuso de São Paulo) |
| `description` | `VARCHAR(200)` | `NOT NULL`. Salva com `trim` e espaços internos colapsados. O `POST`/`PUT /transactions` aceita até 120 caracteres; os 200 da coluna (desde a `V5`, antes 120) cabem as descrições geradas pela Cantina, que chegam a 189 |
| `description_search` | `VARCHAR(200)` | `NOT NULL`. A descrição em minúsculas, sem acentos e com espaços colapsados, usada pela busca. Mesmo tamanho de `description` |
| `type` | `VARCHAR(10)` | `NOT NULL`. Constraint `transactions_type_check`: `IN`, `OUT` ou `CANTINA` |
| `origin` | `VARCHAR(10)` | `NOT NULL`, padrão `MANUAL`. Constraint `transactions_origin_check`: `MANUAL`, `CANTINA` ou `FIADO`. Só `MANUAL` pode ser editado ou excluído por `/transactions` |
| `amount_cents` | `BIGINT` | `NOT NULL`. Constraint `transactions_amount_cents_check`: `> 0` |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`. Atualizado pela API a cada `PUT` |
| `receipt_id` | `UUID` | Nulo. Comprovante do lançamento, `REFERENCES attachments (id)`. Constraint `transactions_receipt_id_key`: `UNIQUE` (um anexo pertence a um lançamento só) |

Índice `transactions_date_created_at_idx` em `(date DESC, created_at DESC)`, a ordem da lista. A exclusão é física, sem soft delete, e o lançamento não guarda quem o criou. Os lançamentos `CANTINA` e `FIADO` são ligados às cantinas e aos fiados pelas colunas `canteens.transaction_id` e `fiados.payment_transaction_id`, não por uma coluna em `transactions`. Excluir o lançamento apaga também o comprovante (a linha em `attachments` na mesma transação e o arquivo do storage depois do commit). Entidade: `domain/transaction/entity/Transaction.java`.

### `attachments`

Metadados dos comprovantes ([API: comprovantes](api/attachments.md)). O arquivo fica no storage de anexos (disco ou bucket S3); o banco guarda só a chave relativa, nunca URL nem nome do provedor ([ADR 0011](adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)).

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `storage_key` | `VARCHAR(255)` | Nulo. Chave relativa no storage (`AAAA/MM/<uuid>.<ext>`, ano e mês no fuso de São Paulo). Constraint `attachments_storage_key_key`: `UNIQUE`. Fica nula quando o arquivo é arquivado pela limpeza de anexos |
| `original_name` | `VARCHAR(150)` | `NOT NULL`. Nome enviado, sem caminho, sem caracteres de controle, cortado em 150 caracteres |
| `content_type` | `VARCHAR(50)` | `NOT NULL`. Tipo detectado pelo conteúdo: `application/pdf`, `image/jpeg` ou `image/png` |
| `size_bytes` | `BIGINT` | `NOT NULL`. Constraint `attachments_size_bytes_check`: `> 0` |
| `archived_in` | `VARCHAR(150)` | Nulo. Nome do ZIP de backup quando o arquivo foi arquivado pela limpeza de anexos |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |

Banco e storage não são uma transação só: o arquivo é gravado antes da linha (e apagado se a transação não confirmar), e arquivos removidos ou substituídos só saem do storage depois do commit. Uma falha nessa remoção deixa um arquivo órfão no storage, sem linha no banco, registrada como aviso no log. Entidade: `domain/attachment/entity/Attachment.java`.

### `attachment_backups`

Registro de cada backup ZIP gerado pela limpeza de anexos ([API: comprovantes](api/attachments.md#limpeza-de-anexos-antigos-admin)). O ZIP em si **não** é guardado em lugar nenhum ([ADR 0015](adr/0015-backup-zip-direto-para-o-usuario-com-openpdf.md)): não há `storage_key`.

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação. Vai no cabeçalho `X-Backup-Id` |
| `first_month` | `DATE` | `NOT NULL`. Dia 1 do mês do comprovante mais antigo do backup |
| `until_month` | `DATE` | `NOT NULL`. Dia 1 do mês `until` escolhido |
| `file_name` | `VARCHAR(150)` | `NOT NULL`. Nome do ZIP (`backup-caixa-umadjo-anexos-ate-AAAA-MM.zip`) |
| `size_bytes` | `BIGINT` | `NOT NULL`. Tamanho do ZIP. Constraint `attachment_backups_size_bytes_check`: `> 0` |
| `sha256` | `CHAR(64)` | `NOT NULL`. SHA-256 do ZIP, em hexadecimal minúsculo |
| `attachment_count` | `INTEGER` | `NOT NULL`. Comprovantes no ZIP. Constraint `attachment_backups_attachment_count_check`: `> 0` |
| `transaction_count` | `INTEGER` | `NOT NULL`. Lançamentos no CSV e no PDF. Constraint `attachment_backups_transaction_count_check`: `>= attachment_count` |
| `status` | `VARCHAR(10)` | `NOT NULL`. Constraint `attachment_backups_status_check`: `READY` (pode ser usado na limpeza), `USED` (já usado) ou `DISCARDED` (substituído por um backup mais novo) |
| `created_by_name` | `VARCHAR(150)` | `NOT NULL`. Nome de quem gerou, copiado no momento |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API; a limpeza só aceita o backup por menos de 24 h a partir daqui |

Constraint `attachment_backups_months_check`: os dois meses no dia 1 e `first_month <= until_month`. Índice único parcial `attachment_backups_single_ready_idx` em `(status) WHERE status = 'READY'`: no máximo um backup `READY` por vez. A API registra o backup com um `pg_advisory_xact_lock` e passa o `READY` anterior para `DISCARDED` na mesma transação, então dois backups simultâneos terminam com um só `READY`. Entidade: `domain/attachment/entity/AttachmentBackup.java`.

### `attachment_backup_items`

A lista exata dos comprovantes que entraram em cada backup. É ela que a limpeza usa: só é arquivado o que comprovadamente foi para o ZIP.

| Coluna | Tipo | Restrições |
|---|---|---|
| `backup_id` | `UUID` | `NOT NULL`, `REFERENCES attachment_backups (id) ON DELETE CASCADE` |
| `attachment_id` | `UUID` | `NOT NULL`. Id do anexo, **sem** FK para `attachments` |
| `sha256` | `CHAR(64)` | `NOT NULL`. SHA-256 do arquivo do comprovante, conferido dentro do ZIP |

Chave primária `(backup_id, attachment_id)`. `attachment_id` não tem FK de propósito: trocar ou remover um comprovante e excluir um lançamento apagam a linha em `attachments`, e uma FK bloquearia essas operações (ou faria o registro do backup falhar se o anexo sumisse durante a geração). Um item sem anexo correspondente é só ignorado pela limpeza. Mapeado como `@ElementCollection` de `AttachmentBackup` (`AttachmentBackupItem`).

### `attachment_cleanups`

Histórico das limpezas (`GET /admin/attachments/cleanups`).

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `backup_file_name` | `VARCHAR(150)` | `NOT NULL`. Nome do ZIP usado |
| `first_month` | `DATE` | `NOT NULL`. `first_month` do backup |
| `until_month` | `DATE` | `NOT NULL`. `until_month` do backup |
| `attachment_count` | `INTEGER` | `NOT NULL`. Comprovantes que esta limpeza arquivou de fato. Constraint `attachment_cleanups_attachment_count_check`: `>= 0` |
| `bytes_freed` | `BIGINT` | `NOT NULL`. Soma do tamanho desses comprovantes. Constraint `attachment_cleanups_bytes_freed_check`: `>= 0` |
| `performed_by_name` | `VARCHAR(150)` | `NOT NULL`. Nome de quem fez a limpeza, copiado no momento |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API |

Constraint `attachment_cleanups_months_check` igual à do backup. Índice `attachment_cleanups_created_at_idx` em `(created_at DESC)`, a ordem do histórico. Entidade: `domain/attachment/entity/AttachmentCleanup.java`.

### `canteens`

Cantinas (eventos com venda de comida) ([API: cantinas](api/canteens.md)).

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `name` | `VARCHAR(80)` | `NOT NULL`. Nome do evento, com `trim` e espaços colapsados |
| `date` | `DATE` | `NOT NULL`. Data da cantina; a API recusa data depois de hoje (fuso de São Paulo) |
| `received_cents` | `BIGINT` | `NOT NULL`, padrão `0`. Constraint `canteens_received_cents_check`: `>= 0`. O Recebido: valor recebido na hora mais os fiados pagos. Somado no banco (`received_cents = received_cents + x`) a cada fiado recebido |
| `transaction_id` | `UUID` | Nulo. O lançamento `CANTINA` gerado quando o recebido é maior que zero. `REFERENCES transactions (id) ON DELETE SET NULL`. Constraint `canteens_transaction_id_key`: `UNIQUE` |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |

Índice `canteens_date_created_at_idx` em `(date DESC, created_at DESC)`, a ordem da lista. A entidade não regrava `received_cents` (coluna `updatable = false`): só o `UPDATE` atômico mexe nela. Entidade: `domain/canteen/entity/Canteen.java`.

### `debtors`

Pessoas que pegaram fiado.

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `name` | `VARCHAR(80)` | `NOT NULL`. Nome exibido: o primeiro cadastrado, com `trim` e espaços colapsados |
| `name_key` | `VARCHAR(80)` | `NOT NULL`. Constraint `debtors_name_key_key`: `UNIQUE`. O nome sem acento, em minúsculas e com espaços (inclusive Unicode) colapsados: identifica a pessoa |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |

A pessoa é criada com `INSERT … ON CONFLICT (name_key) DO NOTHING` seguido de uma leitura, para que dois pedidos simultâneos com o mesmo nome caiam na mesma linha sem erro. Entidade: `domain/canteen/entity/Debtor.java`.

### `fiados`

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `canteen_id` | `UUID` | `NOT NULL`, `REFERENCES canteens (id)` |
| `debtor_id` | `UUID` | `NOT NULL`, `REFERENCES debtors (id)` |
| `description` | `VARCHAR(80)` | `NOT NULL`. O que a pessoa pegou; vazia vira `Itens da cantina` |
| `amount_cents` | `BIGINT` | `NOT NULL`. Constraint `fiados_amount_cents_check`: `> 0` |
| `status` | `VARCHAR(10)` | `NOT NULL`. Constraint `fiados_status_check`: `OPEN`, `PAID` ou `FORGIVEN` |
| `resolved_at` | `TIMESTAMPTZ` | Nulo. Quando foi recebido ou perdoado. Constraint `fiados_resolved_at_check`: nulo se e só se `status = 'OPEN'` |
| `payment_transaction_id` | `UUID` | Nulo. O lançamento `FIADO` que pagou o fiado (o mesmo para todos os fiados de um "receber tudo"). `REFERENCES transactions (id) ON DELETE SET NULL` |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |

Índices `fiados_debtor_id_status_idx` em `(debtor_id, status)`, `fiados_canteen_id_idx` em `(canteen_id)` e `fiados_payment_transaction_id_idx` em `(payment_transaction_id)` (o `canteenId` dos lançamentos). Receber e perdoar travam as linhas com `SELECT … FOR UPDATE` antes de mudar o status. Entidade: `domain/canteen/entity/Fiado.java`.

### `cash_settings`

Configuração do caixa, com uma linha só.

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `SMALLINT` | Chave primária. Constraint `cash_settings_single_row_check`: `id = 1` |
| `opening_balance_cents` | `BIGINT` | `NOT NULL`, padrão `0`. Saldo de abertura em centavos; aceita negativo |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, padrão `now()`. Atualizado pela API a cada `PUT /settings/cash` |

A migration `V3` já insere a linha `id = 1`; a API só lê e atualiza essa linha. Entidade: `domain/settings/entity/CashSettings.java`.

## Migrations

Ficam em `apps/api/src/main/resources/db/migration` e são aplicadas pelo Flyway sempre que a API sobe.

| Versão | Arquivo | O que faz |
|---|---|---|
| V1 | `V1__create-table-users.sql` | Cria a tabela `users` |
| V2 | `V2__add-role-to-users.sql` | Adiciona a coluna `role` e a constraint `users_role_check` |
| V3 | `V3__create-transactions-and-cash-settings.sql` | Cria `transactions` (com checks e o índice da lista) e `cash_settings`, já com a linha `id = 1` |
| V4 | `V4__create-attachments-and-transaction-receipt.sql` | Cria `attachments` e adiciona `transactions.receipt_id` (FK para `attachments`, `UNIQUE`) |
| V5 | `V5__create-canteens-debtors-and-fiados.sql` | Aumenta `transactions.description` e `description_search` de 120 para 200 caracteres (sem mexer nos dados) e cria `canteens`, `debtors` e `fiados`, com checks e índices |
| V6 | `V6__create-attachment-backups-and-cleanups.sql` | Cria `attachment_backups` (com o índice de um só `READY`), `attachment_backup_items` e `attachment_cleanups` |

Regras:

- Nome no formato `V<n>__descricao.sql`, com o próximo número livre.
- Uma migration já aplicada nunca é editada: o Flyway compara o checksum e a API deixa de subir. Para corrigir, crie uma migration nova.
- O schema é só do Flyway: a API não cria nem valida tabelas pelo Hibernate (`spring.jpa.hibernate.ddl-auto` não é configurado, e o padrão do Spring Boot para o PostgreSQL é `none`). Uma divergência entre entidade e migration não impede a API de subir; aparece só na primeira consulta que usa a coluna. Ao mudar uma entidade, crie a migration correspondente.

## Operação no dia a dia

Os scripts de `scripts/` cobrem o ciclo do banco do Docker. Detalhes de cada um em [scripts/README.md](../scripts/README.md).

| Tarefa | Comando |
|---|---|
| Subir só o banco | `./scripts/db-up.sh` |
| Parar mantendo os dados | `./scripts/db-down.sh` |
| Apagar tudo e recomeçar | `./scripts/db-purge.sh -y && ./scripts/db-up.sh` |
| Abrir o `psql` | `./scripts/db-psql.sh` |
| Rodar uma consulta | `./scripts/db-psql.sh -c "select email, role, active from users"` |
| Ver os últimos lançamentos | `./scripts/db-psql.sh -c "select date, type, origin, amount_cents, description from transactions order by date desc, created_at desc limit 10"` |
| Ver quem está devendo | `./scripts/db-psql.sh -c "select d.name, sum(f.amount_cents) from fiados f join debtors d on d.id = f.debtor_id where f.status = 'OPEN' group by d.name order by 2 desc"` |
| Ver os últimos comprovantes | `./scripts/db-psql.sh -c "select a.created_at, a.original_name, a.content_type, a.size_bytes, a.storage_key from attachments a order by a.created_at desc limit 10"` |
| Ver os backups e as limpezas | `./scripts/db-psql.sh -c "select created_at, status, file_name, attachment_count, size_bytes from attachment_backups order by created_at desc limit 10"` e `-c "select * from attachment_cleanups order by created_at desc"` |
| Criar ou recuperar o admin | `./scripts/db-create-admin.sh <senha>` |

Os dados ficam no volume Docker `postgres-data`, e os arquivos dos comprovantes, no volume `uploads-data` (quando a API roda no Docker). Depois de um `db-purge.sh` não existe nenhum usuário, lançamento, cantina, fiado nem comprovante (o `db-purge.sh` apaga os dois volumes), e o saldo de abertura volta a `0`: suba a API para o Flyway recriar as tabelas e crie o admin de novo. Com a API rodando fora do Docker, os arquivos ficam em `apps/api/data/uploads` (ou num bucket S3), e o `db-purge.sh` não os apaga: sobram arquivos sem linha no banco. Para apagar só os comprovantes, ou limpar também essa pasta, ver [Configuração](configuration.md#anexos-no-docker).

## Veja também

- [Primeiros passos](getting-started.md)
- [Configuração](configuration.md)
- [API: autenticação](api/auth.md)
- [API: lançamentos](api/transactions.md)
- [API: cantinas](api/canteens.md)
- [Índice da documentação](README.md)
