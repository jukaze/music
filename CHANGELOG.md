# Changelog

## 4.4.0 - 2026-12-31 - 19:02: 4 mudanças (0 bugs corrigidos)

- Nova página **Álbuns** abaixo de **Todas as músicas** no painel lateral e menu hambúrguer, com visualização em grade de 3 colunas
- Agrupamento automático das músicas do mesmo álbum ordenado por número da faixa e título (com busca por álbum e `:artista`)
- Página dedicada ao tocar em um álbum com capa ampliada animada no topo e botões **Reproduzir**, **Aleatório** e **Adicionar à playlist**
- Lista completa das músicas do álbum abaixo dos controles, com reprodução direta e adição rápida a playlists

## 4.3.2 - 2026-12-31 - 18:50: 3 mudanças (0 bugs corrigidos)

- Informações do arquivo de música (`codec`, contêiner, bitrate e tamanho) ocultas por padrão no player
- Marcador **Mostrar informações do arquivo** nas Configurações para habilitar ou ocultar os itens
- Espaço liberado aproveitado automaticamente no player com capa de álbum maior e controles/barra de progresso posicionados mais abaixo

## 4.3.1 - 2026-12-31 - 12:11: 2 mudanças (0 bugs corrigidos)

- Removido o segundo fundo (`#2D2A2E`) atrás da nota musical, mantendo apenas o fundo escuro (`#19181A`)
- Nova logo aplicada no app Android (ícone do launcher e barra lateral/menu), no favicon e na página de download

## 4.3.0 - 2026-12-31 - 10:42: 4 mudanças (1 bug corrigido)

- Corrigido o encerramento do player ao reproduzir em segundo plano ou com a tela bloqueada
  - Adicionado `PlaybackService` em primeiro plano (`foregroundServiceType="mediaPlayback"`, `stopWithTask="false"`) com permissões `FOREGROUND_SERVICE` e `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
  - Controles da notificação e tela de bloqueio migrados para `PendingIntent.getService` + `MediaSession` independentes da janela do app
  - Avanço automático de faixa e retentativas silenciosas (até 3x) mantidos mesmo após o fechamento da Activity
  - `PARTIAL_WAKE_LOCK` dedicado estendido para 60 minutos durante a reprodução ativa

## 4.2.0 - 2026-12-31 - 10:35: 3 mudanças (0 bugs corrigidos)

- Página web convertida para um único arquivo `index.html` em HTML, CSS e JavaScript puros (sem React)
- Removido completamente o diretório `src/`
- Workflow do GitHub Pages atualizado para publicar apenas `index.html` e `.nojekyll`

## 4.1.0 - 2026-12-31 - 10:30: 8 mudanças (1 bug corrigido)

- Renomeado o aplicativo e a página web para **Músicas**
- Recuperação automática e silenciosa de erros de reprodução
  - Retenta automaticamente a partir do ponto exato da falha por até 3 vezes antes de interromper e exibir toast de erro
  - Reinicia o contador apenas após avanço real da faixa para evitar loops em arquivos corrompidos
- Página web conectada às Releases do GitHub
  - Adicionado botão para baixar o APK mais recente disponível nas Releases
  - Download do código-fonte `.zip` apontando para a release mais atual do GitHub
  - Substituída a lista de downloads individuais por link direto para o repositório no GitHub
- Limpeza de arquivos não utilizados e envio restrito apenas aos arquivos necessários para o GitHub Pages
- Adicionados `README.md` e `LICENSE` em domínio público (Unlicense)

## 4.0.0 - 2026-12-31 - 10:15: 6 mudanças (0 bugs corrigidos)

- Suporte completo a playlists no formato `.m3u`
  - Criação, renomeação, exclusão e reprodução de playlists diretamente na seção `Reprodução` do menu lateral/hambúrguer
  - Adição e remoção de músicas por seleção múltipla, toque longo na lista ou botão no player em tela cheia
  - Persistência dupla em arquivos UTF-8 `.m3u` locais (`#EXTM3U` / `#PLAYLIST` / `#EXTINF`) e `SharedPreferences` (com `BackupAgent`)
  - Importação e exportação de `.m3u` via Storage Access Framework e sincronização na portabilidade JSON v3
- Página de download simplificada em coluna única no tema Monokai Pro

## 3.1.0 - 2026-12-31 - 10:07: 6 mudanças (2 bugs corrigidos)

