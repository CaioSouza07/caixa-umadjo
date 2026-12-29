# 0009. Telas buscam os próprios dados e recarregam pela versão do provider

- Status: Aceito. Para os fiados, substituído por ADR 0013 (#42)
- Data: 2026-12-28
- PR: #30
- Substitui, para os lançamentos: [ADR 0006](0006-dados-mock-no-front-ate-existir-a-api.md)

## Contexto

O ADR 0006 deixou os lançamentos mockados num `TransactionsProvider` que guardava a lista inteira em memória, e o dashboard calculava saldo, totais, semanas e fechamento a partir dela. Com a API de lançamentos (#28), esses números passam a vir prontos de `GET /transactions/summary`, e a lista é paginada: não faz sentido carregar todos os lançamentos no front para somar.

Cada tela precisa de um recorte diferente (o dashboard, o resumo do mês e os 5 últimos; o Extrato, uma página filtrada), e uma ação feita em qualquer tela (por exemplo, o modal "Novo lançamento", aberto de qualquer rota) precisa atualizar a tela aberta. A issue #15 proíbe bibliotecas novas, como React Query.

## Decisão

- As chamadas ficam em `features/transactions/api/transactionsApi.js`, sobre o `http` de `src/lib/http.js`.
- O `TransactionsProvider` não guarda lista nem cache. Ele expõe as ações (`create`, `remove`) e um contador `version`, que sobe a cada mudança feita com sucesso pelo front.
- Cada tela busca os próprios dados num hook (`useDashboardData`, no dashboard), com o `version` nas dependências do `useEffect`: quando ele muda, a busca é refeita. Respostas de buscas antigas são descartadas.
- Os cálculos do dashboard saem do front: ele só converte a resposta do resumo (`toDashboardSummary`) para as props dos componentes.
- Os fiados continuam mock (`useFiados`), como no ADR 0006, até a API da Cantina existir.

## Consequências

- Os valores do dashboard são os mesmos da API, e nada do que é lançado se perde ao recarregar.
- Sem cache, cada mudança refaz as buscas da tela aberta (no dashboard, duas chamadas). Para o volume do caixa, isso é suficiente.
- Mudanças feitas por outra pessoa ou em outra aba só aparecem na próxima busca: ao recarregar, ao voltar para a tela ou depois de uma ação no próprio front.
- Cada tela trata o próprio carregando e erro. Telas novas (Extrato, Cantina) devem seguir o mesmo padrão: funções em `features/<feature>/api`, ações e `version` num provider quando outras telas precisarem reagir.
- Se o número de telas e de buscas crescer a ponto de o padrão ficar repetitivo, a troca por uma biblioteca de cache pede um ADR novo.

## Veja também

- [Front: dados da área logada](../frontend.md#dados-da-área-logada)
- [API: lançamentos](../api/transactions.md)
- [Índice dos ADRs](README.md)
