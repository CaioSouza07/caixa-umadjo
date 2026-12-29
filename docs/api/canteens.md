# API: cantinas, fiados e pessoas

Endpoints da Cantina: cantinas (`/canteens`), pessoas que pegaram fiado (`/debtors`) e a resolução dos fiados (`/fiados`), com receber e perdoar.

Uma **cantina** é um evento (ex.: "Culto de jovens", 16/11) em que se vendeu comida. Parte foi paga na hora e entra no caixa; parte ficou **fiada**, anotada por pessoa, e só entra no caixa quando a pessoa paga.

O front usa esta API na tela da Cantina (`/cantina`, `/cantina?aba=fiados` e `/cantina/:id`) e no card de fiados do dashboard ([Front: Cantina](../frontend.md#cantina-cantina)).

## Regras gerais

- Todas as rotas exigem `Authorization: Bearer <token>`. Sem token válido, a resposta é `401`.
- Qualquer usuário logado (`ADMIN` ou `COMMON`) pode tudo nesta API.
- Valores são **centavos inteiros**, como em `/transactions`; valor fracionado responde `400 Corpo da requisição inválido` ([ADR 0008](../adr/0008-centavos-e-fuso-de-sao-paulo.md)).
- "Hoje" e "ano atual" seguem o fuso `America/Sao_Paulo`, pelo bean `Clock` da API.
- Tudo que mexe em mais de uma tabela (cantina e lançamento, fiado e lançamento e Recebido) roda numa transação só: ou grava tudo, ou nada.
- Não há edição nem exclusão de cantina ou de fiado, nem como desfazer um pagamento ou um perdão.

### Valores de uma cantina

| Valor | Cálculo |
|---|---|
| **Recebido** (`receivedCents`) | O valor recebido na hora mais os fiados dessa cantina que já foram pagos |
| **Fiados** (`openFiadosCents`) | Soma dos fiados **em aberto** (`OPEN`) dessa cantina |
| **Total** (`totalCents`) | Recebido + fiados em aberto. Um fiado perdoado sai do total |

### Lançamentos gerados

| Ação | Lançamento | Data | Descrição |
|---|---|---|---|
| Salvar cantina com recebido > 0 | `type=CANTINA`, `origin=CANTINA`, valor recebido | Data da cantina | `Cantina — <evento>` |
| Receber um fiado | `type=IN`, `origin=FIADO`, valor do fiado | Hoje | `Fiado pago — <Nome> (<Evento> · dd/mm/aaaa)` (data da cantina) |
| Receber tudo de uma pessoa | **Um** lançamento `type=IN`, `origin=FIADO`, com o total | Hoje | `Fiado pago — <Nome> (<n> fiados)`, ou a descrição de item único se for um fiado só |
| Perdoar | Nenhum | — | — |

Esses lançamentos aparecem em `/transactions` e no resumo como os demais, mas não podem ser editados nem excluídos por lá (`409`, ver [API: lançamentos](transactions.md#lançamento)). O lançamento traz `canteenId`, a cantina ligada a ele quando há uma só (ver [`canteenId` nos lançamentos](#canteenid-nos-lançamentos)).

Cantina salva sem recebido (só com fiados) não gera lançamento. O `<Nome>` é o nome exibido da pessoa (ver abaixo); `<Evento>`, o nome da cantina.

### Pessoas (devedores)

- Uma pessoa é identificada pelo **nome normalizado**: sem acento, em minúsculas e com espaços colapsados. "Júlia Ramos", "julia  ramos" e "JÚLIA RAMOS" são a mesma pessoa.
- Todo espaço Unicode conta como espaço nessa comparação (inclusive o NBSP, `U+00A0`, comum em texto colado), ao contrário da descrição de `/transactions`.
- O nome exibido é o **primeiro cadastrado**, já com `trim` e espaços colapsados. Não há como renomear.
- A pessoa nasce no primeiro fiado com aquele nome e não é apagada. Quem já pagou tudo continua existindo (aparece nas sugestões com `openCents: 0`), mas some de `GET /debtors?status=open`.
- O mesmo nome repetido num único `POST /canteens` (com acento ou caixa diferente) é uma pessoa só, com o nome do primeiro fiado da lista.

## Endpoints

| Método | Rota | Sucesso |
|---|---|---|
| `POST` | `/canteens` | `201` com a cantina |
| `GET` | `/canteens?year=` | `200` com o resumo do ano e a lista |
| `GET` | `/canteens/{id}` | `200` com a cantina e todos os fiados |
| `POST` | `/canteens/{id}/fiados` | `201` com o fiado |
| `GET` | `/debtors?status=open` | `200` com quem está devendo |
| `GET` | `/debtors/suggestions?q=` | `200` com até 5 pessoas |
| `GET` | `/debtors/{id}` | `200` com os totais e os fiados abertos da pessoa |
| `POST` | `/fiados/{id}/receive` | `200` com o lançamento gerado |
| `POST` | `/fiados/{id}/forgive` | `200` com o valor perdoado |
| `POST` | `/debtors/{id}/receive-all` | `200` com o lançamento gerado e a quantidade |
| `POST` | `/debtors/{id}/forgive-all` | `200` com o valor perdoado e a quantidade |

Um `id` que não é UUID responde `400 Dados inválidos` com `details: [{ "field": "id", "message": "Valor inválido." }]`.

## `POST /canteens`

```json
{
  "name": "Culto de jovens",
  "date": "2026-11-16",
  "receivedCents": 24500,
  "fiados": [
    { "debtorName": "Pedro Henrique", "description": "2 salgados", "amountCents": 1400 },
    { "debtorName": "Júlia Ramos", "amountCents": 1000 }
  ]
}
```

| Campo | Regra | Mensagem em `details` |
|---|---|---|
| `name` | Obrigatório depois do `trim` | `Informe o nome do evento.` |
| `name` | Até 80 caracteres, contados depois de normalizar | `O nome do evento pode ter no máximo 80 caracteres.` |
| `date` | Obrigatória | `Informe a data da cantina.` |
| `date` | Não pode ser depois de hoje (fuso de São Paulo) | `A data não pode ser no futuro.` |
| `receivedCents` | Opcional (ausente vale `0`); não pode ser negativo | `O valor recebido não pode ser negativo.` |
| `receivedCents` | No máximo `999999999` | `O valor máximo é R$ 9.999.999,99.` |
| `receivedOrFiados` | `receivedCents` maior que zero **ou** pelo menos um fiado | `Informe o valor recebido ou adicione pelo menos um fiado.` |
| `fiados` | Opcional (ausente vale `[]`); item `null` é recusado | `Fiado inválido.` (em `fiados[<i>]`) |
| `fiados[<i>].debtorName` | Obrigatório depois do `trim` | `Informe o nome de quem pegou fiado.` |
| `fiados[<i>].debtorName` | Até 80 caracteres, contados depois de normalizar | `O nome pode ter no máximo 80 caracteres.` |
| `fiados[<i>].description` | Opcional; até 80 caracteres. Vazia ou ausente vira `Itens da cantina` | `A descrição pode ter no máximo 80 caracteres.` |
| `fiados[<i>].amountCents` | Obrigatório e maior que zero | `Informe o valor do fiado.` |
| `fiados[<i>].amountCents` | No máximo `999999999` | `O valor máximo é R$ 9.999.999,99.` |

- `receivedOrFiados` não é um campo do corpo: é o nome com que a regra "recebido ou fiado" aparece em `details`. Com `receivedCents` negativo, só a mensagem do negativo aparece.
- Nome do evento, nome da pessoa e descrição do fiado são salvos com `trim` e espaços (inclusive Unicode) colapsados.
- O limite de 80 conta unidades UTF-16 (`@Size` do Bean Validation): um emoji fora do BMP conta 2, então cabem 40 emojis.
- Erros de validação respondem `400 Dados inválidos` com um item em `details` por campo; a ordem não é garantida. Com `{}`:

```json
{
  "message": "Dados inválidos",
  "details": [
    { "field": "name", "message": "Informe o nome do evento." },
    { "field": "date", "message": "Informe a data da cantina." },
    { "field": "receivedOrFiados", "message": "Informe o valor recebido ou adicione pelo menos um fiado." }
  ],
  "code": 400
}
```

`201` com a cantina, no mesmo formato do [`GET /canteens/{id}`](#get-canteensid). Com recebido > 0, o lançamento `CANTINA` já entra no saldo e no `cantinaCents` do resumo do mês da cantina.

## `GET /canteens`

`year` é opcional; o padrão é o ano atual (fuso de São Paulo). Fora de `1` a `9999` responde `400` com `details: [{ "field": "year", "message": "Ano inválido." }]`; um valor que não é número, com `Valor inválido.`.

```json
{
  "year": 2026,
  "summary": { "receivedCents": 25500, "openFiadosCents": 1900, "totalCents": 27400 },
  "items": [
    { "id": "8a3c…", "name": "Culto de jovens", "date": "2026-11-16", "receivedCents": 25500,
      "openFiadosCents": 1900, "totalCents": 27400, "openCount": 2, "resolvedCount": 1 }
  ]
}
```

| Campo | Cálculo |
|---|---|
| `summary` | Soma das cantinas com data no ano: Recebido, fiados em aberto e total |
| `items` | Todas as cantinas do ano (sem paginação), por `date` desc e, no mesmo dia, a mais recente primeiro |
| `openCount` | Fiados `OPEN` da cantina |
| `resolvedCount` | Fiados `PAID` ou `FORGIVEN` da cantina |

Um fiado conta na cantina dele, mesmo que tenha sido pago em outro ano. As somas e contagens são feitas no banco, numa consulta agregada para os itens e outra para o resumo, lidas no mesmo retrato do banco (`REPEATABLE READ`).

## `GET /canteens/{id}`

```json
{
  "id": "8a3c…",
  "name": "Culto de jovens",
  "date": "2026-11-16",
  "receivedCents": 25500,
  "openFiadosCents": 1900,
  "totalCents": 27400,
  "openCount": 2,
  "resolvedCount": 1,
  "fiados": [
    { "id": "…", "debtorId": "…", "debtorName": "Pedro Henrique", "description": "Itens da cantina",
      "amountCents": 500, "status": "OPEN", "resolvedAt": null },
    { "id": "…", "debtorId": "…", "debtorName": "Pedro Henrique", "description": "2 salgados",
      "amountCents": 1400, "status": "OPEN", "resolvedAt": null },
    { "id": "…", "debtorId": "…", "debtorName": "Júlia Ramos", "description": "Itens da cantina",
      "amountCents": 1000, "status": "PAID", "resolvedAt": "2026-11-20T15:00:00.123456Z" }
  ]
}
```

- `fiados` traz **todos** os fiados da cantina: primeiro os abertos (o mais recente antes), depois os resolvidos (o resolvido mais recentemente antes).
- `status` é `OPEN`, `PAID` (recebido) ou `FORGIVEN` (perdoado). `resolvedAt` é o instante em que foi recebido ou perdoado (ISO-8601 em UTC), ou `null` se está aberto.
- `404 Cantina não encontrada` se não existir.

## `POST /canteens/{id}/fiados`

Adiciona um fiado a uma cantina existente, de qualquer data.

```json
{ "debtorName": "pedro  henrique", "description": "", "amountCents": 500 }
```

Mesmas regras e mensagens do fiado do `POST /canteens`, sem o prefixo `fiados[<i>].` no campo. `201` com o fiado, no formato dos itens de `fiados` do detalhe. O `debtorName` da resposta é o nome exibido da pessoa: aqui, `Pedro Henrique`, se ela já existia com esse nome. `404 Cantina não encontrada` se a cantina não existir (nenhuma pessoa é criada).

## `GET /debtors`

Quem está devendo: pessoas com pelo menos um fiado `OPEN`, por valor em aberto desc (empate pelo nome normalizado).

`status` é opcional e o padrão é `open`, o único valor aceito. Outro valor (inclusive `OPEN` em maiúsculas) responde `400 Dados inválidos` com `details: [{ "field": "status", "message": "Valor inválido." }]`.

```json
{
  "summary": { "totalOpenCents": 3800, "debtorsCount": 3 },
  "items": [
    { "id": "…", "name": "Pedro Henrique", "openCents": 1900, "openCount": 2, "canteenCount": 2 }
  ]
}
```

| Campo | Cálculo |
|---|---|
| `summary.totalOpenCents` | Soma de todos os fiados `OPEN` |
| `summary.debtorsCount` | Pessoas distintas com fiado `OPEN` |
| `openCents`, `openCount` | Soma e quantidade dos fiados `OPEN` da pessoa |
| `canteenCount` | Cantinas distintas em que a pessoa tem fiado `OPEN` |

Somado no banco, sem paginação. Resumo e itens são lidos no mesmo retrato do banco.

## `GET /debtors/suggestions`

Até 5 pessoas `{ id, name, openCents }`, para o campo de nome do fiado. `openCents` é o total em aberto (`0` para quem não deve mais).

- Com `q`: pessoas cujo nome normalizado **contém** `q` normalizado (sem acento, minúsculas, espaços colapsados; `%` e `_` são texto). Inclui quem não deve mais. Ordem: quem deve mais primeiro, depois o nome normalizado.
- Sem `q` (ausente, vazio ou só espaços): os 5 que mais devem. Aqui entra só quem tem fiado em aberto.

```json
[ { "id": "…", "name": "Pedro Henrique", "openCents": 1900 } ]
```

## `GET /debtors/{id}`

```json
{
  "id": "…",
  "name": "Pedro Henrique",
  "openCents": 1900,
  "paidCents": 0,
  "forgivenCents": 0,
  "openFiados": [
    { "id": "…", "canteenId": "…", "canteenName": "Ensaio", "canteenDate": "2026-11-23", "description": "Itens da cantina", "amountCents": 500 },
    { "id": "…", "canteenId": "…", "canteenName": "Culto de jovens", "canteenDate": "2026-11-16", "description": "2 salgados", "amountCents": 1400 }
  ]
}
```

`openCents`, `paidCents` e `forgivenCents` são as somas dos fiados da pessoa em cada status. `openFiados` vem pela data da cantina desc. `404 Pessoa não encontrada` se não existir.

## Resolver fiados

| Endpoint | Efeito | Resposta |
|---|---|---|
| `POST /fiados/{id}/receive` | O fiado vira `PAID`, o valor soma no Recebido da cantina dele e entra um lançamento `IN`/`FIADO` com a data de hoje | `200` com `{ "transactionId": "…", "amountCents": 1000 }` |
| `POST /fiados/{id}/forgive` | O fiado vira `FORGIVEN`. Nada entra no caixa nem no Recebido | `200` com `{ "amountCents": 1000 }` |
| `POST /debtors/{id}/receive-all` | Todos os fiados abertos da pessoa viram `PAID`; **um** lançamento com o total; cada cantina recebe a sua parte no Recebido | `200` com `{ "transactionId": "…", "amountCents": 1900, "count": 2 }` |
| `POST /debtors/{id}/forgive-all` | Todos os fiados abertos da pessoa viram `FORGIVEN` | `200` com `{ "amountCents": 1900, "count": 2 }` |

| Situação | Status e `message` |
|---|---|
| Fiado já recebido ou perdoado | `409 Este fiado já foi resolvido.` |
| Pessoa sem fiado aberto (receber tudo ou perdoar tudo) | `409 Nenhum fiado em aberto para esta pessoa.` |
| Fiado inexistente | `404 Fiado não encontrado` |
| Pessoa inexistente | `404 Pessoa não encontrada` |

O lançamento gerado usa a data de **hoje**: entra no mês do pagamento, não no mês da cantina.

### Pedidos simultâneos

- Receber e perdoar travam as linhas dos fiados (`SELECT … FOR UPDATE`) antes de conferir o status. Dois pedidos ao mesmo tempo para o mesmo fiado (um duplo clique em "Recebi", ou receber um e receber tudo da mesma pessoa) geram **um** lançamento só: o primeiro resolve, o outro recebe `409`.
- O Recebido da cantina é somado com um `UPDATE … SET received_cents = received_cents + :valor`, que não perde soma com recebimentos simultâneos na mesma cantina.
- Receber tudo trava os fiados da pessoa pela ordem do id e soma o Recebido das cantinas pela ordem do id da cantina; criar pessoas num `POST /canteens` segue a ordem do nome normalizado. Pedidos simultâneos travam sempre na mesma ordem e não entram em deadlock.
- Criar a mesma pessoa nova em pedidos simultâneos usa `INSERT … ON CONFLICT (name_key) DO NOTHING` seguido de uma leitura: os dois pedidos dão `201` e os fiados caem na mesma pessoa.

## `canteenId` nos lançamentos

Todo lançamento de `/transactions` traz `canteenId` ([API: lançamentos](transactions.md#lançamento)):

| Lançamento | `canteenId` |
|---|---|
| `CANTINA` gerado ao salvar a cantina | A cantina |
| `FIADO` que quitou um fiado só (receber, ou receber tudo com um fiado aberto) | A cantina do fiado |
| `FIADO` que quitou mais de um fiado (receber tudo), mesmo que todos sejam da mesma cantina | `null` |
| `MANUAL` | `null` |

Na lista, o `canteenId` vem de uma consulta só para os lançamentos gerados da página (os manuais não são consultados), sem N+1.

## Exemplos

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@email.com","password":"<senha>"}' | jq -r .token)

curl -s -X POST http://localhost:8080/canteens \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Culto de jovens","date":"2026-11-16","receivedCents":24500,
       "fiados":[{"debtorName":"Pedro Henrique","description":"2 salgados","amountCents":1400},
                 {"debtorName":"Júlia Ramos","amountCents":1000}]}'

curl -s "http://localhost:8080/debtors?status=open" -H "Authorization: Bearer $TOKEN"

curl -s "http://localhost:8080/debtors/suggestions?q=pe" -H "Authorization: Bearer $TOKEN"

curl -s -X POST "http://localhost:8080/fiados/<id do fiado>/receive" -H "Authorization: Bearer $TOKEN"

curl -s -X POST "http://localhost:8080/debtors/<id da pessoa>/forgive-all" -H "Authorization: Bearer $TOKEN"
```

## Limitações conhecidas

- **Fiados do mesmo `POST` não têm ordem de digitação.** Os fiados criados juntos ganham o mesmo `created_at`; no detalhe, entre eles, a ordem segue o id (estável, mas arbitrária).
- **Caractere nulo (`U+0000`) responde `500`**, como em `/transactions`: o PostgreSQL não aceita esse caractere em texto, e a API não o recusa antes (nome do evento, nome da pessoa e descrição do fiado, e o `q` das sugestões). A transação é desfeita: não sobra cantina, pessoa nem lançamento pela metade.
- **Nome só com acentos combinantes soltos** (ex.: `U+0301` sem letra) passa na validação e vira uma pessoa com nome normalizado vazio, compartilhada por todos os nomes nessa situação.
- **`canteenId` nulo no receber tudo com vários fiados da mesma cantina.** O `canteenId` só é preenchido quando o `FIADO` quitou um fiado só; com dois ou mais, fica `null` mesmo que todos sejam da mesma cantina, e o "Abrir cantina" do detalhe leva à lista (`/cantina`), não ao detalhe.
- **Número em formato de texto é aceito**, como em `/transactions`: `"amountCents": "1400"` vale `1400`.
- **As sugestões não põem o nome exato na frente.** `GET /debtors/suggestions?q=` ordena só por valor em aberto e nome normalizado e corta em 5. Com mais de 5 nomes que contêm `q`, a pessoa com exatamente esse nome pode ficar de fora, e a linha de status do front diz que será um nome novo, embora o `POST` some o fiado nela ([Front: limitações](../frontend.md#limitações-conhecidas)).
- **Receber tudo e perdoar tudo não conferem o que o cliente viu.** `POST /debtors/{id}/receive-all` e `forgive-all` não têm corpo: resolvem todos os fiados `OPEN` da pessoa no momento do pedido, inclusive um anotado depois de a tela carregar. O valor real vem no `amountCents` da resposta.
- **O nome da pessoa não muda.** Um erro de digitação no primeiro cadastro fica no nome exibido; só a grafia normalizada é usada para reaproveitar a pessoa.

## Veja também

- [API: lançamentos](transactions.md)
- [API: erros](errors.md)
- [Banco de dados](../database.md#canteens)
- [Arquitetura](../architecture.md#api)
- [Índice da documentação](../README.md)
