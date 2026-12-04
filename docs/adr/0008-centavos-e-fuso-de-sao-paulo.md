# 0008. Dinheiro em centavos inteiros e datas pelo `Clock` em `America/Sao_Paulo`

- Status: Aceito
- Data: 2026-12-03
- PR: #28

## Contexto

Lançamentos, saldo e resumo são somas de dinheiro, e ponto flutuante acumula erro de arredondamento. As regras de data ("não pode ser no futuro", "não pode passar do mês atual", o mês atual do resumo) dependem do dia de hoje, e o caixa é usado no Brasil: perto da meia-noite, o dia em UTC já é outro. Essas regras também precisam ser testadas com uma data fixa.

## Decisão

- Valores em dinheiro são centavos inteiros: `BIGINT` no banco, `long` no Java e campos `*Cents` na API (`amountCents`, `openingBalanceCents`). Nada de `double`. O Jackson recusa número fracionado nesses campos (`accept-float-as-int: false`), em vez de truncar.
- "Hoje" e "mês atual" vêm de um bean `Clock` no fuso `America/Sao_Paulo` (`infra/time/TimeConfig`). Os services recebem o `Clock` por injeção, e o Bean Validation usa o mesmo relógio pelo `ClockProvider` (`@PastOrPresent`).
- `createdAt`/`updatedAt` são `Instant` (`TIMESTAMPTZ`), truncados em microssegundos, a precisão do Postgres.

## Consequências

- Somas e saldos são exatos, e o front formata os centavos para exibir.
- Testes usam `Clock.fixed(...)`; no `@WebMvcTest`, o bean é trocado com `@TestBean`.
- Código novo não deve usar `LocalDate.now()`/`YearMonth.now()` sem o `Clock`, nem tipos de ponto flutuante para dinheiro.

## Veja também

- [API: lançamentos](../api/transactions.md)
- [Banco de dados](../database.md#transactions)
- [Arquitetura](../architecture.md#api)
- [Índice dos ADRs](README.md)
