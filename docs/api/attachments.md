# API: comprovantes

Cada lançamento pode ter **um** comprovante: uma foto (JPEG ou PNG) ou um PDF. O arquivo fica no storage de anexos (disco local ou bucket S3, ver [Configuração](../configuration.md#armazenamento-de-anexos)) e o banco guarda só os metadados e a chave relativa ([ADR 0011](../adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)).

## Regras gerais

- Todas as rotas exigem `Authorization: Bearer <token>`. Sem token válido, a resposta é `401`.
- Qualquer usuário logado envia, troca, baixa e remove comprovantes, de lançamentos de **qualquer** `origin` (`MANUAL`, `CANTINA` ou `FIADO`).
- Até **5 MB** por arquivo. Só PDF, JPEG e PNG, conferidos pelo **conteúdo** (os primeiros bytes do arquivo), não pela extensão nem pelo `Content-Type` enviado: um `.exe` renomeado para `.pdf` é recusado, e um PNG chamado `foto.jpg` é aceito e salvo como `image/png`.
- O bucket é privado: o arquivo sempre passa pela API, pelo `GET /attachments/{id}/content`.

| Tipo | Assinatura conferida | `contentType` salvo | Extensão da chave |
|---|---|---|---|
| PDF | `%PDF-` | `application/pdf` | `.pdf` |
| JPEG | `FF D8 FF` | `image/jpeg` | `.jpg` |
| PNG | `89 50 4E 47 0D 0A 1A 0A` | `image/png` | `.png` |

## Endpoints

| Método | Rota | Acesso | Sucesso |
|---|---|---|---|
| `PUT` | `/transactions/{id}/receipt` | Logado | `200` com o lançamento atualizado |
| `DELETE` | `/transactions/{id}/receipt` | Logado | `204` sem corpo |
| `GET` | `/attachments/{id}/content` | Logado | `200` com o arquivo |

## `receipt` no lançamento

Todo lançamento devolvido por `/transactions` (inclusive na lista) traz o campo `receipt`:

```json
{
  "id": "3dbdb30a-769b-4799-b074-aafa12d6086d",
  "date": "2026-11-15",
  "description": "Oferta do culto de jovens",
  "type": "IN",
  "origin": "MANUAL",
  "amountCents": 35000,
  "createdAt": "2026-11-15T13:00:00.123456Z",
  "updatedAt": "2026-11-15T13:00:00.123456Z",
  "receipt": {
    "id": "7c1f0d3e-5a4b-4f7e-9a51-0b2f1c9d8e77",
    "fileName": "nota.pdf",
    "contentType": "application/pdf",
    "sizeBytes": 183422,
    "archivedIn": null
  }
}
```

Sem comprovante, `"receipt": null`.

| Campo | Descrição |
|---|---|
| `id` | Id do anexo, usado no `GET /attachments/{id}/content` |
| `fileName` | Nome enviado, sem o caminho, sem caracteres de controle e cortado em 150 caracteres (pelo fim, então um nome maior perde a extensão). Sem nome, vira `comprovante.<ext>` |
| `contentType` | Tipo detectado pelo conteúdo |
| `sizeBytes` | Tamanho em bytes |
| `archivedIn` | Nome do ZIP de backup quando o arquivo for arquivado pela limpeza de anexos (#24); `null` enquanto o arquivo estiver no storage |

A chave do storage (`AAAA/MM/<uuid>.<ext>`) não sai na API.

## `PUT /transactions/{id}/receipt`

`multipart/form-data` com o arquivo no campo `file`. Envia o comprovante e, se o lançamento já tinha um, **substitui** o anterior. Responde `200` com o lançamento, já com o `receipt` novo. O `updatedAt` do lançamento não muda.

```bash
curl -X PUT -H "Authorization: Bearer $TOKEN" -F file=@nota.pdf http://localhost:8080/transactions/<id>/receipt
```

| Situação | Status | `message` |
|---|---|---|
| Sem o campo `file`, arquivo vazio ou requisição que não é multipart | `400` | `Dados inválidos`, com `details: [{ "field": "file", "message": "Selecione um arquivo." }]` |
| Tipo não permitido | `400` | `Dados inválidos`, com `details: [{ "field": "file", "message": "Envie um arquivo PDF, JPG ou PNG." }]` |
| Corpo multipart malformado (sem `boundary`, corpo corrompido) | `400` | `Requisição inválida` |
| Maior que 5 MB (limite do multipart: 5 MB por arquivo e 6 MB por requisição) | `413` | `Arquivo muito grande: o máximo é 5 MB.` |
| Lançamento não existe | `404` | `Lançamento não encontrado` |
| Falha do storage (rede, credencial, provedor fora) | `500` | `Erro interno no servidor` |

O `413` também aparece, com a mesma mensagem, para um arquivo pequeno com nome muito longo (ver [Limitações conhecidas](#limitações-conhecidas)).

Ordem das operações: o arquivo novo é gravado no storage **antes** de salvar no banco. Se o banco falhar, o arquivo recém-enviado é apagado (compensação; se nem isso der certo, fica um aviso no log). Na substituição, o arquivo antigo só é apagado **depois do commit**.

## `DELETE /transactions/{id}/receipt`

Remove o comprovante do lançamento. `204` sem corpo. Lançamento sem comprovante: `404 Comprovante não encontrado`; lançamento inexistente: `404 Lançamento não encontrado`.

A linha do anexo sai do banco na hora; o arquivo é apagado do storage **depois do commit**. Se a remoção do arquivo falhar, a resposta continua `204` e fica um aviso no log (o arquivo fica órfão no storage).

## `GET /attachments/{id}/content`

Devolve o arquivo em streaming, sem carregar tudo na memória.

| Cabeçalho | Valor |
|---|---|
| `Content-Type` | O tipo detectado no envio (`application/pdf`, `image/jpeg` ou `image/png`) |
| `Content-Length` | O tamanho em bytes |
| `Content-Disposition` | `inline; filename*=UTF-8''<nome>` (o navegador abre o arquivo). Com `?download=true`, `attachment; filename*=UTF-8''<nome>` (o navegador baixa). O nome vai codificado em UTF-8 ([RFC 5987](https://www.rfc-editor.org/rfc/rfc5987)): `recibo de março.jpg` vira `recibo%20de%20mar%C3%A7o.jpg` |

| Situação | Status | `message` |
|---|---|---|
| Anexo não existe | `404` | `Comprovante não encontrado` |
| A linha existe, mas o arquivo sumiu do storage | `404` | `Arquivo do comprovante não encontrado.` (o log da API registra a chave) |
| Arquivo arquivado no backup (#24) | `410` | `Comprovante arquivado no backup <arquivo>.` |
| `id` que não é UUID | `400` | `Dados inválidos`, com `details` em `id` |
| Falha do storage | `500` | `Erro interno no servidor` |

```bash
curl -H "Authorization: Bearer $TOKEN" -o nota.pdf "http://localhost:8080/attachments/<receiptId>/content?download=true"
```

## Exclusão do lançamento

`DELETE /transactions/{id}` também apaga o comprovante: a linha do anexo sai junto com o lançamento e o arquivo é apagado do storage depois do commit, com a mesma regra de aviso no log. Lançamentos `CANTINA`/`FIADO` continuam respondendo `409` e mantêm o comprovante.

## Limitações conhecidas

Comportamentos do código atual, registrados no code review e no QA do #36 e, o do nome com mais de 150 caracteres, no QA do #38. Nenhum bloqueou o merge.

- **Pedidos simultâneos no mesmo lançamento.** As operações de comprovante leem o lançamento sem trava. Dois `PUT /transactions/{id}/receipt` ao mesmo tempo num lançamento sem comprovante respondem `200` os dois, mas só um fica no lançamento: o outro anexo fica órfão, com linha em `attachments` sem lançamento e arquivo no storage, e nada o apaga (a limpeza é da #24). Com um comprovante já existente, `PUT` e `DELETE /receipt` simultâneos tentam apagar o mesmo anexo anterior, e os que perdem respondem `500 Erro interno no servidor` em vez de `200` ou `404` (no log, `ObjectOptimisticLockingFailureException`); a transação desses pedidos volta e o arquivo que eles enviaram é apagado, então banco e storage ficam consistentes. Um cliente que repita o pedido (um duplo clique sem trava) basta para cair nesses casos. O front aceita um envio por vez no modal de lançamento e no "Anexar comprovante" do detalhe ([Front: comprovantes](../frontend.md#comprovante-no-modal)); duas abas ou duas pessoas mexendo no mesmo lançamento ainda podem cair neles.
- **Nome de arquivo muito longo responde `413`.** O Tomcat limita o tamanho dos cabeçalhos de cada parte do multipart, e o nome do arquivo vai num deles. No QA, a partir de uns 430 bytes no nome (400 caracteres ASCII passam e 440 não; com acentos ou emojis, que ocupam mais bytes, o limite chega antes), o parser recusa a parte e a API responde `413 Arquivo muito grande: o máximo é 5 MB.`, mesmo com o arquivo pequeno. O corte do nome em 150 caracteres não chega a rodar nesse caso. O front corta o nome enviado em 200 bytes UTF-8, então pela tela isso não acontece.
- **Nome com mais de 150 caracteres perde a extensão.** O corte em 150 caracteres (`sanitizeName`) tira o fim do nome, onde fica a extensão: `aaaa…a-nota.pdf` com 309 caracteres fica salvo como 150 `a`. O `contentType` continua certo, mas o `fileName` (e o nome do `Content-Disposition`) sai sem extensão, e quem baixa pode receber o arquivo sem ela.
- **PDF com bytes antes do `%PDF-` é recusado.** A especificação do PDF tolera lixo antes do cabeçalho, mas a API confere a assinatura no começo do arquivo. PDFs gerados por apps e scanners comuns começam com `%PDF-`.
- **O conteúdo além da assinatura não é validado.** Um arquivo que começa com a assinatura de PNG, mas não é uma imagem válida, é aceito.
- **Upload para o S3 não é repetido numa falha de rede.** O arquivo é enviado em streaming, direto do multipart, e esse stream não pode ser relido: se a conexão com o provedor cair no meio, a nova tentativa automática do SDK não acontece e a resposta é `500` (o banco não guarda nada). Basta enviar de novo.
- **No S3, o log de uma falha do storage não traz a cadeia de causas.** A `StorageException` leva a classe e a mensagem do erro do SDK, mas não a exceção original, então o stack trace do SDK (timeout, TLS, DNS) não aparece no log.
- **O `Content-Disposition` não é legível pelo front por padrão em outra origem.** O CORS não expõe esse cabeçalho (`Access-Control-Expose-Headers`); o front usa o `fileName` do `receipt`.

## Veja também

- [API: lançamentos](transactions.md)
- [API: erros](errors.md)
- [Configuração: armazenamento de anexos](../configuration.md#armazenamento-de-anexos)
- [Banco de dados](../database.md#attachments)
- [ADR 0011](../adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)
- [Índice da documentação](../README.md)
