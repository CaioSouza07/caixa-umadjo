# API: usuário logado

Endpoints do próprio usuário (`/users/me`): ler o perfil, trocar o nome de exibição e trocar a senha. São a base da tela **Minha conta** ([Front: Minha conta](../frontend.md#minha-conta-conta)).

## Regras gerais

- Todas as rotas exigem `Authorization: Bearer <token>`, de qualquer role (`ADMIN` ou `COMMON`). Sem token válido, a resposta é `401`.
- O usuário vem sempre do token. Não há id na URL nem no corpo: cada um só lê e altera a própria conta.
- Token de usuário que não existe mais ou foi desativado responde `401`, como em qualquer rota protegida ([API: autenticação](auth.md#token-jwt)).
- Nenhuma resposta traz a senha ou o hash.
- Os usuários continuam sendo cadastrados pelo admin (`POST /auth/register`) ou direto no banco. Não há tela de gestão de usuários.

## Endpoints

| Método | Rota | Acesso | Sucesso |
|---|---|---|---|
| `GET` | `/users/me` | Logado | `200` com o usuário |
| `PATCH` | `/users/me` | Logado | `200` com o usuário atualizado |
| `PUT` | `/users/me/password` | Logado | `204` sem corpo |

## Usuário

```json
{
  "id": "3f0c...-uuid",
  "name": "Tesouraria",
  "email": "admin@email.com",
  "role": "ADMIN"
}
```

É o mesmo formato do campo `user` do login.

## `GET /users/me`

Devolve `200` com o usuário do token, lido do banco na hora.

Hoje o front não chama esta rota: o usuário do header é o devolvido pelo login e muda só pela resposta do `PATCH` ([Front: Minha conta](../frontend.md#minha-conta-conta)).

## `PATCH /users/me`

Troca o nome de exibição.

```json
{ "name": "Tesouraria" }
```

| Campo | Regras | Mensagem (`400`) |
|---|---|---|
| `name` | Obrigatório, com pelo menos 2 caracteres | `O nome precisa ter pelo menos 2 letras.` |
| `name` | No máximo 40 caracteres | `O nome pode ter no máximo 40 caracteres.` |

O nome é salvo com `trim` e espaços internos colapsados (`"  Tesouraria   UMADJO "` vira `"Tesouraria UMADJO"`), inclusive espaços Unicode como o NBSP. Os limites de 2 e 40 valem para esse valor já normalizado: `" A "` tem 1 caractere e é recusado.

Só o nome muda. `email`, `role`, `id` ou `password` enviados no corpo são ignorados.

Os limites valem só para esta troca. O cadastro (`POST /auth/register`) aceita nomes de até 150 caracteres e salva o nome como veio, sem normalizar os espaços ([API: autenticação](auth.md#post-authregister)). O `GET` devolve o nome gravado como está, então um nome antigo com mais de 40 caracteres continua aparecendo, mas só pode ser salvo de novo pelo `PATCH` se for encurtado.

## `PUT /users/me/password`

Troca a senha do usuário do token.

```json
{
  "currentPassword": "<senha atual>",
  "newPassword": "<senha nova>"
}
```

| Regra | Campo | Mensagem (`400`) |
|---|---|---|
| Senha atual obrigatória (vazia ou só com espaços também falha) | `currentPassword` | `Informe a senha atual.` |
| Senha atual errada | `currentPassword` | `Senha atual incorreta.` |
| Nova com pelo menos 8 caracteres | `newPassword` | `A nova senha precisa ter pelo menos 8 caracteres.` |
| Nova com letras e números | `newPassword` | `A nova senha precisa ter letras e números.` |
| Nova com no máximo 72 bytes em UTF-8 | `newPassword` | `Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)` |
| Nova diferente da atual | `newPassword` | `A nova senha precisa ser diferente da atual.` |

As regras da senha nova são as mesmas do cadastro (`@StrongPassword`, [ADR 0014](../adr/0014-regra-de-senha-unica-na-api.md)):

- Os 8 caracteres contam code points, não unidades UTF-16: um emoji simples conta 1 (emojis compostos, como bandeiras ou com tom de pele, contam mais de 1). Os 72 bytes contam bytes em UTF-8 ([ADR 0003](../adr/0003-senha-limitada-a-72-bytes.md)).
- Letras acentuadas contam como letras (`çãéíõú12` é aceita). Emoji não é letra: uma senha só com emojis e um número é recusada com `A nova senha precisa ter letras e números.`, mesmo com 8 caracteres ou mais; com uma letra a mais, passa.
- Nenhuma senha é aparada: espaços nas pontas e no meio fazem parte dela, na troca, no cadastro e no login.
- Cada campo volta com uma mensagem só, na ordem da tabela: uma senha curta mostra só a mensagem de tamanho, mesmo sem números.
- `newPassword` ausente responde com a mensagem de tamanho mínimo.

A conferência segue esta ordem:

1. Formato dos dois campos (tabela acima). Se algum falhar, a senha gravada nem é consultada.
2. Senha atual contra o hash gravado. Errada, responde `400` com `details` em `currentPassword`, e não `401`, para o front não deslogar.
3. Nova diferente da atual.

`currentPassword` só precisa ser informada: não segue a regra de força, para quem tem uma senha antiga fora da regra (cadastrada antes dela ou pelo `db-create-admin.sh`) conseguir trocá-la. Uma senha atual com mais de 72 bytes responde `Senha atual incorreta.`.

Com tudo certo, a nova senha é gravada com hash BCrypt e a resposta é `204`. O login seguinte só funciona com a senha nova.

## Exemplos

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@email.com","password":"<senha>"}' | jq -r .token)

curl -s http://localhost:8080/users/me -H "Authorization: Bearer $TOKEN"

curl -s -X PATCH http://localhost:8080/users/me \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Tesouraria"}'

curl -i -X PUT http://localhost:8080/users/me/password \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"currentPassword":"<senha atual>","newPassword":"<senha nova>"}'
```

## Limitações conhecidas

- **O token continua válido depois da troca de senha.** O JWT é stateless e o subject é o e-mail ([ADR 0002](../adr/0002-jwt-stateless-hs256.md)): trocar a senha não invalida os tokens já emitidos, nem o da sessão atual nem os de outros aparelhos, que valem até expirar (15 dias). Para cortar o acesso antes disso, desative o usuário (coluna `active`) ou troque o `SECURITY_TOKEN_JWT_API`, o que derruba todos.
- **Emoji no nome conta como 2 caracteres.** Os limites do nome contam unidades UTF-16 (o padrão do `@Size`), então um emoji ocupa 2 dos 40 caracteres e um nome com um emoji só passa no mínimo de 2.
- **Caractere nulo (`U+0000`) no nome responde `500`.** O PostgreSQL não aceita esse caractere em texto, e a API não o recusa antes, como na descrição dos lançamentos ([API: lançamentos](transactions.md#limitações-conhecidas)).
- **Trocas simultâneas: vale a última.** A troca não trava o usuário. Vários `PUT /users/me/password` ao mesmo tempo com a mesma senha atual passam todos (`204`), e fica gravada a senha nova do último a gravar; as outras senhas novas não funcionam no login.
- **Sem limite de tentativas.** A troca não limita quantas vezes a senha atual pode ser tentada: quem tem um token válido pode tentar adivinhá-la. O login também não tem limite. Fica para a issue #45.
- **`name` que não é texto é convertido.** O Jackson converte valores simples para texto: `{"name": 12}` é aceito e salvo como `"12"`. O front deve mandar sempre uma string.
- **Usuário apagado no meio da requisição.** Se o usuário for apagado ou desativado entre o filtro de autenticação e a gravação, a resposta é `401 Autenticação necessária`, em vez de `401 Token inválido, expirado ou ausente`.

## Veja também

- [API: autenticação](auth.md)
- [API: erros](errors.md)
- [ADR 0014: regra de senha única na API](../adr/0014-regra-de-senha-unica-na-api.md)
- [Arquitetura](../architecture.md#api)
- [Índice da documentação](../README.md)
