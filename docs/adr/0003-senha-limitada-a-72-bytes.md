# 0003. Senha limitada a 72 bytes, não a 72 caracteres

- Status: Aceito (o limite de 72 bytes continua, hoje aplicado pelo `@StrongPassword`; mínimo de 6, `@MaxBytes` na senha do cadastro e regras do script: substituído por [ADR 0014](0014-regra-de-senha-unica-na-api.md))
- Data: 2026-11-18
- PR: #1

## Contexto

As senhas são salvas com BCrypt, que só considera os primeiros 72 bytes da entrada. Em UTF-8, letras acentuadas e emojis ocupam de 2 a 4 bytes, então uma senha de 72 caracteres pode passar bem de 72 bytes. A validação padrão do Bean Validation (`@Size`) conta caracteres, não bytes.

## Decisão

- Criar a anotação `@MaxBytes` (`infra/validation`), com o `MaxBytesValidator`, que mede o tamanho da String em bytes UTF-8.
- A senha do cadastro usa `@Size(min = 6)` para o mínimo e `@MaxBytes(72)` para o máximo.
- O script `scripts/db-create-admin.sh` aplica as mesmas regras antes de gerar o hash no banco.

## Consequências

- Nenhuma senha aceita tem trecho ignorado pelo BCrypt.
- Uma senha com muitos acentos ou emojis pode ser recusada mesmo tendo menos de 72 caracteres; a mensagem de erro avisa que esses caracteres contam como 2 a 4.
- `@MaxBytes` fica disponível para outros campos com limite em bytes.

## Veja também

- [API: autenticação](../api/auth.md#post-authregister)
- [Índice dos ADRs](README.md)
