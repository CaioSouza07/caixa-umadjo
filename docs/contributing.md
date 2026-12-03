# Contribuindo

## Fluxo

1. Crie uma branch a partir da `main`: `feature/<descricao>`.
2. Faça commits pequenos no padrão abaixo.
3. Abra um PR para a `main`. A CI roda sozinha ([Testes e CI](testing-and-ci.md)).
4. Com os jobs verdes, faça o merge (merge commit).

A `main` é protegida: o merge só é liberado com os 4 jobs da CI aprovados (API, Web, Scripts e Smoke test). Não há review obrigatório, e a regra não se aplica a administradores do repositório.

## Commits

[Conventional Commits](https://www.conventionalcommits.org/), de preferência em inglês:

```
feat: implements authentication flow
fix: adjust catch (Exception) global
test: adds unit tests for authentication
chore: ...
docs: ...
```

## Pull requests

Título com a área em maiúsculas, seguida do commit principal com escopo:

```
BACKEND - feat(auth): add authentication flow and user entity
FRONTEND - feat(login): created login page and add dependencies
DOCS - docs: estrutura inicial da documentação
```

Corpo em três seções:

```markdown
## Escopo
O que o PR entrega, em um parágrafo.

## Alterações
- Lista do que mudou, agrupada por área.

## Como testar
1. Passo a passo reproduzível, com comandos e o resultado esperado.
```

A documentação muda no mesmo PR que o código: README, `docs/`, `CLAUDE.md` e, quando for o caso, `scripts/README.md`. Registre também a entrega no [CHANGELOG](../CHANGELOG.md) e, se o PR tomar uma decisão de arquitetura, crie um [ADR](adr/README.md).

## Convenções do código

- **API**: uma pasta por entidade em `domain/<entidade>/` (`controller`, `dto`, `entity`, `mapper`, `repository`, `service`); controller de domínio em `domain/<entidade>/controller` (só o `AuthController` fica em `infra/authentication/controller`); autenticação, erros, validações e o `Clock` em `infra/` ([Arquitetura](architecture.md#api)).
- **Datas e dinheiro**: "hoje" e "mês atual" sempre pelo `Clock` injetado (fuso `America/Sao_Paulo`), nunca `LocalDate.now()` sem relógio; valores em centavos inteiros ([ADR 0008](adr/0008-centavos-e-fuso-de-sao-paulo.md)).
- **Web**: uma pasta por funcionalidade em `src/features/<feature>/`; componentes genéricos em `src/components/ui`; acesso à API e ao `localStorage` só por `src/lib/` ([Front](frontend.md#estrutura)).
- **Migrations**: `V<n>__descricao.sql`; nunca editar uma já aplicada ([Banco de dados](database.md#migrations)).
- **Variáveis de ambiente**: toda variável nova entra no `.env.example`, em [Configuração](configuration.md) e, se não tiver valor padrão, no step "Criar .env de CI" da CI.
- **Erros**: exceção nova em `infra/exception/exceptions`, tratada no `GlobalExceptionHandler` ([API: erros](api/errors.md#adicionando-um-erro-novo)).

## Scripts novos

Comece pelo cabeçalho que carrega o `_common.sh` e adicione o arquivo como executável:

```bash
git add --chmod=+x scripts/novo-script.sh
```

O motivo e o modelo completo estão em [scripts/README.md](../scripts/README.md#criando-um-script-novo). Atualize a tabela de scripts no mesmo README. A CI roda o `shellcheck` em todos os scripts.

## Veja também

- [Testes e CI](testing-and-ci.md)
- [Decisões de arquitetura](adr/README.md)
- [CHANGELOG](../CHANGELOG.md)
- [Índice da documentação](README.md)
