# Decisões de arquitetura (ADRs)

Cada ADR registra uma decisão técnica relevante: o contexto, o que foi decidido e as consequências. Um ADR aceito não é reescrito. Se a decisão mudar, crie um ADR novo que o substitua e marque o antigo como `Substituído por ADR NNNN`.

## Índice

| ADR | Decisão | Status |
|---|---|---|
| [0001](0001-monorepo-api-web.md) | Monorepo com API e front | Aceito |
| [0002](0002-jwt-stateless-hs256.md) | Autenticação stateless com JWT HS256 | Aceito |
| [0003](0003-senha-limitada-a-72-bytes.md) | Senha limitada a 72 bytes, não a 72 caracteres | Aceito (limite de 72 bytes continua; mínimo de 6, `@MaxBytes` na senha e regras do script: substituído por ADR 0014) |
| [0004](0004-compose-separado-banco-e-app.md) | Compose separado para banco e para as aplicações | Aceito |
| [0005](0005-smoke-so-sobe-e-responde.md) | Smoke test da CI só verifica se sobe e responde | Aceito |
| [0006](0006-dados-mock-no-front-ate-existir-a-api.md) | Dados mock no front até existir a API de lançamentos | Substituído por ADR 0009 (lançamentos) e ADR 0013 (fiados) |
| [0007](0007-controllers-no-dominio.md) | Controllers de domínio em `domain/<entidade>/controller` | Aceito |
| [0008](0008-centavos-e-fuso-de-sao-paulo.md) | Dinheiro em centavos inteiros e datas pelo `Clock` em `America/Sao_Paulo` | Aceito |
| [0009](0009-telas-buscam-os-proprios-dados-pela-versao.md) | Telas buscam os próprios dados e recarregam pela versão do provider | Aceito (fiados: substituído por ADR 0013) |
| [0010](0010-periodo-compartilhado-e-url-do-extrato.md) | Período compartilhado no `PeriodProvider` e espelhado na URL do Extrato | Aceito |
| [0011](0011-anexos-via-protocolo-s3-com-local-para-dev.md) | Anexos via protocolo S3, com implementação local para dev | Aceito |
| [0012](0012-compressao-de-imagem-no-navegador.md) | Compressão das fotos de comprovante no navegador, antes do upload | Aceito |
| [0013](0013-cantina-recarrega-pela-versao-dos-lancamentos.md) | Cantina usa a API e recarrega pela mesma versão dos lançamentos | Aceito |
| [0014](0014-regra-de-senha-unica-na-api.md) | Regra de senha única na API (`@StrongPassword`), sem exigir no login | Aceito |
| [0015](0015-backup-zip-direto-para-o-usuario-com-openpdf.md) | Backup ZIP direto para o usuário (não fica no servidor), com relatório em PDF pelo OpenPDF | Aceito |

## Criando um ADR

1. Copie o modelo abaixo para `docs/adr/NNNN-titulo-curto.md`, com o próximo número livre.
2. Preencha e inclua a linha no índice acima.
3. Abra no mesmo PR da mudança que ele descreve.

```markdown
# NNNN. Título da decisão

- Status: Aceito
- Data: AAAA-MM-DD
- PR: #N

## Contexto
O problema e as restrições que levaram à decisão.

## Decisão
O que foi decidido, em poucas frases.

## Consequências
O que fica mais fácil, o que fica mais difícil e o que precisa ser cuidado daqui para frente.
```

## Veja também

- [Arquitetura](../architecture.md)
- [Contribuindo](../contributing.md)
- [Índice da documentação](../README.md)
