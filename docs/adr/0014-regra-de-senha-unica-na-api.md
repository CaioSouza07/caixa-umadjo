# 0014. Regra de senha única na API, sem exigir no login

- Status: Aceito
- Data: 2026-12-29
- PR: #44

## Contexto

Com a troca de senha (`PUT /users/me/password`, #22), a API passa a ter dois lugares que recebem uma senha nova: o cadastro (`POST /auth/register`) e a troca. O cadastro aceitava qualquer senha com 6 caracteres ou mais e até 72 bytes ([ADR 0003](0003-senha-limitada-a-72-bytes.md)). A tela Minha conta pede uma senha mais forte, e as duas entradas precisam da mesma regra. Ao mesmo tempo, já existem usuários com senhas fora da regra nova, que não podem perder o acesso.

## Decisão

- A regra da senha nova fica numa anotação só, `@StrongPassword` (`infra/validation`, com o `StrongPasswordValidator`): pelo menos 8 caracteres (contados em code points, não em unidades UTF-16), pelo menos uma letra (acentuadas contam) e um número, e no máximo 72 bytes em UTF-8.
- O cadastro e a troca de senha usam a mesma anotação. As mensagens podem ser trocadas por campo (`tooShortMessage`, `lettersAndDigitsMessage`, `tooLongMessage`): o cadastro fala em "A senha", a troca em "A nova senha"; a do limite em bytes é a mesma.
- O validador devolve uma mensagem por campo, a da primeira regra que falhar (tamanho, letras e números, bytes).
- A regra vale só para senha nova. O login e a `currentPassword` da troca só exigem que a senha seja informada, para quem tem uma senha antiga conseguir entrar e trocá-la. Uma senha atual com mais de 72 bytes não chega ao BCrypt: responde `Senha atual incorreta.`.
- O `scripts/db-create-admin.sh` não usa a regra nova: continua conferindo só o mínimo de 6 caracteres e o máximo de 72 bytes.

## Consequências

- Mudar a regra de senha é mexer num lugar só, e cadastro e troca não divergem.
- Senhas antigas fora da regra continuam funcionando no login até o usuário trocar; a API não força a troca.
- O admin criado pelo script pode ter uma senha que a API recusaria num cadastro. Fica registrado em `scripts/README.md`.
- Substitui o [ADR 0003](0003-senha-limitada-a-72-bytes.md) na parte do mínimo de 6 caracteres, do `@Size(min = 6)` + `@MaxBytes(72)` na senha do cadastro e do script aplicar as mesmas regras da API. O limite de 72 bytes continua valendo, agora dentro do `@StrongPassword`. A anotação `@MaxBytes` continua em `infra/validation`, mas hoje nenhum campo a usa.

## Veja também

- [API: usuário logado](../api/users.md#put-usersmepassword)
- [API: autenticação](../api/auth.md#post-authregister)
- [Índice dos ADRs](README.md)
