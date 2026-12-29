# 0012. Compressão das fotos de comprovante no navegador, antes do upload

- Status: Aceito
- Data: 2026-12-29
- PR: #38

## Contexto

Os comprovantes ficam no storage de anexos ([ADR 0011](0011-anexos-via-protocolo-s3-com-local-para-dev.md)), e o de produção é pequeno: o Supabase gratuito tem cerca de 1 GB. Uma foto de celular tem de 3 a 5 MB; comprimida, cai para 200 a 400 KB e continua legível (issue #19). A API aceita até 5 MB por arquivo e confere só a assinatura (os primeiros bytes), sem decodificar a imagem. A issue #19 proíbe biblioteca nova no front.

## Decisão

- **A foto é comprimida no navegador, antes do `PUT /transactions/{id}/receipt`.** A API continua recebendo e guardando o arquivo como chega, sem redimensionar nem recomprimir.
- **Regra única**, em `compressImage` (`src/lib/image.js`), com APIs do próprio navegador (`createImageBitmap` e `canvas`): só JPEG e PNG; no máximo 1600 px no maior lado, sem ampliar; rotação do EXIF aplicada; fundo branco; saída JPEG com qualidade 0,8 e extensão `.jpg`; o EXIF não é copiado. PDF vai como está.
- **O original é o plano B.** Se o resultado não ficar menor, ou se a compressão falhar (navegador sem suporte, imagem corrompida), vai o original, e aí vale o limite de 5 MB.
- **O limite de 5 MB é conferido depois da compressão**, para uma foto maior que isso poder ser enviada.
- A função fica em `lib/`, fora de `features/transactions`, para os anexos das Tabelas (#26) usarem a mesma regra.

## Consequências

- Cada foto ocupa poucas centenas de KB no storage e na banda da API, em vez de alguns MB. No PR, uma foto de 5,3 MB chegou com 214 KB.
- A localização e os outros dados do EXIF não chegam ao servidor.
- O tamanho do que fica guardado depende do cliente: quem envia direto pela API (por exemplo, com `curl`), ou um navegador em que a compressão falhe, guarda o original, até 5 MB.
- A compressão roda na thread principal e depende de `createImageBitmap` e `canvas.toBlob`. Num celular mais simples, uma foto muito grande pode travar a tela por um instante ou falhar por falta de memória; aí vai o original. Não foi medido em aparelho real.
- O arquivo guardado não é o original: um PNG comprimido vira JPEG, e a foto original não fica em lugar nenhum. Um PNG pequeno e simples, que ficaria maior em JPEG, vai como PNG.
- Mudar a regra (tamanho, qualidade, formato) é mudar só `compressImage`; comprimir também no servidor pediria um ADR novo.

## Veja também

- [Front: compressão de imagem](../frontend.md#compressão-de-imagem)
- [API: comprovantes](../api/attachments.md)
- [ADR 0011](0011-anexos-via-protocolo-s3-com-local-para-dev.md)
- [Índice dos ADRs](README.md)
