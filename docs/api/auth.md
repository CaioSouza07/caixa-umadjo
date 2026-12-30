# API: autenticação

Endpoints de login e cadastro, formato do token e regras de acesso.

## Endpoints

| Método | Rota | Acesso | Resposta de sucesso |
|---|---|---|---|
| `POST` | `/auth/login` | Público | `200` com token e usuário |
| `POST` | `/auth/register` | Role `ADMIN` | `201` com o usuário criado |
| `GET` | `/actuator/health` | Público | `200` com `{"status":"UP"}` |

Qualquer outra rota exige um token válido. Sem ele a resposta é `401`. Perfil e troca de senha do próprio usuário (`/users/me`) estão em [API: usuário logado](users.md).

## `POST /auth/login`

Corpo:

```json
{
  "email": "admin@email.com",
  "password": "<senha>"
}
```

| Campo | Regras |
|---|---|
| `email` | Obrigatório, formato de e-mail |
| `password` | Obrigatório |

O e-mail é normalizado (espaços removidos e letras minúsculas) antes da busca. A senha só precisa ser informada: o login não confere a regra de senha do cadastro, para quem tem uma senha antiga, de antes da regra ou criada pelo `db-create-admin.sh`, continuar entrando ([ADR 0014](../adr/0014-regra-de-senha-unica-na-api.md)).

Resposta `200`:

```json
{
  "token": "<jwt>",
  "user": {
    "id": "3f0c...-uuid",
    "name": "admin",
    "email": "admin@email.com",
    "role": "ADMIN"
  }
}
```

E-mail inexistente, senha errada ou usuário inativo retornam `401` com a mesma mensagem, `E-mail ou senha inválidos`, para não revelar qual dos casos aconteceu. O login não limita tentativas erradas (issue #45).

## `POST /auth/register`

Exige `Authorization: Bearer <token>` de um usuário com role `ADMIN`.

Corpo:

```json
{
  "name": "Maria",
  "email": "maria@exemplo.com",
  "password": "<senha>",
  "role": "COMMON"
}
```

| Campo | Regras |
|---|---|
| `name` | Obrigatório, até 150 caracteres |
| `email` | Obrigatório, formato de e-mail, até 254 caracteres, único |
| `password` | Obrigatório, com pelo menos 8 caracteres, letras e números, e no máximo 72 bytes em UTF-8 (`@StrongPassword`, [ADR 0014](../adr/0014-regra-de-senha-unica-na-api.md) e [ADR 0003](../adr/0003-senha-limitada-a-72-bytes.md)) |
| `role` | Opcional: `ADMIN` ou `COMMON`. Sem ele, o usuário é criado como `COMMON` |

A regra da senha é a mesma da troca de senha ([API: usuário logado](users.md#put-usersmepassword)). Cada regra que falha volta em `details`, no campo `password`, com uma mensagem só, a da primeira regra que falhar nesta ordem:

| Regra | Mensagem (`400`) |
|---|---|
| Obrigatória | `Senha é obrigatória` |
| Pelo menos 8 caracteres, contados em code points (um emoji simples conta como 1) | `A senha precisa ter pelo menos 8 caracteres.` |
| Pelo menos uma letra e um número (letras acentuadas contam; emoji não é letra) | `A senha precisa ter letras e números.` |
| No máximo 72 bytes em UTF-8 | `Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)` |

O limite máximo é em bytes, não em caracteres: letras sem acento ocupam 1 byte, letras acentuadas e emojis de 2 a 4. Senha vazia (`""`) volta com as duas primeiras mensagens; só com espaços, volta com `Senha é obrigatória` e a da primeira regra de força que falhar. A senha não é aparada: espaços nas pontas fazem parte dela. O nome é salvo como veio, sem `trim`; a troca pelo perfil tem limites próprios ([API: usuário logado](users.md#patch-usersme)).

O e-mail é salvo normalizado e a senha é salva com hash BCrypt. A resposta `201` traz o usuário criado, no mesmo formato do campo `user` do login.

| Situação | Status |
|---|---|
| Sem token, token inválido ou de usuário inativo | `401` |
| Token de usuário `COMMON` | `403` |
| Campo inválido | `400` com a lista de campos em `details` |
| E-mail já cadastrado (inclusive em cadastros simultâneos) | `409` |

Exemplo:

```bash
curl -i -X POST http://localhost:8080/auth/register \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Maria","email":"maria@exemplo.com","password":"<senha>"}'
```

## Token JWT

| Item | Valor |
|---|---|
| Algoritmo | HMAC SHA-256, com o segredo de `SECURITY_TOKEN_JWT_API` |
| Issuer | `caixa-umadjo-api` |
| Subject | e-mail do usuário |
| Validade | 15 dias a partir do login |
| Envio | Cabeçalho `Authorization: Bearer <token>` |

Não há refresh token nem logout no servidor: o token vale até expirar, inclusive depois de uma troca de senha ([limitações](users.md#limitações-conhecidas)). Para cortar o acesso antes disso, desative o usuário (coluna `active`). Trocar o `SECURITY_TOKEN_JWT_API` invalida todos os tokens emitidos.

## Roles

| Role | Permissões |
|---|---|
| `ADMIN` | Tudo o que `COMMON` pode, mais cadastrar usuários e alterar o saldo de abertura (`PUT /settings/cash`) |
| `COMMON` | Rotas autenticadas em geral, inclusive criar, editar e excluir lançamentos ([API: lançamentos](transactions.md)) e ler e alterar o próprio perfil e a própria senha ([API: usuário logado](users.md)) |

No Spring Security, `ADMIN` recebe as authorities `ROLE_ADMIN` e `ROLE_COMMON`, e `COMMON` recebe só `ROLE_COMMON`. As roles são lidas do banco a cada requisição (ver [Arquitetura](../architecture.md#autenticação)).

## Veja também

- [API: usuário logado](users.md)
- [API: erros](errors.md)
- [API: lançamentos](transactions.md)
- [Arquitetura](../architecture.md)
- [Banco de dados](../database.md)
- [Índice da documentação](../README.md)
