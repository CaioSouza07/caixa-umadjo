# API: lançamentos e saldo de abertura

Endpoints de lançamentos (`/transactions`), do resumo por período (`/transactions/summary`) e do saldo de abertura do caixa (`/settings/cash`).

## Regras gerais

- Todas as rotas exigem `Authorization: Bearer <token>`. Sem token válido, a resposta é `401`.
- Qualquer usuário logado (`ADMIN` ou `COMMON`) cria, edita e exclui lançamentos. Só `ADMIN` altera o saldo de abertura.
- Valores são **centavos inteiros** (`amountCents`, `openingBalanceCents`): R$ 350,00 é `35000`. Valor fracionado (`10.5`) é recusado com `400 Corpo da requisição inválido`, em vez de ser truncado ([ADR 0008](../adr/0008-centavos-e-fuso-de-sao-paulo.md)).
- "Hoje" e "mês atual" seguem o fuso `America/Sao_Paulo`, pelo bean `Clock` da API.
- A exclusão é definitiva (`DELETE` físico) e o lançamento não guarda quem o criou.
- Datas são `AAAA-MM-DD`, meses são `AAAA-MM` e `createdAt`/`updatedAt` são instantes ISO-8601 em UTC (`2026-11-15T13:00:00.123456Z`).

## Endpoints

| Método | Rota | Acesso | Sucesso |
|---|---|---|---|
| `POST` | `/transactions` | Logado | `201` com o lançamento |
| `GET` | `/transactions` | Logado | `200` com a lista paginada |
| `GET` | `/transactions/summary` | Logado | `200` com o resumo |
| `GET` | `/transactions/{id}` | Logado | `200` com o lançamento |
| `PUT` | `/transactions/{id}` | Logado | `200` com o lançamento |
| `DELETE` | `/transactions/{id}` | Logado | `204` sem corpo |
| `GET` | `/settings/cash` | Logado | `200` com o saldo de abertura |
| `PUT` | `/settings/cash` | `ADMIN` | `200` com o saldo de abertura |

## Lançamento

```json
{
  "id": "3dbdb30a-769b-4799-b074-aafa12d6086d",
  "date": "2026-11-15",
  "description": "Oferta do culto de jovens",
  "type": "IN",
  "origin": "MANUAL",
  "amountCents": 35000,
  "createdAt": "2026-11-15T13:00:00.123456Z",
  "updatedAt": "2026-11-15T13:00:00.123456Z"
}
```

| Campo | Valores |
|---|---|
| `type` | `IN` (entrada), `OUT` (saída) ou `CANTINA` (venda da cantina, conta como entrada) |
| `origin` | `MANUAL` (criado por `/transactions`), `CANTINA` ou `FIADO` (fiado pago, tipo `IN`). Os dois últimos serão criados pela API da Cantina |

Só lançamentos `MANUAL` podem ser editados ou excluídos por `/transactions`. Os demais respondem `409 Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.`

## `POST /transactions`

```json
{ "date": "2026-11-15", "description": "Oferta do culto de jovens", "type": "IN", "amountCents": 35000 }
```

| Campo | Regra | Mensagem em `details` |
|---|---|---|
| `date` | Obrigatória | `Informe a data do lançamento.` |
| `date` | Não pode ser depois de hoje (fuso de São Paulo) | `A data não pode ser no futuro.` |
| `description` | Obrigatória depois do `trim` | `Informe a descrição do lançamento.` |
| `description` | Até 120 caracteres, contados depois de normalizar | `A descrição pode ter no máximo 120 caracteres.` |
| `type` | `IN` ou `OUT`; `CANTINA`, ausente ou outro valor é recusado | `Tipo deve ser IN ou OUT.` |
| `amountCents` | Obrigatório e maior que zero | `Informe um valor maior que zero.` |
| `amountCents` | No máximo `999999999` | `O valor máximo é R$ 9.999.999,99.` |

A descrição é salva com `trim` e espaços internos colapsados (`"  Oferta   do culto "` vira `"Oferta do culto"`). O limite de 120 caracteres vale para esse valor. A coluna `description_search` guarda a mesma descrição em minúsculas e sem acentos, para a busca.

