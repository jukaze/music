# Workflow e Publicação

O arquivo `.github/workflows/build.yml` automatiza três tarefas a cada `push` em `main`/`master` (ou disparo manual via `workflow_dispatch`):

1. **`build-release`** — compila o APK de release assinado, gera `SHA256SUMS.txt`, extrai as notas da versão atual a partir de `CHANGELOG.md` e publica a Release no GitHub.
2. **`deploy-pages`** — gera `dist/index.html` (preenchendo o repositório automaticamente no lugar de `__GITHUB_REPO__`) e `dist/.nojekyll`, publicando apenas esses dois arquivos no GitHub Pages.
3. **`publish-wiki`** — sincroniza automaticamente todos os arquivos Markdown de `wiki/` e copia `CHANGELOG.md` como `Changelog.md` para o repositório `.wiki.git` do GitHub.

## Secrets necessários para assinatura do APK

Configure em **Settings → Secrets and variables → Actions**:

| Secret | Descrição |
| :--- | :--- |
| `KEYSTORE_BASE64` | Arquivo `.keystore` codificado em Base64 (`base64 -w 0 release.keystore`). |
| `KEY_ALIAS` | Alias da chave dentro da keystore. |
| `KEYSTORE_PASS` | Senha da keystore (aceita fallback para `KEY_PASS`). |
| `KEY_PASS` | Senha da chave (aceita fallback para `KEYSTORE_PASS`). |

## Ativar a publicação automática da Wiki (primeira vez)

O GitHub só cria o repositório `<usuario>/<repo>.wiki.git` depois que a Wiki é habilitada e a primeira página é salva uma única vez:

1. No repositório no GitHub, acesse **Settings → General → Features** e marque **Wikis**.
2. Abra a aba **Wiki** e clique em **Create the first page** → **Save Page** (qualquer texto inicial serve).
3. A partir daí, todo `push` em `main`/`master` (ou execução manual do workflow) sobrescreverá e atualizará automaticamente todas as páginas da Wiki a partir da pasta `wiki/` e do arquivo `CHANGELOG.md`.

> **Permissões:** o workflow já declara `contents: write`, suficiente para enviar commits para `.wiki.git` usando o `GITHUB_TOKEN` automático. Confirme em **Settings → Actions → General → Workflow permissions** que **Read and write permissions** está ativo.

## Gatilhos

- **Push em `main` ou `master`:** executa `build-release`, `deploy-pages` e `publish-wiki`.
- **Push de tag `v*`:** executa `build-release` usando a tag enviada.
- **Execução manual (`workflow_dispatch`):** executa todos os jobs.
