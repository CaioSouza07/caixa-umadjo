# Front

O front (`apps/web`) é uma aplicação React 19 + Vite em JavaScript (JSX). Hoje ele tem a tela de login, integrada com `POST /auth/login`, e uma tela `Home` provisória para o usuário logado (#5).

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
    ui/             componentes reutilizáveis: Button, TextField, PasswordField, Alert, Spinner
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
      utils/        token.js: leitura do exp do JWT
  layouts/          AuthLayout: card centralizado das telas de autenticação
  lib/              infraestrutura sem regra de negócio: http.js (cliente HTTP) e storage.js (localStorage)
  pages/            telas fora de uma feature (HomePage)
  styles/           index.css: Tailwind e tokens visuais
```

- `features/<feature>/` reúne tudo de uma funcionalidade: chamadas à API, componentes, contexto, hooks, páginas, schemas e utilitários.
- `components/ui` só tem componentes genéricos, sem regra de negócio, que recebem tudo por props.
- `lib/` concentra o acesso à API e ao `localStorage`. As features usam essas funções em vez de chamar `fetch` ou `localStorage` direto.

## Rotas

As rotas ficam em `src/app/router.jsx`:

| Rota | Guarda | Layout | Tela |
|---|---|---|---|
| `/login` | `PublicOnlyRoute` (só deslogado) | `AuthLayout` | `LoginPage` |
| `/` | `ProtectedRoute` (só logado) | nenhum | `HomePage` |
| qualquer outra | nenhuma | nenhum | redireciona para `/` |

- Deslogado, qualquer rota protegida leva para `/login`. O `ProtectedRoute` guarda a rota original em `state.from`.
- Depois do login, o `PublicOnlyRoute` leva para a rota guardada em `state.from` ou, sem ela, para `/`.
- Logado, abrir `/login` redireciona para `/`.
- Uma rota inexistente vai para `/` e, sem sessão, de lá para `/login`.

Rotas que exigem login entram como filhas do `ProtectedRoute` em `router.jsx`.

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
- O `logout()` existe no contexto, mas nenhuma tela o chama ainda.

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

## Estilo

O Tailwind é importado em `src/styles/index.css`, que também define os tokens visuais no `@theme`:

| Grupo | Tokens | Exemplo de classe |
|---|---|---|
| Fonte | `--font-sans` (Inter) | `font-sans` |
| Cores | `page`, `frame`, `card`, `ink`, `ink-muted`, `ink-disabled`, `brand`, `on-brand`, `line`, `field`, `focus`, `danger`, `danger-soft`, `success`, `disabled`, `chip` | `bg-brand`, `text-ink-muted`, `border-danger` |
| Raios | `--radius-field` (14px), `--radius-card` (28px) | `rounded-field`, `rounded-card` |
| Sombra | `--shadow-overlay` | `shadow-overlay` |

Use os tokens em vez de cores e medidas soltas. O mesmo arquivo define o estilo base do `body` e o contorno de foco (`:focus-visible`) de botões, campos e links.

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

Ficaram fora do escopo do #5 e não existem no front hoje:

- "Esqueci minha senha".
- Cadastro pela tela. Os usuários são cadastrados pelo admin em `POST /auth/register` ([API: autenticação](api/auth.md#post-authregister)).
- Botão de sair.
- Testes automatizados. A verificação do front é o lint e o build ([Testes e CI](testing-and-ci.md#web)).

## Veja também

- [Arquitetura](architecture.md#front)
- [Configuração](configuration.md)
- [API: autenticação](api/auth.md)
- [API: erros](api/errors.md)
- [Índice da documentação](README.md)
