# Front

O front (`apps/web`) é uma aplicação React 19 + Vite em JavaScript (JSX). Hoje ele tem a tela de login, integrada com `POST /auth/login` (#5), e a área logada com layout próprio, dashboard e modal "Novo lançamento" (#12). Os dados da área logada ainda são mock em memória: nada do que é lançado ali vai para a API nem fica salvo (ver [Dados mockados](#dados-mockados)).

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
                    Modal, SegmentedControl, FileField, Avatar e toast/ (ToastProvider, useToast, Toast)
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
      mocks/        transactions.js: lançamentos de exemplo do mês atual e dos 12 meses anteriores
      context/      TransactionsProvider (lista em memória) e NewTransactionProvider (modal)
      hooks/        useTransactions, useNewTransaction, useTransactionForm
      utils/        summary.js: saldo, totais do mês, semanas do gráfico e fechamento (funções puras)
      schemas/      transactionSchema (Zod)
      components/   NewTransactionModal, TransactionIcon
    cantina/        fiados da cantina
      mocks/        fiados.js
      hooks/        useFiados
      utils/        fiadosSummary.js: total em aberto, pessoas e maiores devedores (função pura)
    dashboard/      tela inicial da área logada
      pages/        DashboardPage
      components/   BalanceCard, StatCards, CashFlowChart, FiadosCard, ClosingCard, RecentTransactions
  layouts/          AuthLayout (card das telas de autenticação) e AppLayout (área logada)
    app/            AppHeader, UserMenu e MainNav, usados pelo AppLayout
  lib/              infraestrutura sem regra de negócio: http.js (cliente HTTP), storage.js (localStorage),
                    format.js (moeda, data, iniciais, meses) e date.js (datas locais em YYYY-MM-DD)
  pages/            telas fora de uma feature (ComingSoonPage)
  styles/           index.css: Tailwind e tokens visuais
```

- `features/<feature>/` reúne tudo de uma funcionalidade: chamadas à API, componentes, contexto, hooks, páginas, schemas e utilitários.
- `components/ui` só tem componentes genéricos, sem regra de negócio, que recebem tudo por props.
- `lib/` concentra o acesso à API e ao `localStorage`. As features usam essas funções em vez de chamar `fetch` ou `localStorage` direto.
- Mocks e cálculos ficam fora dos componentes: os componentes do dashboard só recebem valores prontos por props.

## Rotas

As rotas ficam em `src/app/router.jsx`:

| Rota | Guarda | Layout | Tela |
|---|---|---|---|
| `/login` | `PublicOnlyRoute` (só deslogado) | `AuthLayout` | `LoginPage` |
| `/` | `ProtectedRoute` (só logado) | `AppLayout` | `DashboardPage` |
| `/extrato` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Extrato" |
| `/tabelas` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Tabelas" |
| `/cantina` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Cantina" |
| `/relatorio` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Relatório" |
| `/conta` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Minha conta" |
| `/configuracoes` | `ProtectedRoute` | `AppLayout` | `ComingSoonPage` "Configurações" |
| qualquer outra | nenhuma | nenhum | redireciona para `/` |

A `ComingSoonPage` recebe o `title` por prop e mostra o título e o texto "Em construção". As telas reais dessas rotas ficam para issues futuras.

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

`src/lib/http.js` exporta a função `http(path, { method, body, auth })`, usada pelas chamadas das features (por exemplo, `features/auth/api/authApi.js`).

- Monta a URL com o `API_URL` (ver [Configuração](#configuração)) e envia e recebe JSON.
- Com `auth: true` (padrão), envia `Authorization: Bearer <token>` quando há sessão. O login usa `auth: false`.
- Devolve o corpo da resposta já convertido de JSON, ou `null` se o corpo não for JSON.
- Em erro, lança um `ApiError` com `message`, `status` e `details`, lidos do formato padrão de erro da API ([API: erros](api/errors.md)):

| Situação | `message` | `status` |
|---|---|---|
| Falha de rede (API fora do ar, CORS) | `Não foi possível conectar ao servidor` | `0` |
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

O `AppLayout` (`src/layouts/AppLayout.jsx`) envolve todas as rotas logadas. Ele monta os providers da área logada, nesta ordem: `ToastProvider` → `TransactionsProvider` → `NewTransactionProvider`. Assim, o modal "Novo lançamento" aberto em qualquer tela atualiza o dashboard e mostra o toast. Ao sair, o layout é desmontado e os dados voltam aos mocks no próximo login.

- **Header** (`AppHeader`): `Logo` e "Caixa UMADJO" à esquerda; à direita, o `UserMenu`.
- **Menu do usuário** (`UserMenu`): chip com avatar (iniciais do primeiro e do último nome do `user.name`), nome (truncado em 160px) e papel (`ADMIN` → "Administrador", `COMMON` → "Membro"). No mobile, só avatar e seta. O chip abre um menu (`role="menu"`) com nome e papel no topo e os itens **Minha conta**, **Configurações** e **Sair**. O menu fecha com clique fora, `Esc` (o foco volta ao chip), `Tab` e ao escolher um item; as setas, `Home` e `End` movem o foco entre os itens. O item da rota atual fica destacado (`aria-current="page"`).
- **Navegação principal** (`MainNav`, `<nav aria-label="Menu principal">`): Painel, Extrato, **Novo**, Tabelas, Cantina e Relatório. Os links usam `NavLink`; o ativo fica com fundo `brand` e `aria-current="page"`. **Novo** é um botão (`aria-label="Novo lançamento"`) que abre o modal em qualquer rota, com Entrada pré-selecionada.

| Largura | Navegação | Rolagem |
|---|---|---|
| ≥ 900px (`desktop:`) | Coluna vertical à esquerda, card branco alinhado ao topo | A página ocupa 100vh e só o conteúdo (`<main>`) rola |
| < 900px (`max-desktop:`) | Barra fixa no rodapé, com `env(safe-area-inset-bottom)`; **Novo** vira um botão circular de 60px elevado, sem rótulo visível; Relatório some | A página rola inteira, com padding inferior para o conteúdo não ficar atrás da barra |

### Dashboard (`/`)

A `DashboardPage` (`features/dashboard`) lê os lançamentos do `useTransactions()` e os fiados do `useFiados()`, calcula tudo com as funções de `utils/summary.js` e `utils/fiadosSummary.js` e passa os valores prontos para os componentes. Todos os valores são exibidos com `tabular-nums`, e saídas e saldos negativos usam o sinal `−` (U+2212).

| Bloco | Regra |
|---|---|
| Saldo do caixa | Saldo inicial (R$ 350,00) + Σ(`IN` + `CANTINA`) − Σ`OUT`, sobre todos os lançamentos |
| Indicadores do mês atual | Entradas = Σ(`IN` + `CANTINA`) do mês; Saídas = Σ`OUT` do mês; Cantina = Σ`CANTINA` do mês |
| Fluxo do caixa | 4 semanas do mês atual (dias 1–7, 8–14, 15–21 e 22 até o fim), barra de entradas (`IN` + `CANTINA`) e de saídas (`OUT`). Altura proporcional ao maior valor do mês, entre 2% e 80% da área. Semana sem lançamento mostra "Sem movimento". O gráfico tem `role="img"` com um `aria-label` que resume as semanas |
| Fiados da cantina | "A receber" = Σ dos fiados `OPEN`; "Pessoas devendo" = pessoas distintas com fiado `OPEN`; lista dos 3 maiores devedores |
| Fechamento | Mês atual, fixo: saldo inicial (acumulado até o fim do mês anterior), entradas, saídas e saldo final |
| Últimos lançamentos | Os 5 mais recentes (data desc; no empate, o lançado por último primeiro). Ainda não são clicáveis |

No mobile, a coluna "Caixa do departamento" (saldo e últimos lançamentos) vem primeiro. Os indicadores ficam em 2 colunas, com Cantina ocupando a linha inteira, abaixo de 900px e também no desktop quando a coluna tem menos de 600px de largura útil (container query); nos outros casos, 3 colunas.

### Modal "Novo lançamento"

O `NewTransactionProvider` guarda se o modal está aberto e expõe `openNewTransaction()` pelo hook `useNewTransaction()`. O `NewTransactionModal` só é montado enquanto está aberto, então cada abertura começa com o formulário limpo. A lógica do formulário fica no hook `useTransactionForm` (React Hook Form + `transactionSchema`).

| Campo | Comportamento | Mensagem de erro |
|---|---|---|
| Tipo | `SegmentedControl` Entrada / Saída. Padrão: Entrada. O modal não lança `CANTINA`: esse tipo só aparece nos mocks | — |
| Valor (R$) | `inputMode="decimal"`, aceita `25`, `25,5` e `1.234,56` (`parseDecimalBR`) | `Informe um valor maior que zero, por exemplo 25,00.` |
| Descrição | Espaços nas pontas são removidos | `Informe a descrição do lançamento.` |
| Data | `type="date"`, padrão hoje, `max` = hoje. Data depois de hoje é recusada (comparação de strings `YYYY-MM-DD` com o `todayISO()` no momento da validação) | `Informe a data do lançamento.` / `A data não pode ser depois de hoje.` |
| Comprovante | Opcional, PDF, JPG ou PNG (`FileField`, com `accept`). Sem o atributo `capture`, para o celular oferecer câmera, fotos e arquivos em vez de abrir direto a câmera. O arquivo não é enviado: só registra `hasReceipt: true` | `Envie um arquivo PDF, JPG ou PNG.` |

- Ao abrir, o foco vai para o campo Valor. Os erros aparecem embaixo de cada campo, e o foco vai para o primeiro campo com erro.
- O botão principal muda de texto: "Registrar entrada" ou "Registrar saída".
- Ao salvar, chama `addTransaction`, fecha o modal e mostra o toast "Entrada de R$ 25,00 registrada." (ou "Saída de ..."), com o botão "Desfazer". O "Desfazer" chama `removeTransaction(id)` e troca o toast por "Lançamento desfeito.".

### Limitações conhecidas

Apontadas no code review e no QA do #12 e aceitas para o merge:

- Do dia 1 ao 6 do mês, um lançamento novo com data de hoje pode não aparecer em "Últimos lançamentos": os mocks do mês atual com data futura ocupam as 5 vagas da lista (ver [Dados mockados](#dados-mockados)). Saldo, indicadores, gráfico e fechamento atualizam normalmente. Com a API real isso não acontece, porque o formulário recusa data futura.
- O campo Valor não tem máximo. Valores muito altos (por exemplo, `999.999.999,99`) estouram o card do saldo.
- Ao escolher "Minha conta" ou "Configurações" no menu do usuário, o menu fecha e a rota muda, mas o foco não vai para a tela nova e fica no `body`.
- Recarregar a página ou sair e entrar de novo descarta o que foi lançado e volta aos mocks.

## Dados mockados

A API já tem os endpoints de lançamentos e do saldo de abertura (#28, [API: lançamentos](api/transactions.md)), mas o front ainda não os usa; os de cantina ainda não existem. O front não faz nenhuma chamada para esses dados. Os lançamentos e os fiados são gerados em memória quando o `AppLayout` monta: o que o usuário lança fica só no estado do React, e recarregar a página, ou sair e entrar de novo, volta aos mocks. Todos os valores do dashboard (saldo, indicadores, gráfico, fiados, fechamento e últimos lançamentos) vêm desses mocks somados ao que foi lançado na sessão.

| Arquivo | Conteúdo |
|---|---|
| `features/transactions/mocks/transactions.js` | `INITIAL_BALANCE_CENTS` (R$ 350,00) e `createMockTransactions(today)`: 7 lançamentos no mês atual, com um `CANTINA`, e 5 ou 6 por mês nos 12 meses anteriores (meses calculados a partir de `today`, com valores que variam um pouco de mês a mês) |
| `features/cantina/mocks/fiados.js` | `createMockFiados(today)`: fiados em aberto de Pedro Henrique (R$ 14,00 e R$ 5,00), Júlia Ramos (R$ 10,00) e Gabriel Lima (R$ 9,00), e um fiado `PAID` (Ana Clara Souza, R$ 25,00), que o dashboard ignora. As datas das cantinas são o dia 1 do mês atual e o dia 20 do mês anterior |

Os lançamentos do mês atual usam dias fixos (2, 4, 7, 10, 13, 17 e 20), para o gráfico ter movimento nas semanas 1 a 3 e a semana 4 ficar vazia em qualquer dia do mês, exercitando o "Sem movimento". Por isso o mock pode ter lançamentos com data futura, que entram no saldo, no fechamento e nos "Últimos lançamentos" (no começo do mês, eles podem ocupar a lista inteira; ver [Limitações conhecidas](#limitações-conhecidas)). O formulário continua recusando datas depois de hoje: essa regra vale só para o que o usuário lança. Os ids dos mocks seguem `mock-AAAA-MM-n`, e os dos lançamentos da sessão, `local-n`.

Modelo dos dados, com valores sempre em **centavos inteiros** (a conversão para reais só acontece na exibição):

```js
{ id, date: 'YYYY-MM-DD', description, type: 'IN' | 'OUT' | 'CANTINA', amountCents, hasReceipt }
{ id, person, cantinaName, cantinaDate, description, amountCents, status: 'OPEN' | 'PAID' | 'FORGIVEN' }
```

O `TransactionsProvider` expõe, pelo `useTransactions()`:

| Campo | Descrição |
|---|---|
| `transactions` | Lista de lançamentos |
| `initialBalanceCents` | Saldo inicial do caixa |
| `addTransaction(data)` | Adiciona um lançamento e devolve o `id` gerado |
| `removeTransaction(id)` | Remove um lançamento (usado pelo "Desfazer") |

**Integração com a API:** trocar só a camada de dados. O `TransactionsProvider` e o `useFiados` passam a buscar e gravar pela API (com funções em `features/<feature>/api`, como no login), mantendo a mesma interface. Os componentes, os cálculos de `utils/` e o formulário não mudam.

## Componentes de UI

Além dos componentes do login, `components/ui` tem:

| Componente | Uso |
|---|---|
| `Button` | Ganhou `size` (`sm`, `md`, `lg`) e `as` (por exemplo, `as={Link}` para um link com cara de botão). O padrão continua o do login |
| `TextField` | Ganhou `size` (`md`, `lg`) e `inputClassName` |
| `Modal` | Diálogo genérico: `role="dialog"`, `aria-modal`, `aria-labelledby` no título. Fecha com `Esc` (escutado no `document` enquanto aberto, só pelo modal do topo e ignorando teclas já tratadas com `preventDefault`), clique no overlay (só se o clique começou nele, para arrastar e selecionar texto não fechar) e botão "×" (`aria-label="Fechar"`). Ao abrir, foca o elemento com `data-autofocus` (ou o primeiro focável); prende o `Tab`, trava o scroll do body e devolve o foco a quem abriu. Desktop: card de até 440px. Mobile: bottom sheet de até 92vh com rodapé de botões fixo |
| `SegmentedControl` | Seletor de opções em pílula (`aria-pressed`), com `tone` por opção |
| `FileField` | Área tracejada que abre o seletor de arquivo; com arquivo, mostra o nome e o botão "Remover". Ao escolher ou remover, o foco vai para o controle que aparece no lugar ("Remover" ou a área de escolha) |
| `Avatar` | Círculo com iniciais (`sm` 24px, `md` 36px) |

### Toast

O `ToastProvider` (`components/ui/toast`) fica no `AppLayout` e expõe `useToast().show({ message, variant, action })`:

- `variant`: `success` (fundo `success`) ou `neutral` (fundo `brand`). `action` é opcional: `{ label, onClick }`.
- Mostra um toast por vez. Um `show` novo substitui o atual.
- Some sozinho depois de 4s, ou 7s quando tem ação. Com o mouse ou o foco em cima, o tempo pausa; quando os dois saem, ele some em 3s.
- Se o foco está no toast quando ele some ou é substituído (por exemplo, "Desfazer" ou "×"), o foco volta ao elemento que estava focado antes de entrar no toast ou, sem ele, ao `<main>` (que tem `tabIndex={-1}`). Nunca fica no `body`.
- Fica no canto inferior direito no desktop e ocupa a largura, acima da barra de navegação, no mobile. Fica abaixo da camada do modal, para não cobrir o formulário.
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

Use os tokens em vez de cores e medidas soltas: cor nova vira token novo. Os tokens usados pelo login não mudam. O mesmo arquivo define o estilo base do `body` e o contorno de foco (`:focus-visible`) de botões, campos e links.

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

Ficaram fora do escopo do #5 e do #12 e não existem no front hoje:

- "Esqueci minha senha".
- Cadastro pela tela. Os usuários são cadastrados pelo admin em `POST /auth/register` ([API: autenticação](api/auth.md#post-authregister)).
- Integração dos lançamentos e dos fiados com a API, upload real do comprovante e persistência: os dados são mock em memória ([Dados mockados](#dados-mockados)).
- Telas de Extrato, Tabelas, Cantina, Relatório, Configurações e Minha conta (hoje são a `ComingSoonPage`).
- Detalhe, edição e exclusão de lançamento, e seletor de período do card "Fechamento".
- Tema escuro.
- Testes automatizados. A verificação do front é o lint e o build ([Testes e CI](testing-and-ci.md#web)).

## Veja também

- [Arquitetura](architecture.md#front)
- [Configuração](configuration.md)
- [API: autenticação](api/auth.md)
- [API: erros](api/errors.md)
- [Índice da documentação](README.md)
