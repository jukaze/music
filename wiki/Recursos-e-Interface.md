# Recursos e Interface

Toda a interface do **Músicas** é construída diretamente com APIs nativas do Android (`android.view.*`, `android.widget.*`, `android.graphics.*`), sem XMLs complexos de layout e sem bibliotecas de UI.

## Tema Monokai Pro

Na página de **Configurações**, é possível alternar instantaneamente entre:

- **Automático (Sistema):** acompanha o modo claro/escuro do Android.
- **Claro:** fundo `#FCFCFA` com texto `#2D2A2E`.
- **Escuro:** fundo `#19181A` com superfícies `#221F22` e `#2D2A2E`.

### Cores de destaque

O aplicativo oferece 6 cores da paleta Monokai Pro:

| Nome | Hexadecimal |
| :--- | :--- |
| Amarelo (padrão) | `#FFD866` |
| Rosa | `#FF6188` |
| Verde | `#A9DC76` |
| Azul | `#78DCE8` |
| Roxo | `#AB9DF2` |
| Laranja | `#FC9867` |

## Identidade visual

A logo do aplicativo usa exclusivamente o fundo escuro `#19181A` com a nota musical amarela `#FFD866`, sem camadas secundárias. Ela é compartilhada entre:

- Ícone do launcher Android (`drawable/ic_launcher.xml` gerado pelo `Makefile`)
- Cabeçalho do menu/barra lateral no app (`MusicPlayer.java`)
- Favicon e cabeçalho da página de download (`index.html`)

## Navegação responsiva

- **Celulares:** menu hambúrguer acessível no topo da tela.
- **Tablets e telas grandes (`>= 600dp` ou largura `>= 720dp`):** o menu se transforma automaticamente em uma **barra lateral fixa à esquerda**, sempre visível em qualquer página.
- **Agrupamento de itens:**
  - **Biblioteca:** Todas as músicas, **Álbuns** (grade de 3 colunas agrupada por álbum, com página dedicada de capa ampliada, botões **Reproduzir**, **Aleatório** e **Adicionar à playlist**, e lista das faixas abaixo) e Favoritas.
  - **Reprodução:** Fila atual, playlists `.m3u` criadas/importadas, **Nova playlist** e **Importar .m3u**.
  - **Sistema:** Changelog (exibido dentro do app preservando títulos, listas e sub-itens).
  - **Rodapé:** botão **Configurações**, sempre na última posição.

## Controles customizados do zero

- Menus suspensos (dropdowns), caixas de seleção, modais, barras de progresso, seletor de cores, notificações toast e ícones vetoriais desenhados via `Canvas`.
- Animações leves e rápidas para transições e toque nos botões.
- Tratamento de insets de barras do sistema, recortes de tela (cutout) e teclado no Android 15 (API 35).

## Primeira execução

Ao abrir o app pela primeira vez, é exibida uma tela de boas-vindas apresentando as principais funções do player.

## Ordenação e busca

- Modos de ordenação: **Título (A–Z)**, **Artista (A–Z)** e **Maior duração**.
- Busca com preservação do cursor e tratamento seguro para metadados e durações inválidas.
- Opção nas Configurações (**Mostrar informações do arquivo**, desabilitada por padrão) para exibir codec, contêiner, bitrate e tamanho no player; quando oculta, o espaço livre expande a capa do álbum e reposiciona os controles mais abaixo.