- Novo motor de áudio nativo de baixo nível (sem `MediaPlayer` e sem bibliotecas externas)
  - Substituído `MediaPlayer` por pipeline próprio `MediaExtractor` + `MediaCodec` + `AudioTrack` em thread dedicada (`THREAD_PRIORITY_AUDIO`)
  - Eliminado definitivamente o congelamento ao alterar a posição da faixa (seek atômico com `AtomicLong`, flush imediato e descarte opcional de quadros anteriores ao alvo)
  - Escrita não bloqueante (`WRITE_NON_BLOCKING`) no `AudioTrack` para evitar travamento da interface em pausa ou seek rápido
  - Adicionado suporte direto a `audio/raw` (WAV/PCM), conversão segura de `PCM_FLOAT`/`PCM_8BIT` para `PCM_16BIT` e downmix automático multicanal para estéreo
  - Gerenciamento explícito de `PARTIAL_WAKE_LOCK` liberado automaticamente ao pausar, concluir ou encerrar a faixa
  - Corrigida repetição contínua (`repeatOne`) com reinício instantâneo via flush sem reabrir o decodificador

## 3.0.0 - 2026-12-31 - 09:56: 18 mudanças (11 bugs corrigidos)

- Correções de reprodução e áudio
  - Corrigido congelamento da reprodução e da barra de progresso ao avançar/retroceder a música
    - Adicionado watchdog de timeout para seek assíncrono com fallback automático para `SEEK_PREVIOUS_SYNC`
    - Corrigida fila de seek pendente para evitar travamento de `seekInFlight`
    - `playPrevious()` e repetição de faixa agora usam `requestSeek(0)` com segurança
  - Implementado gerenciamento completo de `AudioFocus` (API 26+)
    - Pausa automaticamente quando outro app inicia áudio (`AUDIOFOCUS_LOSS` e `AUDIOFOCUS_LOSS_TRANSIENT`)
    - Reduz volume em ducking (`AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK`) e retoma ao recuperar foco
  - Adicionado tratamento de `ACTION_AUDIO_BECOMING_NOISY` ao desconectar fones ou Bluetooth
  - Adicionado `WakeLock` parcial no `MediaPlayer` para impedir pausas com a tela desligada
  - Adicionada guarda de geração para descartar callbacks antigos ao trocar faixas rapidamente
  - Corrigido erro silencioso em `prepareAsync`, `setDataSource`, `start` e `pause`, exibindo toast informativo
  - Adicionada permissão `POST_NOTIFICATIONS` para Android 13+ e tratamento seguro de `SecurityException`
  - Substituído cache ilimitado de capas por `LruCache` com `inSampleSize` dinâmico para evitar `OutOfMemoryError`
  - Corrigido tratamento de duração inválida na busca (`<0` ou segundos `>= 60`) e preservação de cursor
  - Corrigidos insets de barras do sistema, recortes de tela (cutout) e teclado no Android 15 (API 35)
- Nova interface Monokai Pro 100% nativa
  - Adicionado menu hambúrguer em telas menores e barra lateral fixa à esquerda em tablets e laptops (`>= 600dp`)
    - Itens agrupados por Biblioteca, Reprodução e Sistema, com Configurações sempre na última posição
  - Adicionada página dedicada de Configurações
    - Seletor de tema: Automático, Claro ou Escuro com aplicação instantânea
    - Seletor de cor de destaque Monokai Pro (Amarelo, Rosa, Verde, Azul, Roxo, Laranja)
    - Opções de ordenação, exibição de metadados técnicos e modo de seek preciso
  - Adicionados controles customizados do zero: dropdowns, caixas de seleção, modais, seletores de cor e toasts
  - Adicionada tela de boas-vindas exibida na primeira execução
  - Adicionado visualizador interno do `CHANGELOG.md` preservando títulos, listas e sub-itens
  - Adicionado suporte a músicas favoritas com persistência local
- Backup e portabilidade
  - Implementado backup nativo do Android via `BackupAgentHelper` + `backup_rules.xml` + `data_extraction_rules.xml`
  - Adicionada portabilidade JSON compatível com v3 exclusivamente em Configurações
    - Exportar arquivo `.json` via Storage Access Framework sem permissão de armazenamento
    - Copiar JSON para a área de transferência
    - Importar JSON com modos Mesclar e Substituir
- Compilação e automação
  - Criado `Makefile` plano para Debian 12+ com download portátil de Eclipse Temurin JDK 17 e Android SDK 35 em `.build/`
  - Criado workflow GitHub Actions para compilar APK assinado, publicar Release e disponibilizar página de download no GitHub Pages
