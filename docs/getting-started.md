# Primeiros passos

Como preparar a máquina e subir o projeto pela primeira vez.

## Pré-requisitos

- Java 21 e Maven 3.9+. Sem Maven instalado, use o wrapper de `apps/api`: `./mvnw` (ou `mvnw.cmd` no Windows) no lugar de `mvn`, que baixa o Maven 3.10.0 na primeira execução
- Node.js 20.19+, 22.13+ ou 24+ (a CI e a imagem Docker do front usam o 24)
- Docker com Compose (no Windows, pelo WSL)

## Configuração

Crie o `.env` na raiz a partir do modelo e preencha os valores em branco:

```bash
cp .env.example .env
```

O que cada variável faz está em [Configuração](configuration.md). O mínimo para começar:

- `DATASOURCE_USERNAME` e `DATASOURCE_PASSWORD`: usuário e senha do banco. O container do Postgres é criado com eles.
- `SECURITY_TOKEN_JWT_API`: segredo para assinar os tokens. Gere um com `openssl rand -base64 48`.

O `.env` não vai para o Git.

## Rodando em desenvolvimento

Banco no Docker, API e front rodando na máquina (o uso mais comum):

```bash
./scripts/db-up.sh

cd apps/api && mvn spring-boot:run   # sem Maven instalado: ./mvnw spring-boot:run

cd apps/web && npm install && npm run dev
```

Ao subir, a API aplica as migrations do Flyway e cria as tabelas. Os comprovantes enviados ficam em `apps/api/data/uploads` (pasta ignorada pelo Git), sem nenhuma variável nova; para usar um bucket S3, ver [Configuração](configuration.md#armazenamento-de-anexos). O front não precisa de `.env`: sem `VITE_API_URL`, ele chama a API em `http://localhost:8080` ([Configuração](configuration.md#vite_api_url)).

| Serviço | Endereço |
|---|---|
| Front | http://localhost:5173 |
| API | http://localhost:8080 |
| Health da API | http://localhost:8080/actuator/health |
| Banco | `localhost:5432` (ou a porta de `POSTGRES_PORT`) |

## Rodando tudo no Docker

```bash
./scripts/up.sh     # banco, API e front
./scripts/down.sh   # para API e front; o banco continua
```

Nesse modo o front fica em http://localhost:3000. O `up.sh` só termina quando os containers estão saudáveis. O que o compose ajusta nesse modo (URL do banco, CORS, diretório dos comprovantes) está em [Configuração](configuration.md#modo-docker). Os comprovantes ficam no volume `uploads-data`, que o `down.sh` mantém e o `db-purge.sh` apaga junto com o banco.

## Criando o usuário admin

Não existe endpoint público de cadastro: o primeiro usuário é criado direto no banco. Com a API já tendo subido ao menos uma vez (para as tabelas existirem):

```bash
./scripts/db-create-admin.sh <senha>
```

Login: `admin@email.com` com a senha escolhida. O mesmo comando troca a senha se o admin já existir. Detalhes em [scripts/README.md](../scripts/README.md#db-create-adminsh).

Para conferir, abra o front (http://localhost:5173, ou http://localhost:3000 no Docker) e entre com `admin@email.com` e a senha escolhida. Sem login, qualquer rota leva para `/login`; depois de entrar, o front mostra o dashboard. Com o banco limpo, o dashboard abre zerado; o que for lançado pelo "Novo lançamento" vai para a API ([API: lançamentos](api/transactions.md)) e continua lá ao recarregar. A tela da Cantina (`/cantina`) e o card de fiados do dashboard usam a [API da Cantina](api/canteens.md): com o banco limpo, começam vazios. Pelo menu do usuário, Minha conta (`/conta`) troca o nome de exibição e a senha ([API: usuário logado](api/users.md)). O funcionamento da tela está em [Front](frontend.md#área-logada).

Também dá para fazer login direto pela API:

```bash
curl -i -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@email.com","password":"<senha>"}'
```

A resposta `200` traz o token. Os demais usuários são cadastrados pelo admin em `POST /auth/register` (ver [API: autenticação](api/auth.md)).

## Problemas comuns

Os erros mais frequentes (porta ocupada, `Permission denied`, `$'\r': command not found`, API `unhealthy`) estão em [scripts/README.md](../scripts/README.md#problemas-comuns).

## Veja também

- [Configuração](configuration.md)
- [Front](frontend.md)
- [Banco de dados](database.md)
- [Testes e CI](testing-and-ci.md)
- [Índice da documentação](README.md)
