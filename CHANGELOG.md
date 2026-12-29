# Changelog

Todas as mudanças relevantes do projeto ficam registradas aqui.

O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/). O projeto ainda não tem versões publicadas; por isso, tudo fica em `[Unreleased]`, com o número do PR de cada item.

## [Unreleased]

### Added

- Comprovantes dos lançamentos: `PUT /transactions/{id}/receipt` (multipart, campo `file`; envia ou substitui, em lançamento de qualquer `origin`), `DELETE /transactions/{id}/receipt` e `GET /attachments/{id}/content` (streaming, com `Content-Type`, `Content-Length` e `Content-Disposition` `inline` ou, com `?download=true`, `attachment`, nome em UTF-8). Até 5 MB, só PDF, JPEG e PNG, conferidos pela assinatura do arquivo e não pela extensão. O lançamento (inclusive na lista) ganha `receipt` (`id`, `fileName`, `contentType`, `sizeBytes`, `archivedIn`) ou `null`, e `DELETE /transactions/{id}` apaga também o comprovante. (#PR_NUMBER)
- Storage de anexos em `infra/storage`: interface `AttachmentStorage` com `LocalAttachmentStorage` (disco, padrão) e `S3AttachmentStorage` (qualquer provedor compatível com S3, pelo AWS SDK for Java v2 com versão pelo BOM, sem SDK do Supabase), escolhidos por `STORAGE_TYPE`. Com `s3`, a API não sobe se faltar alguma `STORAGE_S3_*` ou se o `HeadBucket` falhar (bucket inexistente, credencial errada, endpoint fora). O arquivo é gravado antes da linha no banco e apagado se a transação não confirmar; arquivos substituídos ou removidos só saem do storage depois do commit, com aviso no log se falhar. ADR 0011. (#PR_NUMBER)
- Variáveis opcionais `STORAGE_TYPE`, `STORAGE_PATH` e `STORAGE_S3_*` (endpoint, região, bucket, chaves e path-style), comentadas no `.env.example`; CI e smoke continuam sem variável nova. `spring.servlet.multipart` limitado a 5 MB por arquivo e 6 MB por requisição. (#PR_NUMBER)
- Migration `V4`: tabela `attachments` (chave relativa no storage, nome original, tipo detectado, tamanho, `archived_in`) e coluna `transactions.receipt_id` (FK, `UNIQUE`). (#PR_NUMBER)
- Erros novos: `400 Dados inválidos` com `details` em `file` (`Selecione um arquivo.` / `Envie um arquivo PDF, JPG ou PNG.`), `413 Arquivo muito grande: o máximo é 5 MB.` (inclusive o `MaxUploadSizeExceededException`), `404 Comprovante não encontrado`, `404 Arquivo do comprovante não encontrado.`, `410 Comprovante arquivado no backup <arquivo>.`, `400 Requisição inválida` para multipart malformado e `500` genérico para falhas do storage. (#PR_NUMBER)
- Docker: a API roda com `STORAGE_PATH=/data/uploads` e o volume `uploads-data`, e a imagem cria esse diretório com dono `app`; os comprovantes sobrevivem a `down.sh` + `up.sh`. `apps/api/data/` no `.gitignore`. (#PR_NUMBER)
- Documentação: `docs/api/attachments.md`, seção "Armazenamento de anexos" em `docs/configuration.md` (variáveis, tabela de provedores, passo a passo do Supabase, volume do Docker e como limpá-lo), `attachments` e `V4` em `docs/database.md`, `infra/storage` e `domain/attachment` em `docs/architecture.md` e `CLAUDE.md`, mensagens novas em `docs/api/errors.md`, testes novos em `docs/testing-and-ci.md` e ADR 0011 (anexos via protocolo S3, com implementação local para dev). (#PR_NUMBER)

- Tela Relatório (`/relatorio?de=&ate=`): breadcrumb "Dashboard › Relatório · <período>", "Alterar período" e "Imprimir / PDF" (`window.print()`), indicadores (saldo inicial, entradas, saídas e saldo final), mês a mês com uma linha por mês do período (inclusive meses zerados; cartões no mobile) e todos os lançamentos do período (`GET /transactions` com `size=200`, página a página até acabar), com totais de entradas e saídas no rodapé. O período segue o `PeriodProvider` e fica na URL, como no Extrato (hook `usePeriodSearchParams`, agora usado pelos dois). "Gerar relatório" no Extrato e no Fechamento do dashboard e o item "Relatório" da navegação abrem a tela com o período atual. (#34)
- Layout de impressão: `@media print` esconde header, navegação, toasts, modais e botões, tira a altura fixa e a rolagem interna da área logada, repete o cabeçalho das tabelas a cada página, não quebra linhas ao meio e mostra só na impressão o título "Relatório do caixa · <período por extenso>" e "Gerado em dd/mm/aaaa". (#34)
- `PeriodButton` aceita `label` (texto no lugar da etiqueta do período). (#34)

- Tela Extrato (`/extrato`): breadcrumb "Dashboard › Extrato", botões de período, "Gerar relatório" e "Novo lançamento", faixa de totais do período (`GET /transactions/summary`), busca por descrição ou valor com espera de 300 ms (`q`), filtros Todos · Entradas · Saídas · Cantina (`type`), lista paginada com "Carregar mais" (50 por página), estados vazio, carregando e erro no padrão do dashboard. Período, tipo e busca ficam na URL (`?de=&ate=&tipo=&busca=`). (#32)
- Período compartilhado (`PeriodProvider`, padrão mês atual) e seletor de período em janela, com atalhos, selects De/Até, texto ao vivo e validação; o card Fechamento do dashboard ganhou a etiqueta clicável e passa a mostrar o período escolhido. ADR 0010. (#32)
- Detalhe do lançamento em janela, aberto pelo Extrato e pelos "Últimos lançamentos" do dashboard (agora clicáveis): lançamentos `MANUAL` podem ser excluídos (dois cliques) e editados (modal em modo edição, `PUT`), com toasts "Lançamento excluído." e "Lançamento atualizado." e "Desfazer"; os de origem `CANTINA`/`FIADO` só mostram o aviso e "Abrir cantina". Erros da API, como o `409`, aparecem num alerta na janela. (#32)
- Componentes `Pill` e `Breadcrumb`, variantes `danger` e `dangerOutline` no `Button` e `icon`/`subtitle` no `Modal`. (#32)
- Dashboard e modal "Novo lançamento" integrados com a API de lançamentos: `features/transactions/api/transactionsApi.js` (`listTransactions`, `getTransaction`, `createTransaction`, `updateTransaction`, `deleteTransaction` e `getSummary`); o dashboard usa `GET /transactions/summary` do mês atual (saldo, indicadores, gráfico e fechamento) e `GET /transactions?size=5` (últimos lançamentos), com placeholders cinza enquanto carrega e um alerta "Não foi possível carregar o painel." com "Tentar novamente" em caso de erro. O modal salva com `POST /transactions` ("Salvando…" com spinner), mostra os erros `400` da API nos campos e os demais num alerta, e o "Desfazer" chama `DELETE /transactions/{id}`. ADR 0009. (#30)
- Componente `Skeleton`, `action` no `Alert`, variante `error` no toast ("Não foi possível desfazer."), `keepFocusWhileLoading` no `Button` e `dismissible` no `Modal`. (#30)
- O modal "Novo lançamento" não fecha durante o envio (`Esc`, overlay, "×" e "Cancelar"), e o "Tentar novamente" do dashboard mantém o alerta e o foco durante a nova tentativa e leva o foco ao `<main>` quando dá certo. (#30)
- API de lançamentos: `POST`, `GET`, `PUT` e `DELETE` de `/transactions` (qualquer usuário logado; só lançamentos `MANUAL` podem ser editados ou excluídos, os de `origin` `CANTINA`/`FIADO` respondem `409`), lista paginada com filtro de período, tipo e busca sem acento e por valor em formato brasileiro, e `GET /transactions/summary` com saldo atual, período, saldo mês a mês (inclusive meses vazios) e semanas, somados no banco. Valores em centavos inteiros e datas no fuso `America/Sao_Paulo` por um bean `Clock` (ADR 0008). (#28)
- Saldo de abertura do caixa: `GET /settings/cash` para qualquer usuário logado e `PUT /settings/cash` só para `ADMIN`. (#28)
- Migration `V3`: tabelas `transactions` e `cash_settings` (linha única já inserida). (#28)
- Erros novos no formato `{ message, details, code }`: período inválido (`400`), `Lançamento não encontrado` (`404`), lançamento da Cantina não editável (`409`) e `400 Dados inválidos` com `details` para parâmetro de query/path inválido e `page`/`size` fora do limite. (#28)
- Documentação da API de lançamentos em `docs/api/transactions.md`, mensagens novas em `docs/api/errors.md`, tabelas novas em `docs/database.md` e ADRs 0007 (controllers no domínio) e 0008 (centavos e fuso de São Paulo). (#28)
- Área logada do front com dados mockados: `AppLayout` (header com menu do usuário e botão "Sair", navegação lateral no desktop e inferior no mobile), dashboard em `/` (saldo, indicadores do mês, gráfico semanal, fiados da cantina, fechamento e últimos lançamentos), modal "Novo lançamento" com validação e toast com "Desfazer", e páginas "Em construção" para Extrato, Tabelas, Cantina, Relatório, Minha conta e Configurações. Lançamentos e fiados são mock em memória, sem chamada à API nem persistência (recarregar volta aos mocks); os do mês atual ficam em dias fixos e podem ter data futura. O modal recusa data depois de hoje e o comprovante não usa `capture`, para o celular oferecer câmera, fotos e arquivos. A `HomePage` provisória foi removida. (#12)
- Componentes de UI `Modal`, `SegmentedControl`, `FileField`, `Avatar` e toast (`ToastProvider` + `useToast`), utilitários `lib/format.js` e `lib/date.js`, e tokens novos no `@theme` (cores do dashboard, `radius-panel`, sombras, breakpoint `desktop` de 900px e animação do toast). (#12)
- Proteção da `main` no GitHub: o merge exige os 4 jobs da CI (API, Web, Scripts e Smoke test), sem review obrigatório e sem valer para administradores. Configurada depois do merge do #9.
- Maven wrapper versionado em `apps/api` (`mvnw` e `mvnw.cmd`, Maven 3.10.0), para compilar e testar a API sem Maven instalado. (#9)
- Licença MIT (`LICENSE` na raiz) e metadados do `pom.xml` da API preenchidos (nome, descrição, URL, licença e SCM). (#9)
- Tela de login do front (`apps/web`) integrada com `POST /auth/login`: validação com React Hook Form + Zod (mesmas mensagens da API), erros `400` no campo correspondente e `401`/falha de rede num alerta, botão para mostrar e ocultar a senha. (#5)
- Sessão do front (token + usuário) no `localStorage`: token expirado é descartado ao abrir o app e um `401` em chamada autenticada desloga o usuário. (#5)
- Rotas do front com React Router: `/login` só para deslogado e `/` protegida, com volta à rota original depois do login. Tela `Home` provisória. (#5)
- Base do front: Tailwind CSS 4 com os tokens visuais em `src/styles/index.css`, `lucide-react`, componentes reutilizáveis em `components/ui`, cliente HTTP em `lib/http.js` e endereço da API em `VITE_API_URL` (padrão `http://localhost:8080`). (#5)
- Documentação do front em `docs/frontend.md`. (#8)
- Documentação em `docs/`: primeiros passos, configuração, arquitetura, referência da API, banco de dados, testes e CI, guia de contribuição e ADRs. Este CHANGELOG.
- CI no GitHub Actions (`.github/workflows/ci.yml`), rodando em todo PR, em push na `main` e manualmente, com 4 jobs em paralelo: API (`mvn verify`), Web (lint + build), Scripts (`shellcheck`) e Smoke test em Docker. (#4)
- Smoke test que sobe banco, API e front com `./scripts/up.sh` e confere o health da API e a resposta do front. Ele falha se o `.env.example` tiver variável sem valor que não foi preenchida na CI. (#4)
- Docker Compose em `infra/`: Postgres 17 com volume persistente (`docker-compose.yml`) e API e front em containers (`docker-compose.app.yml`). (#3)
- Dockerfiles multi-stage: API com JRE 21 rodando sem root e front servido por nginx com fallback de rotas. (#3)
- Endpoint público `GET /actuator/health`, sem detalhes, usado pelos healthchecks. (#3)
- Scripts de desenvolvimento em `scripts/`: `up.sh`, `down.sh`, `db-up.sh`, `db-down.sh`, `db-purge.sh`, `logs.sh`, `status.sh`, `db-psql.sh`, `db-create-admin.sh` e `clean.sh`, documentados em `scripts/README.md`. (#3)
- `README.md` na raiz, `.env.example` com `POSTGRES_DB` e `POSTGRES_PORT` e `.gitattributes` normalizando quebras de linha (`.sh` sempre LF). (#3)
- Entidade `User` com roles `ADMIN` e `COMMON`, e migrations `V1` (tabela `users`) e `V2` (coluna `role`). (#1)
- `POST /auth/login`, público, que devolve um JWT HS256 válido por 15 dias junto com os dados do usuário. (#1)
- `POST /auth/register`, restrito a `ADMIN`, com `role` opcional (padrão `COMMON`). (#1)
- Filtro JWT stateless: usuário desativado perde o acesso na hora, mesmo com token válido. CORS configurável pelo `.env`. (#1)
- Validação de senha de 6 caracteres a 72 bytes, com a anotação `@MaxBytes`. (#1)
- Respostas de erro padronizadas em `{ message, details, code }`, inclusive os 401/403 do Spring Security e os 404/405/415. (#1)
- Testes unitários e `@WebMvcTest` da autenticação, sem dependência de banco. (#1)
- Workflow do Claude Code (`.github/workflows/claude.yml`), acionado por menção ao `@claude` em issues e PRs. (#2)

### Changed

- `db-purge.sh` passa a apagar também o volume `uploads-data` (os comprovantes), porque `docker compose down --volumes` remove todos os volumes do projeto; `scripts/README.md` atualizado. (#PR_NUMBER)

- Documentação revisada depois do #34: em `docs/frontend.md`, limitação conhecida apontada no code review e no QA (depois de uma recarga com erro, o "Imprimir / PDF" continua habilitado e o PDF sai com os dados antigos, sem o alerta), o tamanho do PDF de um período longo no QA e os navegadores realmente conferidos na impressão (Chromium e WebKit emulado, não o Edge); `CLAUDE.md` passa a citar o Relatório no período compartilhado e na URL. (#35)
- Documentação revisada depois do #32: em `docs/frontend.md`, limitações conhecidas apontadas no code review e no QA (o campo de busca do Extrato não acompanha a URL, e por isso o menu "Extrato" zera o tipo mas mantém a busca; busca sem limite de tamanho; atalhos do seletor marcados juntos quando dão o mesmo período), a regra completa dos atalhos coincidentes e o número do PR (#32 no lugar da issue #16); `docs/architecture.md` passa a citar o Extrato e o detalhe do lançamento. (#33)
- O modal "Novo lançamento" vira o modal de lançamento, com modo edição: `NewTransactionProvider`/`useNewTransaction`/`NewTransactionModal` passam a ser `TransactionFormProvider`/`useTransactionFormModal`/`TransactionFormModal`, e o `TransactionsProvider` ganhou `update`. Documentação atualizada em `docs/frontend.md` (Extrato e parâmetros da URL, período compartilhado, seletor, detalhe e limitações conhecidas), `docs/architecture.md`, `README.md`, `CLAUDE.md` e no índice de `docs/`. (#32)
- O `TransactionsProvider` deixa de guardar a lista de lançamentos: expõe `create`, `remove` e um contador `version`, e cada tela refaz a própria busca quando ele muda. Os cálculos de saldo, totais, semanas e fechamento saem do front (vêm do resumo da API). (#30)
- A data futura no modal passa a mostrar a mesma mensagem da API: "A data não pode ser no futuro.". (#30)
- "Hoje" e o mês atual do front (`lib/date.js`) passam a ser calculados no fuso `America/Sao_Paulo`, o mesmo da API, em vez do fuso do navegador. `toISODate` e `daysInMonth`, sem uso, saíram. (#30)
- Documentação atualizada no #30: `docs/frontend.md` (camada de API, recarga pelo `version`, carregando e erro do dashboard, o que ainda é mock), `CLAUDE.md`, `README.md`, `docs/architecture.md`, `docs/getting-started.md`, e ADR 0006 marcado como substituído pelo ADR 0009 para os lançamentos. (#30)
- Documentação revisada depois do #30: em `docs/frontend.md`, limitações conhecidas apontadas no QA (pulo de layout no celular com menos de 5 lançamentos, foco no `body` depois de "Registrar", mensagem imprecisa para valor gigante, resumo e lista falhando juntos), o mês atual em `AAAA-MM` pelo `monthKey` e quando os placeholders voltam a pulsar; índice de `docs/` sem dizer que o dashboard usa mocks. (#31)
- Controllers de domínio passam a ficar em `domain/<entidade>/controller`; o `AuthController` continua em `infra/authentication/controller` (ADR 0007). Convenção registrada em `CLAUDE.md`, `docs/architecture.md` e `docs/contributing.md`. (#28)
- O Jackson recusa número fracionado em campo inteiro (`spring.jackson.deserialization.accept-float-as-int: false`): `amountCents: 10.5` responde `400` em vez de virar `10`. (#28)
- README, `docs/architecture.md`, `docs/frontend.md` e `docs/getting-started.md` passam a dizer que a API de lançamentos existe, mas o front ainda não a usa. (#28)
- Documentação atualizada depois do #28: limitações conhecidas da API de lançamentos em `docs/api/transactions.md` (`500` em página muito alta, com caractere nulo e com data fora do intervalo do PostgreSQL; espaços Unicode como o NBSP não colapsados nem recusados; número em texto aceito nos campos numéricos; resumo sem retrato único do banco), seção de fuso horário em `docs/configuration.md`, aviso de que as consultas do resumo e os filtros da lista não rodam em nenhum teste automatizado (o smoke test não as executa) em `docs/testing-and-ci.md`, schema sem validação pelo Hibernate em `docs/database.md`, link da API de lançamentos no `README.md`, e item duplicado removido do CHANGELOG (o `400` para parâmetro inválido entrou junto com a API, não como correção). (#29)
- Documentação atualizada depois do #12: dados do dashboard explicitados como mock e não persistidos em `README.md`, `docs/architecture.md`, `docs/getting-started.md` e `CLAUDE.md`; em `docs/frontend.md`, descrição dos mocks (dias fixos do mês atual, fiado pago, ids), comprovante sem `capture`, `Tab` fechando o menu do usuário, overlay do modal e limitações conhecidas da área logada; ADR 0006 (dados mock no front até existir a API). (#13)
- Documentação atualizada depois do #9: `./mvnw` como alternativa ao `mvn` nos comandos, limite da senha em bytes com a mensagem exata em `docs/api/auth.md`, link da licença no índice de `docs/` e proteção da `main` em `docs/contributing.md`. (#10)
- Em caso de falha, o `scripts/up.sh` sugere `./scripts/logs.sh api` em vez de `docker logs caixa-umadjo-api`; comentário do `infra/docker-compose.yml` explica o uso sozinho e combinado com o `docker-compose.app.yml`. (#9)
- Front reorganizado por responsabilidade em `app/`, `features/`, `components/`, `layouts/`, `lib/`, `config/`, `pages/` e `styles/`. (#5)
- `README.md` reduzido a resumo e quickstart, com o detalhe movido para `docs/`. `apps/web/README.md` passa a apontar para `docs/`.

### Fixed

- Mensagem de senha longa no cadastro falava em 72 caracteres, mas o limite é em bytes; agora diz "máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)". (#9)
- Cadastros simultâneos com o mesmo e-mail retornam `409` em vez de `500`. (#1)

### Removed

- Mock de lançamentos do front (`features/transactions/mocks/transactions.js`) e o saldo inicial fixo de R$ 350,00: o saldo vem do `currentBalanceCents` da API. (#30)
- Campo "Comprovante" do modal "Novo lançamento", oculto até a issue de comprovantes no front; o modal não envia `hasReceipt`. (#30)
- Template inicial do Vite no front (`App.jsx`, `App.css`, `index.css`, `assets/`, `public/icons.svg`); o favicon passa a ser o símbolo da UMADJO. (#5)
- Review automático do Claude em todo PR; o Claude só roda quando é mencionado. (#2)