Erros de validação respondem `400 Dados inválidos` com um item em `details` por campo. Com `{}`, vêm os quatro campos:

```json
{
  "message": "Dados inválidos",
  "details": [
    { "field": "date", "message": "Informe a data do lançamento." },
    { "field": "description", "message": "Informe a descrição do lançamento." },
    { "field": "type", "message": "Tipo deve ser IN ou OUT." },
    { "field": "amountCents", "message": "Informe um valor maior que zero." }
  ],
  "code": 400
}
```

A ordem dos itens em `details` não é garantida. Corpo ausente, JSON quebrado, data em formato inválido ou `amountCents` fracionado respondem `400 Corpo da requisição inválido`.

## `GET /transactions/{id}`

`200` com o lançamento ou `404 Lançamento não encontrado`. Um `id` que não é UUID responde `400 Dados inválidos` com `details: [{ "field": "id", "message": "Valor inválido." }]`.

## `PUT /transactions/{id}`

Mesmo corpo e mesmas validações do `POST`. `200` com o lançamento atualizado (`createdAt` e `origin` não mudam, `updatedAt` é atualizado).

| Situação | Status |
|---|---|
| Corpo inválido | `400` com `details` |
| Lançamento não existe | `404 Lançamento não encontrado` |
| `origin` diferente de `MANUAL` | `409 Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.` |

## `DELETE /transactions/{id}`

`204` sem corpo. Mesmos `404` e `409` do `PUT`.

## `GET /transactions`

Lista paginada, ordenada por `date` desc e depois `createdAt` desc.

