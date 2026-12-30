# Front

O front (`apps/web`) é uma aplicação React 19 + Vite em JavaScript (JSX). Hoje ele tem a tela de login, integrada com `POST /auth/login` (#5), e a área logada com layout próprio, dashboard e modal "Novo lançamento" (#12). Desde o #30, os lançamentos do dashboard e do modal vêm da API (`/transactions`). O #32 (issue #16) trouxe o Extrato (`/extrato`), o seletor de período compartilhado e o detalhe do lançamento, com edição e exclusão. O #34 (issue #17) trouxe o Relatório (`/relatorio`), com layout de impressão. O #38 (issue #19) trouxe os comprovantes: anexar (com compressão das fotos) ao criar ou editar, ver e baixar no detalhe e o clipe nas listas (ver [Comprovantes](#comprovantes)). O #42 (issue #21) trouxe a Cantina (`/cantina` e `/cantina/:id`): cantinas, fiados, receber e perdoar, as ajudas "?" e o card de fiados do dashboard pela API, sem nenhum mock no front (ver [Cantina](#cantina-cantina)). O #47 (issue #23) trouxe a tela Minha conta (`/conta`): trocar o nome de exibição, que muda o header na hora, e a senha (ver [Minha conta](#minha-conta-conta)).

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
                    Skeleton, Modal, SegmentedControl, Pill, Breadcrumb, FileField, Avatar, Tag,
                    InfoButton e toast/ (ToastProvider, useToast, Toast)
    brand/          Logo (símbolo da UMADJO em SVG)
  config/           env.js: lê o VITE_API_URL
  features/
    auth/           tudo do login e da sessão
      api/          authApi.js: chamada a POST /auth/login
      components/   LoginForm, ProtectedRoute, PublicOnlyRoute
      context/      AuthContext e AuthProvider (estado da sessão, login, logout e updateUser)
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
    cantina/        tela Cantina: cantinas, fiados e pessoas
      api/          canteensApi.js: chamadas a /canteens, /debtors e /fiados
      context/      CanteenDialogsProvider (janelas "Nova cantina" e "Adicionar fiado", abertas também
                    pelo botão "Novo" da navegação, a cantina aberta no detalhe e o ano mostrado na
                    aba Cantinas)
      hooks/        useCanteens, useCanteen, useOpenDebtors, useDebtor (sobre useVersionedFetch),
                    useCanteenActions (ações + version), useCanteenDialogs/useCurrentCanteen/useShownCanteenYear,
                    useNewCanteenForm, useAddFiadoForm, useFiadoFieldsState, useDebtorSuggestions,
                    useConfirmAction (dois cliques), useRowFocusRestore e useFocusAfterRecovery
      utils/        canteen.js (textos das linhas, etiquetas, contagens e toasts), canteenForm.js
                    (validação, corpo da requisição e erros da API), debtorName.js (nome normalizado como
                    na API e linha de status), canteenRoutes.js (rotas, aba e botão "Novo") e helpTexts.js
                    (textos das ajudas); funções puras
      pages/        CanteenPage (abas) e CanteenDetailPage
      components/   CanteensTab, FiadosTab, CanteenTabs, CanteenFiadosList, FiadoFields, NewCanteenModal,
                    AddFiadoModal, DebtorModal, ValuesSplit, CanteenIcon
    account/        tela Minha conta: nome de exibição e senha
      api/          accountApi.js: PATCH /users/me e PUT /users/me/password
      hooks/        useProfileForm e usePasswordForm (estado, validação, envio, foco e guarda contra envio
                    repetido)
      schemas/      profileSchema (Zod: nome normalizado com os limites da API)
      utils/        displayName.js (nome normalizado como na API, comparação e toast), password.js (regras,
                    erros dos campos e se pode enviar) e accountErrors.js (erros da API → campos); funções puras
      pages/        AccountPage
      components/   ProfileCard, PasswordCard e PasswordRules
    dashboard/      tela inicial da área logada
      hooks/        useDashboardData: busca o resumo do mês, o do período do Fechamento, os últimos lançamentos
                    e as pessoas devendo (GET /debtors)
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
- Chamadas à API e cálculos ficam fora dos componentes: os componentes do dashboard só recebem valores prontos por props.

## Rotas

As rotas ficam em `src/app/router.jsx`:

| Rota | Guarda | Layout | Tela |
|---|---|---|---|
| `/login` | `PublicOnlyRoute` (só deslogado) | `AuthLayout` | `LoginPage` |
| `/` | `ProtectedRoute` (só logado) | `AppLayout` | `DashboardPage` |
| `/extrato` | `ProtectedRoute` | `AppLayout` | `StatementPage` (ver [Extrato](#extrato-extrato)) |
| `/tabelas` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Tabelas" |
| `/cantina` | `ProtectedRoute` | `AppLayout` | `CanteenPage`, aba Cantinas; com `?aba=fiados`, aba Fiados (ver [Cantina](#cantina-cantina)) |
| `/cantina/:id` | `ProtectedRoute` | `AppLayout` | `CanteenDetailPage` (detalhe de uma cantina) |
| `/relatorio` | `ProtectedRoute` | `AppLayout` | `ReportPage` (ver [Relatório](#relatório-relatorio)) |
| `/conta` | `ProtectedRoute` | `AppLayout` | `AccountPage` (ver [Minha conta](#minha-conta-conta)) |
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
| `updateUser(user)` | Troca o `user` da sessão no estado e no `localStorage`, mantendo o token. Só age se ainda houver sessão salva e ela for do usuário recebido (mesmo `id`): uma resposta que chegue depois do logout não recria a sessão. O estado da aba só muda se também for desse usuário (ver o caso de duas contas em [Limitações conhecidas](#limitações-conhecidas)). Usado pela tela [Minha conta](#minha-conta-conta) |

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

O `AppLayout` (`src/layouts/AppLayout.jsx`) envolve todas as rotas logadas. Ele monta os providers da área logada, nesta ordem: `ToastProvider` → `TransactionsProvider` → `PeriodProvider` → `TransactionFormProvider` → `TransactionDetailsProvider` → `CanteenDialogsProvider`. Assim, o modal de lançamento, a janela de detalhe e as janelas da Cantina, abertos em qualquer tela, atualizam a tela aberta (pelo `version`) e mostram o toast, e o detalhe consegue abrir o modal em modo edição. Ao sair, o layout é desmontado; os dados continuam no banco.

- **Header** (`AppHeader`): `Logo` e "Caixa UMADJO" à esquerda; à direita, o `UserMenu`.
- **Menu do usuário** (`UserMenu`): chip com avatar (iniciais do primeiro e do último nome do `user.name`), nome (truncado em 160px) e papel (`ADMIN` → "Administrador", `COMMON` → "Membro"). No mobile, só avatar e seta. O chip abre um menu (`role="menu"`) com nome e papel no topo e os itens **Minha conta**, **Configurações** e **Sair**. O menu fecha com clique fora, `Esc` (o foco volta ao chip), `Tab` e ao escolher um item; as setas, `Home` e `End` movem o foco entre os itens. O item da rota atual fica destacado (`aria-current="page"`).
- **Navegação principal** (`MainNav`, `<nav aria-label="Menu principal">`): Painel, Extrato, **Novo**, Tabelas, Cantina e Relatório. Os links usam `NavLink`; o ativo fica com fundo `brand` e `aria-current="page"`. O link do Relatório leva o período compartilhado (`/relatorio?de=…&ate=…`) e fica ativo em `/relatorio` com qualquer período. **Novo** é um botão contextual: o texto visível continua "Novo" (sem texto no mobile), e a ação, o `aria-label` e o `title` mudam com a rota (`newActionFor`, em `features/cantina/utils/canteenRoutes.js`):

| Rota | Ação e `aria-label` |
|---|---|
| `/cantina` na aba Cantinas (sem `aba`, ou com um `aba` desconhecido) | "Nova cantina": abre a janela [Nova cantina](#nova-cantina) |
| `/cantina/:id`, com a cantina já carregada | "Adicionar fiado": abre a janela [Adicionar fiado](#adicionar-fiado) dessa cantina |
| Qualquer outra, inclusive `/cantina?aba=fiados` e `/cantina/:id` enquanto carrega, com erro ou `404` | "Novo lançamento": abre o modal de lançamento, com Entrada pré-selecionada |

No detalhe, a cantina carregada é registrada no `CanteenDialogsProvider` (`useCurrentCanteen`) e sai dele quando a tela desmonta; é ela que a janela usa para o título e para o `POST`.

| Largura | Navegação | Rolagem |
|---|---|---|
| ≥ 900px (`desktop:`) | Coluna vertical à esquerda, card branco alinhado ao topo | A página ocupa 100vh e só o conteúdo (`<main>`) rola |
| < 900px (`max-desktop:`) | Barra fixa no rodapé, com `env(safe-area-inset-bottom)`; **Novo** vira um botão circular de 60px elevado, sem rótulo visível; Relatório some | A página rola inteira, com padding inferior para o conteúdo não ficar atrás da barra |

### Dashboard (`/`)

A `DashboardPage` (`features/dashboard`) busca os dados pelo hook `useDashboardData`, que faz as chamadas em paralelo. Os componentes recebem os valores prontos por props. Todos os valores são exibidos com `tabular-nums`, e saídas e saldos negativos usam o sinal `−` (U+2212).

| Chamada | Alimenta |
|---|---|
| `GET /transactions/summary?from=<mês atual>&to=<mês atual>` | Saldo, indicadores e gráfico (convertidos por `toDashboardSummary`, em `utils/summary.js`) e, se o período escolhido for o mês atual, o fechamento |
| `GET /transactions/summary?from=<de>&to=<até>` do [período compartilhado](#período-compartilhado) | Fechamento (`toClosing`). Só é feita quando o período não é o mês atual |
| `GET /transactions?size=5` (sem período) | Últimos lançamentos |
| `GET /debtors?status=open` | Card "Fiados da cantina" |

O mês atual vem do `currentMonth()` de `lib/date.js`, calculado no fuso `America/Sao_Paulo` (o mesmo da API, independente do fuso do navegador), e vai para a chamada no formato `AAAA-MM` (`monthKey`).

| Bloco | Regra |
|---|---|
| Saldo do caixa | `currentBalanceCents`: saldo de abertura (`/settings/cash`) + todos os lançamentos, calculado pela API |
| Indicadores do mês atual | Entradas = `period.inCents` (inclui `CANTINA`); Saídas = `period.outCents`; Cantina = `period.cantinaCents` |
| Fluxo do caixa | `weeks` do resumo: 4 semanas (dias 1–7, 8–14, 15–21 e 22 até o fim), barra de entradas e de saídas. Altura proporcional ao maior valor do mês, entre 2% e 80% da área. Semana com entradas e saídas zeradas mostra "Sem movimento". O gráfico tem `role="img"` com um `aria-label` que resume as semanas |
| Fiados da cantina | "A receber" = `summary.totalOpenCents`; "Pessoas devendo" = `summary.debtorsCount`; lista dos 3 primeiros `items` (a API já ordena por valor em aberto). Sem ninguém devendo: "Ninguém devendo na cantina.". "Ver todos" leva a `/cantina?aba=fiados` |
| Fechamento | Período compartilhado (padrão: mês atual): `period.openingBalanceCents` (saldo até o fim do mês anterior ao início), `inCents`, `outCents` e `closingBalanceCents`. A etiqueta do período (`PeriodButton`, por exemplo "Nov 2026" ou "Set 2026 – Nov 2026", com chevron) abre o [seletor de período](#seletor-de-período). Trocar o período refaz as buscas do painel; enquanto a resposta do período novo não chega, o card mostra os placeholders. "Gerar relatório" abre o [Relatório](#relatório-relatorio) com esse período |
| Últimos lançamentos | Os 5 primeiros da lista da API (data desc e, no empate, criado por último primeiro). Cada linha é um botão que abre o [detalhe do lançamento](#detalhe-do-lançamento) |

**Carregando.** Enquanto a primeira busca não volta, os cards aparecem com placeholders cinza (`Skeleton`) no lugar dos valores, das barras e das linhas dos últimos lançamentos, com a mesma altura do conteúdo real, para o layout não pular. O container dos cards fica com `aria-busy="true"`, e os placeholders só pulsam dentro dele (e só sem `prefers-reduced-motion`). O card de fiados também mostra placeholders até a resposta chegar.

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
| Com comprovante | Cartão com miniatura (imagem: `GET /attachments/{id}/content` com `responseType: 'blob'` → `URL.createObjectURL`; PDF: ícone de documento, sem baixar nada ao abrir), nome do arquivo e "Toque para ver em tela cheia". O cartão inteiro é um botão que abre o arquivo numa aba nova; ao lado, "Baixar" salva com o nome original (`<a download>` sobre o object URL, com o `fileName` do `receipt`; desde a #24 o CORS expõe o `Content-Disposition`, mas o front não precisa dele). Enquanto a miniatura carrega, um `Skeleton` no lugar dela; se o download falhar, a mensagem da API aparece abaixo do cartão, e tocar de novo tenta outra vez |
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

### Cantina (`/cantina`)

A Cantina (`features/cantina`) usa a [API da Cantina](api/canteens.md). Tem três visões: a aba **Cantinas** (`/cantina`), a aba **Fiados** (`/cantina?aba=fiados`) e o **detalhe** de uma cantina (`/cantina/:id`). As regras de negócio (Recebido, fiados, pessoa pelo nome normalizado, lançamentos gerados) estão na API; o front só mostra e chama.

**Cabeçalho.** Breadcrumb "Dashboard › Cantina" (o `h1` é "Cantina") e, no detalhe, "Dashboard › Cantina › <evento>" ("Cantina" é link; o `h1` é o nome do evento). À direita, "Nova cantina" na aba Cantinas e "Adicionar fiado" no detalhe (o mesmo que o botão "Novo" da navegação faz nessas rotas, ver [AppLayout](#applayout)). Abaixo do cabeçalho, nas duas abas, o `SegmentedControl` "Cantinas" / "Fiados (N)", com N = pessoas devendo (`summary.debtorsCount` de `GET /debtors?status=open`; só "Fiados" até a resposta chegar). Trocar de aba muda o `aba` da URL (sem `aba` = Cantinas). Um `aba` desconhecido mostra a aba Cantinas. O segmentado não aparece no detalhe.

| Parâmetro | Valores | Padrão |
|---|---|---|
| `aba` | `fiados`. Outro valor é ignorado (Cantinas) | Cantinas (sem parâmetro) |

#### Aba Cantinas

- **Resumo** "Total das cantinas em <ano>" (`summary.totalCents`, grande), com Recebido e Fiados embaixo, e um select "Ano" com o ano atual e os 2 anteriores (`canteenYears`, ano atual pelo `currentMonth()`). O ano fica só em memória: voltar do detalhe ou recarregar volta ao ano atual.
- **Lista** (`GET /canteens?year=`): cada cantina é um link para o detalhe, com ícone, evento, "16/11/2026 · R$ 245,00 recebido + R$ 14,00 fiado" (sem a parte do fiado quando os fiados em aberto são zero; `canteenLine`), etiqueta (`Tag`) e total. Etiquetas (`canteenTag`): `N fiado(s) em aberto` (âmbar, `openCount > 0`) · `Fiados resolvidos` (verde, todos pagos ou perdoados) · `Sem fiados` (cinza). No mobile, a etiqueta vai para baixo da linha de valores.
- **Vazio**: "Nenhuma cantina em <ano>."

#### Aba Fiados

- Bloco âmbar "A receber" (`summary.totalOpenCents`, com "N pessoas devendo") e bloco "Pessoas devendo", com uma linha por pessoa (`GET /debtors?status=open`, na ordem da API): avatar com iniciais, nome, "2 fiados em 2 cantinas" (`debtorLine`) e o total em aberto. Clicar abre a [janela da pessoa](#janela-da-pessoa).
- **Vazio**: "Ninguém devendo. Os fiados são anotados dentro de cada cantina."

#### Detalhe da cantina (`/cantina/:id`)

- Card "Total da cantina · 16/11/2026" com o "?" (ajuda **Como funcionam os valores**), o total grande e Recebido e Fiados embaixo.
- "Fiados desta cantina (N)", N = todos os fiados da cantina (abertos e resolvidos, na ordem da API): avatar, pessoa, o que pegou, valor e etiqueta (`fiadoTag`): `Em aberto` (âmbar) · `Pago 16/11` (verde; a data é o `resolvedAt`, em UTC, convertido para o dia em `America/Sao_Paulo` por `appDateISO` de `lib/date.js`) · `Perdoado` (cinza). Clicar abre a [janela da pessoa](#janela-da-pessoa), inclusive num fiado já pago ou perdoado.
- **Vazio**: "Ninguém pegou fiado nessa cantina."
- `404` (cantina inexistente) e `400` (`id` que não é UUID): breadcrumb "Dashboard › Cantina", `h1` "Cantina não encontrada", o texto "Essa cantina não existe ou o endereço está errado." e o botão "Voltar para a Cantina". O botão "Novo" da navegação continua "Novo lançamento".

**Carregando, recarregando e erro**, no padrão do [Extrato](#extrato-extrato): placeholders (`Skeleton`) no resumo e nas listas enquanto a primeira busca não volta, com `aria-busy`; um `Alert` com "Tentar novamente" se a busca falhar ("Não foi possível carregar as cantinas.", "Não foi possível carregar os fiados." ou "Não foi possível carregar a cantina."), e o foco vai para o `<main>` quando a nova tentativa dá certo e o foco tinha caído no `body`. Trocar o ano mostra os placeholders de novo. As buscas usam `useVersionedFetch` (`features/cantina/hooks`): refazem quando o `version` do `TransactionsProvider` muda e descartam respostas antigas.

#### Campo de fiado

`FiadoFields`, usado em [Nova cantina](#nova-cantina) e em [Adicionar fiado](#adicionar-fiado):

| Campo | Comportamento | Erro |
|---|---|---|
| Nome | Placeholder "Digite ou escolha abaixo", até 80 caracteres (`maxLength`, mesmo limite da API) | `Informe o nome de quem pegou fiado.` |
| O que pegou | Placeholder "Ex.: 2 salgados", até 80 caracteres. Vazio vira "Itens da cantina" na API | — (o `400` da API aparece no campo) |
| Valor (R$) | `inputMode="decimal"`, aceita `14`, `14,5` e `1.234,56` (`parseDecimalBR`) | `Informe o valor do fiado.` (vazio, zero ou inválido) / `O valor máximo é R$ 9.999.999,99.` |

- **Sugestões** (`useDebtorSuggestions`): `GET /debtors/suggestions?q=<nome>` 250 ms depois da última tecla (com o campo vazio, sem `q`: os 5 que mais devem). Respostas de buscas antigas são descartadas; enquanto a busca do texto novo não volta, continuam na tela as sugestões da busca anterior. Aparecem em botões com o nome e "deve R$ X" ou "sem dívida", sob o título "Quem está devendo" (campo vazio) ou "Devendo, com esse nome" (digitando). Sem sugestões, o bloco some. Com falha na busca, o bloco some e a linha de status fica vazia até a próxima busca. Escolher preenche o nome com o nome exibido da pessoa e leva o foco para "O que pegou".
- **Linha de status** (`nameStatus`, `aria-live="polite"`, sempre montada; `sr-only` quando vazia), calculada só com as sugestões do nome que está no campo (enquanto a busca do nome novo não volta, fica vazia). O nome é comparado como a API compara (`nameKey`): sem acento, em minúsculas e com espaços colapsados, inclusive NBSP e outros espaços Unicode.

| Situação | Texto |
|---|---|
| Bate com uma pessoa que deve | "<Nome> já deve R$ X. Vai somar na conta dessa pessoa." (fundo azul claro, token `info-soft`) |
| Bate com uma pessoa sem dívida | "<Nome> já está nesta lista." |
| Não bate, mas há sugestões | "Se for alguém da lista, toque no nome acima. Se não, continue: será um nome novo." |
| Não bate e não há sugestões | "Nome novo na lista de fiados." |

#### Nova cantina

Janela aberta por "Nova cantina" (cabeçalho da aba Cantinas ou botão "Novo" da navegação). Título com o "?" (ajuda **O que acontece ao salvar**).

- **Evento** (padrão "Culto de jovens", até 80 caracteres, com o foco ao abrir) e **Data** (`type="date"`, padrão hoje e `max` hoje, pelo `todayISO()`) lado a lado; **Valor total recebido (R$)** (vazio vale zero).
- **Fiados desta cantina**, com o total: a lista de rascunho (pessoa, o que pegou, valor e o botão "×" com `aria-label` "Remover fiado de <pessoa>"), o [campo de fiado](#campo-de-fiado) e o botão "Adicionar à lista" (`Enter` num campo do fiado também adiciona). Adicionar valida o fiado, limpa os campos e volta o foco ao Nome; remover leva o foco ao "×" que ficou na mesma posição, ao anterior ou, sem nenhum, ao Nome. Nada vai para a API antes de salvar.
- **Resumo**: Recebido · Fiados · **Total**.
- **Salvar** valida e mostra só o primeiro erro, nesta ordem, com foco no campo (`validateCanteen`): `Informe o nome do evento.` · `Informe a data da cantina.` (ou `A data não pode ser no futuro.`) · `Informe um valor válido, por exemplo 245,00.` ou `O valor máximo é R$ 9.999.999,99.` (valor recebido) · `Há um fiado preenchido que não foi adicionado. Toque em "Adicionar à lista" ou apague os campos.` (foco no "Adicionar à lista") · `Informe o valor recebido ou adicione pelo menos um fiado.` (no Valor total recebido).
- Depois chama `POST /canteens` com `{ name, date, receivedCents, fiados: [{ debtorName, description, amountCents }] }`. Com sucesso, o `version` sobe e aparece o toast "Cantina salva · R$ 245,00 no caixa · 2 fiados." (cada parte só quando existir; `canteenSavedMessage`). Se o ano da data salva for o mesmo do select "Ano" da aba Cantinas, a janela fecha e a lista recarrega. Se for outro, a cantina não apareceria na lista, então o front vai para `/cantina/<id>` da cantina criada (o `id` da resposta do `POST`), com o mesmo toast. A comparação é com o ano do select, não com o ano atual: com 2025 selecionado, salvar uma cantina de hoje também abre o detalhe. O ano sai do texto da data (`yearOfDate`, os 4 primeiros caracteres de `AAAA-MM-DD`, sem fuso) e a regra fica em `savedCanteenPath` (`utils/canteenRoutes.js`). A aba Cantinas informa o ano mostrado ao `CanteenDialogsProvider` (`useShownCanteenYear`), então vale para o botão "Nova cantina" e para o "Novo" da navegação. A navegação é um `push`: o "voltar" do navegador leva à aba Cantinas (no ano atual, porque o ano fica só em memória). No detalhe aberto assim, o foco vai para o `<main>` (estado `focusMain` da navegação), em vez de voltar ao botão que abriu a janela.
- **Erros da API** (`mapCanteenApiError`): `400` com `details` em `name`, `date` e `receivedCents`/`receivedOrFiados` aparecem no campo (Evento, Data, Valor total recebido); `fiados[<i>].<campo>` e `fiados[<i>]` aparecem embaixo do fiado `<i>` da lista de rascunho, ligados ao "×" dele por `aria-describedby`. O foco vai para o primeiro campo com erro (ou para o "×" do primeiro fiado com erro) quando a janela volta a ficar editável. Rede, `500` e `400` sem campo conhecido aparecem num `Alert` no topo.
- **Envios repetidos**: o `POST /canteens` não é idempotente e não há como excluir uma cantina. O salvar usa uma guarda (`useRef`) que vale antes de o botão ficar desabilitado, então um duplo clique cria uma cantina só. Durante o envio, o botão mostra "Salvando…" sem perder o foco (`keepFocusWhileLoading`), os campos ficam desabilitados e a janela não fecha (`dismissible={false}`).

#### Adicionar fiado

Janela aberta por "Adicionar fiado" (cabeçalho do detalhe ou botão "Novo" da navegação no detalhe). Título "Adicionar fiado" e, embaixo, "<Evento> · dd/mm/aaaa". O [campo de fiado](#campo-de-fiado), com foco no Nome, e Cancelar / "Salvar fiado". Salvar valida e chama `POST /canteens/{id}/fiados`; com sucesso, fecha, sobe o `version` e mostra "Fiado de R$ X anotado para <Nome>." (o nome exibido devolvido pela API). `400` aparece nos campos (`mapFiadoApiError`); `404` e falhas de rede, num `Alert`. Mesma guarda de envio repetido da Nova cantina.

#### Janela da pessoa

`DebtorModal`, aberta pela aba Fiados ou por um fiado do detalhe. Busca `GET /debtors/{id}` (refeita pelo `version`).

- **Cabeçalho**: nome com o "?" (ajuda **Recebi ou Perdoar?**) e o resumo "2 fiados em aberto em 2 cantinas"; abaixo, "Total em aberto". Contagem e total vêm dos fiados abertos na tela (`openFiadosTotals`).
- **Um cartão por fiado aberto**: "<Evento> · dd/mm/aaaa", o que pegou, valor, etiqueta "Em aberto" e os botões **Perdoar** (texto vermelho) e **Recebi** (preto). Os dois levam, só para leitor de tela, o evento e o valor do cartão.
- **Rodapé**: **Perdoar tudo** e **Receber tudo · R$ X** (empilhados no mobile).
- **Sem fiado em aberto** (a pessoa aberta por um fiado `Pago` ou `Perdoado` que não deve mais nada, ou depois de um `409`): "Nenhum fiado em aberto.", sem total e sem os botões do rodapé.
- **Dois cliques** (`useConfirmAction`): Recebi → "Confirmar" (verde); Perdoar → "Confirmar perdão" (vermelho); Receber tudo → "Confirmar R$ X" (verde); Perdoar tudo → "Confirmar perdão" (vermelho). Só um botão fica em confirmação por vez (clicar em outro troca a confirmação). Fechar a janela cancela. O segundo clique só vale depois de 500 ms do primeiro (`DOUBLE_CLICK_GUARD_MS`): um duplo clique rápido (ou `Enter` repetido) só arma a confirmação. Uma região `aria-live` (`<p className="sr-only">`, sempre montada) diz o que o segundo clique faz, por exemplo "Ative "Confirmar" para registrar que Júlia pagou R$ 10,00.".
- **Ações**: `POST /fiados/{id}/receive`, `POST /fiados/{id}/forgive`, `POST /debtors/{id}/receive-all` e `POST /debtors/{id}/forgive-all`. Durante a ação, o botão mostra "Recebendo…" ou "Perdoando…" sem perder o foco, os outros ficam desabilitados, a janela não fecha e uma segunda ação é ignorada. Com sucesso, o `version` sobe (Cantina, Dashboard e Extrato recarregam, porque o saldo muda) e aparece o toast "R$ X recebido de <Nome>." (`success`) ou "Fiado de <Nome> perdoado (R$ X)." (`neutral`). O cartão resolvido sai da tela na hora e o foco vai para o cartão que ficou na mesma posição. A janela fecha quando a pessoa não deve mais nada (receber tudo, perdoar tudo ou o último cartão).
- **Erros**: a mensagem da API aparece num `Alert` no topo. Com `409` ("Este fiado já foi resolvido.", por exemplo resolvido em outra aba) ou `404`, a tela também sobe o `version`, para a janela e a tela de trás buscarem de novo e não mostrarem um fiado que não existe mais.
- **Foco**: ao fechar, volta para a linha que abriu a janela; se essa linha sumiu (a pessoa saiu da aba Fiados), vai para a linha que ficou na mesma posição ou para o `<main>` (`useRowFocusRestore`).
- **Carregando e erro**: o título usa o nome da linha clicada até a resposta chegar, e dois cartões com placeholders (`aria-busy`) ocupam a lista. Se a busca falhar, aparece "Não foi possível carregar os fiados." com "Tentar novamente"; com `404` (pessoa inexistente), a mensagem da API, sem botão. Se uma recarga pelo `version` falhar, os cartões já carregados continuam abaixo do alerta.

#### Ajudas "?"

`InfoButton` (`components/ui`): botão "?" (`aria-label` "Ajuda: <título>") que abre uma janela pequena (`Modal` com `size="sm"`, sem o "×") com título, parágrafos e o botão "Entendi", que recebe o foco. `Esc` e clique fora fecham. Por cima de outra janela, o `Esc` fecha só a de cima e o foco volta ao "?". Os textos ficam em `features/cantina/utils/helpTexts.js`:

| Ajuda | Onde | Texto |
|---|---|---|
| Como funcionam os valores | Card do detalhe | "Recebido é o dinheiro da cantina somado aos fiados que já foram pagos." · "Quando um fiado é pago, o valor soma no Recebido e ele fica marcado como Pago. Quando é perdoado, nada entra no caixa." · "O Total é o Recebido mais os Fiados que ainda estão em aberto." |
| O que acontece ao salvar | Título da Nova cantina | "O valor recebido entra no caixa na hora, como uma entrada da Cantina." · "Os fiados ficam anotados e só entram no caixa quando forem pagos." |
| Recebi ou Perdoar? | Título da janela da pessoa | "Recebi: a pessoa pagou. O valor entra no caixa como entrada e o fiado sai da lista." · "Perdoar: a dívida foi perdoada. O fiado sai da lista e nada é lançado no caixa." |

### Detalhe do lançamento

O `TransactionDetailsProvider` expõe `openTransactionDetails(transaction)` pelo hook `useTransactionDetails()`. A janela (`TransactionDetailsModal`, sobre o `Modal`) abre ao clicar num lançamento do Extrato ou nos "Últimos lançamentos" do dashboard, com os dados da linha clicada (sem nova chamada à API). Ela fecha sozinha se a rota mudar.

- **Cabeçalho**: ícone do tipo, descrição (`h2`, título da janela) e "Entrada · 15/11/2026" (ou "Saída", "Cantina").
- **Valor**: linha "Valor" com o valor grande, com sinal e cor.
- **Comprovante**: miniatura, "tela cheia" e "Baixar"; "Arquivado no backup …"; ou "Sem comprovante anexado." com "Anexar comprovante" (ver [Comprovante no detalhe](#comprovante-no-detalhe)). A janela guarda o lançamento devolvido pela API depois de anexar, e é ele que vai para o "Editar".
- **`origin` `MANUAL`**: botões **Excluir** e **Editar** (empilhados no mobile).
- **`origin` `CANTINA` ou `FIADO`**: o texto "Este valor veio da Cantina. Para mudar, edite pela tela Cantina." e o botão "Abrir cantina", que fecha a janela e leva a `/cantina/<canteenId>` quando o lançamento tem `canteenId`, senão a `/cantina` (`transactionCanteenLink`). O `FIADO` de um "receber tudo" com mais de um fiado vem com `canteenId: null` ([API: cantinas](api/canteens.md#canteenid-nos-lançamentos)) e cai em `/cantina`. Sem Editar e sem Excluir.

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

### Minha conta (`/conta`)

A `AccountPage` (`features/account`) abre pelo item "Minha conta" do menu do usuário, que fica destacado nessa rota. Breadcrumb "Dashboard › Minha conta" e dois cards, Perfil e Alterar senha: lado a lado a partir de 900px, empilhados abaixo disso. O contrato da API está em [API: usuário logado](api/users.md).

Ao chegar pelo menu do usuário, o foco vai para o `<main>`: o menu navega com `focusMain` no estado da navegação, como o salvar da Nova cantina faz com o detalhe.

**Card Perfil** (`ProfileCard` + `useProfileForm`):

- Avatar grande (`Avatar size="lg"`, 64px) com as iniciais, o nome (`h2`) e "Administrador · <e-mail>" ou "Membro · <e-mail>". Nome e e-mail longos quebram em qualquer ponto (`wrap-anywhere`), sem rolagem horizontal.
- Campo **Nome de exibição** (`maxLength=40`, `autoComplete="name"`), com a dica "Aparece no topo do app.".
- **Salvar nome** fica desabilitado enquanto o nome digitado, normalizado, for igual ao da sessão. A normalização é a da API (`UserNameNormalizer`): tabs, quebras de linha e espaços Unicode (inclusive o NBSP) viram um espaço só, e as pontas são aparadas (`normalizeDisplayName`, em `utils/displayName.js`).
- Ao salvar, o `profileSchema` (Zod) valida o nome normalizado com os limites da API, contando unidades UTF-16 como o `@Size` (um emoji conta 2): menos de 2 dá `O nome precisa ter pelo menos 2 letras.` e mais de 40 dá `O nome pode ter no máximo 40 caracteres.` (só com um nome antigo mais longo, porque o campo corta em 40). O erro aparece no campo, com foco nele, e nada é enviado. O `min`/`max` de string do Zod 4 conta code points, por isso o schema usa `refine` com `length`.
- Depois, `PATCH /users/me` com o nome normalizado. Com sucesso, `updateUser` recebe o usuário devolvido ([Sessão](#sessão)): o header muda na hora e continua certo depois de recarregar. O campo passa a mostrar o nome devolvido, o botão volta a ficar desabilitado e aparece o toast "Nome atualizado para <nome>.". Se o foco estava no botão, ele vai para o campo.
- Erros: `400` com `details` em `name` aparece no campo, com foco nele. Rede, `500` e `400` sem campo conhecido aparecem num `Alert` no card, sem apagar o que foi digitado. Digitar limpa o erro e o alerta.

**Card Alterar senha** (`PasswordCard` + `usePasswordForm`):

- Título e o botão de texto **Mostrar**/**Ocultar** (nome acessível "Mostrar senhas"/"Ocultar senhas", com `aria-pressed`), que alterna os três campos juntos entre `password` e `text`.
- Campos **Senha atual** (`autoComplete="current-password"`), **Nova senha** e **Confirmar nova senha** (os dois com `new-password`). Um campo `username` oculto (`hidden`) com o e-mail ajuda o gerenciador de senhas a saber de qual conta é a senha. Nenhuma senha é aparada.
- Abaixo da nova senha fica a lista de regras (`PasswordRules`, ligada ao campo por `aria-describedby`), atualizada a cada tecla: `✓` verde quando a regra é cumprida, `•` cinza quando não, com "(cumprida)" ou "(pendente)" só para leitores de tela. As regras são as da API (`utils/password.js`):

| Regra | Cumprida quando |
|---|---|
| Pelo menos 8 caracteres | A nova senha tem 8 code points ou mais (um emoji simples conta 1) |
| Letras e números | Tem pelo menos uma letra Unicode (`\p{L}`: acentuadas contam, emoji não) e um dígito (`\p{Nd}`) |
| Diferente da senha atual | A nova senha não está vazia e é diferente da atual, caractere por caractere |

- O limite de 72 bytes da API não entra na lista. Se a API recusar, a mensagem dela aparece no campo Nova senha.
- `As senhas não são iguais.` aparece na confirmação assim que ela, preenchida, fica diferente da nova senha (inclusive enquanto ainda é o começo dela, ver [Limitações conhecidas](#limitações-conhecidas)), e é reavaliada quando qualquer das duas muda. Com a confirmação vazia, a mensagem não aparece.
- **Alterar senha** fica desabilitado até a senha atual estar preenchida (como o `@NotBlank` da API: só espaços não contam), as três regras serem cumpridas e a confirmação ser igual à nova. Como o navegador não faz o envio implícito com o botão de envio desabilitado, o `Enter` num dos campos é tratado pelo formulário (`onKeyDown`). Com algo faltando, nada é enviado e aparecem, conforme o caso, `Informe a senha atual.`, `A nova senha não atende aos requisitos.` e `Confirme a nova senha.`, com foco no primeiro campo com erro. Essas mensagens acompanham a digitação e somem quando o campo fica certo.
- Depois, `PUT /users/me/password` com `{ currentPassword, newPassword }`. Com sucesso (`204`), os campos são limpos e voltam a ficar ocultos, aparece o toast "Senha alterada com sucesso." e o usuário continua logado (o token atual continua valendo, ver [API: usuário logado](api/users.md#limitações-conhecidas)). Se o foco estava no botão, ele vai para Senha atual.
- Erros: `400` com `details` em `currentPassword` (`Senha atual incorreta.`, que não desloga) ou em `newPassword` aparece no campo, com foco no primeiro. Rede, `500` e `400` sem campo conhecido aparecem num `Alert` no card, com os campos preservados. Mudar um campo limpa o erro da API daquele campo e o alerta.

**Envios repetidos**: os dois cards usam uma guarda (`useRef`) que vale antes de o botão mudar, então um duplo clique faz uma requisição só. Durante o envio, o botão mostra "Salvando…" ou "Alterando…" sem perder o foco (`keepFocusWhileLoading`), e os campos ficam `readOnly`: continuam focáveis, mas não mudam até a resposta.

As chamadas ficam em `features/account/api/accountApi.js`: `updateProfile({ name })` (`PATCH /users/me`) e `changePassword({ currentPassword, newPassword })` (`PUT /users/me/password`). Os `details` do `400` viram erros de campo em `mapAccountApiError` (`utils/accountErrors.js`, sobre o `mapApiError` dos lançamentos).

### Limitações conhecidas

Apontadas no code review e no QA do #12 e aceitas para o merge:

- O campo Valor não tem máximo no front. Acima de R$ 9.999.999,99 a API recusa e a mensagem dela aparece no campo (exceto para valores gigantes, ver abaixo); valores altos dentro do limite ainda podem estourar o card do saldo.
- Ao escolher "Configurações" no menu do usuário, o menu fecha e a rota muda, mas o foco não vai para a tela nova e fica no `body`. Desde o #47, "Minha conta" leva o foco ao `<main>`: o menu passa `focusMain` no estado da navegação para os dois itens, mas só a `AccountPage` usa.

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

Do #42 (issue #21, Cantina), registradas no PR:

- **Sugestões limitadas a 5.** A API devolve no máximo 5 pessoas cujo nome normalizado contém o texto, as que mais devem primeiro (no empate, pelo nome normalizado), sem pôr o nome exato na frente. Com mais de 5 nomes que contêm o texto, quem tem exatamente o nome digitado fica de fora sempre que pelo menos 5 dos outros vêm antes nessa ordem (por exemplo, quem não deve nada fica atrás de todos que devem). Aí a linha de status diz "Se for alguém da lista, toque no nome acima. Se não, continue: será um nome novo.", mas ao salvar a API soma o fiado na pessoa que já existe (a comparação é pelo nome normalizado). No teste, com "Ana x" devendo R$ 1,00 e cinco "Ana x…" devendo mais, digitar "Ana x" mostrou essa linha. "Nome novo na lista de fiados." nunca sai errada: só aparece sem nenhuma sugestão, e então ninguém tem esse nome. Corrigir pede uma busca exata na API.
- **Linha de status vazia enquanto a busca do nome não volta** (250 ms mais a resposta), para não mostrar o status do nome anterior.
- **"Abrir cantina" do receber tudo com vários fiados vai para `/cantina`**, porque o lançamento vem com `canteenId: null` mesmo quando todos os fiados são da mesma cantina (decisão da #20).
- **Não há edição nem exclusão de cantina ou de fiado, nem "Desfazer" no receber e no perdoar**: a API não tem essas operações. Por isso os toasts da Cantina não têm "Desfazer", e o salvar e as ações têm guarda contra envio repetido.
- **Confirmação em dois cliques com espera de 500 ms**: um segundo clique antes disso é ignorado, para um duplo clique rápido não confirmar. Quem confirma muito rápido de propósito precisa clicar de novo.
- **O toast do "Perdoar tudo" usa o texto da issue no singular** ("Fiado de Pedro perdoado (R$ 19,00).") mesmo com vários fiados.
- **O ano da aba Cantinas fica só em memória** e o select oferece só o ano atual e os 2 anteriores. Cantinas mais antigas não aparecem na lista (o link direto `/cantina/:id` continua funcionando). Para quem salva uma cantina fora do ano mostrado não achar que ela sumiu, o salvar abre o detalhe dela (ver [Nova cantina](#nova-cantina)); depois disso, ela só é achada de novo pelo Extrato ("Abrir cantina") ou pelo link.
- **O card de fiados do dashboard é buscado junto com o resto do painel** (o `GET /debtors?status=open` está no mesmo `Promise.all` do `useDashboardData`): se só ele falhar, o painel inteiro mostra "Não foi possível carregar o painel.", como já acontece com os últimos lançamentos. Na primeira carga, todos os cards, inclusive o saldo e os indicadores, ficam com os placeholders até um "Tentar novamente" dar certo; numa recarga, os valores antigos ficam abaixo do alerta.
- **Na aba Cantinas, uma falha do `GET /debtors?status=open` não aparece**: ele só alimenta o número do segmentado, que fica "Fiados", sem a contagem e sem alerta. O alerta "Não foi possível carregar os fiados." só aparece ao abrir a aba Fiados.
- **"Receber tudo" e "Perdoar tudo" resolvem o que estiver em aberto no banco na hora do pedido**, não só os cartões da janela: os `POST /debtors/{id}/receive-all` e `forgive-all` não levam a lista nem o total que a tela mostrou. Se outro fiado for anotado para a pessoa (em outra aba ou outro aparelho) depois de a janela carregar, "Confirmar R$ X" lança um valor maior que X. O toast usa o valor devolvido pela API (`amountCents`), então mostra o valor certo.
- **Nome com caractere nulo (`U+0000`) e nome só com acentos soltos** são limitações conhecidas da API ([API: cantinas](api/canteens.md#limitações-conhecidas)); o front não trata: o primeiro responde `500` e a mensagem aparece no `Alert` da janela, o segundo é aceito.
- **No detalhe, enquanto a cantina carrega (ou com erro), o botão "Novo" da navegação é "Novo lançamento"**: ele só vira "Adicionar fiado" quando a cantina chegou, porque a janela precisa do nome e da data. O texto visível ("Novo") não muda.
- Não verificado: leitor de tela real (foram conferidos os nomes, as regiões `aria-live` e o foco pelo DOM no Chrome), Safari e Firefox, celular real (o teste usou o Chrome em 375 px com toque emulado) e o `Pago dd/mm` perto da meia-noite contra a API (a conversão de fuso foi conferida com instantes fixos nas funções puras).

Do #47 (issue #23, Minha conta), registradas no PR, no code review e no QA:

- **O nome só se atualiza na sessão deste navegador.** O front não busca `GET /users/me`: o usuário do header é o salvo no login e só muda pelo `updateUser`. Um nome trocado em outro aparelho só aparece aqui depois de sair e entrar de novo; em outra aba do mesmo navegador, ao recarregar.
- **O token continua valendo depois da troca de senha**, nesta e em outras sessões, até expirar (limitação da API, ver [API: usuário logado](api/users.md#limitações-conhecidas)). A senha atual também não tem limite de tentativas (issue #45).
- **O botão Mostrar/Ocultar muda o texto e também tem `aria-pressed`**, como pede a issue: um leitor de tela anuncia, por exemplo, "Ocultar senhas, botão de alternância, pressionado".
- **Duplo clique logo depois de um erro geral:** depois de um erro sem campo (rede, `500`), o `Alert` fica acima dos campos. No envio seguinte ele sai, o botão sobe e o segundo clique do duplo clique pode cair no card. Continua sendo uma requisição só, mas, quando ela dá certo, o foco termina no `<main>` (ancestral focável mais próximo), e não no campo (Nome de exibição ou Senha atual). Vale para os dois cards e só com mouse; nada do que foi digitado se perde. Sem alerta, o foco vai para o campo, como descrito acima.
- **`As senhas não são iguais.` aparece já no primeiro caractere da confirmação.** O `passwordFieldErrors` (`utils/password.js`) compara a confirmação inteira com a nova senha a cada tecla, sem esperar o envio nem olhar se ela ainda é o começo da nova. Digitando a confirmação certa, a mensagem aparece na primeira tecla e só some na última; como o erro do `TextField` tem `role="alert"`, um leitor de tela pode anunciá-la enquanto a pessoa ainda digita certo. O botão não muda: ele já exige a confirmação igual.
- **Duas contas no mesmo navegador.** Toda chamada usa o token salvo no `localStorage` no momento do envio ([Cliente HTTP](#cliente-http)), e não o da sessão que a aba mostra. Com uma aba parada em Minha conta da conta A e outra aba entrando com a conta B, "Salvar nome" na primeira aba renomeia a conta B. O `updateUser` grava o nome novo na sessão salva, que é de B; o header da aba A continua com o nome de A (o estado dela é de A), e o nome novo aparece ao recarregar, quando a aba passa a ser da conta B. A troca de senha na aba A também vale para B: a senha atual é conferida contra a de B. Se a outra aba só saiu, sem entrar de novo, a chamada vai sem token, a API responde `401` `Token inválido, expirado ou ausente`, a mensagem aparece no `Alert` do card e a aba continua em `/conta` até recarregar (sem sessão salva, o `401` não chama o `logout`); a sessão não volta. É o comportamento do cliente HTTP e da sessão sem sincronização entre abas ([Sessão](#sessão)), não algo da tela.
- **Nome que começa com emoji gera iniciais quebradas.** O `initials()` (`lib/format.js`) pega a primeira unidade UTF-16 do primeiro e do último nome, e um emoji ocupa duas: sobra meio emoji, que o navegador mostra como o caractere de substituição (`U+FFFD`) no avatar do card Perfil e do menu do usuário. Acontece com qualquer nome cujo primeiro ou último pedaço comece com um caractere fora do plano básico (`U+10000` em diante, como a maioria dos emojis): um nome só com um emoji, ou "Ana" seguido de um emoji. A API aceita esses nomes ([API: usuário logado](api/users.md#limitações-conhecidas)), e desde o #47 dá para digitá-los na tela. A mesma função monta os avatares dos fiados (Cantina e dashboard), então o mesmo vale para nomes de pessoas.
- `Informe a senha atual.` e `Confirme a nova senha.` só aparecem depois de um `Enter` com o formulário incompleto (a issue só define a mensagem da nova senha). A primeira é a mesma da API.
- Não verificado: leitor de tela real, Safari e Firefox, celular real (o teste usou o Chrome em 375 px com toque emulado) e gerenciador de senhas de verdade (o campo `username` oculto e os `autoComplete` foram conferidos só no DOM).

## Dados da área logada

Os lançamentos vêm da API desde o #30 e a Cantina desde o #42 (issue #21). Não há mais dados mock no front ([ADR 0009](adr/0009-telas-buscam-os-proprios-dados-pela-versao.md), [ADR 0013](adr/0013-cantina-recarrega-pela-versao-dos-lancamentos.md)).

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
| `version` | Número que sobe a cada lançamento criado, editado ou excluído pelo front (inclusive pelos "Desfazer") e a cada ação da Cantina |
| `refresh()` | Sobe o `version` sem chamar a API. Usado pelas ações da Cantina (`useCanteenActions`) e para recarregar as telas depois de um `409` ao receber ou perdoar |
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

### Cantina pela API

`features/cantina/api/canteensApi.js` usa o mesmo `http` dos lançamentos. O contrato está em [API: cantinas](api/canteens.md).

| Função | Chamada |
|---|---|
| `listCanteens(year)` | `GET /canteens?year=` |
| `getCanteen(id)` | `GET /canteens/{id}` |
| `createCanteen(data)` | `POST /canteens` com `{ name, date, receivedCents, fiados }` |
| `addFiado(canteenId, data)` | `POST /canteens/{id}/fiados` com `{ debtorName, description, amountCents }` |
| `listOpenDebtors()` | `GET /debtors?status=open` (aba Fiados, contagem do segmentado e card do dashboard) |
| `suggestDebtors(q)` | `GET /debtors/suggestions?q=` |
| `getDebtor(id)` | `GET /debtors/{id}` |
| `receiveFiado(id)` / `forgiveFiado(id)` | `POST /fiados/{id}/receive` / `forgive` |
| `receiveAll(debtorId)` / `forgiveAll(debtorId)` | `POST /debtors/{id}/receive-all` / `forgive-all` |

As ações passam por `useCanteenActions`, que chama a API e, com sucesso, o `refresh()` do `TransactionsProvider`: o mesmo `version` dos lançamentos sobe, e a Cantina, o Dashboard e o Extrato (e o Relatório) buscam de novo, porque receber muda o saldo e qualquer ação muda os fiados ([ADR 0013](adr/0013-cantina-recarrega-pela-versao-dos-lancamentos.md)). As telas da Cantina buscam com `useVersionedFetch(key, load)`, que guarda o resultado por chave, refaz a busca quando o `version` muda e descarta respostas antigas.

## Componentes de UI

Além dos componentes do login, `components/ui` tem:

| Componente | Uso |
|---|---|
| `Button` | Ganhou `size` (`sm`, `md`, `lg`) e `as` (por exemplo, `as={Link}` para um link com cara de botão). O padrão continua o do login. Variantes: `primary`, `secondary`, `success` (fundo verde, "Confirmar" do Recebi), `danger` (fundo vermelho, "Confirmar exclusão") e `dangerOutline` (fundo branco e texto vermelho, "Excluir"). Com `loading`, o botão fica `disabled`, o que tira o foco dele; com `keepFocusWhileLoading`, ele usa `aria-disabled` no lugar, continua focável e ignora cliques (usado no "Tentar novamente" do dashboard) |
| `TextField` | Ganhou `size` (`md`, `lg`), `inputClassName` e `describedBy` (ids somados ao `aria-describedby`, como a lista de regras da nova senha) |
| `Modal` | Diálogo genérico: `role="dialog"`, `aria-modal`, `aria-labelledby` no título. Opcionalmente, `icon` (à esquerda do título), `subtitle` (linha abaixo do título), `titleAction` (elemento ao lado do título, fora do `h2`, como o "?" das ajudas), `size` (`md`, padrão, ou `sm`: janela pequena centralizada também no mobile, usada pelas ajudas) e `closeButton={false}` (sem o "×"). Fecha com `Esc` (escutado no `document` enquanto aberto, só pelo modal do topo e ignorando teclas já tratadas com `preventDefault`), clique no overlay (só se o clique começou nele, para arrastar e selecionar texto não fechar) e botão "×" (`aria-label="Fechar"`). Com `dismissible={false}`, ignora o `Esc` e o clique no overlay e desabilita o "×" (o modal "Novo lançamento" usa isso durante o envio). Ao abrir, foca o elemento com `data-autofocus` (ou o primeiro focável); prende o `Tab`, trava o scroll do body e devolve o foco a quem abriu. Desktop: card de até 440px. Mobile: bottom sheet de até 92vh com rodapé de botões fixo |
| `SegmentedControl` | Seletor de opções em pílula (`aria-pressed`), com `tone` por opção |
| `Pill` | Botão em pílula com `aria-pressed`; pressionado, fica preto (`bg-brand`). Usado nos atalhos do seletor de período e nos filtros de tipo do Extrato. No mobile, tem no mínimo 44px de altura |
| `Breadcrumb` | Trilha de navegação: recebe `items` (`{ label, to }`, os níveis acima, como links dentro de `<nav aria-label="Você está em">`) e, como `children`, o nível atual (o `h1` da tela). No mobile, só o último link aparece |
| `FileField` | Área tracejada que abre o seletor de arquivo. Recebe `fileName` (o que mostrar), `onSelect(file)`, `onRemove()`, `replaceable` (mostra "Trocar" ao lado de "Remover"), `preparing`/`preparingLabel` (spinner no lugar da área, com `aria-disabled`, sem perder o foco), `disabled` e `error`. Ao escolher ou remover, o foco vai para o controle que aparece no lugar (o de "preparando", depois "Trocar"/"Remover", ou a área de escolha) |
| `Avatar` | Círculo com iniciais (`sm` 24px, `md` 36px, `lg` 64px, usado na tela Minha conta) |
| `Tag` | Etiqueta em pílula, sem interação, com `tone`: `owed` (âmbar), `success` (verde) e `neutral` (cinza). Usada nas etiquetas da Cantina |
| `InfoButton` | Botão "?" que abre a janela de ajuda (`title`, `paragraphs`, "Entendi"). Ver [Ajudas "?"](#ajudas-) |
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
| Cores do dashboard | `success-soft` (ícone de entrada), `out-soft` (ícone de saída), `chart-out` (barra de saída), `cantina` e `cantina-soft` (ícone "C"), `owed` e `owed-soft` (bloco "A receber" e etiquetas "em aberto"), `info` e `info-soft` (linha "já deve" do campo de fiado) | `bg-success-soft`, `bg-chart-out`, `text-owed` |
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

Ficaram fora do escopo do #5, do #12, do #30, do #32, do #34 (issue #17), do #38 (issue #19), do #42 (issue #21) e do #47 (issue #23) e não existem no front hoje:

- "Esqueci minha senha".
- Cadastro pela tela. Os usuários são cadastrados pelo admin em `POST /auth/register` ([API: autenticação](api/auth.md#post-authregister)).
- Telas de Tabelas e Configurações (hoje são a `ComingSoonPage`).
- Trocar o e-mail ou o papel pela tela (a API também não tem) e buscar o perfil de novo (`GET /users/me`) ao abrir o app.
- Editar ou excluir uma cantina ou um fiado, desfazer um recebimento ou um perdão e renomear uma pessoa (a API também não tem).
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
- [API: cantinas](api/canteens.md)
- [API: erros](api/errors.md)
- [Índice da documentação](README.md)
