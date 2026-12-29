# Front

O front (`apps/web`) é uma aplicação React 19 + Vite em JavaScript (JSX). Hoje ele tem a tela de login, integrada com `POST /auth/login` (#5), e a área logada com layout próprio, dashboard e modal "Novo lançamento" (#12). Desde o #30, os lançamentos do dashboard e do modal vêm da API (`/transactions`); os fiados da cantina continuam mock em memória (ver [Dados da área logada](#dados-da-área-logada)). O #32 (issue #16) trouxe o Extrato (`/extrato`), o seletor de período compartilhado e o detalhe do lançamento, com edição e exclusão. O #34 (issue #17) trouxe o Relatório (`/relatorio`), com layout de impressão. O #38 (issue #19) trouxe os comprovantes: anexar (com compressão das fotos) ao criar ou editar, ver e baixar no detalhe e o clipe nas listas (ver [Comprovantes](#comprovantes)).

## Stack

| Biblioteca | Uso |
|---|---|
| React 19 + Vite | Aplicação e build (`@vitejs/plugin-react`) |
| Tailwind CSS 4 | Estilos, via plugin `@tailwindcss/vite`, com tokens próprios no `@theme` |
| React Router | Rotas (`createBrowserRouter` e `RouterProvider`) |
| React Hook Form + Zod | Formulários e validação (`@hookform/resolvers/zod`) |
| `lucide-react` | Ícones |
| ESLint | Lint, com as regras de `react-hooks` e `react-refresh` |

O front não tem testes automatizados (ver [Não implementado](#não-implementado)).

## Estrutura

O código fica em `apps/web/src`, organizado por responsabilidade:

```
src/
  main.jsx          ponto de entrada: importa o CSS e renderiza o App em StrictMode
  app/              App (AuthProvider + RouterProvider) e definição das rotas (router.jsx)
  components/
    ui/             componentes reutilizáveis: Button, TextField, PasswordField, Alert, Spinner,
                    Skeleton, Modal, SegmentedControl, Pill, Breadcrumb, FileField, Avatar e toast/
                    (ToastProvider, useToast, Toast)
    brand/          Logo (símbolo da UMADJO em SVG)
  config/           env.js: lê o VITE_API_URL
  features/
    auth/           tudo do login e da sessão
      api/          authApi.js: chamada a POST /auth/login
      components/   LoginForm, ProtectedRoute, PublicOnlyRoute
      context/      AuthContext e AuthProvider (estado da sessão)
      hooks/        useAuth, useLoginForm
      pages/        LoginPage
      schemas/      loginSchema (Zod)
      utils/        token.js (leitura do exp do JWT) e roles.js (rótulo do papel)
    transactions/   lançamentos do caixa
      api/          transactionsApi.js: chamadas a /transactions e /transactions/summary (inclusive
                    listAllTransactions, que busca todas as páginas)
      context/      TransactionsProvider (ações e contador de versão), TransactionFormProvider (modal
                    de lançamento, novo e edição) e TransactionDetailsProvider (janela de detalhe)
      hooks/        useTransactions, useTransactionFormModal, useTransactionForm, useTransactionDetails,
                    useTransactionDelete, useReceiptPicker (validação e compressão do arquivo escolhido),
                    useReceiptAttach ("Anexar comprovante" do detalhe) e useReceiptFile (blob → object URL)
      utils/        summary.js (resposta do resumo → valores do dashboard e do fechamento, sinal e altura
                    das barras), formErrors.js (erros da API → campos do formulário), transaction.js
                    (rótulo do tipo, se é editável, corpo da requisição, comparação, uniqueById) e
                    receipt.js (tipos, limite, mensagens, nome do upload, erros da API); funções puras
      schemas/      transactionSchema (Zod)
      components/   TransactionFormModal, TransactionDetailsModal, TransactionReceipt (comprovante no
                    detalhe), TransactionList (linhas clicáveis e placeholders), TransactionIcon
    period/         período compartilhado (Extrato, Relatório e Fechamento)
      context/      PeriodProvider
      hooks/        usePeriod e usePeriodSearchParams (período espelhado em `de`/`ate` da URL)
      utils/        period.js: atalhos, rótulos (curto e por extenso), contagem e lista de meses, query
                    string, validação e leitura da URL (funções puras)
      components/   PeriodButton (etiqueta que abre o seletor) e PeriodPickerModal (seletor)
    statement/      tela Extrato
      hooks/        useStatementParams (período, tipo e busca na URL), useStatementData (totais e lista
                    paginada) e useDebouncedValue
      pages/        StatementPage
      components/   StatementTotals, StatementFilters, StatementResults
    report/         tela Relatório
      hooks/        useReportData (resumo + todas as páginas de lançamentos)
      utils/        report.js: link, título da impressão, "Gerado em", linhas do mês a mês, somas e
                    ordenação (funções puras)
      pages/        ReportPage
      components/   ReportIndicators, ReportMonthly, ReportTransactions
    cantina/        fiados da cantina
      mocks/        fiados.js
      hooks/        useFiados
      utils/        fiadosSummary.js: total em aberto, pessoas e maiores devedores (função pura)
    dashboard/      tela inicial da área logada
      hooks/        useDashboardData: busca o resumo do mês, o do período do Fechamento e os últimos lançamentos
      pages/        DashboardPage
      components/   BalanceCard, StatCards, CashFlowChart, FiadosCard, ClosingCard, RecentTransactions
  layouts/          AuthLayout (card das telas de autenticação) e AppLayout (área logada)
    app/            AppHeader, UserMenu e MainNav, usados pelo AppLayout
  lib/              infraestrutura sem regra de negócio: http.js (cliente HTTP), storage.js (localStorage),
                    format.js (moeda, data, iniciais, meses), date.js (hoje e mês atual em America/Sao_Paulo,
                    leitura de meses AAAA-MM) e image.js (compressão de imagem antes do upload)
  pages/            telas fora de uma feature (ComingSoonPage)
  styles/           index.css: Tailwind e tokens visuais
```

- `features/<feature>/` reúne tudo de uma funcionalidade: chamadas à API, componentes, contexto, hooks, páginas, schemas e utilitários.
- `components/ui` só tem componentes genéricos, sem regra de negócio, que recebem tudo por props.
- `lib/` concentra o acesso à API e ao `localStorage`. As features usam essas funções em vez de chamar `fetch` ou `localStorage` direto.
- Chamadas à API, mocks e cálculos ficam fora dos componentes: os componentes do dashboard só recebem valores prontos por props.

## Rotas

As rotas ficam em `src/app/router.jsx`:

| Rota | Guarda | Layout | Tela |
|---|---|---|---|
| `/login` | `PublicOnlyRoute` (só deslogado) | `AuthLayout` | `LoginPage` |
| `/` | `ProtectedRoute` (só logado) | `AppLayout` | `DashboardPage` |
| `/extrato` | `ProtectedRoute` | `AppLayout` | `StatementPage` (ver [Extrato](#extrato-extrato)) |
| `/tabelas` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Tabelas" |
| `/cantina` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Cantina" |
| `/relatorio` | `ProtectedRoute` | `AppLayout` | `ReportPage` (ver [Relatório](#relatório-relatorio)) |
| `/conta` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Minha conta" |
| `/configuracoes` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Configurações" |
| qualquer outra | nenhuma | nenhum | redireciona para `/` |

A `ComingSoonPage` recebe o `title` por prop e mostra o título e o texto "Em construção". As telas reais das rotas que ainda a usam ficam para issues futuras.

- Deslogado, qualquer rota protegida leva para `/login`. O `ProtectedRoute` guarda a rota original em `state.from`.
- Depois do login, o `PublicOnlyRoute` leva para a rota guardada em `state.from` ou, sem ela, para `/`.
- Logado, abrir `/login` redireciona para `/`.
- Uma rota inexistente vai para `/` e, sem sessão, de lá para `/login`.

Rotas que exigem login entram como filhas do `AppLayout`, que por sua vez é filho do `ProtectedRoute` em `router.jsx`.

No Docker, o nginx devolve o `index.html` para qualquer caminho que não seja arquivo (`try_files $uri $uri/ /index.html` em `apps/web/nginx.conf`). Por isso recarregar a página em `/login` ou em `/` funciona.

## Sessão

A sessão fica no `localStorage` do navegador, na chave `caixa-umadjo:session`, como JSON com o `token` e o `user` devolvidos por `POST /auth/login` ([API: autenticação](api/auth.md#post-authlogin)). O acesso fica em `src/lib/storage.js` (`readSession`, `saveSession`, `clearSession`).

O `AuthProvider` (`features/auth/context`) mantém a sessão em memória e expõe, pelo hook `useAuth()`:

| Campo | Descrição |
|---|---|
| `user` | Usuário logado (`id`, `name`, `email`, `role`) ou `null` |
| `isAuthenticated` | `true` quando há sessão |
| `login(credentials)` | Chama a API, salva a sessão no `localStorage` e no estado |
| `logout()` | Apaga a sessão do `localStorage` e do estado |

Regras atuais:

- Ao abrir o app, uma sessão sem token ou com token expirado (claim `exp` do JWT) é descartada.
- Recarregar a página mantém a sessão, porque ela é lida de novo do `localStorage`.
- Um `401` numa chamada autenticada (com sessão) desloga o usuário: o `AuthProvider` registra o `logout` em `onUnauthorized` do cliente HTTP, e o `ProtectedRoute` leva para `/login`. Um `401` do próprio login não desloga ninguém, porque essa chamada não usa sessão.
- O item "Sair" do menu do usuário chama o `logout()`, e o `ProtectedRoute` leva para `/login`.

Limitações conhecidas, apontadas no code review e no QA do #5:

- A expiração só é conferida ao abrir o app. Com a aba aberta, o token pode expirar e a tela continua logada até a próxima chamada autenticada receber `401`.
- Um token sem `exp`, ou que não é um JWT, é aceito como sessão válida no cliente. A API só emite tokens com `exp` e recusa os demais nas rotas protegidas.
- A sessão não é sincronizada entre abas: sair em uma aba não desloga as outras.
- O token no `localStorage` fica acessível a qualquer script da página.

## Cliente HTTP

`src/lib/http.js` exporta a função `http(path, { method, body, auth, responseType })`, usada pelas chamadas das features (por exemplo, `features/auth/api/authApi.js`).

- Monta a URL com o `API_URL` (ver [Configuração](#configuração)). Por padrão, envia e recebe JSON.
- `body` comum é convertido com `JSON.stringify` e vai com `Content-Type: application/json`. Um `FormData` vai como está e **sem** `Content-Type`: o navegador monta o `multipart/form-data` com o `boundary`. É assim que o comprovante é enviado (`uploadReceipt`, campo `file`).
- `responseType: 'blob'` devolve o corpo como `Blob` (download de arquivo, como em `getReceiptContent`) e manda `Accept: */*`, porque a API responde com o tipo do arquivo e recusaria (`406`) um `Accept: application/json`. O padrão, `'json'`, manda `Accept: application/json`.
- Com `auth: true` (padrão), envia `Authorization: Bearer <token>` quando há sessão. O login usa `auth: false`.
- Devolve o corpo da resposta já convertido de JSON, ou `null` se o corpo não for JSON (ou o `Blob`, com `responseType: 'blob'`).
- Em erro, com qualquer `responseType`, o corpo é lido como JSON e lança um `ApiError` com `message`, `status` e `details`, lidos do formato padrão de erro da API ([API: erros](api/errors.md)):

| Situação | `message` | `status` |
|---|---|---|
| Falha de rede (API fora do ar, CORS), inclusive no meio da leitura de um `blob` | `Não foi possível conectar ao servidor` | `0` |
| Resposta de erro com corpo no formato da API | o `message` da resposta | o status HTTP |
| Resposta de erro sem `message` (por exemplo, HTML de um proxy) | `Erro inesperado. Tente novamente.` | o status HTTP |

O cliente não tem timeout: se a API não responder, a requisição fica pendente.

## Formulário de login

O formulário (`LoginForm`) usa React Hook Form com o `loginSchema` do Zod. A lógica fica no hook `useLoginForm`.

| Campo | Validação no front | Mensagem |
|---|---|---|
| `email` | Obrigatório (após remover espaços nas pontas) | `E-mail é obrigatório` |
| `email` | Formato de e-mail | `Formato de e-mail inválido` |
| `password` | Obrigatório | `Senha é obrigatória` |

As mensagens são as mesmas do `LoginUserRequest` da API.

Ao enviar:

- Erros de validação do front aparecem embaixo de cada campo, e o foco vai para o primeiro campo com erro.
- Um `400` da API com `details` de `email` ou `password` aparece no campo correspondente, com foco nele.
- Os demais erros (`401`, falha de rede, outros status) aparecem num alerta acima dos campos. O alerta some quando o usuário digita em qualquer campo.
- Durante o envio, o botão mostra `Entrando...` com um spinner e fica desabilitado.
- Com sucesso, o `PublicOnlyRoute` redireciona (ver [Rotas](#rotas)).

O `PasswordField` tem um botão para mostrar e ocultar a senha, com `aria-label` `Mostrar senha` / `Ocultar senha`.

## Área logada

### AppLayout

O `AppLayout` (`src/layouts/AppLayout.jsx`) envolve todas as rotas logadas. Ele monta os providers da área logada, nesta ordem: `ToastProvider` → `TransactionsProvider` → `PeriodProvider` → `TransactionFormProvider` → `TransactionDetailsProvider`. Assim, o modal de lançamento e a janela de detalhe, abertos em qualquer tela, atualizam a tela aberta (pelo `version`) e mostram o toast, e o detalhe consegue abrir o modal em modo edição. Ao sair, o layout é desmontado; os lançamentos continuam no banco e os fiados voltam aos mocks no próximo login.

- **Header** (`AppHeader`): `Logo` e "Caixa UMADJO" à esquerda; à direita, o `UserMenu`.
- **Menu do usuário** (`UserMenu`): chip com avatar (iniciais do primeiro e do último nome do `user.name`), nome (truncado em 160px) e papel (`ADMIN` → "Administrador", `COMMON` → "Membro"). No mobile, só avatar e seta. O chip abre um menu (`role="menu"`) com nome e papel no topo e os itens **Minha conta**, **Configurações** e **Sair**. O menu fecha com clique fora, `Esc` (o foco volta ao chip), `Tab` e ao escolher um item; as setas, `Home` e `End` movem o foco entre os itens. O item da rota atual fica destacado (`aria-current="page"`).
- **Navegação principal** (`MainNav`, `<nav aria-label="Menu principal">`): Painel, Extrato, **Novo**, Tabelas, Cantina e Relatório. Os links usam `NavLink`; o ativo fica com fundo `brand` e `aria-current="page"`. O link do Relatório leva o período compartilhado (`/relatorio?de=…&ate=…`) e fica ativo em `/relatorio` com qualquer período. **Novo** é um botão (`aria-label="Novo lançamento"`) que abre o modal em qualquer rota, com Entrada pré-selecionada.

| Largura | Navegação | Rolagem |
|---|---|---|
| ≥ 900px (`desktop:`) | Coluna vertical à esquerda, card branco alinhado ao topo | A página ocupa 100vh e só o conteúdo (`<main>`) rola |
| < 900px (`max-desktop:`) | Barra fixa no rodapé, com `env(safe-area-inset-bottom)`; **Novo** vira um botão circular de 60px elevado, sem rótulo visível; Relatório some | A página rola inteira, com padding inferior para o conteúdo não ficar atrás da barra |

### Dashboard (`/`)

A `DashboardPage` (`features/dashboard`) busca os lançamentos pelo hook `useDashboardData`, que faz duas chamadas em paralelo, e lê os fiados do `useFiados()` (mock). Os componentes recebem os valores prontos por props. Todos os valores são exibidos com `tabular-nums`, e saídas e saldos negativos usam o sinal `−` (U+2212).

| Chamada | Alimenta |
|---|---|
| `GET /transactions/summary?from=<mês atual>&to=<mês atual>` | Saldo, indicadores e gráfico (convertidos por `toDashboardSummary`, em `utils/summary.js`) e, se o período escolhido for o mês atual, o fechamento |
| `GET /transactions/summary?from=<de>&to=<até>` do [período compartilhado](#período-compartilhado) | Fechamento (`toClosing`). Só é feita quando o período não é o mês atual |
| `GET /transactions?size=5` (sem período) | Últimos lançamentos |

O mês atual vem do `currentMonth()` de `lib/date.js`, calculado no fuso `America/Sao_Paulo` (o mesmo da API, independente do fuso do navegador), e vai para a chamada no formato `AAAA-MM` (`monthKey`).

| Bloco | Regra |
|---|---|
| Saldo do caixa | `currentBalanceCents`: saldo de abertura (`/settings/cash`) + todos os lançamentos, calculado pela API |
| Indicadores do mês atual | Entradas = `period.inCents` (inclui `CANTINA`); Saídas = `period.outCents`; Cantina = `period.cantinaCents` |
| Fluxo do caixa | `weeks` do resumo: 4 semanas (dias 1–7, 8–14, 15–21 e 22 até o fim), barra de entradas e de saídas. Altura proporcional ao maior valor do mês, entre 2% e 80% da área. Semana com entradas e saídas zeradas mostra "Sem movimento". O gráfico tem `role="img"` com um `aria-label` que resume as semanas |
| Fiados da cantina | Mock: "A receber" = Σ dos fiados `OPEN`; "Pessoas devendo" = pessoas distintas com fiado `OPEN`; lista dos 3 maiores devedores |
| Fechamento | Período compartilhado (padrão: mês atual): `period.openingBalanceCents` (saldo até o fim do mês anterior ao início), `inCents`, `outCents` e `closingBalanceCents`. A etiqueta do período (`PeriodButton`, por exemplo "Nov 2026" ou "Set 2026 – Nov 2026", com chevron) abre o [seletor de período](#seletor-de-período). Trocar o período refaz as buscas do painel; enquanto a resposta do período novo não chega, o card mostra os placeholders. "Gerar relatório" abre o [Relatório](#relatório-relatorio) com esse período |
| Últimos lançamentos | Os 5 primeiros da lista da API (data desc e, no empate, criado por último primeiro). Cada linha é um botão que abre o [detalhe do lançamento](#detalhe-do-lançamento) |

**Carregando.** Enquanto a primeira busca não volta, os cards aparecem com placeholders cinza (`Skeleton`) no lugar dos valores, das barras e das linhas dos últimos lançamentos, com a mesma altura do conteúdo real, para o layout não pular. O container dos cards fica com `aria-busy="true"`, e os placeholders só pulsam dentro dele (e só sem `prefers-reduced-motion`). O card de fiados não espera a API.

**Recarregando.** O hook refaz as chamadas quando o `version` do `TransactionsProvider` muda (ver [Lançamentos pela API](#lançamentos-pela-api)). Durante essa busca, os valores anteriores continuam na tela, sem placeholders. Uma resposta que chega depois de outra busca mais nova é descartada.

**Erro.** Se alguma das chamadas falhar (API fora do ar, `500`, período recusado), aparece no topo um `Alert` "Não foi possível carregar o painel." com o botão "Tentar novamente", que refaz as chamadas. Durante a nova tentativa, o alerta continua na tela e o botão fica em carregando (spinner, `aria-busy` e `aria-disabled`, sem perder o foco; cliques e `Enter` repetidos são ignorados) e, sem dados anteriores, os placeholders voltam a pulsar. Se a tentativa falhar, o alerta fica e o foco continua no botão. Se der certo, o alerta sai e, se o foco estava nele (ou tinha caído no `body`), vai para o `<main>` (`tabIndex={-1}`), como no toast. Sem dados anteriores, os cards ficam com os placeholders parados enquanto o alerta está na tela; com dados anteriores (falha ao recarregar), os valores antigos continuam na tela abaixo do alerta. Um `401` desloga, como em qualquer chamada autenticada ([Sessão](#sessão)).

No mobile, a coluna "Caixa do departamento" (saldo e últimos lançamentos) vem primeiro. Os indicadores ficam em 2 colunas, com Cantina ocupando a linha inteira, abaixo de 900px e também no desktop quando a coluna tem menos de 600px de largura útil (container query); nos outros casos, 3 colunas.

### Modal de lançamento (novo e edição)

O `TransactionFormProvider` guarda se o modal está aberto e expõe, pelo hook `useTransactionFormModal()`, `openNewTransaction()` (formulário limpo) e `openEditTransaction(transaction)` (modo edição, ver [Editar](#editar)). O `TransactionFormModal` só é montado enquanto está aberto, então cada abertura começa do zero. A lógica do formulário fica no hook `useTransactionForm` (React Hook Form + `transactionSchema`). O que segue descreve o modo "Novo lançamento"; o modo edição usa os mesmos campos e validações.

| Campo | Comportamento | Mensagem de erro |
|---|---|---|
| Tipo | `SegmentedControl` Entrada / Saída. Padrão: Entrada. O modal não lança `CANTINA`: esse tipo vem da Cantina | — |
| Valor (R$) | `inputMode="decimal"`, aceita `25`, `25,5` e `1.234,56` (`parseDecimalBR`) | `Informe um valor maior que zero, por exemplo 25,00.` |
| Descrição | Espaços nas pontas são removidos | `Informe a descrição do lançamento.` |
| Data | `type="date"`, padrão hoje, `max` = hoje, com "hoje" no fuso `America/Sao_Paulo` (`todayISO()` de `lib/date.js`, igual à API). Data depois de hoje é recusada (comparação de strings `YYYY-MM-DD` com o `todayISO()` no momento da validação), com a mesma mensagem da API | `Informe a data do lançamento.` / `A data não pode ser no futuro.` |
| Comprovante | Opcional. Área tracejada "Tirar foto ou **escolher arquivo** · PDF, JPG ou PNG" (`FileField`), ver [Comprovante no modal](#comprovante-no-modal) | `Envie um arquivo PDF, JPG ou PNG.` / `O arquivo pode ter no máximo 5 MB.` |

- Ao abrir, o foco vai para o campo Valor. Os erros aparecem embaixo de cada campo, e o foco vai para o primeiro campo com erro.
- O botão principal muda de texto: "Registrar entrada" ou "Registrar saída".
- Ao salvar, chama `create` do `TransactionsProvider`, que faz `POST /transactions` com `{ date, description, type, amountCents }` (o valor digitado convertido para centavos) e, se houver comprovante, `attachReceipt` (`PUT /transactions/{id}/receipt`; ver [Comprovante no modal](#comprovante-no-modal)). Durante o envio, o botão mostra "Salvando…" com spinner e fica desabilitado, e o modal não fecha: `Esc` e o clique no overlay são ignorados, e o "×" e o "Cancelar" ficam desabilitados (`dismissible={false}` no `Modal`). Assim ninguém fecha achando que cancelou e lança de novo.
- Com sucesso (`201`), o modal fecha, o `version` sobe (o dashboard recarrega) e aparece o toast "Entrada de R$ 25,00 registrada." (ou "Saída de ..."), com o botão "Desfazer".
- Um `400` com `details` mostra cada mensagem no campo correspondente (`amountCents` → Valor, `description` → Descrição, `date` → Data), com foco no primeiro campo com erro na ordem do formulário. O mapeamento fica em `utils/formErrors.js` (`mapApiError`).
- Os demais erros (falha de rede, `500`, `400` sem campo conhecido) aparecem num `Alert` no topo do formulário, que some quando o usuário edita qualquer campo ou troca o tipo. O modal continua aberto, com o que foi digitado.
- O "Desfazer" chama `remove(id)`, que faz `DELETE /transactions/{id}` (a API apaga junto o comprovante) e sobe o `version`. Com sucesso, troca o toast por "Lançamento desfeito."; se falhar, por "Não foi possível desfazer." (variante `error`). Cliques repetidos no mesmo "Desfazer" enquanto o `DELETE` está em andamento são ignorados.

### Comprovantes

Cada lançamento pode ter um comprovante (PDF, JPEG ou PNG, até 5 MB), guardado pela API ([API: comprovantes](api/attachments.md)). O lançamento vem com `receipt` (`id`, `fileName`, `contentType`, `sizeBytes`, `archivedIn`) ou `null`, inclusive na lista.

#### Comprovante no modal

O campo fica no fim do formulário, no modo novo e no de edição. O `<input type="file">` tem `accept="application/pdf,image/jpeg,image/png"` e **não** tem `capture`: no celular, o sistema oferece câmera, fotos e arquivos.

Ao escolher um arquivo (`useReceiptPicker`):

1. **Tipo**: pelo `type` do arquivo (ou pela extensão, só se o navegador não informar o tipo; `receiptFileType`). Fora de PDF, JPEG e PNG: `Envie um arquivo PDF, JPG ou PNG.`, e o campo continua com o que tinha antes.
2. **Compressão** (só JPEG e PNG, ver [Compressão de imagem](#compressão-de-imagem)): enquanto roda, o campo mostra um spinner com "Preparando imagem…" e o botão de salvar fica desabilitado. `Esc` e "Cancelar" continuam fechando o modal; o resultado de uma compressão que termina depois disso é descartado.
3. **Tamanho**, já depois da compressão: acima de 5 MB (5 × 1024 × 1024 bytes, o mesmo limite da API): `O arquivo pode ter no máximo 5 MB.`. Arquivo vazio: `Selecione um arquivo.` (a mesma mensagem da API). Nada é enviado: acima de 6 MB a requisição pode ficar pendurada em alguns ambientes, então o front nunca manda arquivo acima do limite.

Com arquivo escolhido, o campo mostra o clipe, o nome e "Remover". No modo edição, o comprovante atual aparece com o nome, "Trocar" e "Remover". O campo mostra o que o lançamento vai ter depois de salvar: "Trocar" escolhe outro arquivo (enviado com `PUT` ao salvar) e "Remover" deixa o campo vazio (o atual sai com `DELETE /transactions/{id}/receipt` ao salvar). Nada vai para a API antes de salvar.

Foco: ao escolher, o foco vai para o controle que aparece no lugar (o "Preparando imagem…" enquanto comprime, depois "Remover" ou "Trocar"); ao remover, para a área de escolha; com erro, fica no controle do campo. Assim o foco nunca cai no `body`, e o `Esc` continua fechando o modal (ele é escutado no `document`, ver [Componentes de UI](#componentes-de-ui)).

**Criar.** `POST /transactions` e, se houver arquivo, `PUT /transactions/{id}/receipt`. Na segunda etapa, o botão mostra "Enviando comprovante…". Se só o upload falhar (rede, `500`, e também `400` ou `413`), o lançamento já existe: o modal fecha, o `version` sobe e aparece o toast de erro "Lançamento salvo, mas o comprovante não foi enviado. Anexe pelo detalhe.", sem "Desfazer". Com sucesso, o toast de sempre ("Entrada de R$ 25,00 registrada.", com "Desfazer").

**Editar.** Primeiro o `PUT /transactions/{id}` dos campos, depois o `PUT` ou `DELETE` do comprovante.

- Os campos são comparados com os **últimos dados salvos** (não com os de quando o modal abriu). Se só o comprovante mudou, o `PUT` do lançamento é pulado e o toast é "Comprovante atualizado." ou "Comprovante removido.", sem "Desfazer".
- Se os campos mudaram (ou nada mudou), o toast é "Lançamento atualizado." com "Desfazer", que volta só os campos para os valores de quando o modal abriu. O comprovante trocado ou removido não volta: a API já apagou o anterior.
- Se a etapa do comprovante falhar, o modal continua aberto e a mensagem aparece no campo Comprovante, com foco nele. Os campos já foram salvos e o `version` já subiu (lista e resumo mostram a mudança, mesmo que o usuário cancele em seguida); salvar de novo refaz só o que falta.
- Um `DELETE` que volta `404 Comprovante não encontrado` (o comprovante já tinha saído, por exemplo numa remoção repetida ou feita por outra pessoa) conta como removido. O `404 Lançamento não encontrado` continua sendo erro.

**Erros da API no campo** (`receiptErrorMessage`): o `400` vem com `message: "Dados inválidos"` e o texto útil em `details[].message` do campo `file` (`Envie um arquivo PDF, JPG ou PNG.`, `Selecione um arquivo.`); é esse texto que aparece. O `413` (`Arquivo muito grande: o máximo é 5 MB.`) e os demais (`404`, `500`, rede) aparecem com o `message` da resposta. Valem para o editar e para o "Anexar comprovante" do detalhe; no criar, qualquer falha do upload fecha o modal com o toast acima.

**Envios repetidos.** O salvar ignora um segundo envio enquanto o primeiro está em andamento (inclusive um duplo clique antes de o botão ficar desabilitado), e os controles do campo ficam desabilitados durante o envio. O "Anexar comprovante" do detalhe também só aceita um envio por vez. A API não trava pedidos simultâneos no mesmo comprovante (deixaria anexo órfão ou responderia `500`, ver [API: limitações](api/attachments.md#limitações-conhecidas)).

**Nome do arquivo.** O nome vai no cabeçalho da parte do multipart. Acima de uns 430 bytes, a API responde um `413` enganoso; por isso o front corta o nome enviado em 200 bytes UTF-8, mantendo a extensão (`uploadFileName`). A API ainda corta o nome salvo em 150 caracteres, pelo fim: um nome com mais de 150 caracteres fica salvo sem a extensão (ver [Limitações conhecidas](#limitações-conhecidas)).

#### Compressão de imagem

`compressImage(file)`, em `src/lib/image.js` (fica em `lib/` para ser reaproveitada pelos anexos das Tabelas, #26), recebe um `File` e devolve um `File`, sem biblioteca. Por que a compressão é no navegador: [ADR 0012](adr/0012-compressao-de-imagem-no-navegador.md).

- Só para JPEG e PNG, pelo `file.type`. PDF (e qualquer outro tipo, inclusive um arquivo sem `type`) volta como está, byte a byte.
- Lê com `createImageBitmap(file, { imageOrientation: 'from-image' })`, para respeitar a rotação do EXIF (foto de celular tirada em pé).
- Reduz para no máximo **1600 px no maior lado** (não amplia imagem menor), num `canvas` com fundo branco (PNG com transparência não fica preto), e exporta com `canvas.toBlob(…, 'image/jpeg', 0.8)`. PNG também vira JPEG.
- Mantém o nome, trocando a extensão para `.jpg` (`foto.png` → `foto.jpg`).
- O EXIF não é copiado (some também a localização da foto).
- Se o resultado não ficar menor que o original, ou se a compressão falhar (navegador sem suporte, imagem corrompida, arquivo que não é imagem de verdade), devolve o **original**, e aí vale a validação de 5 MB. Um PNG pequeno e simples (um ícone) costuma ficar maior em JPEG e vai como PNG.
- Fecha o `ImageBitmap` (`close()`) e zera o `canvas` depois de usar.

Medido no navegador (Chrome) contra a API: uma foto JPEG de 4000 × 3000 com rotação EXIF (5,3 MB) chegou com 1200 × 1600, em pé, com 214 KB; um print PNG de 900 × 1400 com transparência (110 KB) chegou como JPEG com fundo branco.

#### Comprovante no detalhe

A seção "Comprovante" do [detalhe do lançamento](#detalhe-do-lançamento) (`TransactionReceipt`) tem três estados:

| Estado | Mostra |
|---|---|
| Com comprovante | Cartão com miniatura (imagem: `GET /attachments/{id}/content` com `responseType: 'blob'` → `URL.createObjectURL`; PDF: ícone de documento, sem baixar nada ao abrir), nome do arquivo e "Toque para ver em tela cheia". O cartão inteiro é um botão que abre o arquivo numa aba nova; ao lado, "Baixar" salva com o nome original (`<a download>` sobre o object URL; o `Content-Disposition` não é legível pelo front em outra origem). Enquanto a miniatura carrega, um `Skeleton` no lugar dela; se o download falhar, a mensagem da API aparece abaixo do cartão, e tocar de novo tenta outra vez |
| Arquivado (`receipt.archivedIn`) | Ícone de arquivo, nome e "Arquivado no backup **&lt;arquivo&gt;**.", sem miniatura nem download |
| Sem comprovante | "Sem comprovante anexado." e o botão "Anexar comprovante" |

- **Anexar** vale para lançamento de qualquer `origin` (`MANUAL`, `CANTINA`, `FIADO`): abre o seletor de arquivo, aplica as mesmas regras do modal (tipo, compressão, 5 MB) e envia na hora (`PUT /transactions/{id}/receipt`). O botão mostra "Preparando imagem…" e depois "Enviando comprovante…", sem perder o foco. Durante o envio, a janela não fecha (`dismissible={false}`) e "Editar"/"Excluir" ficam desabilitados. Com sucesso, a janela passa a mostrar o cartão (com o lançamento devolvido pela API), o foco vai para ele e o `version` sobe. Erros (do front ou da API) aparecem abaixo do botão.
- **Trocar e remover** ficam no modal de edição ("Editar"), então só para lançamentos `MANUAL`. Num lançamento da Cantina, dá para anexar quando não há comprovante, mas não trocar nem remover pela tela.
- **"Tela cheia"**: com o arquivo já carregado (imagem), abre o object URL numa aba nova. Para PDF, abre a aba na hora do toque (para o navegador não bloquear o pop-up), baixa o arquivo e só então leva a aba até ele; se o download falhar, a aba é fechada.
- **Object URLs**: cada cartão cria no máximo um, e ele é liberado (`revokeObjectURL`) ao fechar a janela, ao trocar de lançamento ou de comprovante (o cartão é remontado por `receipt.id`) e ao desmontar. Uma resposta que chega depois de a janela fechar é descartada sem criar URL. A aba aberta em "tela cheia" já carregou o arquivo e continua mostrando-o.

#### Nas listas

Nas linhas do Extrato e dos "Últimos lançamentos" do dashboard (`TransactionList`), um clipe ao lado da data indica que o lançamento tem comprovante (leitor de tela ouve "Com comprovante"); com `archivedIn`, aparece também a etiqueta "Comprovante arquivado".

### Período compartilhado

O `PeriodProvider` (`features/period/context`), montado no `AppLayout`, guarda o período escolhido como `{ from, to }`, meses `AAAA-MM`. O padrão é o mês atual (`currentMonth()`, fuso `America/Sao_Paulo`). O hook `usePeriod()` expõe:

| Campo | Descrição |
|---|---|
| `period` | `{ from, to }` atual |
| `setPeriod({ from, to })` | Troca o período. Com o mesmo valor, nada muda (não refaz buscas) |

O Extrato, o Relatório e o card Fechamento do dashboard usam o mesmo período: trocar numa tela vale para as outras. Fica só em memória: recarregar a página volta ao mês atual, exceto no Extrato e no Relatório, que guardam o período na URL ([ADR 0010](adr/0010-periodo-compartilhado-e-url-do-extrato.md)).

O espelhamento na URL fica no hook `usePeriodSearchParams()` (`features/period/hooks`), usado pelo Extrato (via `useStatementParams`) e pelo Relatório. Ele lê `de`/`ate` com `readPeriod`: com valores válidos, a URL manda e é copiada para o provider; sem eles, escreve o período do provider na URL (`replace`). Devolve `period`, `changePeriod(next)` (troca provider e URL juntos), `searchParams` e `updateParams(changes)`, para a tela guardar parâmetros próprios (como `tipo` e `busca` do Extrato).

### Seletor de período

`PeriodButton` (`features/period/components`) é o botão com a etiqueta do período ("Nov 2026" ou "Set 2026 – Nov 2026", com chevron; leitor de tela ouve "Período: …"). Ele recebe `value` e `onChange` e abre o `PeriodPickerModal` (o `Modal` genérico, título "Escolher período"). Tem duas aparências: `chip` (pílula pequena, no Fechamento) e `button` (botão secundário com ícone de calendário, no Extrato e no Relatório). Com `label`, mostra esse texto no lugar da etiqueta do período (o Relatório usa "Alterar período", porque o período já aparece no título).

- **Atalhos** em pílulas (`Pill`, com `aria-pressed`): Este mês · Mês passado · Últimos 3 meses · Últimos 6 meses · Últimos 12 meses · Este ano. "Últimos N meses" termina no mês atual. O atalho que corresponde à seleção fica preto. Quando dois atalhos dão o mesmo período, os dois ficam pretos: "Este ano" coincide com "Este mês" em janeiro, com "Últimos 3 meses" em março, com "Últimos 6 meses" em junho e com "Últimos 12 meses" em dezembro. Escolher um atalho só muda a seleção; vale ao aplicar.
- **De** e **Até**: dois pares de selects (mês por extenso e ano), com nomes acessíveis "Mês inicial", "Ano inicial", "Mês final" e "Ano final". Anos: do atual até 2 anos atrás. Todos os meses aparecem em todos os anos; meses futuros são barrados na validação.
- **Texto ao vivo** (`aria-live="polite"`): "Selecionado: Set 2026 – Nov 2026 (3 meses)" ou "(1 mês)". Com o mês inicial depois do final, sem a contagem.
- **Aplicar** valida, nesta ordem: `O mês inicial precisa vir antes do mês final.` e `Escolha um período até <mês atual por extenso> de <ano>.` (ex.: "Escolha um período até novembro de 2026."). O mesmo mês em De e Até é válido. O erro aparece num `Alert` no fim da janela e some ao mudar a seleção. Com sucesso, chama `onChange` e fecha.
- **Cancelar**, `Esc`, "×" ou clique fora fecham sem mudar nada. O foco volta para o botão do período.

As regras ficam em `features/period/utils/period.js` (`PERIOD_PRESETS`, `formatPeriod`, `formatPeriodLong`, `monthsInPeriod`, `periodMonthKeys`, `periodSearch`, `validatePeriod`, `readPeriod`), como funções puras.

### Extrato (`/extrato`)

A `StatementPage` (`features/statement`) lista os lançamentos de um período, com totais, busca e filtro de tipo.

**URL.** Período, tipo e busca ficam na query string, e recarregar ou compartilhar o link mantém a tela (`useStatementParams`). As mudanças usam `replace`, sem criar entradas no histórico.

| Parâmetro | Valores | Padrão |
|---|---|---|
| `de`, `ate` | Meses `AAAA-MM`. Só valem juntos e se o seletor aceitaria o período: `de` a partir de janeiro de dois anos atrás, `de` ≤ `ate` e `ate` até o mês atual. Fora disso, são trocados pelo período compartilhado | Período compartilhado, escrito na URL ao abrir |
| `tipo` | `IN`, `OUT` ou `CANTINA`. Outro valor é ignorado (Todos) | Todos (sem parâmetro) |
| `busca` | Texto da busca, sem espaços nas pontas e sem limite de tamanho | Sem busca |

Exemplo: `/extrato?de=2026-09&ate=2026-11&tipo=OUT&busca=som`. Com `de`/`ate` válidos, o período da URL também vira o período compartilhado ([ADR 0010](adr/0010-periodo-compartilhado-e-url-do-extrato.md)).

**Cabeçalho.** Breadcrumb "Dashboard › Extrato" (`Breadcrumb`, em `components/ui`): "Dashboard" é link para `/` e "Extrato" é o `h1`. No mobile, o breadcrumb mostra só os dois últimos níveis (aqui, os dois). À direita, no desktop, e empilhadas em grade no mobile (período na linha inteira, depois "Gerar relatório" e "Novo lançamento"): o `PeriodButton`, "Gerar relatório" (link para `/relatorio?de=…&ate=…` com o período da tela) e "Novo lançamento" (abre o modal).

**Totais** (`StatementTotals`): Entradas (`+`, verde, `period.inCents`, inclui `CANTINA`), Saídas (`−`, vermelho, `period.outCents`) e Saldo final (`period.closingBalanceCents`), do `GET /transactions/summary` do período. Não mudam com a busca nem com o filtro de tipo. No mobile, Entradas e Saídas lado a lado e Saldo final na linha de baixo.

**Busca e filtros** (`StatementFilters`): campo "Buscar por descrição ou valor" (`type="search"`) e pílulas Todos · Entradas · Saídas · Cantina (`aria-pressed`, a escolhida fica preta). A busca espera 300 ms sem digitação (`useDebouncedValue`) antes de ir para a URL e para o `q` da API; a API procura na descrição (sem acento) e, se o texto for um valor em formato brasileiro (`86,40`), também pelo valor ([API: busca](api/transactions.md#get-transactions)). O filtro vai para o `type` da API.

**Lista** (`StatementResults` + `TransactionList`): cada lançamento é um botão com ícone do tipo, descrição, data e valor com sinal e cor, que abre o [detalhe](#detalhe-do-lançamento). A lista vem de `GET /transactions?from=&to=&type=&q=&page=&size=50`. Abaixo, "Mostrando 50 de 68 lançamentos." (`aria-live="polite"`) e, se houver mais, o botão "Carregar mais", que busca a página seguinte e a acrescenta à lista; durante a busca, ele mostra o spinner sem perder o foco e, ao terminar, o foco vai para o primeiro lançamento novo. Se a página seguinte falhar, aparece "Não foi possível carregar mais lançamentos." e o botão continua lá para tentar de novo.

**Vazio.** `Nenhum lançamento nesse período.` ou, com busca, `Nenhum lançamento encontrado para "<termo>" nesse período.`

**Carregando, recarregando e erro**, no mesmo padrão do [dashboard](#dashboard-): placeholders (`Skeleton`) nos totais e na lista enquanto a primeira busca de um período, tipo ou busca não volta, com `aria-busy`; um `Alert` "Não foi possível carregar o extrato." com "Tentar novamente" se o resumo ou a lista falharem. Trocar período, tipo ou busca mostra os placeholders de novo (a lista antiga não fica na tela com o filtro novo). Quando o `version` muda (lançamento criado, editado, excluído ou desfeito), a tela refaz o resumo e as páginas já carregadas, sem placeholders, mantendo quantos itens estavam na tela. Respostas de buscas antigas são descartadas.

### Relatório (`/relatorio`)

A `ReportPage` (`features/report`) mostra o fechamento de um período, com o mês a mês e os lançamentos, pronta para imprimir ou salvar em PDF pelo navegador. Chega-se a ela pelo "Gerar relatório" do Extrato e do card Fechamento e pelo item "Relatório" da navegação (escondido abaixo de 900px), sempre com o período atual na URL.

**URL.** Só o período (`usePeriodSearchParams`, mesma regra do Extrato):

| Parâmetro | Valores | Padrão |
|---|---|---|
| `de`, `ate` | Meses `AAAA-MM`, com as mesmas regras do [Extrato](#extrato-extrato). Fora disso, são trocados pelo período compartilhado | Período compartilhado, escrito na URL ao abrir |

Exemplo: `/relatorio?de=2026-09&ate=2026-11`. Trocar o período pelo seletor atualiza o provider, a URL e refaz as buscas.

**Cabeçalho.** Breadcrumb "Dashboard › Relatório · Set 2026 – Nov 2026" (o `h1` é "Relatório" com o período em cinza). Ações: "Alterar período" (`PeriodButton` com `label`, abre o [seletor](#seletor-de-período)) e "Imprimir / PDF" (`window.print()`, desabilitado até os dados chegarem; a regra é só `data == null`, então ele continua habilitado se uma recarga falhar depois, ver [Limitações conhecidas](#limitações-conhecidas)). No mobile, as duas ações ficam lado a lado.

**Dados** (`useReportData`), buscados juntos e refeitos quando o período, o `version` ou o "Tentar novamente" mudam:

| Chamada | Alimenta |
|---|---|
| `GET /transactions/summary?from=<de>&to=<até>` | Indicadores (`toClosing`) e mês a mês (`months`) |
| `GET /transactions?from=<de>&to=<até>&size=200&page=0,1,…` | Lançamentos. `listAllTransactions` pede as páginas em sequência, de 200 em 200 (o máximo da API), até uma página vir com menos de 200 itens ou chegar em `totalPages`; os repetidos são removidos por `id` (`uniqueById`) |

**Conteúdo.** Os cálculos ficam em `features/report/utils/report.js` (funções puras); os componentes recebem os valores prontos.

| Bloco | Regra |
|---|---|
| Indicadores (`ReportIndicators`) | Saldo inicial (`period.openingBalanceCents`) · Entradas (`+`, verde, `inCents`, inclui `CANTINA`) · Saídas (`−`, vermelho, `outCents`) · Saldo final (`closingBalanceCents`). Quatro colunas a partir de 900px e na impressão; 2×2 abaixo disso |
| Mês a mês (`ReportMonthly`) | Uma linha por mês do período, de `de` a `ate` (`buildMonthRows` sobre `periodMonthKeys`), com Mês ("Setembro 2026") · Entradas · Saídas · Resultado · Saldo no fim. Os valores vêm de `months` do resumo; um mês que não viesse na resposta sai zerado, com o saldo do mês anterior (a API já manda todos). Resultado com sinal e cor (`+` verde, `−` vermelho; zero sem sinal). Números à direita, com `tabular-nums`. Abaixo de 900px, vira cartões: o mês na primeira linha e os quatro valores em duas colunas, cada um com o rótulo acima |
| Lançamentos do período (N) (`ReportTransactions`) | Tabela Data · Descrição · Valor (com sinal e cor), ordenada por data desc e, no empate, criado por último primeiro (`sortByDateDesc`). N é a quantidade listada. No rodapé, "Total de entradas" e "Total de saídas", somados dos lançamentos listados (`sumTransactions`): batem com os indicadores. Abaixo de 900px, a coluna Data some e a data vai para baixo da descrição. As linhas não são clicáveis. Vazio: `Nenhum lançamento nesse período.` |

**Carregando, recarregando e erro**, no padrão do [Extrato](#extrato-extrato): placeholders (`Skeleton`) nos indicadores, uma linha de placeholder por mês do período e 6 linhas de lançamentos, com `aria-busy`; um `Alert` "Não foi possível carregar o relatório." com "Tentar novamente" se o resumo ou alguma página falharem. Trocar o período mostra os placeholders de novo; uma recarga pelo `version` mantém os valores na tela. Respostas de buscas antigas são descartadas.

#### Impressão

A impressão usa o próprio navegador (Ctrl+P ou "Imprimir / PDF", e "Salvar como PDF" para gerar o arquivo). Não há PDF gerado pelo servidor.

- **Só na impressão**: o título "Relatório do caixa · setembro de 2026 a novembro de 2026" (`reportTitle`, com `formatPeriodLong`; um mês só: "Relatório do caixa · novembro de 2026") e a linha "Gerado em 28/12/2026" (`generatedOnText`, com `todayISO()`, fuso `America/Sao_Paulo`). A data é atualizada no evento `beforeprint`, para não sair a do dia em que a tela foi aberta.
- **Escondidos** (`print:hidden`): header (`AppHeader`), navegação (`MainNav`), região dos toasts, overlay do `Modal`, o cabeçalho da tela (breadcrumb e botões) e o alerta de erro.
- **Sem altura fixa nem rolagem interna**: o `AppLayout` troca, na impressão, o `h-screen`/`overflow-hidden` do desktop e o `overflow-y-auto` do `<main>` por altura automática e `overflow: visible`, e tira os paddings e o fundo cinza. Assim o conteúdo inteiro vai para o papel, em quantas páginas precisar.
- **Tabelas**: na impressão, o mês a mês sai sempre como tabela (nunca como cartões) e os lançamentos sempre com a coluna Data, mesmo com a página mais estreita que 900px (A4 em retrato tem cerca de 720px úteis). As classes `print:` vêm depois das de breakpoint no CSS gerado, então ganham delas.
- **CSS global** (`src/styles/index.css`): dentro de `@media print`, fundo do `body` branco, `thead { display: table-header-group }` (o cabeçalho da tabela se repete a cada página), `tr, li { break-inside: avoid }` (linhas não quebram ao meio) e `h2 { break-after: avoid }` (título de seção não fica sozinho no fim da página); fora dele, `@page { margin: 14mm 12mm }`. O rodapé de totais dos lançamentos usa `display: table-row-group` na impressão, para sair só no fim, e não em toda página.
- **Preto e branco**: entradas, saídas e resultados coloridos sempre levam o sinal (`+` ou `−`), e os indicadores ganham borda na impressão, sem depender de fundo.

### Detalhe do lançamento

O `TransactionDetailsProvider` expõe `openTransactionDetails(transaction)` pelo hook `useTransactionDetails()`. A janela (`TransactionDetailsModal`, sobre o `Modal`) abre ao clicar num lançamento do Extrato ou nos "Últimos lançamentos" do dashboard, com os dados da linha clicada (sem nova chamada à API). Ela fecha sozinha se a rota mudar.

- **Cabeçalho**: ícone do tipo, descrição (`h2`, título da janela) e "Entrada · 15/11/2026" (ou "Saída", "Cantina").
- **Valor**: linha "Valor" com o valor grande, com sinal e cor.
- **Comprovante**: miniatura, "tela cheia" e "Baixar"; "Arquivado no backup …"; ou "Sem comprovante anexado." com "Anexar comprovante" (ver [Comprovante no detalhe](#comprovante-no-detalhe)). A janela guarda o lançamento devolvido pela API depois de anexar, e é ele que vai para o "Editar".
- **`origin` `MANUAL`**: botões **Excluir** e **Editar** (empilhados no mobile).
- **`origin` `CANTINA` ou `FIADO`**: o texto "Este valor veio da Cantina. Para mudar, edite pela tela Cantina." e o botão "Abrir cantina" (link para `/cantina`, que fecha a janela). Sem Editar e sem Excluir.

#### Excluir

Dois cliques (`useTransactionDelete`). O primeiro troca o botão para "Confirmar exclusão", com fundo vermelho, e avisa leitores de tela por uma região `aria-live` (`<p className="sr-only">`, sempre montada e vazia fora da confirmação, para o leitor anunciar quando o texto entra). Se o lançamento tem comprovante (`receipt`, inclusive arquivado), aparece também o aviso vermelho "O comprovante também será excluído.", fora da região e com `aria-hidden="true"`; o leitor de tela ouve esse aviso pela região, antes da instrução "Ative "Confirmar exclusão" para excluir o lançamento.", sem repetição. Sem comprovante, a confirmação continua como antes. O segundo chama `remove(id)` (`DELETE /transactions/{id}`): o botão mostra "Excluindo…" sem perder o foco e a janela não fecha (`dismissible={false}`). Fechar a janela antes do segundo clique cancela a confirmação (ela volta a "Excluir" na próxima abertura).

- Com sucesso, a janela fecha, o `version` sobe (Dashboard e Extrato recarregam) e aparece o toast "Lançamento excluído." (`neutral`) com "Desfazer". O "Desfazer" recria o lançamento com `POST /transactions` e os mesmos `date`, `description`, `type` e `amountCents` (o `id` muda) e troca o toast por "Lançamento restaurado." ou, se o lançamento tinha comprovante, por "Lançamento restaurado, sem o comprovante." (o comprovante não volta, ver abaixo); ou por "Não foi possível desfazer." (`error`) se falhar.
- Com erro, a confirmação é cancelada e a mensagem aparece num `Alert` dentro da janela: o `409` da API ("Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.", quando o lançamento deixou de ser `MANUAL` depois de a tela carregar), o `404` ("Lançamento não encontrado") ou "Erro inesperado. Tente novamente." para falhas fora da API.
- Se o lançamento excluído era o que tinha o foco, o foco vai para o lançamento que ficou na mesma posição ou, sem nenhum, para o `<main>`.

#### Editar

Fecha o detalhe e abre o modal de lançamento em modo edição: título "Editar lançamento", campos preenchidos com os valores atuais (valor como `86,40`), o comprovante atual com "Trocar" e "Remover", e botão "Salvar alterações" ("Salvando…" durante o envio, "Enviando comprovante…" no upload). Salvar chama `update(id, data)` (`PUT /transactions/{id}`) e, se o comprovante mudou, `attachReceipt` ou `removeReceipt` (ver [Comprovante no modal](#comprovante-no-modal)).

- Com sucesso, o modal fecha, o `version` sobe e aparece "Lançamento atualizado." com "Desfazer", que faz `PUT` com os valores anteriores e troca o toast por "Alteração desfeita." (ou "Não foi possível desfazer.").
- Erros `400` aparecem nos campos, como no "Novo lançamento"; `409`, `404` e falhas de rede aparecem no `Alert` do topo do formulário, e o modal continua aberto.
- Ao fechar, o foco volta para a linha do lançamento que abriu o detalhe.

### Limitações conhecidas

Apontadas no code review e no QA do #12 e aceitas para o merge:

- O campo Valor não tem máximo no front. Acima de R$ 9.999.999,99 a API recusa e a mensagem dela aparece no campo (exceto para valores gigantes, ver abaixo); valores altos dentro do limite ainda podem estourar o card do saldo.
- Ao escolher "Minha conta" ou "Configurações" no menu do usuário, o menu fecha e a rota muda, mas o foco não vai para a tela nova e fica no `body`.

Do #30, apontadas no code review e no QA e aceitas para o merge:

- "Hoje" e o mês atual seguem `America/Sao_Paulo`, como a API, e não o fuso do navegador. Para quem está em outro fuso, perto da meia-noite a data padrão do modal pode ser "ontem" ou "amanhã" do relógio local, mas é sempre uma data que a API aceita.
- O cliente HTTP não tem timeout: com a API pendurada (sem responder), o painel fica em "carregando" e o botão do modal em "Salvando…". Como o modal não fecha durante o envio, nesse caso só recarregar a página o tira da tela.
- No celular (abaixo de 900px), com menos de 5 lançamentos, o painel pula ao terminar de carregar. Os placeholders de "Últimos lançamentos" reservam sempre 5 linhas (`RECENT_LIMIT`); com menos lançamentos, ou com "Nenhum lançamento ainda.", o bloco encolhe e, como abaixo de 900px a coluna "Caixa do departamento" vem primeiro, todo o resto da página sobe. No QA, com o banco limpo em 390px, o bloco foi de 630px para 318px. No desktop não há pulo, e com 5 lançamentos ou mais também não.
- Depois de clicar em "Registrar entrada"/"Registrar saída", o foco vai para o `body`: o botão usa `loading` sem `keepFocusWhileLoading`, então fica `disabled` durante o envio e o navegador tira o foco dele. Com erro de campo, o foco vai para o campo; com erro geral (rede, `500`), fica no `body`, e o próximo `Tab` traz o foco de volta para o primeiro controle do modal.
- Valor acima de R$ 90.071.992.547.409,91 (o maior inteiro seguro do JavaScript, em centavos; por exemplo, `99999999999999999999,99`) é recusado na tela com "Informe um valor maior que zero, por exemplo 25,00.", que não explica o problema: o `parseDecimalBR` devolve `null` nesse caso. Nada é enviado. Entre R$ 9.999.999,99 e esse valor, o lançamento chega à API e a mensagem dela ("O valor máximo é R$ 9.999.999,99.") aparece no campo.
- O resumo e a lista dos últimos lançamentos são buscados juntos: se só a lista falhar, o painel todo entra em erro. Se o `POST` der certo e a recarga seguinte falhar, o toast diz "registrada", o alerta aparece e os valores antigos ficam na tela até o "Tentar novamente".

Do #32, apontadas no PR, no code review e no QA e aceitas para o merge:

- O seletor de período só oferece os anos do atual até 2 anos atrás, então períodos mais antigos (que a API aceita, até 36 meses) não podem ser escolhidos nem abertos por link: um link com `de` mais antigo cai no período compartilhado sem aviso.
- O período compartilhado não fica na URL do dashboard nem no `localStorage`: recarregar o dashboard volta o Fechamento para o mês atual.
- Trocar o período do Fechamento refaz também o resumo do mês e os últimos lançamentos (são buscados juntos); se essa busca falhar, o painel todo mostra o alerta de erro.
- O detalhe mostra os dados da linha clicada, sem buscar o lançamento de novo. Uma mudança feita em outra aba só aparece ao recarregar a lista; editar ou excluir um lançamento que mudou de origem nesse meio-tempo responde `409`, mostrado na janela.
- O "Desfazer" da exclusão recria o lançamento com outro `id` e um `createdAt` novo: entre lançamentos da mesma data, ele passa a aparecer primeiro na lista.
- O "Desfazer" da exclusão não traz de volta o comprovante. Desde o #36, `DELETE /transactions/{id}` apaga também o comprovante (linha e arquivo), e o `POST` do "Desfazer" recria o lançamento com `receipt: null`. Desde a #19 isso vale para os comprovantes enviados pela tela, e a tela avisa: na confirmação ("O comprovante também será excluído.") e no toast do "Desfazer" ("Lançamento restaurado, sem o comprovante."). Com comprovante arquivado (#24), a exclusão apaga o registro do comprovante e a referência ao backup; a cópia dentro do ZIP de backup não é apagada pela API, mas o lançamento restaurado também volta sem ela.
- Se a página seguinte do "Carregar mais" e uma recarga pelo `version` acontecerem ao mesmo tempo, a resposta do "Carregar mais" é descartada e é preciso clicar de novo.
- O campo de busca do Extrato só lê `busca` da URL ao abrir a tela. Se a URL mudar com o Extrato aberto, o campo não acompanha. Exemplo: em `/extrato?tipo=OUT&busca=aluguel`, clicar em "Extrato" no menu leva a `/extrato` sem parâmetros; o período se mantém (vem do período compartilhado) e o tipo volta para Todos, mas o campo continua com "aluguel" e grava a busca de novo na URL. O resultado é `?busca=aluguel&de=…&ate=…`: a busca fica e o tipo, não.
- A busca não tem limite de tamanho: nem o campo (sem `maxLength`) nem o `busca` da URL são cortados, e o texto vai inteiro para o `q` da API, que também não limita. Como a descrição tem no máximo 120 caracteres, uma busca mais longa que isso (sem contar espaços repetidos, que a API junta) não encontra nenhum lançamento. Com um link de busca muito longa (no QA, 30.000 caracteres), o nginx do front no Docker responde `414 Request-URI Too Large` ao carregar a página, e a tela fica em branco; com 7.000 caracteres, a tela funciona.
- No seletor de período, atalhos que dão o mesmo período ficam pretos ao mesmo tempo (por exemplo, "Últimos 12 meses" e "Este ano" em dezembro; ver [Seletor de período](#seletor-de-período)). É só visual: o período aplicado é o mesmo.

Do #34 (issue #17, Relatório), apontadas no PR, no code review e no QA e aceitas para o merge:

- A lista de lançamentos é buscada página a página, sem um retrato único do banco. Se alguém criar ou excluir um lançamento do período entre uma página e outra, um item pode se repetir (é removido por `id`) ou ficar de fora, e o resumo pode não bater com a lista até a próxima busca. Lançamentos criados pelo próprio front sobem o `version` e refazem tudo.
- Períodos longos com muitos lançamentos fazem várias chamadas em sequência (uma a cada 200) antes de mostrar a tela, e todas as linhas ficam no DOM, sem paginação na tela. A impressão também leva a lista inteira: no QA, 12 meses com 1.212 lançamentos deram um PDF de 54 páginas.
- Se uma recarga falhar depois que o relatório já carregou (pelo `version`, depois de criar, editar ou excluir um lançamento, ou no "Tentar novamente"), a tela mostra o alerta mas mantém os valores anteriores, e o "Imprimir / PDF" continua habilitado. Como o alerta é `print:hidden`, o PDF sai com os dados antigos e sem nenhum aviso. Um "Tentar novamente" que dê certo corrige. O mesmo acontece durante uma recarga pelo `version` ainda em andamento, até a resposta chegar, e com o Ctrl+P, que não passa pelo botão e imprime o que estiver na tela.
- A impressão depende do navegador: margens, cabeçalho e rodapé do navegador (data, URL e número da página) e "Gráficos de plano de fundo" seguem o que estiver marcado na janela de impressão. Foram conferidos o PDF do Chromium e o WebKit com a mídia `print` emulada; Safari, Firefox e impressoras reais não foram testados.

Do #38 (issue #19, comprovantes), apontadas no PR, no code review e no QA e aceitas para o merge:

- O "Desfazer" da exclusão recria o lançamento por `POST` e o comprovante não volta (a API já apagou o arquivo); a confirmação e o toast do "Desfazer" avisam disso. O mesmo vale para o "Desfazer" de "Lançamento atualizado.": ele volta só os campos, não um comprovante trocado ou removido. O "Desfazer" de "Entrada … registrada." exclui o lançamento e, com ele, o comprovante.
- Ao criar com comprovante, o `version` sobe duas vezes (depois do `POST` e depois do upload), então a tela aberta busca os dados duas vezes; a primeira resposta é descartada se a segunda busca já começou.
- A compressão roda na thread principal (decodificar e desenhar no `canvas`). Com uma foto muito grande num celular mais simples, a tela pode travar por um instante ou a decodificação pode falhar por falta de memória; aí vai o original, se couber em 5 MB. Não foi medido em aparelho real.
- A compressão depende de `createImageBitmap` e `canvas.toBlob`. Num navegador sem suporte, a foto vai sem compressão, e uma foto com mais de 5 MB é recusada no campo.
- A aba de "tela cheia" mostra um `blob:` do próprio front. Depois que a janela de detalhe fecha, o URL é liberado: recarregar essa aba não funciona mais (o arquivo já aberto continua na tela).
- Nome de arquivo com mais de 150 caracteres perde a extensão. O front corta o nome enviado em 200 bytes UTF-8 mantendo a extensão (`MAX_UPLOAD_NAME_BYTES`), mas a API guarda no máximo 150 caracteres e corta o fim (`AttachmentService.sanitizeName`). No QA, `aaaa…a-nota.pdf` com 309 caracteres ficou salvo como 150 `a`, sem `.pdf`. O tipo salvo continua certo (vem do conteúdo), então o detalhe mostra o ícone ou a miniatura certos, mas o "Baixar" usa esse nome e o arquivo pode ser salvo sem extensão.
- O tipo vem do `type` informado pelo navegador; a extensão só é usada quando o `type` vem vazio. Um `type` fora da lista é recusado com `Envie um arquivo PDF, JPG ou PNG.` mesmo com o arquivo certo: `image/jpg` e `image/pjpeg` num `.jpg`, ou `application/octet-stream` num `.pdf`. Já um arquivo com `type` vazio e extensão `.jpg` ou `.png` é aceito, mas não é comprimido (`compressImage` olha só o `file.type`): vai o original, e acima de 5 MB é recusado no campo.
- O `404` de uma remoção repetida é reconhecido pelo texto: `isReceiptAlreadyRemoved` compara o `message` com `Comprovante não encontrado` (`RECEIPT_NOT_FOUND_MESSAGE`, cópia de `AttachmentService.NOT_FOUND`), porque o `404 Lançamento não encontrado` vem com o mesmo `code`. Se o texto mudar na API, a remoção repetida passa a aparecer como erro no campo.
- Em `useReceiptPicker`, se uma segunda escolha chega enquanto a primeira imagem ainda está sendo comprimida e a segunda é um PDF, o estado "Preparando imagem…" não é zerado e o botão de salvar fica desabilitado até o modal fechar. Pela tela não dá para chegar nisso (o campo fica `aria-disabled` durante o preparo); o QA só reproduziu com duas seleções programáticas seguidas.
- Salvar a edição sem mudar nada ainda faz o `PUT /transactions/{id}` e mostra "Lançamento atualizado." (comportamento anterior ao #38).
- Não verificado: celular real e câmera de verdade, foto real de celular (foram usadas fotos sintéticas com rotação EXIF), Safari e Firefox de verdade (o QA usou os motores WebKit e Firefox do Playwright, além do Chromium em 1280 px e em 390 px com toque), o `413` real da API (o front não deixa passar arquivo acima de 5 MB; a resposta foi simulada) e o anúncio da confirmação de exclusão num leitor de tela real (conferido pela árvore de acessibilidade do Chrome).

## Dados da área logada

Os lançamentos vêm da API desde o #30; os fiados continuam mock até a tela da Cantina existir (#21; a [API da Cantina](api/canteens.md) já existe) ([ADR 0009](adr/0009-telas-buscam-os-proprios-dados-pela-versao.md)).

### Lançamentos pela API

`features/transactions/api/transactionsApi.js` usa o `http` de `src/lib/http.js` (token, erros como `ApiError`, `401` deslogando). O contrato está em [API: lançamentos](api/transactions.md).

| Função | Chamada |
|---|---|
| `listTransactions(params)` | `GET /transactions`, com `params` em query string (`from`, `to`, `type`, `q`, `page`, `size`; vazios são omitidos) |
| `getTransaction(id)` | `GET /transactions/{id}` |
| `createTransaction(data)` | `POST /transactions` com `{ date, description, type, amountCents }` |
| `updateTransaction(id, data)` | `PUT /transactions/{id}`, mesmo corpo |
| `deleteTransaction(id)` | `DELETE /transactions/{id}` (`204`, devolve `null`) |
| `uploadReceipt(id, file)` | `PUT /transactions/{id}/receipt`, `FormData` com o arquivo em `file` (nome cortado por `uploadFileName`) |
| `deleteReceipt(id)` | `DELETE /transactions/{id}/receipt` (`204`) |
| `getReceiptContent(receiptId)` | `GET /attachments/{id}/content` com `responseType: 'blob'`; devolve o `Blob` |
| `getSummary(from, to)` | `GET /transactions/summary?from=&to=` (meses `AAAA-MM`) |
| `listAllTransactions(params)` | Várias `GET /transactions` com `size=200` e `page=0, 1, …` até acabar; devolve todos os itens (usada pelo Relatório) |

Hoje o front usa todas, exceto `getTransaction` (o detalhe usa os dados da linha clicada).

O `TransactionsProvider` não guarda lista nem cache. Ele expõe, pelo `useTransactions()`:

| Campo | Descrição |
|---|---|
| `version` | Número que sobe a cada lançamento criado, editado ou excluído pelo front (inclusive pelos "Desfazer") |
| `create(data)` | Chama `createTransaction`, sobe o `version` e devolve o lançamento criado |
| `update(id, data)` | Chama `updateTransaction`, sobe o `version` e devolve o lançamento atualizado |
| `remove(id)` | Chama `deleteTransaction` e sobe o `version` |
| `attachReceipt(id, file)` | Chama `uploadReceipt`, sobe o `version` e devolve o lançamento com o `receipt` novo |
| `removeReceipt(id)` | Chama `deleteReceipt` e sobe o `version`. Um `404 Comprovante não encontrado` conta como removido |

Cada tela busca os próprios dados com as funções de `transactionsApi.js` e coloca o `version` nas dependências do `useEffect`: quando ele muda, a busca é refeita (`useDashboardData`, `useStatementData` e `useReportData`). Se `create`, `update` ou `remove` falham, o `version` não muda e o erro chega a quem chamou. Não há biblioteca de cache (como React Query): uma mudança feita por outra pessoa, ou em outra aba, só aparece na próxima busca: ao recarregar a página, ao voltar para a tela (o dashboard busca de novo ao montar) ou depois de uma ação no próprio front.

Modelo de um lançamento, com valores em **centavos inteiros** (a conversão para reais só acontece na exibição):

```js
{ id, date: 'YYYY-MM-DD', description, type: 'IN' | 'OUT' | 'CANTINA', origin, amountCents, createdAt, updatedAt,
  receipt: { id, fileName, contentType, sizeBytes, archivedIn } | null }
```

### Fiados (mock)

A [API da Cantina](api/canteens.md) já existe, mas o front ainda não a usa (fica para a #21). Os fiados são gerados em memória pelo `useFiados()`, quando o dashboard monta: recarregar a página volta aos mocks.

| Arquivo | Conteúdo |
|---|---|
| `features/cantina/mocks/fiados.js` | `createMockFiados(today)`: fiados em aberto de Pedro Henrique (R$ 14,00 e R$ 5,00), Júlia Ramos (R$ 10,00) e Gabriel Lima (R$ 9,00), e um fiado `PAID` (Ana Clara Souza, R$ 25,00), que o dashboard ignora. As datas das cantinas são o dia 1 do mês atual e o dia 20 do mês anterior |

```js
{ id, person, cantinaName, cantinaDate, description, amountCents, status: 'OPEN' | 'PAID' | 'FORGIVEN' }
```

Quando a tela da Cantina usar a API (#21), o `useFiados` passa a buscar por funções em `features/cantina/api`, seguindo o mesmo padrão dos lançamentos.

## Componentes de UI

Além dos componentes do login, `components/ui` tem:

| Componente | Uso |
|---|---|
| `Button` | Ganhou `size` (`sm`, `md`, `lg`) e `as` (por exemplo, `as={Link}` para um link com cara de botão). O padrão continua o do login. Variantes: `primary`, `secondary`, `danger` (fundo vermelho, "Confirmar exclusão") e `dangerOutline` (fundo branco e texto vermelho, "Excluir"). Com `loading`, o botão fica `disabled`, o que tira o foco dele; com `keepFocusWhileLoading`, ele usa `aria-disabled` no lugar, continua focável e ignora cliques (usado no "Tentar novamente" do dashboard) |
| `TextField` | Ganhou `size` (`md`, `lg`) e `inputClassName` |
| `Modal` | Diálogo genérico: `role="dialog"`, `aria-modal`, `aria-labelledby` no título. Opcionalmente, `icon` (à esquerda do título) e `subtitle` (linha abaixo do título), usados no detalhe do lançamento. Fecha com `Esc` (escutado no `document` enquanto aberto, só pelo modal do topo e ignorando teclas já tratadas com `preventDefault`), clique no overlay (só se o clique começou nele, para arrastar e selecionar texto não fechar) e botão "×" (`aria-label="Fechar"`). Com `dismissible={false}`, ignora o `Esc` e o clique no overlay e desabilita o "×" (o modal "Novo lançamento" usa isso durante o envio). Ao abrir, foca o elemento com `data-autofocus` (ou o primeiro focável); prende o `Tab`, trava o scroll do body e devolve o foco a quem abriu. Desktop: card de até 440px. Mobile: bottom sheet de até 92vh com rodapé de botões fixo |
| `SegmentedControl` | Seletor de opções em pílula (`aria-pressed`), com `tone` por opção |
| `Pill` | Botão em pílula com `aria-pressed`; pressionado, fica preto (`bg-brand`). Usado nos atalhos do seletor de período e nos filtros de tipo do Extrato. No mobile, tem no mínimo 44px de altura |
| `Breadcrumb` | Trilha de navegação: recebe `items` (`{ label, to }`, os níveis acima, como links dentro de `<nav aria-label="Você está em">`) e, como `children`, o nível atual (o `h1` da tela). No mobile, só o último link aparece |
| `FileField` | Área tracejada que abre o seletor de arquivo. Recebe `fileName` (o que mostrar), `onSelect(file)`, `onRemove()`, `replaceable` (mostra "Trocar" ao lado de "Remover"), `preparing`/`preparingLabel` (spinner no lugar da área, com `aria-disabled`, sem perder o foco), `disabled` e `error`. Ao escolher ou remover, o foco vai para o controle que aparece no lugar (o de "preparando", depois "Trocar"/"Remover", ou a área de escolha) |
| `Avatar` | Círculo com iniciais (`sm` 24px, `md` 36px) |
| `Alert` | Ganhou `action` (opcional): um elemento à direita da mensagem, como o botão "Tentar novamente" do dashboard. Sem `children`, não renderiza nada |
| `Skeleton` | Placeholder cinza (`bg-line`, `aria-hidden`). Por padrão é inline, com 0.8em de altura, para ocupar uma linha de texto sem mudar a altura dela; com `inline={false}`, o tamanho vem todo do `className` ou do `style`. Pulsa só dentro de um elemento com `aria-busy="true"` e sem `prefers-reduced-motion` |

### Toast

O `ToastProvider` (`components/ui/toast`) fica no `AppLayout` e expõe `useToast().show({ message, variant, action })`:

- `variant`: `success` (fundo `success`), `neutral` (fundo `brand`) ou `error` (fundo `danger`, usado no "Não foi possível desfazer."). `action` é opcional: `{ label, onClick }`.
- Mostra um toast por vez. Um `show` novo substitui o atual.
- Some sozinho depois de 4s, ou 7s quando tem ação. Com o mouse ou o foco em cima, o tempo pausa; quando os dois saem, ele some em 3s.
- Se o foco está no toast quando ele some ou é substituído (por exemplo, "Desfazer" ou "×"), o foco volta ao elemento que estava focado antes de entrar no toast ou, sem ele, ao `<main>` (que tem `tabIndex={-1}`). Nunca fica no `body`.
- Fica no canto inferior direito no desktop e ocupa a largura, acima da barra de navegação, no mobile. Fica abaixo da camada do modal, para não cobrir o formulário. Não aparece na impressão.
- O container tem `role="status"` e `aria-live="polite"`. O botão "×" tem `aria-label="Fechar aviso"`.

## Estilo

O Tailwind é importado em `src/styles/index.css`, que também define os tokens visuais no `@theme`:

| Grupo | Tokens | Exemplo de classe |
|---|---|---|
| Fonte | `--font-sans` (Inter) | `font-sans` |
| Cores | `page`, `frame`, `card`, `ink`, `ink-muted`, `ink-disabled`, `brand`, `on-brand`, `line`, `field`, `focus`, `danger`, `danger-soft`, `success`, `disabled`, `chip` | `bg-brand`, `text-ink-muted`, `border-danger` |
| Cores do dashboard | `success-soft` (ícone de entrada), `out-soft` (ícone de saída), `chart-out` (barra de saída), `cantina` e `cantina-soft` (ícone "C"), `owed` e `owed-soft` (bloco "A receber") | `bg-success-soft`, `bg-chart-out`, `text-owed` |
| Raios | `--radius-field` (14px), `--radius-card` (28px), `--radius-panel` (20px, cards do dashboard) | `rounded-field`, `rounded-card`, `rounded-panel` |
| Sombras | `--shadow-overlay`, `--shadow-nav` (barra inferior), `--shadow-sheet` (rodapé do bottom sheet), `--shadow-fab` (botão "Novo" no mobile) | `shadow-overlay`, `shadow-nav` |
| Breakpoint | `--breakpoint-desktop` (900px): layout de desktop da área logada | `desktop:flex-row`, `max-desktop:hidden` |
| Animação | `--animate-toast-in` (entrada do toast) | `motion-safe:animate-toast-in` |

Use os tokens em vez de cores e medidas soltas: cor nova vira token novo. Os tokens usados pelo login não mudam. O mesmo arquivo define o estilo base do `body`, o contorno de foco (`:focus-visible`) de botões, campos e links e as regras globais de impressão (ver [Impressão](#impressão)). Ajustes de impressão de uma tela usam a variante `print:` do Tailwind nas classes.

A fonte Inter é carregada do Google Fonts no `index.html`. O favicon (`public/favicon.svg`) é o símbolo da UMADJO.

## Configuração

O endereço da API vem de `VITE_API_URL`, lido em `src/config/env.js`:

```js
export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'
```

- O valor é fixado no momento do build (`npm run build`) ou ao iniciar o `npm run dev`. Trocar a variável exige um build novo.
- Sem a variável, o front usa `http://localhost:8080`, sem aviso. No desenvolvimento local isso já aponta para a API.
- O Vite lê arquivos `.env` de `apps/web`, não o `.env` da raiz do repositório. Para apontar para outra API em desenvolvimento, crie `apps/web/.env.local` (ignorado pelo Git) com `VITE_API_URL=<url>`, ou defina a variável no terminal antes do `npm run dev`.
- No Docker, o `infra/docker-compose.app.yml` passa `VITE_API_URL=http://localhost:8080` como argumento de build da imagem.

A origem do front precisa estar liberada no CORS da API (`SECURITY_CORS_ORIGINS`). Os valores padrão já cobrem `http://localhost:5173` e, no Docker, `http://localhost:3000` ([Configuração](configuration.md#cors)).

## Comandos

Em `apps/web`:

| Comando | O que faz |
|---|---|
| `npm run dev` | Servidor de desenvolvimento do Vite em http://localhost:5173 |
| `npm run build` | Build de produção em `dist/` |
| `npm run lint` | ESLint em todo o projeto |
| `npm run preview` | Serve o conteúdo de `dist/` localmente |

## Não implementado

Ficaram fora do escopo do #5, do #12, do #30, do #32, do #34 (issue #17) e do #38 (issue #19) e não existem no front hoje:

- "Esqueci minha senha".
- Cadastro pela tela. Os usuários são cadastrados pelo admin em `POST /auth/register` ([API: autenticação](api/auth.md#post-authregister)).
- Fiados reais (a API da Cantina existe, mas a tela ainda não: #21; ver [Fiados (mock)](#fiados-mock)).
- Telas de Tabelas, Cantina, Configurações e Minha conta (hoje são a `ComingSoonPage`). "Abrir cantina" leva para a da Cantina.
- Exportar o relatório em CSV ou gerar o PDF no servidor: o PDF sai pela impressão do navegador.
- Trocar ou remover o comprovante de um lançamento da Cantina pela tela (só anexar, quando não há).
- Tema escuro.
- Testes automatizados. A verificação do front é o lint e o build ([Testes e CI](testing-and-ci.md#web)).

## Veja também

- [Arquitetura](architecture.md#front)
- [Configuração](configuration.md)
- [API: autenticação](api/auth.md)
- [API: lançamentos](api/transactions.md)
- [API: comprovantes](api/attachments.md)
- [API: erros](api/errors.md)
- [Índice da documentação](README.md)
