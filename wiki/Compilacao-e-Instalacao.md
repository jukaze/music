# Compilação e Instalação

O projeto não utiliza Gradle, Maven nem Kotlin. Toda a compilação é conduzida por um `Makefile` plano pensado para **Debian 12 ou superior**.

## Estrutura de arquivos na raiz

```text
.
├── AndroidManifest.xml
├── CHANGELOG.md
├── LICENSE
├── Makefile
├── MusicPlayer.java
├── README.md
├── index.html
├── wiki/
└── .github/workflows/build.yml
```

## Compilar com um comando

Na raiz do projeto (com `curl`, `unzip`, `zip` e `ca-certificates` instalados):

```bash
make
```

O `Makefile` automaticamente:

1. Baixa e extrai o **Eclipse Temurin JDK 17** portátil em `.build/jdk/` (ou reutiliza `javac` já instalado no sistema).
2. Baixa o **Android SDK Command-line Tools**, **platform-tools (`adb`)**, **Android 35 (`android.jar`)** e **build-tools `35.0.0`** em `.build/android-sdk/`.
3. Gera uma keystore local de depuração em `.build/debug.keystore`.
4. Gera os recursos XML (`values/app.xml`, `drawable/ic_launcher.xml`, `drawable/ic_notification.xml`, `xml/backup_rules.xml`, `xml/data_extraction_rules.xml`) e copia `CHANGELOG.md` para `res/raw/changelog.md`.
5. Executa o pipeline nativo completo: `aapt2` → `javac --release 17` → `d8` → `zip` → `zipalign` → `apksigner`.
6. Verifica a assinatura e gera o APK em `.build/out/app-debug.apk`.

## Alvos disponíveis no Makefile

| Comando | Descrição |
| :--- | :--- |
| `make` ou `make debug` | Compila e assina `.build/out/app-debug.apk`. |
| `make release` | Compila e assina `.build/out/app-release.apk`. |
| `make install` | Compila o APK debug e instala via `adb install -r`. |
| `make setup` | Apenas baixa JDK 17, Android SDK 35 e cria a keystore. |
| `make log` | Exibe logs filtrados (`AndroidRuntime:E MusicPlayer:*`). |
| `make help` | Lista os comandos disponíveis. |
| `make clean` | Remove `.build/out/` e `.build/tmp/`. |
| `make distclean` | Remove toda a pasta `.build/`. |

## Assinatura de Release personalizada

Para assinar um APK de release com sua própria keystore:

```bash
make release \
  KEYSTORE=/caminho/para/release.keystore \
  KEY_ALIAS=meu_alias \
  STORE_PASS='senha_store' \
  KEY_PASS='senha_key'
```
