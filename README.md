# Músicas

Player de música nativo para Android em Java puro (`android.*`), sem Gradle, sem Kotlin, sem WebView e sem bibliotecas externas.

## Recursos

- Motor de áudio nativo com `MediaExtractor` + `MediaCodec` + `AudioTrack` (`WRITE_NON_BLOCKING`)
- Recuperação silenciosa em erros de reprodução (até 3 tentativas a partir do ponto da falha)
- Gerenciamento completo de `AudioFocus` e pausa automática ao desconectar fones/Bluetooth
- Página **Álbuns** em grade de 3 colunas abaixo de **Todas as músicas**, com visualização dedicada do álbum (capa ampliada, controles e faixas)
- Playlists no formato `.m3u` (criação, edição, importação/exportação via SAF e listagem em **Reprodução** no painel lateral)
- Interface customizada do zero no tema **Monokai Pro** (Automático, Claro ou Escuro + 6 cores de destaque)
- Menu hambúrguer no celular e barra lateral fixa em telas grandes (`>= 600dp`), com **Configurações** sempre na última posição
- Backup automático nativo do Android (`BackupAgent` + Auto Backup)
- Portabilidade JSON (v3) disponível na página de Configurações
- Visualizador integrado do `CHANGELOG.md`

## Compilação (Debian 12+)

Na raiz do projeto, execute:

```bash
make
```

O `Makefile` baixa automaticamente o Eclipse Temurin JDK 17 portátil e o Android SDK 35 mínimo em `.build/`, compila com `aapt2`, `javac`, `d8`, `zipalign` e `apksigner`, e gera o APK em `.build/out/`.

Outros comandos úteis:

- `make help` — lista os comandos disponíveis
- `make release` — compila o APK de release (aceita `KEYSTORE`, `KEY_ALIAS`, `STORE_PASS` e `KEY_PASS`)
- `make install` — instala o APK debug via `adb`
- `make clean` — limpa saídas de compilação
- `make distclean` — remove toda a pasta `.build/`

## Página de download

A página web é um único arquivo `index.html` escrito em HTML, CSS e JavaScript puros (sem React ou frameworks externos), publicado automaticamente pelo workflow `.github/workflows/build.yml` no GitHub Pages com apenas `index.html` e `.nojekyll`. Ela busca automaticamente o APK mais recente, o `.zip` da release atual e o link do repositório no GitHub.

## Wiki

A documentação completa fica na pasta [`wiki/`](./wiki/) e é publicada automaticamente na aba **Wiki** do repositório pelo job `publish-wiki` em `.github/workflows/build.yml` (incluindo o `CHANGELOG.md` como `Changelog.md`).

Para ativar na primeira vez, habilite **Wikis** em *Settings → Features* no GitHub e salve a primeira página uma única vez na aba Wiki.

## Licença

Este projeto é disponibilizado em **domínio público** sob os termos da licença [Unlicense](./LICENSE).
