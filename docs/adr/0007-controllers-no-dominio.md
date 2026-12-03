# 0007. Controllers de domínio em `domain/<entidade>/controller`

- Status: Aceito
- Data: 2026-12-03
- PR: #28

## Contexto

Até a API de lançamentos, o único controller era o `AuthController`, em `infra/authentication/controller`, porque login e cadastro fazem parte do fluxo de autenticação. Com lançamentos e saldo de abertura, os controllers passam a expor regras de negócio, e deixá-los em `infra/` separaria o endpoint do resto da entidade (`dto`, `service`, `repository`).

## Decisão

- Controller de domínio fica em `domain/<entidade>/controller`, junto do resto da entidade (ex.: `domain/transaction/controller/TransactionController`, `domain/settings/controller/CashSettingsController`).
- O `AuthController` continua em `infra/authentication/controller`: ele orquestra o fluxo de autenticação, que é transversal.
- Regras de acesso por role continuam centralizadas no `SecurityConfig`.

## Consequências

- Cada entidade de negócio fica inteira numa pasta, do endpoint ao repositório.
- Os testes `@WebMvcTest` de cada controller ficam no pacote do controller, em `domain/<entidade>/controller`.
- Um controller novo fora de `domain/` precisa de motivo parecido com o da autenticação (fluxo transversal), e esse motivo deve ficar registrado.

## Veja também

- [Arquitetura](../architecture.md#api)
- [Índice dos ADRs](README.md)