| Parâmetro | Descrição |
|---|---|
| `from`, `to` | Meses `AAAA-MM`, inclusivos. Opcionais: sem os dois, não filtra período. Informar só um responde `400 Período inválido. Use o formato AAAA-MM.` Seguem a [validação de período](#validação-de-período) |
| `type` | `IN`, `OUT` ou `CANTINA` (opcional) |
| `q` | Busca (opcional; vazio é ignorado). Ver abaixo |
| `page` | Padrão `0`. Menor que `0`: `400` com `A página deve ser maior ou igual a 0.` |
| `size` | Padrão `50`, entre `1` e `200`. Fora disso: `400` com `O tamanho da página deve ficar entre 1 e 200.` (não é limitado em silêncio) |

Valor de `type`, `page` ou `size` que não pode ser convertido (`type=FOO`, `page=abc`) responde `400 Dados inválidos` com `details: [{ "field": "<parâmetro>", "message": "Valor inválido." }]`.

**Busca (`q`)**

- `q` é normalizado como `description_search` (minúsculas, sem acentos, espaços colapsados) e comparado com `contains`. `%` e `_` são tratados como texto. `q=JOÃO` encontra "Fiado pago João".
- Se `q` também for um valor válido em formato brasileiro, a busca inclui os lançamentos com esse valor exato. São aceitos `86`, `86,4`, `86,40`, `1.234,56` e `1234,56`, até `9.999.999,99`. `q=350,00` encontra o lançamento de `35000` centavos.
- Não são valores: `86.4`, `R$ 86`, `-86`, `0`, `86,400`. Esses só entram na busca por texto.

Resposta:

```json
{
  "items": [
    { "id": "…", "date": "2026-11-15", "description": "Oferta do culto de jovens", "type": "IN", "origin": "MANUAL",
      "amountCents": 35000, "createdAt": "…", "updatedAt": "…" }
  ],
  "page": 0,
  "size": 50,
  "totalItems": 7,
  "totalPages": 1
}
```

## `GET /transactions/summary`

`from` e `to` (`AAAA-MM`) são obrigatórios. Faltando um deles, a resposta é `400 Período inválido. Use o formato AAAA-MM.` Seguem a [validação de período](#validação-de-período).

```json
{
  "from": "2026-09",
  "to": "2026-11",
  "currentBalanceCents": 120000,
  "period": {
    "openingBalanceCents": 45000,
    "inCents": 60000,
    "outCents": 30000,
    "cantinaCents": 5000,
    "closingBalanceCents": 75000,
    "count": 4
  },
  "months": [
    { "month": "2026-09", "inCents": 60000, "outCents": 10000, "resultCents": 50000, "closingBalanceCents": 95000 },
    { "month": "2026-10", "inCents": 0, "outCents": 0, "resultCents": 0, "closingBalanceCents": 95000 },
    { "month": "2026-11", "inCents": 0, "outCents": 20000, "resultCents": -20000, "closingBalanceCents": 75000 }
  ],
  "weeks": []
}
```

| Campo | Cálculo |
|---|---|
| `currentBalanceCents` | Saldo de abertura + Σ(`IN` + `CANTINA`) − Σ`OUT` de **todos** os lançamentos, independente do período |
| `period.openingBalanceCents` | Saldo acumulado até o fim do mês anterior a `from` (saldo de abertura + lançamentos anteriores) |
| `period.inCents` | Entradas do período, incluindo `CANTINA` |
| `period.outCents` | Saídas do período |
| `period.cantinaCents` | Só os lançamentos `CANTINA` do período (já somados em `inCents`) |
| `period.closingBalanceCents` | `openingBalanceCents + inCents − outCents` |
| `period.count` | Quantidade de lançamentos no período |
| `months` | Um item para **cada** mês do período, inclusive meses sem movimento. `inCents` inclui `CANTINA`, `resultCents = inCents − outCents` e `closingBalanceCents` é o saldo no fim do mês |
| `weeks` | Só quando `from == to`: sempre 4 itens, dias 1–7, 8–14, 15–21 e 22 até o fim do mês (28 a 31). `inCents` inclui `CANTINA`. Em períodos de mais de um mês, `[]` |

As somas são feitas no banco (agregação por mês e, para mês único, por dia), sem carregar os lançamentos em memória.

## Validação de período

Vale para `from`/`to` da lista e do resumo, nesta ordem:

| Regra | Mensagem (`400`, `details` vazio) |
|---|---|
| Mês ausente ou fora do formato `AAAA-MM` (inclui mês `00` ou `13`) | `Período inválido. Use o formato AAAA-MM.` |
| `from` depois de `to` | `O mês inicial precisa vir antes do mês final.` |
| `to` depois do mês atual (fuso de São Paulo) | `O período não pode passar do mês atual.` |
| Mais de 36 meses (`from` e `to` contam; 36 é aceito) | `O período pode ter no máximo 36 meses.` |

## `GET /settings/cash`

Qualquer usuário logado.

```json
{ "openingBalanceCents": 35000, "updatedAt": "2026-11-20T15:00:00.123456Z" }
```

## `PUT /settings/cash`

Só `ADMIN`. `COMMON` recebe `403 Você não tem permissão para realizar esta ação`.

```json
{ "openingBalanceCents": 35000 }
```

| Regra | Mensagem em `details` |
|---|---|
| Obrigatório | `Informe o saldo de abertura.` |
| Entre `-999999999` e `999999999` (aceita negativo) | `O saldo de abertura deve ficar entre -R$ 9.999.999,99 e R$ 9.999.999,99.` |

`200` com o saldo atualizado e o novo `updatedAt`. O valor entra direto no `currentBalanceCents` e no `period.openingBalanceCents` do resumo.

## Exemplos

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@email.com","password":"<senha>"}' | jq -r .token)

curl -s -X POST http://localhost:8080/transactions \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"date":"2026-11-15","description":"Oferta do culto de jovens","type":"IN","amountCents":35000}'

curl -s "http://localhost:8080/transactions?q=350,00" -H "Authorization: Bearer $TOKEN"

curl -s "http://localhost:8080/transactions/summary?from=2026-11&to=2026-11" -H "Authorization: Bearer $TOKEN"

curl -s -X PUT http://localhost:8080/settings/cash \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"openingBalanceCents":35000}'
```

## Veja também

- [API: erros](errors.md)
- [API: autenticação](auth.md)
- [Banco de dados](../database.md#transactions)
- [Arquitetura](../architecture.md#api)
- [Índice da documentação](../README.md)
