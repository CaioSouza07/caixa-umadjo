# API: comprovantes

Cada lançamento pode ter **um** comprovante: uma foto (JPEG ou PNG) ou um PDF. O arquivo fica no storage de anexos (disco local ou bucket S3, ver [Configuração](../configuration.md#armazenamento-de-anexos)) e o banco guarda só os metadados e a chave relativa ([ADR 0011](../adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)).

## Regras gerais

- Todas as rotas exigem `Authorization: Bearer <token>`. Sem token válido, a resposta é `401`.
- Qualquer usuário logado envia, troca, baixa e remove comprovantes, de lançamentos de **qualquer** `origin` (`MANUAL`, `CANTINA` ou `FIADO`).
- Até **5 MB** por arquivo. Só PDF, JPEG e PNG, conferidos pelo **conteúdo** (os primeiros bytes do arquivo), não pela extensão nem pelo `Content-Type` enviado: um `.exe` renomeado para `.pdf` é recusado, e um PNG chamado `foto.jpg` é aceito e salvo como `image/png`.
- O bucket é privado: o arquivo sempre passa pela API, pelo `GET /attachments/{id}/content`.
- O total guardado tem uma cota (`STORAGE_QUOTA_BYTES`, padrão 10 GB, ver [Configuração](../configuration.md#cota-de-armazenamento)). Um envio que passaria da cota responde `409` (ver [Cota](#cota)); a cota é liberada pela [limpeza de anexos antigos](#limpeza-de-anexos-antigos-admin).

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
| `GET` | `/admin/attachments/usage` | `ADMIN` | `200` com o uso e a cota |
| `GET` | `/admin/attachments/cleanup-preview?until=AAAA-MM` | `ADMIN` | `200` com o que a limpeza pegaria |
| `POST` | `/admin/attachments/backups` | `ADMIN` | `200` com o ZIP no corpo |
| `POST` | `/admin/attachments/cleanups` | `ADMIN` | `200` com o que foi limpo |
| `GET` | `/admin/attachments/cleanups` | `ADMIN` | `200` com o histórico |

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
| `archivedIn` | Nome do ZIP de backup quando o arquivo foi arquivado pela [limpeza de anexos antigos](#limpeza-de-anexos-antigos-admin); `null` enquanto o arquivo estiver no storage |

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
| O uso passaria da cota ([Cota](#cota)) | `409` | `Armazenamento cheio. Peça a um administrador para limpar anexos antigos.` |
| Lançamento não existe | `404` | `Lançamento não encontrado` |
| Falha do storage (rede, credencial, provedor fora) | `500` | `Erro interno no servidor` |

O `413` também aparece, com a mesma mensagem, para um arquivo pequeno com nome muito longo (ver [Limitações conhecidas](#limitações-conhecidas)).

Ordem das operações: o arquivo novo é gravado no storage **antes** de salvar no banco. Se o banco falhar, o arquivo recém-enviado é apagado (compensação; se nem isso der certo, fica um aviso no log). Na substituição, o arquivo antigo só é apagado **depois do commit**.

## Cota

Antes de gravar no storage, o `PUT /transactions/{id}/receipt` soma no banco o tamanho dos anexos ainda guardados (os arquivados não contam) e confere o uso **final**: `uso atual - comprovante substituído + arquivo novo`. Passou da cota, responde `409 Armazenamento cheio. Peça a um administrador para limpar anexos antigos.` e nada é gravado. Ficar **exatamente** na cota é permitido. Na troca, o comprovante antigo sai da conta (se ainda estiver guardado), então trocar por um arquivo do mesmo tamanho ou menor passa mesmo com a cota cheia (só não passa se o uso já estiver acima da cota, por exemplo depois de diminuir `STORAGE_QUOTA_BYTES`).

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
| Arquivo arquivado no backup ([limpeza](#limpeza-de-anexos-antigos-admin)) | `410` | `Comprovante arquivado no backup <arquivo>.` |
| `id` que não é UUID | `400` | `Dados inválidos`, com `details` em `id` |
| Falha do storage | `500` | `Erro interno no servidor` |

```bash
curl -H "Authorization: Bearer $TOKEN" -o nota.pdf "http://localhost:8080/attachments/<receiptId>/content?download=true"
```

## Exclusão do lançamento

`DELETE /transactions/{id}` também apaga o comprovante: a linha do anexo sai junto com o lançamento e o arquivo é apagado do storage depois do commit, com a mesma regra de aviso no log. Lançamentos `CANTINA`/`FIADO` continuam respondendo `409` e mantêm o comprovante.

## Limpeza de anexos antigos (`ADMIN`)

Os comprovantes enchem o armazenamento com o tempo. A limpeza tem 3 passos: escolher até quando limpar (`cleanup-preview`), gerar e baixar um ZIP de backup conferido (`backups`) e confirmar (`cleanups`). Os lançamentos continuam no app; só o arquivo sai do storage, e o `receipt` passa a trazer `archivedIn` com o nome do ZIP ([ADR 0015](../adr/0015-backup-zip-direto-para-o-usuario-com-openpdf.md)).

- Todas as rotas de `/admin/attachments` são só para `ADMIN`: `COMMON` recebe `403` e, sem token, `401`.
- O mês `until` vem sempre no formato `AAAA-MM` e precisa ser **anterior** ao mês atual (fuso de São Paulo, pelo `Clock` da API). Os erros saem em `details`, no campo `until`:

| `until` | Status | `details` |
|---|---|---|
| Ausente, vazio ou fora do formato (`2026-5`, `2026-13`, `maio`) | `400` | `until`: `Informe o mês no formato AAAA-MM.` |
| Mês atual ou depois | `400` | `until`: `Escolha até o mês passado. Os comprovantes do mês atual não podem ser limpos.` |

- Entram na limpeza os comprovantes **ainda guardados** (não arquivados) de lançamentos com data até o último dia de `until`. O mês do comprovante é o do **lançamento**, não o do envio.
- O ZIP **não fica guardado** no servidor (nem no bucket, nem no disco): existe só num arquivo temporário em `java.io.tmpdir` durante a requisição. O banco guarda o registro do backup e a lista exata dos anexos que entraram nele, e é essa lista que a limpeza usa.

### `GET /admin/attachments/usage`

```json
{ "usedBytes": 3355443, "quotaBytes": 10737418240, "count": 12 }
```

Tamanho e quantidade dos anexos ainda guardados, somados no banco (não consulta o provedor), e a cota configurada (`STORAGE_QUOTA_BYTES`).

### `GET /admin/attachments/cleanup-preview?until=2026-05`

```json
{ "until": "2026-05", "count": 12, "bytes": 3355443, "firstMonth": "2025-12", "lastMonth": "2026-05", "transactionCount": 58 }
```

| Campo | Descrição |
|---|---|
| `count`, `bytes` | Comprovantes que a limpeza pegaria e o tamanho somado |
| `firstMonth`, `lastMonth` | Mês do lançamento mais antigo e do mais recente com comprovante guardado até `until` |
| `transactionCount` | Lançamentos, com ou sem comprovante, de `firstMonth` a `until` (os que vão para o CSV e o PDF) |

Nada a limpar: `200` com `count: 0`, `bytes: 0`, `transactionCount: 0` e os dois meses `null` (o front mostra "Não há anexos até esse mês.").

### `POST /admin/attachments/backups`

Corpo `{ "until": "2026-05" }`. Gera, confere e entrega o backup numa requisição só: a resposta `200` é o próprio ZIP.

```bash
curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"until":"2026-05"}' \
  -D headers.txt -o backup.zip http://localhost:8080/admin/attachments/backups
sha256sum backup.zip   # igual ao X-Backup-Sha256 de headers.txt
```

| Cabeçalho | Valor |
|---|---|
| `Content-Type` | `application/zip` |
| `Content-Length` | Tamanho do ZIP |
| `Content-Disposition` | `attachment; filename="backup-caixa-umadjo-anexos-ate-2026-05.zip"` |
| `Cache-Control` | `no-store` |
| `X-Backup-Id` | Id do backup, usado no `POST /cleanups` |
| `X-Backup-Sha256` | SHA-256 do ZIP inteiro, em hexadecimal minúsculo |
| `X-Backup-Attachment-Count` | Comprovantes no ZIP |
| `X-Backup-Transaction-Count` | Lançamentos no CSV e no PDF |

O CORS expõe esses cabeçalhos ([Configuração](../configuration.md#cors)), então o front em outro domínio consegue lê-los.

**Conteúdo do ZIP** (`backup-caixa-umadjo-anexos-ate-<until>.zip`):

```
relatorio.pdf
lancamentos.csv
anexos/2025-12/05-oferta-do-culto-de-jovens-3dbdb3.pdf
anexos/2026-01/12-lanche-refri-gelado-7c1f0d.jpg
anexos/2026-01/12-lanche-refri-gelado-9a51b2.jpg
anexos/2026-02/01-comprovante-0b2f1c.png
```

- **Comprovantes:** `anexos/AAAA-MM/<dia>-<descrição>-<6 primeiros caracteres do id do anexo>.<ext>`, com o mês e o dia do lançamento. A descrição vai sem acento, em minúsculas, só com letras, números e `-`, cortada em 50 caracteres; sem nada aproveitável (só emoji ou símbolos), vira `comprovante`. A extensão vem do tipo detectado (`pdf`, `jpg`, `png`). Os nomes são válidos no Windows e únicos dentro do ZIP: se dois coincidirem mesmo com o id, o segundo ganha `-2`, o terceiro `-3`, e assim por diante. Entram como `STORED` (já são comprimidos), byte a byte iguais ao storage.
- **`lancamentos.csv`:** UTF-8 **com BOM** (abre no Excel com acentos), separador `;`, quebra de linha CRLF, colunas `data;descricao;tipo;valor;comprovante`, um lançamento por linha (todos de `firstMonth` a `until`, com ou sem comprovante), em ordem de data. `data` em `dd/mm/aaaa`; `tipo` `Entrada` ou `Saída` (Cantina conta como `Entrada`); `valor` sempre positivo, no formato `1234,56`; `comprovante` com o caminho do arquivo dentro do ZIP, `Arquivado em <ZIP>` se ele já tinha sido arquivado numa limpeza anterior, ou vazio se o lançamento não tem comprovante. Campos com `;`, aspas ou quebra de linha vão entre aspas, com as aspas dobradas. Campo que começa com `=`, `+`, `-`, `@`, tab ou CR ganha um `'` na frente, para o Excel não tratá-lo como fórmula (`=SOMA(1;2)` vira `'=SOMA(1;2)`).
- **`relatorio.pdf`:** o conteúdo da tela Relatório para `firstMonth`…`until`: título "Relatório do caixa · <período por extenso>", "Gerado em dd/mm/aaaa · Backup <ZIP>", saldo inicial, entradas, saídas e saldo final, mês a mês (inclusive meses zerados) e todos os lançamentos (mais recente primeiro), com a coluna Comprovante igual à do CSV e os totais de entradas e saídas. Os números são os mesmos do `GET /transactions/summary` para o período. Gerado com OpenPDF e a fonte Helvetica embutida na biblioteca, sem depender de fontes do sistema (funciona igual na imagem Docker). Caracteres fora da fonte (emoji, por exemplo) saem como `?` no PDF; no CSV ficam como estão. CSV e PDF entram como `DEFLATED`.

**Como o backup é gerado:**

1. Lê numa única fotografia do banco (transação `REPEATABLE READ` só de leitura) os comprovantes guardados, os lançamentos e os totais do período; nenhuma conexão com o banco fica aberta durante a leitura do storage, a montagem do ZIP ou o envio.
2. Monta o ZIP num temporário. Cada comprovante é lido **uma vez** do storage (`AttachmentStorage.open`) e copiado em streaming para um temporário próprio, calculando CRC-32 e SHA-256 no caminho, e de lá vai para o ZIP. Nada é montado em memória: um backup de ~110 MB rodou com `-Xmx256m` sem `OutOfMemoryError`.
3. **Confere:** reabre o ZIP e confirma que estão lá o CSV, o PDF e cada comprovante, com o mesmo tamanho e SHA-256, e mais nenhuma entrada.
4. Registra o backup como `READY`, com a lista dos anexos e o SHA-256 de cada um. Um backup `READY` anterior vira `DISCARDED` (só muda o status: não há arquivo para apagar). Dois backups gerados ao mesmo tempo terminam com um só `READY`.
5. Envia o ZIP e apaga o temporário no fim, com ou sem erro, inclusive se o cliente desconectar no meio ou antes de o envio começar.

| Situação | Status | `message` |
|---|---|---|
| `until` inválido ou não passado | `400` | `Dados inválidos`, com `details` em `until` (tabela acima) |
| Nenhum comprovante guardado até `until` | `400` | `Dados inválidos`, com `details: [{ "field": "until", "message": "Não há anexos até esse mês." }]`. Nada é gerado e o backup `READY` anterior continua valendo |
| Corpo ausente ou JSON inválido | `400` | `Corpo da requisição inválido` |
| O arquivo de um comprovante sumiu do storage | `500` | `Não foi possível gerar o backup: o arquivo de um comprovante não foi encontrado no armazenamento.` (o log traz a chave) |
| O arquivo no storage tem tamanho diferente do registrado | `500` | `Não foi possível gerar o backup: o arquivo de um comprovante está diferente do registrado.` |
| A conferência do ZIP falhou | `500` | `Não foi possível gerar o backup: a conferência do arquivo ZIP falhou. Tente de novo.` |
| Falha de disco ou do storage durante a geração | `500` | `Não foi possível gerar o backup. Tente de novo.` |

Em todos os `500`, nenhum backup é registrado e o temporário é apagado.

Se o download cair no meio do caminho, o backup já está `READY`, mas o usuário não tem o arquivo inteiro. O front só libera a limpeza depois de baixar o ZIP completo e conferir o `X-Backup-Sha256` (#25); gerar outro backup descarta o anterior. O log da API registra o download interrompido.

### `POST /admin/attachments/cleanups`

Corpo `{ "backupId": "…", "confirmation": "LIMPAR ANEXOS" }`. Resposta `200`:

```json
{ "count": 12, "bytesFreed": 3355443, "backupFileName": "backup-caixa-umadjo-anexos-ate-2026-05.zip" }
```

As conferências, nesta ordem:

| Situação | Status | `message` |
|---|---|---|
| `confirmation` diferente de `LIMPAR ANEXOS`, comparado sem diferenciar maiúsculas, acentos e espaços extras (`  límpar   anexos ` vale) | `400` | `Dados inválidos`, com `details: [{ "field": "confirmation", "message": "Digite LIMPAR ANEXOS para confirmar." }]` |
| Sem `backupId` | `400` | `Dados inválidos`, com `details: [{ "field": "backupId", "message": "Informe o backup." }]` |
| `backupId` inexistente | `404` | `Backup não encontrado` |
| Backup já usado, descartado ou com 24 h ou mais (exatamente 24 h já conta como vencido) | `409` | `Backup expirado ou já usado. Gere outro.` |

Numa transação só, a limpeza trava o backup e os anexos da lista dele, zera o `storage_key` e preenche `archived_in` com o nome do ZIP **só dos anexos do backup que ainda existem e continuam guardados**, marca o backup como `USED` e grava o histórico. **Depois do commit**, apaga os arquivos com `AttachmentStorage.delete`; uma falha ao apagar só registra aviso no log (o arquivo fica órfão no storage, mas o lançamento já aponta para o backup).

- Não entram: comprovantes enviados depois do backup, comprovantes **trocados** depois do backup (a troca cria outro anexo, com outro id) e comprovantes removidos ou lançamentos excluídos nesse meio tempo. `count` e `bytesFreed` contam só o que esta limpeza arquivou de fato (pode ser `0`).
- Dois pedidos simultâneos com o mesmo backup: um responde `200` e o outro `409`. Uma limpeza ao mesmo tempo que a troca, a remoção do comprovante ou a exclusão do lançamento não apaga o arquivo novo nem responde `500`: quem chegar primeiro vence, e a limpeza pula o que já não está como no backup.

### `GET /admin/attachments/cleanups`

Histórico das limpezas, a mais recente primeiro:

```json
[
  {
    "id": "0667d232-a74f-4982-8951-d75f8d565076",
    "createdAt": "2026-06-10T18:03:45.373961Z",
    "performedByName": "Admin",
    "attachmentCount": 12,
    "untilMonth": "2026-05",
    "firstMonth": "2025-12",
    "bytesFreed": 3355443,
    "backupFileName": "backup-caixa-umadjo-anexos-ate-2026-05.zip"
  }
]
```

`firstMonth` e `untilMonth` são os do backup usado; `performedByName` é o nome de quem fez a limpeza no momento (não muda se o nome mudar depois).

## Limitações conhecidas

Comportamentos do código atual, registrados no code review e no QA do #36, o do nome com mais de 150 caracteres no QA do #38 e os da limpeza na #24. Nenhum bloqueou o merge.

- **Pedidos simultâneos no mesmo lançamento.** As operações de comprovante leem o lançamento sem trava. Dois `PUT /transactions/{id}/receipt` ao mesmo tempo num lançamento sem comprovante respondem `200` os dois, mas só um fica no lançamento: o outro anexo fica órfão, com linha em `attachments` sem lançamento e arquivo no storage, e nada o apaga: a limpeza de anexos antigos só pega comprovantes ligados a lançamentos, e esse anexo continua contando no uso e na cota. Com um comprovante já existente, `PUT` e `DELETE /receipt` simultâneos tentam apagar o mesmo anexo anterior, e os que perdem respondem `500 Erro interno no servidor` em vez de `200` ou `404` (no log, `ObjectOptimisticLockingFailureException`); a transação desses pedidos volta e o arquivo que eles enviaram é apagado, então banco e storage ficam consistentes. Um cliente que repita o pedido (um duplo clique sem trava) basta para cair nesses casos. O front aceita um envio por vez no modal de lançamento e no "Anexar comprovante" do detalhe ([Front: comprovantes](../frontend.md#comprovante-no-modal)); duas abas ou duas pessoas mexendo no mesmo lançamento ainda podem cair neles.
- **Nome de arquivo muito longo responde `413`.** O Tomcat limita o tamanho dos cabeçalhos de cada parte do multipart, e o nome do arquivo vai num deles. No QA, a partir de uns 430 bytes no nome (400 caracteres ASCII passam e 440 não; com acentos ou emojis, que ocupam mais bytes, o limite chega antes), o parser recusa a parte e a API responde `413 Arquivo muito grande: o máximo é 5 MB.`, mesmo com o arquivo pequeno. O corte do nome em 150 caracteres não chega a rodar nesse caso. O front corta o nome enviado em 200 bytes UTF-8, então pela tela isso não acontece.
- **Nome com mais de 150 caracteres perde a extensão.** O corte em 150 caracteres (`sanitizeName`) tira o fim do nome, onde fica a extensão: `aaaa…a-nota.pdf` com 309 caracteres fica salvo como 150 `a`. O `contentType` continua certo, mas o `fileName` (e o nome do `Content-Disposition`) sai sem extensão, e quem baixa pode receber o arquivo sem ela.
- **PDF com bytes antes do `%PDF-` é recusado.** A especificação do PDF tolera lixo antes do cabeçalho, mas a API confere a assinatura no começo do arquivo. PDFs gerados por apps e scanners comuns começam com `%PDF-`.
- **O conteúdo além da assinatura não é validado.** Um arquivo que começa com a assinatura de PNG, mas não é uma imagem válida, é aceito.
- **Upload para o S3 não é repetido numa falha de rede.** O arquivo é enviado em streaming, direto do multipart, e esse stream não pode ser relido: se a conexão com o provedor cair no meio, a nova tentativa automática do SDK não acontece e a resposta é `500` (o banco não guarda nada). Basta enviar de novo.
- **No S3, o log de uma falha do storage não traz a cadeia de causas.** A `StorageException` leva a classe e a mensagem do erro do SDK, mas não a exceção original, então o stack trace do SDK (timeout, TLS, DNS) não aparece no log.
- **A cota é conferida sem trava.** Dois envios simultâneos podem passar juntos pela conferência e deixar o uso um pouco acima da cota (no máximo 5 MB por envio a mais). O envio seguinte já responde `409`.
- **O backup é gerado antes de a resposta começar.** Montar e conferir o ZIP leva o tempo de ler todos os comprovantes do storage, e só então o download começa. Se o cliente desistir nesse meio tempo, a geração vai até o fim, o backup é registrado como `READY` e o temporário é apagado quando o envio falha.
- **Durante a geração, o temporário ocupa no disco o tamanho do ZIP** (mais o do maior comprovante, durante a cópia). No Render gratuito, o disco do container precisa caber o backup; um backup grande pode ser dividido escolhendo um `until` mais antigo primeiro.
- **O backup não tem limite de tamanho nem de tempo.** Um período com muitos comprovantes gera um ZIP grande numa requisição só; um proxy com timeout curto pode cortar o download.

## Veja também

- [API: lançamentos](transactions.md)
- [API: erros](errors.md)
- [Configuração: armazenamento de anexos](../configuration.md#armazenamento-de-anexos)
- [Banco de dados](../database.md#attachments)
- [ADR 0011](../adr/0011-anexos-via-protocolo-s3-com-local-para-dev.md)
- [ADR 0015](../adr/0015-backup-zip-direto-para-o-usuario-com-openpdf.md)
- [Índice da documentação](../README.md)
