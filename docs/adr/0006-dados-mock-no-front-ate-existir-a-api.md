# 0006. Dados mock no front até existir a API de lançamentos

- Status: Substituído por ADR 0009 para os lançamentos (#30) e por ADR 0013 para os fiados (#42)
- Data: 2026-12-03
- PR: #12

## Contexto

A primeira tela real da área logada (dashboard e modal "Novo lançamento") foi feita antes de a API ter endpoints de lançamentos e de cantina. O dashboard precisava abrir com dados para validar o layout, as contas e o fluxo de lançar e desfazer, sem esperar o back-end e sem dependências novas.

## Decisão

- Lançamentos e fiados são mock em memória, gerados no front quando o `AppLayout` monta (`features/transactions/mocks` e `features/cantina/mocks`). Não há chamada à API nem persistência: recarregar a página volta aos mocks.
- Os dados ficam atrás de uma camada própria: o `TransactionsProvider` (`transactions`, `addTransaction`, `removeTransaction`) e o hook `useFiados`. Os cálculos ficam em funções puras em `utils/`, e os componentes do dashboard só recebem valores prontos por props.
- A integração com a API troca só essa camada (funções em `features/<feature>/api` chamadas pelo provider e pelo hook), mantendo a mesma interface.
- O mês atual do mock usa dias fixos (2, 4, 7, 10, 13, 17 e 20), para o gráfico ter movimento nas semanas 1 a 3 e a semana 4 vazia em qualquer dia do mês. O mock pode ter data futura; o formulário recusa data depois de hoje.

## Consequências

- O front evolui sem depender do back-end, e os componentes, os cálculos e o formulário não mudam na integração.
- Nada do que é lançado no front fica salvo, e o comprovante só marca `hasReceipt`, sem upload.
- Como o mock tem datas futuras no mês atual, no começo do mês um lançamento novo pode não aparecer em "Últimos lançamentos". Com a API isso deixa de acontecer.
- Quando os endpoints existirem, os mocks saem do caminho do dashboard, e a interface do provider precisa tratar carregamento e erro, que hoje não existem.

## Veja também

- [ADR 0009](0009-telas-buscam-os-proprios-dados-pela-versao.md)
- [ADR 0013](0013-cantina-recarrega-pela-versao-dos-lancamentos.md)
- [Front: dados da área logada](../frontend.md#dados-da-área-logada)
- [Arquitetura](../architecture.md#front)
- [Índice dos ADRs](README.md)
