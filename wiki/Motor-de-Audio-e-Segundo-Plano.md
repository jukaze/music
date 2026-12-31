# Motor de Áudio e Segundo Plano

A partir da versão `3.1.0`, o **Músicas** substituiu o `MediaPlayer` padrão por um motor próprio de baixo nível (`NativeAudioEngine`) escrito exclusivamente com APIs nativas do Android. A partir da versão `4.3.0`, toda a reprodução em segundo plano é mantida por um serviço em primeiro plano (`PlaybackService`).

## NativeAudioEngine

O pipeline de áudio combina três componentes nativos em uma thread dedicada com prioridade `THREAD_PRIORITY_AUDIO`:

1. **`MediaExtractor`** — lê o contêiner de mídia diretamente a partir da URI do arquivo.
2. **`MediaCodec`** — decodifica os quadros de áudio comprimidos (MP3, AAC, OGG, FLAC, etc.) e possui caminho direto para `audio/raw` (WAV/PCM).
3. **`AudioTrack`** — reproduz o PCM em modo `WRITE_NON_BLOCKING`, evitando travamentos da interface durante pausas ou buscas rápidas.

### Destaques técnicos

- **Seek atômico sem congelamento:** a posição alvo é registrada via `AtomicLong`, com `flush()` imediato no decodificador e no `AudioTrack` e suporte ao modo de **seek preciso** (configurável em Configurações).
- **Normalização PCM:** conversão segura de `PCM_FLOAT` e `PCM_8BIT` para `PCM_16BIT`, além de downmix automático de áudio multicanal para estéreo.
- **Repetição contínua (`repeatOne`):** reinício instantâneo via flush sem reabrir o decodificador.
- **Guarda de geração:** descarta callbacks atrasados ao trocar de faixa rapidamente.

## PlaybackService (segundo plano e tela bloqueada)

Para evitar que o Android encerre o player quando o usuário minimiza o app, bloqueia a tela ou fecha a janela nos apps recentes:

- Serviço registrado em `AndroidManifest.xml` como `.MusicPlayer$PlaybackService` com:
  - `android:foregroundServiceType="mediaPlayback"`
  - `android:stopWithTask="false"`
  - `android:exported="false"`
- Permissões declaradas:
  - `FOREGROUND_SERVICE`
  - `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
  - `WAKE_LOCK`
  - `POST_NOTIFICATIONS` (Android 13+)
- **`PARTIAL_WAKE_LOCK`:** adquirido durante a reprodução (tag `Músicas:PlaybackService`, janela renovável de 60 minutos) e liberado imediatamente ao pausar, encerrar ou destruir o serviço.
- **Controles independentes da Activity:** os botões **Anterior**, **Pausar/Reproduzir** e **Próxima** da notificação e da tela de bloqueio usam `PendingIntent.getService(...)` integrados ao `MediaSession`.
- **Sincronização de estado:** ao reabrir o app, a `Activity` reconecta automaticamente à sessão ativa (`PlaybackService.restoreToActivity`).
- **Remoção de apps recentes:** `onTaskRemoved()` mantém o serviço ativo em primeiro plano enquanto houver reprodução, espera por `AudioFocus` ou retentativa em andamento.

## AudioFocus e saída de áudio

- Gerenciamento completo de `AudioFocus` (API 26+):
  - Pausa automaticamente em `AUDIOFOCUS_LOSS` e `AUDIOFOCUS_LOSS_TRANSIENT`.
  - Aplica redução temporária de volume (*ducking*) em `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK`.
  - Retoma automaticamente ao recuperar o foco (`AUDIOFOCUS_GAIN`) quando a pausa foi temporária.
- **`ACTION_AUDIO_BECOMING_NOISY`:** pausa a reprodução imediatamente ao desconectar fones de ouvido ou dispositivo Bluetooth.

## Recuperação silenciosa de erros

Se ocorrer erro durante a decodificação ou abertura de uma faixa (tanto com a tela aberta quanto em segundo plano):

- O player tenta reiniciar automaticamente a partir do **último ponto válido** até **3 vezes** (`MAX_PLAYBACK_RETRIES = 3`, intervalo de `350 ms`).
- O contador é zerado apenas quando a reprodução volta a avançar de fato, evitando loops infinitos em arquivos corrompidos.
- Se todas as 3 tentativas falharem, a reprodução é interrompida e um toast de erro é exibido (quando a interface está aberta).
