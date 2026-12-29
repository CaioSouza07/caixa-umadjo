# 0011. Anexos via protocolo S3, com implementação local para dev

- Status: Aceito
- Data: 2026-12-29
- PR: #PR_NUMBER

## Contexto

Cada lançamento pode ter um comprovante (foto ou PDF). O deploy previsto é a API no Render, o banco e os arquivos no Supabase e o front na Vercel. No Render gratuito o disco é efêmero (some a cada deploy ou quando o serviço dorme) e a memória é de 512 MB, então em produção os arquivos não podem ficar no disco da API nem ser carregados inteiros na memória.

Ao mesmo tempo, o código não deve depender do Supabase. O banco já é acessado por JDBC e SQL padrão; para arquivos, o equivalente é o protocolo S3, que Supabase Storage, Cloudflare R2, Backblaze B2, AWS S3 e MinIO implementam. Em dev, no Docker, nos testes e na CI, não deve ser preciso ter um bucket.

A issue original pedia este registro como ADR 0009, mas esse número já era do ADR das telas que buscam os próprios dados; este ficou com o próximo número livre.

## Decisão

- **Interface única.** Todo acesso a arquivo passa por `AttachmentStorage` (`save`, `open`, `delete`), em `infra/storage`. Services e controllers não sabem onde o arquivo está.
- **Duas implementações, escolhidas por `STORAGE_TYPE`.** `local` (padrão) grava no disco, num diretório configurável (`STORAGE_PATH`), e serve para dev, Docker, testes e CI, sem variável nova. `s3` fala com qualquer provedor compatível pelo **AWS SDK for Java v2** (`software.amazon.awssdk:s3`, versão pelo BOM), com `endpointOverride`, `forcePathStyle` e checksums só quando exigidos (`WHEN_REQUIRED`), porque vários provedores fora da AWS recusam os checksums que o SDK manda por padrão.
- **Nada de SDK do Supabase** nem de outro provedor. O que muda entre provedores é só configuração (endpoint, região, path-style), documentada em [Configuração](../configuration.md#armazenamento-de-anexos). Só `infra/storage` importa classes da AWS; erros do SDK viram `StorageException`, uma exceção própria.
- **Bucket privado, com o arquivo sempre passando pela API.** O download é só por `GET /attachments/{id}/content`, com a autorização do Spring Security. Não usamos URL pública do bucket, policies/RLS do Storage do Supabase nem transformação de imagem do provedor.
- **O banco guarda só a chave relativa** (`AAAA/MM/<uuid>.<ext>`), nunca URL nem nome do provedor. Migrar os arquivos para outro provedor não muda nada no banco.
- **Falhar cedo.** Com `STORAGE_TYPE=s3`, a API não sobe se faltar alguma variável `STORAGE_S3_*` (a mensagem diz quais) e faz um `HeadBucket` na subida: bucket inexistente ou credencial errada derrubam o deploy, não o primeiro upload.
- **Banco e storage não são uma transação só.** O arquivo é gravado antes da linha; se a transação do banco não confirmar, o arquivo novo é apagado (compensação). Arquivos substituídos ou removidos só são apagados depois do commit. Se essa remoção falhar, fica um aviso no log: arquivo órfão é melhor que lançamento apontando para arquivo apagado.

## Consequências

- Trocar de provedor (Supabase, R2, B2, AWS, MinIO) é trocar variáveis de ambiente, sem mudar código nem dados no banco.
- Todo download consome banda e CPU da API. Se o tráfego pesar, a melhoria prevista é a URL pré-assinada (também padrão S3), sem trocar a interface.
- A CI não exercita o caminho S3 contra um provedor real: os testes usam um `S3Client` mockado. O teste contra um bucket de verdade é manual, seguindo o "Como testar" da issue #18. S3 local no Docker (MinIO) e testes com Testcontainers ficam para uma issue própria.
- Arquivos órfãos podem sobrar no storage quando a remoção depois do commit ou a compensação falham. A limpeza e o backup dos anexos ficam para a issue #24.
- O AWS SDK aumenta o `.jar` da API. Só o cliente HTTP síncrono é usado; o cliente Netty (assíncrono) é excluído da dependência.

## Veja também

- [API: comprovantes](../api/attachments.md)
- [Configuração: armazenamento de anexos](../configuration.md#armazenamento-de-anexos)
- [Banco de dados](../database.md#attachments)
- [Arquitetura](../architecture.md#api)
- [Índice dos ADRs](README.md)
