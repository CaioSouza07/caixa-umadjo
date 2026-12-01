# 0002. Autenticação stateless com JWT HS256

- Status: Aceito
- Data: 2026-11-18
- PR: #1

## Contexto

A API é consumida por um front SPA em outra origem. Ela precisa de login por e-mail e senha, de dois níveis de acesso (`ADMIN` e `COMMON`) e de uma forma de cortar o acesso de um usuário sem depender da expiração do token.

## Decisão

- Spring Security sem sessão (`SessionCreationPolicy.STATELESS`) e sem CSRF.
- Login em `POST /auth/login` devolve um JWT assinado com HMAC SHA-256 (biblioteca `com.auth0:java-jwt`), com issuer `caixa-umadjo-api`, subject igual ao e-mail e validade de 15 dias.
- O segredo vem de `SECURITY_TOKEN_JWT_API`.
- O `SecurityFilter` valida o token a cada requisição e carrega o usuário do banco pelo e-mail. Só autentica se o usuário existir e estiver ativo; as roles vêm do banco, não do token.
- Senhas salvas com BCrypt.

## Consequências

- Não há estado de sessão no servidor: qualquer instância da API valida qualquer token.
- Desativar um usuário ou trocar a role vale na próxima requisição, ao custo de uma consulta ao banco por requisição autenticada.
- Não há refresh token nem logout no servidor; o token vale até expirar. Trocar o segredo invalida todos os tokens.
- HS256 usa o mesmo segredo para assinar e validar, então só a API pode validar os tokens.

## Veja também

- [API: autenticação](../api/auth.md)
- [Arquitetura](../architecture.md#autenticação)
- [Índice dos ADRs](README.md)
