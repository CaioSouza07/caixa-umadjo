# 0001. Monorepo com API e front

- Status: Aceito
- Data: 2026-11-18
- PR: #1

## Contexto

O projeto tem uma API (Spring Boot) e um front (React) que evoluem juntos: o front consome os endpoints e as mensagens de erro da API, e os dois precisam do mesmo banco e das mesmas variáveis para rodar em desenvolvimento.

## Decisão

Manter as duas aplicações no mesmo repositório, em `apps/api` e `apps/web`, com o que é compartilhado na raiz:

- um único `.env` na raiz, lido pela API e pelos arquivos do Compose;
- `infra/` com o Docker Compose das duas aplicações e do banco;
- `scripts/` para operar o ambiente inteiro;
- uma única CI, com um job por aplicação.

## Consequências

- Uma mudança que atravessa API e front pode ir num único PR, e a CI valida as duas partes juntas no smoke test.
- O setup é um só: clonar, criar o `.env` e subir.
- Cada aplicação mantém a própria ferramenta de build (Maven e npm) e o próprio Dockerfile; não há build unificado na raiz.
- A CI roda todos os jobs em todo PR, mesmo quando só uma das aplicações mudou.

## Veja também

- [Arquitetura](../architecture.md)
- [Índice dos ADRs](README.md)
