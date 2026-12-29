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
| `description` | `VARCHAR(120)` | `NOT NULL`. Salva com `trim` e espaços internos colapsados |
| `description_search` | `VARCHAR(120)` | `NOT NULL`. A descrição em minúsculas, sem acentos e com espaços colapsados, usada pela busca |
| `type` | `VARCHAR(10)` | `NOT NULL`. Constraint `transactions_type_check`: `IN`, `OUT` ou `CANTINA` |
| `origin` | `VARCHAR(10)` | `NOT NULL`, padrão `MANUAL`. Constraint `transactions_origin_check`: `MANUAL`, `CANTINA` ou `FIADO`. Só `MANUAL` pode ser editado ou excluído por `/transactions` |
| `amount_cents` | `BIGINT` | `NOT NULL`. Constraint `transactions_amount_cents_check`: `> 0` |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`. Atualizado pela API a cada `PUT` |
| `receipt_id` | `UUID` | Nulo. Comprovante do lançamento, `REFERENCES attachments (id)`. Constraint `transactions_receipt_id_key`: `UNIQUE` (um anexo pertence a um lançamento só) |

Índice `transactions_date_created_at_idx` em `(date DESC, created_at DESC)`, a ordem da lista. A exclusão é física, sem soft delete, e o lançamento não guarda quem o criou. Excluir o lançamento apaga também o comprovante (a linha em `attachments` na mesma transação e o arquivo do storage depois do commit). Entidade: `domain/transaction/entity/Transaction.java`.

### `attachments`

Metadados dos comprovantes ([API: comprovantes](api/attachments.md)). O arquivo fica no storage de anexos (disco ou bucket S3); o banco guarda só a chave relativa, nunca URL nem nome do provedor ([ADR 0011](adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)).

| Coluna | Tipo | Restrições |
|---|---|---|
| `id` | `UUID` | Chave primária, gerada pela aplicação |
| `storage_key` | `VARCHAR(255)` | Nulo. Chave relativa no storage (`AAAA/MM/<uuid>.<ext>`, ano e mês no fuso de São Paulo). Constraint `attachments_storage_key_key`: `UNIQUE`. Fica nula quando o arquivo é arquivado (#24) |
| `original_name` | `VARCHAR(150)` | `NOT NULL`. Nome enviado, sem caminho, sem caracteres de controle, cortado em 150 caracteres |
| `content_type` | `VARCHAR(50)` | `NOT NULL`. Tipo detectado pelo conteúdo: `application/pdf`, `image/jpeg` ou `image/png` |
| `size_bytes` | `BIGINT` | `NOT NULL`. Constraint `attachments_size_bytes_check`: `> 0` |
| `archived_in` | `VARCHAR(150)` | Nulo. Nome do ZIP de backup quando o arquivo for limpo (#24) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`. Preenchido pela API (precisão de microssegundos) |

Banco e storage não são uma transação só: o arquivo é gravado antes da linha (e apagado se a transação não confirmar), e arquivos removidos ou substituídos só saem do storage depois do commit. Uma falha nessa remoção deixa um arquivo órfão no storage, sem linha no banco, registrada como aviso no log. Entidade: `domain/attachment/entity/Attachment.java`.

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
| Ver os últimos comprovantes | `./scripts/db-psql.sh -c "select a.created_at, a.original_name, a.content_type, a.size_bytes, a.storage_key from attachments a order by a.created_at desc limit 10"` |
| Criar ou recuperar o admin | `./scripts/db-create-admin.sh <senha>` |

Os dados ficam no volume Docker `postgres-data`, e os arquivos dos comprovantes, no volume `uploads-data` (quando a API roda no Docker). Depois de um `db-purge.sh` não existe nenhum usuário, lançamento nem comprovante (o `db-purge.sh` apaga os dois volumes), e o saldo de abertura volta a `0`: suba a API para o Flyway recriar as tabelas e crie o admin de novo. Com a API rodando fora do Docker, os arquivos ficam em `apps/api/data/uploads` (ou num bucket S3), e o `db-purge.sh` não os apaga: sobram arquivos sem linha no banco. Para apagar só os comprovantes, ou limpar também essa pasta, ver [Configuração](configuration.md#anexos-no-docker).

## Veja também

- [Primeiros passos](getting-started.md)
- [Configuração](configuration.md)
- [API: autenticação](api/auth.md)
- [API: lançamentos](api/transactions.md)
- [Índice da documentação](README.md)
