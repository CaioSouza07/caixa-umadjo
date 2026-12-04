# API: autenticação

Endpoints de login e cadastro, formato do token e regras de acesso.

## Endpoints

| Método | Rota | Acesso | Resposta de sucesso |
|---|---|---|---|
| `POST` | `/auth/login` | Público | `200` com token e usuário |
| `POST` | `/auth/register` | Role `ADMIN` | `201` com o usuário criado |
| `GET` | `/actuator/health` | Público | `200` com `{"status":"UP"}` |

Qualquer outra rota exige um token válido. Sem ele a resposta é `401`.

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

O e-mail é normalizado (espaços removidos e letras minúsculas) antes da busca.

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

E-mail inexistente, senha errada ou usuário inativo retornam `401` com a mesma mensagem, `E-mail ou senha inválidos`, para não revelar qual dos casos aconteceu.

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
| `password` | Obrigatório, no mínimo 6 caracteres e no máximo 72 bytes em UTF-8 ([ADR 0003](../adr/0003-senha-limitada-a-72-bytes.md)) |
| `role` | Opcional: `ADMIN` ou `COMMON`. Sem ele, o usuário é criado como `COMMON` |

O limite da senha é em bytes, não em caracteres: letras sem acento ocupam 1 byte, letras acentuadas e emojis de 2 a 4. Acima dele, o `400` traz em `details` o campo `password` com a mensagem `Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)`.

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

Não há refresh token nem logout no servidor: o token vale até expirar. Para cortar o acesso antes disso, desative o usuário (coluna `active`). Trocar o `SECURITY_TOKEN_JWT_API` invalida todos os tokens emitidos.

## Roles

| Role | Permissões |
|---|---|
| `ADMIN` | Tudo o que `COMMON` pode, mais cadastrar usuários e alterar o saldo de abertura (`PUT /settings/cash`) |
| `COMMON` | Rotas autenticadas em geral, inclusive criar, editar e excluir lançamentos ([API: lançamentos](transactions.md)) |

No Spring Security, `ADMIN` recebe as authorities `ROLE_ADMIN` e `ROLE_COMMON`, e `COMMON` recebe só `ROLE_COMMON`. As roles são lidas do banco a cada requisição (ver [Arquitetura](../architecture.md#autenticação)).

## Veja também

- [API: erros](errors.md)
- [API: lançamentos](transactions.md)
- [Arquitetura](../architecture.md)
- [Banco de dados](../database.md)
- [Índice da documentação](../README.md)
