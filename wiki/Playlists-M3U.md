# Playlists M3U

O **Músicas** possui suporte completo a playlists no formato `.m3u` (UTF-8), integradas diretamente ao menu lateral/hambúrguer na seção **Reprodução**.

## Como usar

1. Abra o menu lateral/hambúrguer (sempre visível em telas grandes).
2. Na seção **Reprodução**:
   - Clique em **Nova playlist** para criar uma playlist vazia ou a partir de músicas selecionadas.
   - Clique em uma playlist existente para abrir suas faixas e iniciar a reprodução.
   - Clique em **Importar .m3u** para importar um arquivo externo usando o seletor nativo do Android (SAF).

### Gerenciar músicas em uma playlist

- Toque longo em uma música na lista para adicioná-la ou removê-la.
- Use seleção múltipla para adicionar várias faixas de uma só vez.
- Use o botão dedicado no player em tela cheia para adicionar a faixa atual a qualquer playlist.
- Dentro da página da playlist, é possível renomear, exportar para `.m3u`, reordenar/remover faixas ou excluir a playlist.

## Formato gerado

As playlists seguem o padrão estendido `.m3u`:

```m3u
#EXTM3U
#PLAYLIST:Nome da Playlist
#EXTINF:215,Artista - Título da Música
content://media/external/audio/media/123
```

## Persistência dupla

As playlists são salvas simultaneamente em dois locais para segurança e compatibilidade:

1. **Arquivos locais `.m3u` UTF-8:** em `getFilesDir()/playlists/`.
2. **`SharedPreferences` (`musicplayer_prefs`, chave `playlists_json`):** incluídas automaticamente no backup nativo do Android (`BackupAgent`) e na exportação JSON v3.

## Importação e exportação via SAF

- Usa o **Storage Access Framework** nativo do Android (`ACTION_OPEN_DOCUMENT` / `ACTION_CREATE_DOCUMENT`).
- Não solicita permissões invasivas de escrita no armazenamento.
- Ao importar um arquivo `.m3u`, o app tenta associar as entradas às músicas da biblioteca local pelos identificadores/URIs e preserva entradas brutas (`rawEntries`) quando necessário.
