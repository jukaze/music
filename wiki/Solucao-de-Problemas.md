# Solução de Problemas

## O app não lista minhas músicas

- Verifique se a permissão de áudio foi concedida:
  - **Android 13+:** `READ_MEDIA_AUDIO` (*Música e áudio*).
  - **Android 8–12:** `READ_EXTERNAL_STORAGE`.
- No Android 13+, conceda também a permissão de **Notificações** (`POST_NOTIFICATIONS`) para visualizar os controles na barra de notificações e na tela de bloqueio.

## A reprodução para depois de alguns minutos com a tela bloqueada

O app usa um `PlaybackService` em primeiro plano (`mediaPlayback`) e `PARTIAL_WAKE_LOCK` para impedir o encerramento pelo Android. Se mesmo assim o aparelho fechar o app:

- Acesse **Configurações do Android → Apps → Músicas → Bateria**.
- Selecione **Sem restrições** (ou desative a otimização de bateria agressiva do fabricante).

## Erro de reprodução ao tocar uma faixa

O `NativeAudioEngine` tenta automaticamente reiniciar a música a partir do ponto da falha por **3 vezes** silenciosamente. Se o toast de erro aparecer após as 3 tentativas:

- Confirme se o arquivo ainda existe no armazenamento e não está corrompido.
- Verifique se o formato/codec é suportado pelo decodificador nativo do aparelho.

## A compilação com `make` falha

- Certifique-se de ter `curl`, `unzip`, `zip` e `ca-certificates` instalados no Debian 12+.
- Caso um download tenha sido interrompido, execute `make distclean` e depois `make`.
- Para inspecionar travamentos em tempo de execução no aparelho conectado via USB:

```bash
make log
```

## O job `publish-wiki` avisa que não encontrou o repositório `.wiki.git`

O GitHub só cria o repositório Git da Wiki depois que ela é ativada manualmente uma vez:

1. Vá em **Settings → General → Features** e ative **Wikis**.
2. Abra a aba **Wiki**, crie a primeira página e salve.
3. Execute o workflow novamente pela aba **Actions** (`workflow_dispatch`).
