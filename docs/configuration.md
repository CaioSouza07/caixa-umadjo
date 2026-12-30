# Configuração

Toda a configuração vem do `.env` na raiz do repositório, criado a partir do `.env.example`.

## Como a API lê o `.env`

O `application.yaml` importa `../../.env` como arquivo de propriedades (`optional:file:../../.env[.properties]`). Por isso o `mvn spring-boot:run` (ou `./mvnw spring-boot:run`) precisa ser executado dentro de `apps/api`. Variáveis de ambiente do sistema têm precedência sobre o arquivo, e é assim que o compose sobrescreve valores no modo Docker.

Os testes (`mvn test`) não usam o `.env`.

## Variáveis

| Variável | Usada por | Descrição |
|---|---|---|
| `DATASOURCE_URL` | API | URL JDBC do banco. Padrão: `jdbc:postgresql://localhost:5432/umadjo_caixa` |
| `DATASOURCE_USERNAME` | API, Postgres | Usuário do banco. O container do Postgres é criado com ele |
| `DATASOURCE_PASSWORD` | API, Postgres | Senha do banco |
| `SECURITY_TOKEN_JWT_API` | API | Segredo HMAC para assinar e validar os tokens JWT. Gere com `openssl rand -base64 48` |
| `SECURITY_CORS_ORIGINS` | API | Origens liberadas no CORS, separadas por vírgula. Padrão: `http://localhost:5173` |
| `POSTGRES_DB` | Postgres, scripts | Nome do banco criado no container. Padrão: `umadjo_caixa` |
| `POSTGRES_PORT` | Postgres, scripts | Porta do banco na máquina. Padrão: `5432` |
| `STORAGE_TYPE` | API | Onde ficam os comprovantes: `local` (padrão) ou `s3`. Opcional, comentada no `.env.example` ([Armazenamento de anexos](#armazenamento-de-anexos)) |
| `STORAGE_PATH` | API | Diretório dos arquivos com `STORAGE_TYPE=local`. Padrão: `./data/uploads`, relativo a `apps/api`. Opcional |
| `STORAGE_S3_*` | API | Endpoint, região, bucket, chaves e path-style do provedor S3. Obrigatórias só com `STORAGE_TYPE=s3` |

`POSTGRES_PORT` e `POSTGRES_DB` não são lidos pela API, que usa só o `DATASOURCE_URL`. Para trocar a porta ou o nome do banco, altere os dois lugares:

```bash
POSTGRES_PORT=5433
DATASOURCE_URL=jdbc:postgresql://localhost:5433/umadjo_caixa
```

No modo Docker isso não é necessário, porque o compose monta a URL interna sozinho (ver abaixo).

## Modo Docker

O `infra/docker-compose.app.yml` lê o mesmo `.env`, mas ajusta alguns valores para dentro da rede do Docker:

| O quê | Valor no container | Por quê |
|---|---|---|
| `DATASOURCE_URL` | `jdbc:postgresql://postgres:5432/${POSTGRES_DB}` | A API acessa o banco pelo nome do serviço, não por `localhost` |
| `SECURITY_CORS_ORIGINS` | o valor do `.env` + `,http://localhost:3000` | Libera o front servido pelo nginx na porta 3000 |
| `VITE_API_URL` (build do front) | `http://localhost:8080` | Endereço da API embutido no build do front |
| `STORAGE_PATH` | `/data/uploads` | Os comprovantes ficam no volume `uploads-data`, montado nesse caminho, e sobrevivem a `down.sh` + `up.sh` ([Armazenamento de anexos](#armazenamento-de-anexos)) |

`VITE_API_URL` é lido pelo front, mas não fica no `.env` da raiz: no Docker ele só existe como argumento de build da imagem do front (ver [VITE_API_URL](#vite_api_url)).

O container do Postgres roda com `TZ` e `PGTZ` em `America/Sao_Paulo`.

## Armazenamento de anexos

Os comprovantes dos lançamentos ([API: comprovantes](api/attachments.md)) passam pela interface `AttachmentStorage` (`infra/storage`), com duas implementações escolhidas por `STORAGE_TYPE` ([ADR 0011](adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)). Nada disso é obrigatório: sem nenhuma variável, a API grava no disco, e a CI e o smoke continuam sem variável nova.

| Variável | Padrão | Descrição |
|---|---|---|
| `STORAGE_TYPE` | `local` | `local` (disco) ou `s3` (qualquer provedor compatível com S3). Vazio conta como `local`; outro valor impede a API de subir |
| `STORAGE_PATH` | `./data/uploads` | Diretório base com `local`. Relativo à pasta onde a API roda (`apps/api` no `mvn spring-boot:run`); a pasta `apps/api/data/` está no `.gitignore` |
| `STORAGE_S3_ENDPOINT` | — | URL completa do endpoint S3 do provedor (tabela abaixo) |
| `STORAGE_S3_REGION` | — | Região do bucket |
| `STORAGE_S3_BUCKET` | — | Nome do bucket, que deve ser **privado** |
| `STORAGE_S3_ACCESS_KEY` | — | Access key do provedor |
| `STORAGE_S3_SECRET_KEY` | — | Secret key do provedor |
| `STORAGE_S3_PATH_STYLE` | `true` | `true` usa `https://endpoint/<bucket>/<chave>`; `false` usa `https://<bucket>.endpoint/<chave>` |
| `STORAGE_QUOTA_BYTES` | `10737418240` (10 GB) | Cota do total de comprovantes guardados, em bytes ([Cota de armazenamento](#cota-de-armazenamento)). **Fora do `.env.example`** |

No `.env.example` as variáveis `STORAGE_TYPE`, `STORAGE_PATH` e `STORAGE_S3_*` vêm comentadas (com `#`), com valores fictícios de exemplo. Para usar, tire o `#` e preencha.

**Com `STORAGE_TYPE=local`**, os arquivos ficam em `<STORAGE_PATH>/AAAA/MM/<uuid>.<ext>`. A API cria os diretórios que faltam e grava cada arquivo num temporário no mesmo diretório antes de movê-lo para o nome final, para não deixar arquivo pela metade.

**Com `STORAGE_TYPE=s3`**, a API usa o AWS SDK for Java v2 com o endpoint configurado; o código não tem nada específico de provedor. Na subida:

- se faltar alguma `STORAGE_S3_*`, a API não sobe e o log diz quais faltam (ex.: `Configuração de storage incompleta: com STORAGE_TYPE=s3, preencha STORAGE_S3_BUCKET, STORAGE_S3_SECRET_KEY.`);
- ela faz um `HeadBucket` e não sobe se o bucket não existir, as credenciais estiverem erradas ou o endpoint não responder, com a causa no log (ex.: `Não foi possível acessar o bucket 'comprovantes' em https://…: credenciais inválidas ou sem permissão no bucket (confira STORAGE_S3_ACCESS_KEY e STORAGE_S3_SECRET_KEY).`).

As chaves do provedor dão acesso total ao bucket: ficam só nas variáveis de ambiente do servidor (no Render, em produção), nunca no front, no repositório nem no `.env.example`.

### Provedores

| Provedor | `STORAGE_S3_ENDPOINT` | `STORAGE_S3_REGION` | `STORAGE_S3_PATH_STYLE` |
|---|---|---|---|
| **Supabase Storage** (produção) | `https://<project-ref>.supabase.co/storage/v1/s3` | região do projeto (ex.: `sa-east-1`) | `true` |
| Cloudflare R2 | `https://<account-id>.r2.cloudflarestorage.com` | `auto` | `true` |
| Backblaze B2 | `https://s3.<região>.backblazeb2.com` | `<região>` | `true` |
| AWS S3 | `https://s3.<região>.amazonaws.com` | `<região>` | `false` |
| MinIO | `http://localhost:9000` | `us-east-1` | `true` |

Trocar de provedor é trocar essas variáveis e copiar os arquivos mantendo as chaves (`AAAA/MM/<uuid>.<ext>`): o banco guarda só a chave relativa, sem URL nem nome do provedor.

### Supabase, passo a passo

1. **Storage → New bucket:** criar o bucket `comprovantes` **privado** (sem "Public bucket"). Opcional: limite de tamanho de 5 MB e MIME types `application/pdf`, `image/jpeg` e `image/png` no próprio bucket. É uma segunda barreira; a validação de verdade continua na API.
2. **Storage → Settings → S3 Connection:** copiar o endpoint e a região e gerar uma **access key / secret key**. Essas chaves têm acesso total ao Storage, ignorando RLS: ficam **só** nas variáveis do Render, nunca no front nem no repositório.
3. No Render, preencher `STORAGE_TYPE=s3`, `STORAGE_S3_ENDPOINT`, `STORAGE_S3_REGION`, `STORAGE_S3_BUCKET=comprovantes`, `STORAGE_S3_ACCESS_KEY`, `STORAGE_S3_SECRET_KEY` e `STORAGE_S3_PATH_STYLE=true`.
4. Lembrar dos limites do plano gratuito (hoje cerca de 1 GB de arquivos e 5 GB/mês de tráfego; conferir na página de preços do Supabase) e configurar `STORAGE_QUOTA_BYTES` abaixo do limite de arquivos, ex.: `STORAGE_QUOTA_BYTES=943718400` (900 MB) ([Cota de armazenamento](#cota-de-armazenamento)). O backup da limpeza de anexos baixa todos os comprovantes do período de uma vez, o que também conta no tráfego do mês.

Não use URL pública do bucket, policies/RLS nem a transformação de imagens do Supabase: o download é sempre pela API (`GET /attachments/{id}/content`).

### Cota de armazenamento

`STORAGE_QUOTA_BYTES` é a cota do total de comprovantes guardados (os arquivados pela limpeza não contam), em bytes. Ela aparece em `GET /admin/attachments/usage` e é conferida em cada envio de comprovante: passar dela responde `409 Armazenamento cheio. Peça a um administrador para limpar anexos antigos.` ([API: comprovantes](api/attachments.md#cota)). O uso é somado no banco, sem consultar o provedor.

- Padrão de 10 GB (`10737418240`) no `application.yaml`. A variável fica **fora** do `.env.example`, para não mudar o `.env` da CI e do smoke.
- **Em produção no Supabase gratuito (~1 GB), configure abaixo do limite do plano**, ex.: `STORAGE_QUOTA_BYTES=943718400` (900 MB), para sobrar espaço para arquivos órfãos e para a margem de envios simultâneos.
- Valor zero ou negativo impede a API de subir: `STORAGE_QUOTA_BYTES inválido: informe a cota em bytes, maior que zero (ex.: 943718400 para 900 MB).`. Um valor que não é número também impede a subida, com o erro de conversão do Spring no log.
- Diminuir a cota abaixo do uso atual não apaga nada: só os envios novos passam a responder `409` até uma limpeza liberar espaço.

**Diretório temporário do backup.** O `POST /admin/attachments/backups` monta o ZIP num arquivo temporário em `java.io.tmpdir` (`/tmp` na imagem Docker), apagado no fim da requisição. Durante a geração, ele ocupa o tamanho do ZIP mais o do maior comprovante: o disco do container precisa caber o backup do período escolhido.

### Anexos no Docker

No `infra/docker-compose.app.yml`, a API roda com `STORAGE_PATH=/data/uploads` e o volume nomeado `uploads-data` montado nesse caminho (a imagem já cria o diretório com dono `app`, o usuário sem root da API). Os arquivos sobrevivem a `down.sh` + `up.sh` e a rebuilds da imagem.

- `db-purge.sh` (`docker compose down --volumes`) apaga **também** esse volume, junto com o do banco, porque os dois são do mesmo projeto do Compose. É o comportamento esperado: sem o banco, os arquivos ficariam sem nenhum lançamento apontando para eles. A pergunta de confirmação do script fala só do banco, mas os comprovantes do volume vão junto.
- `db-purge.sh` não mexe nos comprovantes gravados fora do Docker: os de `apps/api/data/uploads` (API rodando com `mvn spring-boot:run`) e os de um bucket S3 continuam lá, sem linha no banco. Para recomeçar do zero em dev, apague também essa pasta.
- Para apagar só os comprovantes, com a API parada:

```bash
./scripts/down.sh
docker volume rm caixa-umadjo_uploads-data
./scripts/up.sh
```

Os lançamentos que tinham comprovante continuam apontando para ele, e o download passa a responder `404 Arquivo do comprovante não encontrado.`. Para ver o que está no volume: `docker run --rm -v caixa-umadjo_uploads-data:/data alpine find /data -type f`.

Para testar o caminho S3 no Docker, preencha `STORAGE_TYPE=s3` e as `STORAGE_S3_*` no `.env`: o compose repassa o `.env` para a API, e o `STORAGE_PATH` passa a ser ignorado.

**A imagem da API fora do compose** (por exemplo, a mesma imagem num serviço de hospedagem) não define `STORAGE_PATH`. Com `STORAGE_TYPE` vazio ou `local`, o padrão `./data/uploads` vira `/app/data/uploads`, e o usuário `app` não pode criar esse diretório (o `/app` é do root): a API não sobe, e o log traz `Não foi possível criar o diretório de anexos /app/data/uploads (confira STORAGE_PATH e a permissão de escrita)`, seguido da causa. Rodando a imagem sozinha, defina `STORAGE_PATH=/data/uploads` (o diretório que a imagem já prepara, de preferência com um volume montado) ou use `STORAGE_TYPE=s3`. Em produção no Render, onde o disco é efêmero, o caminho é o `s3`.

## Fuso horário

"Hoje" e "mês atual" vêm do bean `Clock` da API, fixo em `America/Sao_Paulo` (`infra/time/TimeConfig`, [ADR 0008](adr/0008-centavos-e-fuso-de-sao-paulo.md)). Ele decide se uma data de lançamento está no futuro, se um período passa do mês atual e qual é o mês atual do resumo.

- O fuso é definido no código: não há variável de ambiente para ele, e ele não depende do fuso da JVM nem da máquina. Rodando localmente ou no Docker, a virada do dia acontece à meia-noite de São Paulo.
- A data do lançamento é `DATE`, sem fuso. `createdAt` e `updatedAt` são instantes (`TIMESTAMPTZ`) e a API os devolve em UTC (`...Z`).
- Testes usam um `Clock` fixo em vez do relógio do sistema ([Testes e CI](testing-and-ci.md#api)).

## VITE_API_URL

Endereço da API usado pelo front, lido em `apps/web/src/config/env.js`. Sem valor, o front usa `http://localhost:8080`, sem aviso.

| Onde | Como definir |
|---|---|
| Desenvolvimento local | Não precisa: o padrão já aponta para a API local. Para outra API, crie `apps/web/.env.local` (ignorado pelo Git) com `VITE_API_URL=<url>` ou defina a variável no terminal antes do `npm run dev` |
| Docker | Argumento de build no `infra/docker-compose.app.yml`, com `http://localhost:8080` |

- O Vite lê os arquivos `.env` de `apps/web`. O `.env` da raiz não afeta o front.
- O valor é embutido no JavaScript gerado: trocar a URL exige um build novo (no Docker, `./scripts/up.sh` já reconstrói a imagem).
- Por isso a variável não entra no `.env.example` nem no step "Criar .env de CI".

Mais sobre o uso no front em [Front](frontend.md#configuração).

## Portas

| Serviço | Desenvolvimento local | Docker |
|---|---|---|
| Front | 5173 (Vite) | 3000 (nginx) |
| API | 8080 | 8080 |
| Banco | `POSTGRES_PORT` | `POSTGRES_PORT` |

## CORS

As origens vêm de `SECURITY_CORS_ORIGINS`. Para todas as rotas a API aceita os métodos `GET`, `POST`, `PUT`, `PATCH`, `DELETE` e `OPTIONS` e os cabeçalhos `Authorization` e `Content-Type`.

A API também expõe (`Access-Control-Expose-Headers`) os cabeçalhos `Content-Disposition`, `Content-Length`, `X-Backup-Id`, `X-Backup-Sha256`, `X-Backup-Attachment-Count` e `X-Backup-Transaction-Count`, para o front em outro domínio conseguir lê-los no download do comprovante e do backup ([API: comprovantes](api/attachments.md#post-adminattachmentsbackups)).

## Conexão com o banco por requisição

`spring.jpa.open-in-view` está desligado (`false`). Com ele ligado (padrão do Spring Boot), a conexão com o banco que uma requisição pegou fica presa até a resposta terminar, e um download longo, como o do backup de anexos, seguraria uma conexão do pool o tempo todo. Desligado, a conexão é devolvida no fim de cada método `@Transactional` do service. Consequência: entidades com relação `LAZY` não podem ser lidas fora de uma transação (no controller ou no mapper chamado depois do service); a leitura que precisar delas fica dentro do service, ou a consulta já as traz (`@EntityGraph`, `JOIN FETCH`).

## Actuator

Só o endpoint `health` é exposto (`/actuator/health`), sem detalhes (`show-details: never`). Ele responde `{"status":"UP"}` quando a API está de pé e conectada ao banco, e é usado pelo healthcheck do compose e pelo smoke test da CI.

## Variáveis novas

O smoke test da CI cria o `.env` a partir do `.env.example` e falha se sobrar variável sem valor. Ao adicionar uma variável sem valor padrão no `.env.example`, preencha-a também no step "Criar .env de CI" de `.github/workflows/ci.yml` (ver [Testes e CI](testing-and-ci.md#smoke-test)).

Variáveis opcionais, como as de storage, entram no `.env.example` comentadas (`# STORAGE_TYPE=s3`): o check do smoke só olha linhas `NOME=` sem valor, e a API usa o padrão do `application.yaml`.

## Veja também

- [Primeiros passos](getting-started.md)
- [Arquitetura](architecture.md)
- [Front](frontend.md)
- [API: autenticação](api/auth.md)
- [API: comprovantes](api/attachments.md)
- [Índice da documentação](README.md)
