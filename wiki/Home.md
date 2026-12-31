# Músicas

Bem-vindo à Wiki do **Músicas**, um reprodutor de áudio nativo para Android escrito em **Java puro** (`android.*`), sem Gradle, sem Kotlin, sem WebView e sem bibliotecas externas.

## Visão geral

- **Versão atual:** `4.3.1` (`versionCode: 40301`)
- **Compatibilidade:** Android 8.0 (API 26) até Android 15 (API 35)
- **Motor de áudio:** `MediaExtractor` + `MediaCodec` + `AudioTrack` (`WRITE_NON_BLOCKING`)
- **Segundo plano:** `PlaybackService` em primeiro plano (`mediaPlayback`) + `MediaSession` + `PARTIAL_WAKE_LOCK`
- **Interface:** 100% customizada do zero no tema **Monokai Pro** (Automático, Claro ou Escuro)
- **Playlists:** suporte completo a arquivos `.m3u` (`#EXTM3U` / `#PLAYLIST` / `#EXTINF`)
- **Backup:** `BackupAgent` + Auto Backup nativo e portabilidade JSON v3
- **Licença:** Domínio público (**Unlicense**)

## Navegação

- [[Recursos e Interface|Recursos-e-Interface]] — tema Monokai Pro, cores de destaque, menu hambúrguer/barra lateral e controles customizados.
- [[Motor de Áudio e Segundo Plano|Motor-de-Audio-e-Segundo-Plano]] — pipeline de áudio nativo, `PlaybackService`, `AudioFocus` e retentativa silenciosa.
- [[Playlists M3U|Playlists-M3U]] — criação, edição, persistência dupla, importação e exportação `.m3u`.
- [[Backup e Portabilidade|Backup-e-Portabilidade]] — backup automático do Android e formato JSON v3 em Configurações.
- [[Compilação e Instalação|Compilacao-e-Instalacao]] — compilação no Debian 12+ usando `make` e estrutura plana do projeto.
- [[Workflow e Publicação|Workflow-e-Publicacao]] — automação de APK, Releases, GitHub Pages e sincronização automática da Wiki.
- [[Solução de Problemas|Solucao-de-Problemas]] — permissões, bateria em segundo plano, falhas de reprodução e build.
- [[Changelog|Changelog]] — histórico completo de versões sincronizado automaticamente com `CHANGELOG.md`.

## Links rápidos

- **Página de download:** publicada via GitHub Pages em um único arquivo `index.html`.
- **Compilação local:** basta executar `make` na raiz do repositório em Debian 12+.
- **Código-fonte:** estruturado em diretório plano na raiz (`AndroidManifest.xml`, `MusicPlayer.java`, `Makefile`, `index.html`).
