# 0004. Compose separado para banco e para as aplicações

- Status: Aceito
- Data: 2026-11-19
- PR: #3

## Contexto

No dia a dia, o banco roda no Docker e a API e o front rodam na máquina, com hot reload. Ao mesmo tempo, é útil subir tudo em containers para testar as imagens e para o smoke test da CI.

## Decisão

- `infra/docker-compose.yml` define só o Postgres.
- `infra/docker-compose.app.yml` define a API e o front e é sempre combinado com o primeiro, formando um único projeto do Compose (`caixa-umadjo`).
- `scripts/_common.sh` centraliza a chamada com os dois arquivos e o `--env-file .env`, e os scripts escolhem quais serviços subir (`db-up.sh` só o banco, `up.sh` tudo).
- No modo Docker, o compose ajusta `DATASOURCE_URL` para o serviço `postgres` e acrescenta `http://localhost:3000` ao CORS.
- A ordem de subida segue os healthchecks: banco, depois API (`/actuator/health`), depois front.

## Consequências

- O mesmo banco e o mesmo volume servem aos dois modos; dá para alternar entre eles sem perder dados.
- Usar o `docker compose` direto exige passar os dois arquivos e o `.env`; por isso os scripts são o caminho recomendado.
- Foi preciso expor o `/actuator/health` (público e sem detalhes) para os healthchecks.

## Veja também

- [Configuração](../configuration.md#modo-docker)
- [Arquitetura](../architecture.md#infraestrutura)
- [Scripts](../../scripts/README.md)
- [Índice dos ADRs](README.md)
