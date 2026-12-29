# 0013. Cantina usa a API e recarrega pela mesma versão dos lançamentos

- Status: Aceito
- Data: 2026-12-29
- PR: #42
- Substitui, para os fiados: [ADR 0006](0006-dados-mock-no-front-ate-existir-a-api.md)

## Contexto

Os fiados do dashboard eram mock em memória (ADR 0006) até existir a tela da Cantina. A API da Cantina (#40) já existe, e a issue #21 traz a tela. As ações da Cantina mexem em dados de outras telas: receber um fiado gera um lançamento `IN`/`FIADO` (o saldo do Dashboard e o Extrato mudam), salvar uma cantina com valor recebido gera um `CANTINA`, e qualquer ação muda o card de fiados do Dashboard. A issue pede que, depois de qualquer ação, a Cantina, o Dashboard e o Extrato recarreguem. O botão "Novo" da navegação, que fica no layout, também passa a abrir as janelas da Cantina conforme a rota.

## Decisão

- As chamadas ficam em `features/cantina/api/canteensApi.js`, sobre o `http` de `src/lib/http.js`, como os lançamentos (ADR 0009).
- Não há um `version` próprio da Cantina. O `TransactionsProvider` ganha `refresh()`, que sobe o `version` sem chamar a API, e o hook `useCanteenActions` chama a API e, com sucesso, o `refresh()`. Todas as telas que já reagem ao `version` (Dashboard, Extrato, Relatório) e as da Cantina buscam de novo.
- As telas da Cantina buscam os próprios dados com `useVersionedFetch(key, load)`: resultado guardado por chave, nova busca quando o `version` muda e respostas antigas descartadas, no padrão do ADR 0009.
- As janelas "Nova cantina" e "Adicionar fiado" ficam num `CanteenDialogsProvider` no `AppLayout`, para o botão "Novo" da navegação abri-las. O detalhe registra nele a cantina carregada (`useCurrentCanteen`).
- O mock de fiados (`features/cantina/mocks`, `useFiados`, `fiadosSummary`) é removido: o front não tem mais dados mock.

## Consequências

- Uma ação da Cantina refaz também as buscas de lançamentos da tela aberta, mesmo quando só os fiados mudaram (adicionar um fiado, perdoar). Para o volume do caixa, isso é suficiente, e evita esquecer uma tela.
- Um `409` ao receber ou perdoar (fiado resolvido em outra aba) usa o mesmo `refresh()` para a janela e a tela de trás buscarem de novo.
- O nome `TransactionsProvider` passa a cobrir também a versão dos dados da Cantina. Se mais domínios precisarem disso, vale extrair um provider de versão genérico, com um ADR novo.
- O ADR 0006 deixa de valer: nada no front é mock.

## Veja também

- [ADR 0009](0009-telas-buscam-os-proprios-dados-pela-versao.md)
- [Front: Cantina](../frontend.md#cantina-cantina)
- [API: cantinas](../api/canteens.md)
- [Índice dos ADRs](README.md)
