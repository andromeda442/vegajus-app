# VegaJus para Android

App com tela própria: uma WebView (Capacitor 9) que abre `https://app.vegajus.com.br`. Mudança de tela chega pelo deploy do web client; só mudança neste projeto pede APK novo.

## Gerar uma versão nova

1. Suba `version` e `versionCode` em `package.json`. O Android recusa instalar por cima um `versionCode` menor.
2. Na primeira vez, rode `npm ci`.
3. Rode `./gerar.sh`. Ele testa, compila e assina. O arquivo sai em `android/app/build/outputs/apk/producao/release/`.
4. Copie para `../outputs/apk-android/VegaJus-<versão>.apk`.

Precisa do JDK 25 do Homebrew (ou `VEGAJUS_JAVA_HOME`) e do Android SDK em `~/.bubblewrap/android_sdk` (ou `ANDROID_HOME`).

## Variantes

| Variante | Pacote | Abre | Inspeção |
| --- | --- | --- | --- |
| `producao` | `br.com.vegajus.app` | `https://app.vegajus.com.br` | desligada |
| `local` | `br.com.vegajus.app.local` | `http://localhost:5175` | ligada |

As duas convivem no mesmo aparelho.

## Chave

Fica fora do Git, em `~/.config/vegajus/android/` (`vegajus-android.jks` e `keystore.env`). É a mesma do APK 1.0.0: sem ela não há como atualizar o app instalado. Nunca gere outra por cima.

## Testar no emulador

Com o servidor de teste no ar:

```bash
export ANDROID_HOME=~/.bubblewrap/android_sdk ANDROID_SDK_ROOT=~/.bubblewrap/android_sdk
$ANDROID_HOME/emulator/emulator -avd vegajus -no-audio
```

```bash
./gerar.sh local && ~/.bubblewrap/android_sdk/platform-tools/adb reverse tcp:5175 tcp:5175 && ~/.bubblewrap/android_sdk/platform-tools/adb install -r android/app/build/outputs/apk/local/release/app-local-release.apk
```

- `localhost` com `adb reverse`, e não `10.0.2.2`: a WebView só libera câmera e microfone em endereço seguro, e `localhost` conta como seguro.
- `-no-audio`: com o áudio do Mac, o emulador travou ao abrir o microfone. Sem ele, a gravação funciona em silêncio.

## Onde está cada coisa

Em `android/app/src/main/`:

- `MainActivity`: configuração, barras do sistema, voltar, sessão e falha de carregamento.
- `AppAddress` e `OutsideLinks`: o que fica no app e o que abre fora.
- `Popups`: janelas abertas pelo site.
- `FileChooser`: anexo, galeria e câmera.
- `Notice`: aviso curto (arquivo salvo). Em tela estreita fica acima da barra inferior do site.
- `PageSupport` e `assets/vegajus-app.js`: o que a WebView não faz sozinha, salvar arquivo gerado na página e imprimir. `Downloads` e `Printer` fazem a parte do Android.

## Marca

Sempre parada. `icones/` tem o desenho em SVG e os PNG. No app ela é `res/drawable/marca.xml`, usada no ícone, na abertura e na tela de falha, e `marca_monocromatica.xml`, usada nos ícones com tema do Android 13. O contorno que recorta o V tem a cor do fundo (`@color/grafite`); se o fundo mudar, mude os dois.

## Voltar e o site

O botão voltar pergunta ao site antes de sair da tela (`window.__vegajusVoltar()` em `assets/vegajus-app.js`): primeiro fecha o teclado, depois a lista, o menu ou a janela aberta e, por fim, a tela. Uma tela que precise tratar o voltar sozinha (a conversa do WhatsApp volta à lista) cancela o evento `vegajus:voltar`; no web client isso é o `use-app-back`.

Capturas da auditoria de layout de 19/12/2026: `evidencias/auditoria-layout/` (antes e depois no mesmo tamanho, nomes reais borrados).

## Limites

- **Entrar com Google** abre no navegador e não volta logado para o app. Use e-mail e senha ou código por e-mail.
- **Conectar WhatsApp (Meta), Google Ads e Agenda** depende da mesma volta: faça pelo computador.
- A sessão dura o prazo do cookie do backend.
- A prévia de PDF do site exige o "Android System WebView" atualizado na Play Store. Baixar o PDF funciona em qualquer versão.
