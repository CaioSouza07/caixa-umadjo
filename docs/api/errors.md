# API: erros

Toda resposta de erro da API segue o mesmo formato, venha ela de um controller ou da cadeia de filtros do Spring Security.

## Formato

```json
{
  "message": "Dados inválidos",
  "details": [
    { "field": "email", "message": "Formato de e-mail inválido" }
  ],
  "code": 400
}
```

| Campo | Descrição |
|---|---|
| `message` | Mensagem em português, pronta para exibir |
| `details` | Erros por campo. Preenchido só nos erros de validação; nos demais vem `[]` |
| `code` | O mesmo status HTTP da resposta |

## Status

| Status | `message` | Quando |
|---|---|---|
| `400` | `Dados inválidos` | Falha de validação do corpo; `details` lista os campos |
| `400` | `Dados inválidos` | Parâmetro de query ou de path com valor que não pode ser convertido (`type=FOO`, `page=abc`, id que não é UUID): `details` traz o parâmetro com `Valor inválido.` |
| `400` | `Dados inválidos` | `page` ou `size` fora do limite em `GET /transactions`, `year` fora de 1 a 9999 em `GET /canteens` ou `status` diferente de `open` em `GET /debtors`; `details` traz o parâmetro e a regra |
| `400` | `Corpo da requisição inválido` | Corpo ausente, JSON que não pode ser lido, data em formato inválido ou número fracionado em campo de centavos |
| `400` | `Período inválido. Use o formato AAAA-MM.` | `from`/`to` fora do formato `AAAA-MM`, ou mês ausente (só um dos dois na lista; qualquer um no resumo) |
| `400` | `O mês inicial precisa vir antes do mês final.` | `from` depois de `to` |
| `400` | `O período não pode passar do mês atual.` | `to` depois do mês atual (fuso de São Paulo) |
| `400` | `O período pode ter no máximo 36 meses.` | Período com mais de 36 meses |
| `400` | `Dados inválidos` | `PUT /transactions/{id}/receipt` sem o campo `file`, com arquivo vazio ou de tipo não permitido: `details` em `file` ([API: comprovantes](attachments.md)) |
| `400` | `Dados inválidos` | `PUT /users/me/password` com a senha atual errada (`details` em `currentPassword`, `Senha atual incorreta.`; não é `401`, para o front não deslogar) ou com a nova igual à atual (`details` em `newPassword`) ([API: usuário logado](users.md)) |
| `400` | `Dados inválidos` | Limpeza de anexos: `until` ausente, fora do formato ou não anterior ao mês atual em `GET /admin/attachments/cleanup-preview` e `POST /admin/attachments/backups`, nada a guardar até `until` no `POST /admin/attachments/backups` (`details` em `until`, `Não há anexos até esse mês.`), e confirmação errada ou sem `backupId` no `POST /admin/attachments/cleanups` ([API: comprovantes](attachments.md#limpeza-de-anexos-antigos-admin)) |
| `400` | `Requisição inválida` | Outros erros de cliente sem mensagem própria, inclusive corpo multipart malformado |
| `401` | `E-mail ou senha inválidos` | Login com e-mail inexistente, senha errada ou usuário inativo |
| `401` | `Token inválido, expirado ou ausente` | Rota protegida sem token válido |
| `401` | `Autenticação necessária` | Outras falhas de autenticação, inclusive usuário do token apagado ou desativado no meio de uma requisição em `/users/me` |
| `403` | `Você não tem permissão para realizar esta ação` | Autenticado, mas sem a role exigida (ex.: `COMMON` em `/admin/attachments/**` ou no `PUT /settings/cash`) |
| `404` | `Lançamento não encontrado` | `GET`, `PUT` ou `DELETE` de `/transactions/{id}` inexistente, inclusive em `/transactions/{id}/receipt` |
| `404` | `Comprovante não encontrado` | `GET /attachments/{id}/content` de anexo inexistente, ou `DELETE /transactions/{id}/receipt` de lançamento sem comprovante |
| `404` | `Arquivo do comprovante não encontrado.` | O anexo existe no banco, mas o arquivo sumiu do storage. O log da API registra a chave |
| `404` | `Cantina não encontrada` | `GET /canteens/{id}` ou `POST /canteens/{id}/fiados` de cantina inexistente |
| `404` | `Pessoa não encontrada` | `GET /debtors/{id}`, `POST /debtors/{id}/receive-all` ou `POST /debtors/{id}/forgive-all` de pessoa inexistente |
| `404` | `Fiado não encontrado` | `POST /fiados/{id}/receive` ou `POST /fiados/{id}/forgive` de fiado inexistente |
| `404` | `Backup não encontrado` | `POST /admin/attachments/cleanups` com `backupId` inexistente |
| `404` | `Recurso não encontrado` | Rota inexistente, com usuário autenticado (sem token, rotas desconhecidas respondem `401`) |
| `405` | `Método HTTP não suportado para este recurso` | Ex.: `GET /auth/login` |
| `406` | `Formato de resposta não suportado` | `Accept` incompatível |
| `409` | `E-mail informado já cadastrado` | Cadastro com e-mail repetido |
| `409` | `Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.` | `PUT` ou `DELETE` de lançamento com `origin` `CANTINA` ou `FIADO` (o comprovante pode ser enviado e removido em qualquer `origin`) |
| `409` | `Este fiado já foi resolvido.` | Receber ou perdoar um fiado já recebido ou perdoado, inclusive quando outro pedido simultâneo resolveu primeiro ([API: cantinas](canteens.md#pedidos-simultâneos)) |
| `409` | `Nenhum fiado em aberto para esta pessoa.` | Receber tudo ou perdoar tudo de uma pessoa sem fiado aberto |
| `409` | `Armazenamento cheio. Peça a um administrador para limpar anexos antigos.` | `PUT /transactions/{id}/receipt` que deixaria o uso acima de `STORAGE_QUOTA_BYTES` ([Cota](attachments.md#cota)) |
| `409` | `Backup expirado ou já usado. Gere outro.` | `POST /admin/attachments/cleanups` com backup `USED`, `DISCARDED` ou com 24 h ou mais, inclusive o pedido que perde para outra limpeza simultânea do mesmo backup |
| `410` | `Comprovante arquivado no backup <arquivo>.` | Download de comprovante cujo arquivo foi arquivado pela limpeza de anexos |
| `413` | `Arquivo muito grande: o máximo é 5 MB.` | Comprovante maior que 5 MB (limite do multipart ou conferência no service). Também sai para um nome de arquivo muito longo, mesmo com o arquivo pequeno ([limitações conhecidas](attachments.md#limitações-conhecidas)) |
| `415` | `Content-Type não suportado` | Corpo sem `Content-Type: application/json` |
| `500` | `Erro interno no servidor` | Falha do storage de anexos (rede, credencial, provedor fora do ar); a causa e a chave vão para o log da API |
| `500` | `Não foi possível gerar o backup…` | `POST /admin/attachments/backups` que falhou: arquivo de um comprovante sumido do storage ou diferente do registrado, conferência do ZIP que falhou ou erro de disco/storage. Quatro mensagens, todas começando assim ([API: comprovantes](attachments.md#post-adminattachmentsbackups)); nenhum backup é registrado |
| `500` | `Erro interno no servidor` | Erro não tratado; o stack trace vai para o log da API. Algumas entradas malformadas ainda caem aqui em vez de `400` ([limitações conhecidas](transactions.md#limitações-conhecidas) e [da Cantina](canteens.md#limitações-conhecidas)), assim como pedidos simultâneos no mesmo comprovante ([limitações conhecidas](attachments.md#limitações-conhecidas)) |

Os erros de período vêm com `details` vazio.

## Mensagens de validação por campo

Aparecem em `details`, sempre com `message: "Dados inválidos"` e status `400`.

| Endpoint | Campo | Mensagens |
|---|---|---|
| `POST`/`PUT /transactions` | `date` | `Informe a data do lançamento.` · `A data não pode ser no futuro.` |
| `POST`/`PUT /transactions` | `description` | `Informe a descrição do lançamento.` · `A descrição pode ter no máximo 120 caracteres.` |
| `POST`/`PUT /transactions` | `type` | `Tipo deve ser IN ou OUT.` |
| `POST`/`PUT /transactions` | `amountCents` | `Informe um valor maior que zero.` · `O valor máximo é R$ 9.999.999,99.` |
| `GET /transactions` | `page` | `A página deve ser maior ou igual a 0.` · `Valor inválido.` |
| `GET /transactions` | `size` | `O tamanho da página deve ficar entre 1 e 200.` · `Valor inválido.` |
| `GET /transactions` | `type` | `Valor inválido.` |
| `/transactions/{id}` | `id` | `Valor inválido.` |
| `PUT /transactions/{id}/receipt` | `file` | `Selecione um arquivo.` · `Envie um arquivo PDF, JPG ou PNG.` |
| `/attachments/{id}/content` | `id` | `Valor inválido.` |
| `POST /canteens` | `name` | `Informe o nome do evento.` · `O nome do evento pode ter no máximo 80 caracteres.` |
| `POST /canteens` | `date` | `Informe a data da cantina.` · `A data não pode ser no futuro.` |
| `POST /canteens` | `receivedCents` | `O valor recebido não pode ser negativo.` · `O valor máximo é R$ 9.999.999,99.` |
| `POST /canteens` | `receivedOrFiados` | `Informe o valor recebido ou adicione pelo menos um fiado.` (regra entre campos: recebido maior que zero ou pelo menos um fiado) |
| `POST /canteens` | `fiados[<i>]` | `Fiado inválido.` (item `null` na lista) |
| `POST /canteens` (`fiados[<i>].`) e `POST /canteens/{id}/fiados` | `debtorName` | `Informe o nome de quem pegou fiado.` · `O nome pode ter no máximo 80 caracteres.` |
| `POST /canteens` (`fiados[<i>].`) e `POST /canteens/{id}/fiados` | `description` | `A descrição pode ter no máximo 80 caracteres.` |
| `POST /canteens` (`fiados[<i>].`) e `POST /canteens/{id}/fiados` | `amountCents` | `Informe o valor do fiado.` · `O valor máximo é R$ 9.999.999,99.` |
| `GET /canteens` | `year` | `Ano inválido.` · `Valor inválido.` |
| `GET /debtors` | `status` | `Valor inválido.` |
| `/canteens/{id}`, `/debtors/{id}`, `/fiados/{id}` | `id` | `Valor inválido.` |
| `POST /auth/register` | `password` | `Senha é obrigatória` · `A senha precisa ter pelo menos 8 caracteres.` · `A senha precisa ter letras e números.` · `Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)` |
| `PATCH /users/me` | `name` | `O nome precisa ter pelo menos 2 letras.` · `O nome pode ter no máximo 40 caracteres.` |
| `PUT /users/me/password` | `currentPassword` | `Informe a senha atual.` · `Senha atual incorreta.` |
| `PUT /users/me/password` | `newPassword` | `A nova senha precisa ter pelo menos 8 caracteres.` · `A nova senha precisa ter letras e números.` · `Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)` · `A nova senha precisa ser diferente da atual.` |
| `GET /admin/attachments/cleanup-preview`, `POST /admin/attachments/backups` | `until` | `Informe o mês no formato AAAA-MM.` · `Escolha até o mês passado. Os comprovantes do mês atual não podem ser limpos.` · `Não há anexos até esse mês.` (só no `POST`) |
| `POST /admin/attachments/cleanups` | `confirmation` | `Digite LIMPAR ANEXOS para confirmar.` |
| `POST /admin/attachments/cleanups` | `backupId` | `Informe o backup.` |
| `PUT /settings/cash` | `openingBalanceCents` | `Informe o saldo de abertura.` · `O saldo de abertura deve ficar entre -R$ 9.999.999,99 e R$ 9.999.999,99.` |

As regras de cada campo estão em [API: lançamentos](transactions.md) e [API: cantinas](canteens.md); as do cadastro de usuário, em [API: autenticação](auth.md#post-authregister); as do perfil e da troca de senha, em [API: usuário logado](users.md). A regra da senha nova é a mesma no cadastro e na troca (`@StrongPassword`), e cada campo de senha volta com uma mensagem só.

Os `401` e `403` barrados antes de chegar no controller são escritos pelo `SecurityErrorHandler`; os demais, pelo `GlobalExceptionHandler`. Os dois ficam em `infra/` (ver [Arquitetura](../architecture.md#api)).

## Adicionando um erro novo

1. Crie a exceção em `infra/exception/exceptions`.
2. Trate-a no `GlobalExceptionHandler`, devolvendo um `ErrorResponse` com o status adequado.
3. Inclua a linha correspondente na tabela acima.

## Veja também

- [API: autenticação](auth.md)
- [API: usuário logado](users.md)
- [API: lançamentos](transactions.md)
- [API: comprovantes](attachments.md)
- [API: cantinas](canteens.md)
- [Arquitetura](../architecture.md)
- [Índice da documentação](../README.md)
