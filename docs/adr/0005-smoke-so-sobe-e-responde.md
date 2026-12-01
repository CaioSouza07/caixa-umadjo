# 0005. Smoke test da CI só verifica se sobe e responde

- Status: Aceito
- Data: 2026-11-19
- PR: #4

## Contexto

Os testes da API são unitários e `@WebMvcTest`, sem banco real. Eles não pegam problemas de integração como variável faltando, falha de conexão com o Postgres, migration quebrada ou imagem Docker que não sobe.

## Decisão

- A CI tem um job de smoke test que cria um `.env` a partir do `.env.example`, roda `./scripts/up.sh` e confere se `/actuator/health` responde `UP` e se o front responde em `:3000`.
- O smoke test não testa funcionalidades e não cresce junto com o projeto. Funcionalidades são cobertas pelos testes da API.
- O `.env.example` funciona como contrato: o job falha se sobrar variável sem valor que não foi preenchida no step "Criar .env de CI".

## Consequências

- Integração com banco, migrations e imagens fica coberta com um job curto e estável.
- Variável nova sem valor padrão exige atualizar o step de CI, senão o PR fica vermelho.
- Bugs de comportamento que só aparecem com banco real continuam fora da CI até existirem testes de integração.

## Veja também

- [Testes e CI](../testing-and-ci.md#smoke-test)
- [Índice dos ADRs](README.md)
