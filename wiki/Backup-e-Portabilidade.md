# Backup e Portabilidade

O **Músicas** oferece duas formas complementares de manter suas preferências, favoritas e playlists seguras: backup automático nativo do Android e portabilidade manual em JSON v3.

## Backup automático nativo do Android

- Implementado via `BackupAgentHelper` (`.MusicPlayer$MusicBackupAgent`) com `SharedPreferencesBackupHelper` sobre o arquivo `musicplayer_prefs`.
- Regras declaradas para todas as versões suportadas:
  - `res/xml/backup_rules.xml` (Android 8–11)
  - `res/xml/data_extraction_rules.xml` (Android 12+, cobrindo `cloud-backup` e `device-transfer`)
- Sempre que preferências, favoritas ou playlists são salvas, o app notifica automaticamente o `BackupManager.dataChanged()`.

## Portabilidade JSON (v3)

Os botões de portabilidade ficam disponíveis **exclusivamente na página de Configurações**:

- **Exportar JSON:** salva um arquivo `.json` via Storage Access Framework (sem exigir permissão extra de armazenamento).
- **Copiar JSON:** copia o conteúdo completo para a área de transferência.
- **Importar JSON:** permite escolher entre **Mesclar** (preserva dados atuais e adiciona os novos) ou **Substituir** (sobrescreve configurações, favoritas e playlists).

### Estrutura do arquivo JSON v3

```json
{
  "version": 3,
  "app": "Músicas",
  "exportedAt": 1735689600000,
  "settings": {
    "themeMode": 0,
    "accentIndex": 0,
    "sortMode": 0,
    "preciseSeek": true,
    "showFileInfo": false,
    "repeatOne": false
  },
  "favorites": [101, 204],
  "playlists": [
    {
      "id": "pl_1",
      "name": "Favoritas da Estrada",
      "songIds": [101, 204],
      "rawEntries": [],
      "m3u": "#EXTM3U\n#PLAYLIST:Favoritas da Estrada\n..."
    }
  ]
}
```
