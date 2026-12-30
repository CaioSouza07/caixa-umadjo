# 0015. Backup ZIP direto para o usuário, com relatório em PDF gerado pelo OpenPDF

- Status: Aceito
- Data: 2026-12-30
- PR: #49

## Contexto

A limpeza de anexos antigos (#24) tira os comprovantes do storage para liberar espaço, e antes disso precisa entregar ao administrador um backup conferido: os arquivos, um CSV dos lançamentos e o relatório do período em PDF, igual à tela Relatório. Restrições:

- Guardar o ZIP no bucket ocuparia justamente o espaço que a limpeza quer liberar (o Supabase gratuito tem cerca de 1 GB), e o disco do Render gratuito é efêmero.
- A API roda com 512 MB de memória no Render: o backup de um período longo pode passar de 100 MB e não cabe num `byte[]`.
- O PDF precisa sair com acentos certos também na imagem Docker (`eclipse-temurin:21-jre-alpine`), que não tem fontes instaladas.
- A limpeza só pode apagar o que comprovadamente foi para o ZIP.

## Decisão

- **O ZIP vai direto para o usuário e não fica guardado em lugar nenhum do servidor.** O `POST /admin/attachments/backups` monta o ZIP num arquivo temporário em `java.io.tmpdir`, confere, registra e envia na mesma requisição, e apaga o temporário no fim, com ou sem erro, inclusive quando o cliente desconecta. O banco guarda só o registro do backup (nome, tamanho, SHA-256, contagens, status) e a lista exata dos anexos que entraram nele (`attachment_backup_items`), que é o que a limpeza usa.
- **Tudo em streaming.** Cada comprovante é lido uma vez do `AttachmentStorage` e copiado para um temporário próprio, calculando CRC-32 e SHA-256 no caminho (uma entrada `STORED` precisa do CRC e do tamanho antes dos bytes); de lá vai para o ZIP, e o temporário é apagado. A conferência relê o ZIP e compara tamanho e SHA-256 de cada comprovante. Nenhuma conexão com o banco fica presa durante a leitura do storage, a montagem ou o envio (dados lidos numa transação `REPEATABLE READ` curta e `spring.jpa.open-in-view` desligado).
- **O relatório em PDF é gerado no servidor com o OpenPDF** (`com.github.librepdf:openpdf`, 3.0.7, pacote `org.openpdf.text`). Licença dupla **LGPL 2.1 / MPL 2.0**: usamos a biblioteca sem modificá-la, como dependência do Maven, o que as duas licenças permitem num projeto de código fechado ou aberto. Todas as dependências transitivas dela são opcionais (`icu4j`, Bouncy Castle, FOP) e não entram no jar. O PDF usa a fonte Helvetica padrão do PDF, com as métricas (AFM) dentro do próprio jar e codificação WinAnsi (cp1252): os acentos do português saem certos sem nenhuma fonte do sistema. Caracteres fora dessa codificação (emoji, por exemplo) são trocados por `?` antes de ir para o PDF, para não quebrar o backup.
- As classes que montam o ZIP, o CSV e o PDF ficam em `domain/attachment/backup`, sem Spring nem banco, recebendo `OutputStream`/`AttachmentStorage`, e são testadas com `@TempDir` e um storage em memória.

## Consequências

- O backup não ocupa espaço no bucket, e não há ZIP antigo para limpar depois. Em compensação, se o download cair no meio, o arquivo se perde: o backup fica `READY`, e o front só libera a limpeza depois de baixar o ZIP inteiro e conferir o `X-Backup-Sha256` (#25). Basta gerar outro, o que descarta o anterior.
- O disco temporário do container precisa caber o ZIP do período (mais o maior comprovante durante a cópia). Num período muito grande, o administrador limpa em partes, escolhendo um mês mais antigo primeiro.
- A memória não cresce com o tamanho do backup: um backup de ~110 MB rodou com `-Xmx256m` sem `OutOfMemoryError`, com o heap comprometido em ~110 MB depois dele.
- O PDF não depende de fontes do sistema, mas só desenha o que cabe no cp1252: emoji e outros símbolos fora dele aparecem como `?` no PDF (o CSV, em UTF-8, guarda o texto original). Trocar por uma fonte TrueType embutida no projeto resolveria, ao custo de versionar o arquivo da fonte e de um PDF maior.
- O OpenPDF é uma dependência nova a acompanhar. Uma versão maior pode mudar de pacote (a 3.x já mudou de `com.lowagie` para `org.openpdf`); o uso fica isolado no `BackupPdfWriter`.

## Veja também

- [API: comprovantes](../api/attachments.md#limpeza-de-anexos-antigos-admin)
- [Banco de dados](../database.md#attachment_backups)
- [ADR 0011](0011-anexos-via-protocolo-s3-com-local-para-dev.md)
- [Índice dos ADRs](README.md)
