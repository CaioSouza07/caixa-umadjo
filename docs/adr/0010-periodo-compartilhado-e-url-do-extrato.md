# 0010. Período compartilhado no `PeriodProvider` e espelhado na URL do Extrato

- Status: Aceito
- Data: 2026-12-28
- PR: #32

## Contexto

O Extrato, o card Fechamento do dashboard e, no futuro, o Relatório mostram o mesmo período (`from`/`to` em `AAAA-MM`), como no protótipo: trocar o período numa tela vale para as outras. Ao mesmo tempo, a issue #16 pede que o Extrato guarde período, tipo e busca na URL, para recarregar ou compartilhar o link sem perder a tela. São duas fontes possíveis para o mesmo valor, e sem uma regra elas divergem.

## Decisão

- O `PeriodProvider` (`features/period`), montado no `AppLayout`, guarda o período compartilhado em memória. O padrão é o mês atual (`currentMonth()`, fuso `America/Sao_Paulo`). Recarregar a página volta ao padrão.
- No Extrato, a URL manda: com `de` e `ate` válidos, a tela usa esse período e o copia para o provider. Sem eles (ou com valores inválidos), usa o do provider e o escreve na URL (`replace`, sem criar entrada no histórico).
- Trocar o período no Extrato atualiza o provider e a URL juntos. Fora do Extrato (no Fechamento), só o provider muda.
- Tipo e busca existem só na URL do Extrato (`tipo`, `busca`), porque não são compartilhados com outras telas.

## Consequências

- Abrir o Extrato depois de trocar o período do Fechamento mostra o mesmo período, e um link do Extrato abre sempre o período dele, mesmo para quem está em outro mês no dashboard.
- O período do dashboard não vai para a URL: recarregar o dashboard volta o Fechamento para o mês atual.
- Um período de link fora do que o seletor oferece (antes de janeiro de dois anos atrás, depois do mês atual, ou com o mês inicial depois do final) é ignorado em silêncio e trocado pelo do provider.
- Telas novas que usem o período (Relatório) devem ler o `usePeriod()` e, se tiverem URL própria, seguir a mesma regra: a URL manda e é copiada para o provider.

## Veja também

- [Front: período compartilhado](../frontend.md#período-compartilhado)
- [ADR 0009](0009-telas-buscam-os-proprios-dados-pela-versao.md)
- [Índice dos ADRs](README.md)
