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

## Migrations

Ficam em `apps/api/src/main/resources/db/migration` e são aplicadas pelo Flyway sempre que a API sobe.

| Versão | Arquivo | O que faz |
|---|---|---|
| V1 | `V1__create-table-users.sql` | Cria a tabela `users` |
| V2 | `V2__add-role-to-users.sql` | Adiciona a coluna `role` e a constraint `users_role_check` |

Regras:

- Nome no formato `V<n>__descricao.sql`, com o próximo número livre.
- Uma migration já aplicada nunca é editada: o Flyway compara o checksum e a API deixa de subir. Para corrigir, crie uma migration nova.

## Operação no dia a dia

Os scripts de `scripts/` cobrem o ciclo do banco do Docker. Detalhes de cada um em [scripts/README.md](../scripts/README.md).

| Tarefa | Comando |
|---|---|
| Subir só o banco | `./scripts/db-up.sh` |
| Parar mantendo os dados | `./scripts/db-down.sh` |
| Apagar tudo e recomeçar | `./scripts/db-purge.sh -y && ./scripts/db-up.sh` |
| Abrir o `psql` | `./scripts/db-psql.sh` |
| Rodar uma consulta | `./scripts/db-psql.sh -c "select email, role, active from users"` |
| Criar ou recuperar o admin | `./scripts/db-create-admin.sh <senha>` |

Os dados ficam no volume Docker `postgres-data`. Depois de um `db-purge.sh` não existe nenhum usuário: suba a API para o Flyway recriar as tabelas e crie o admin de novo.

## Veja também

- [Primeiros passos](getting-started.md)
- [Configuração](configuration.md)
- [API: autenticação](api/auth.md)
- [Índice da documentação](README.md)
