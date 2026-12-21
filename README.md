# VegaJus para Android

App com tela própria: uma WebView (Capacitor 9) que abre `https://app.vegajus.com.br`. Mudança de tela chega pelo deploy do web client; só mudança neste projeto pede APK novo.

O mesmo projeto gera o **VegaJus Admin**, que abre o painel da plataforma (veja "App do painel").

## Gerar uma versão nova

1. Suba `version` e `versionCode` em `package.json`. O Android recusa instalar por cima um `versionCode` menor.
2. Na primeira vez, rode `npm ci`.
3. Rode `./gerar.sh`. Ele testa, compila e assina. O arquivo sai em `android/app/build/outputs/apk/producao/release/`.
4. Copie para `../outputs/apk-android/VegaJus-<versão>.apk`.

## Publicar (Release no GitHub)

Sem esteira: o APK é gerado e assinado no Mac, e a chave não sai dele. O arquivo do Release tem sempre o nome `VegaJus-android.apk`, porque o site usa o endereço fixo `https://github.com/andromeda442/vegajus-app/releases/latest/download/VegaJus-android.apk`.

```bash
cp android/app/build/outputs/apk/producao/release/app-producao-release.apk /tmp/VegaJus-android.apk
~/.bubblewrap/android_sdk/build-tools/*/apksigner verify --print-certs /tmp/VegaJus-android.apk
shasum -a 256 /tmp/VegaJus-android.apk
gh release create v1.2.0-rc.1 /tmp/VegaJus-android.apk --repo andromeda442/vegajus-app --prerelease --title "VegaJus 1.2.0 (teste)" --notes "SHA-256: …"
```

- Pré-versão (`--prerelease`) não muda o endereço fixo. O Release estável muda, e vale para todo mundo: só com o sim do Elias, depois de ele instalar o APK no celular.
- Depois do Release estável, suba `ANDROID_APK_VERSION` em `src/lib/app-downloads.ts` do web client. É ela que mostra o aviso de versão nova a quem tem um app antigo; o app não se atualiza sozinho.

### Quando o app for para a Play Store

Inscreva-o na assinatura do Google **com esta mesma chave**. Com outra, quem instalou pelo site não recebe a atualização e precisa desinstalar. Acrescente também a impressão da chave do Play ao `assetlinks.json` do web client.

Precisa do JDK 25 do Homebrew (ou `VEGAJUS_JAVA_HOME`) e do Android SDK em `~/.bubblewrap/android_sdk` (ou `ANDROID_HOME`).

## Variantes

| Variante | Pacote | Abre | Volta do Google | Inspeção |
| --- | --- | --- | --- | --- |
| `producao` | `br.com.vegajus.app` | `https://app.vegajus.com.br` | `vegajus://` | desligada |
| `local` | `br.com.vegajus.app.local` | `http://localhost:5175` | `vegajus-dev://` | ligada |
| `admin` | `br.com.vegajus.admin` | `https://admin.vegajus.com.br` | não tem | desligada |
| `adminLocal` | `br.com.vegajus.admin.local` | `http://admin.localhost:5175` | não tem | ligada |

Todas convivem no mesmo aparelho.

## App do painel (VegaJus Admin)

- **Não publique em Release nem em página de download.** O APK só sai de dentro do painel, com o login feito (tela "Segurança"). Ele vai embutido no backend: gere com `./gerar.sh admin`, copie para `src/main/resources/platform-app/VegaJus-Admin.apk` do `vegajus-backend` e ajuste `app.properties` com a mesma versão.
- Versão própria no bloco `admin` do `package.json`; a do app do cliente não muda junto.
- O que muda da casca: ícone igual ao do app do cliente (fundo grafite) com um escudo prateado à direita do V, sem câmera, microfone e volta do Google. Manifesto e recursos em `android/app/src/painel/`; o nome de cada variante em `src/admin/` e `src/adminLocal/`.
- **Digital ao abrir** (`AppLock`, em `src/painel/java`): pede a biometria forte ao abrir e na volta depois de 1 minuto fora, sem aceitar o PIN. Sem digital cadastrada, o app explica e não abre. A tela do painel fica fora das capturas e da lista de recentes (`FLAG_SECURE`), então `adb screencap` sai preto. Coberta, a página não tem o foco; liberada, recebe-o de volta. O site usa isso para pedir a passkey do login só depois da liberação (1.1.1 ou mais novo).
- **Sessão:** entrou com a passkey, dura 7 dias desde o último uso (teto de 30) e se renova sozinha. As regras estão em `docs/administracao-plataforma.md` do backend.
- **Passkey** (`Passkeys`): a WebView usa o gerenciador de senhas do Android (9 ou mais novo). Depende do pacote e da impressão da chave em `/.well-known/assetlinks.json` do painel e da origem do app aceita pelo backend. Essa origem não é o endereço do site, e sim `android:apk-key-hash:<SHA-256 da chave em base64url>`. O emulador `vegajus` não tem os serviços do Google, então a passkey só se prova num celular.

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

- `adminLocal` usa o mesmo `adb reverse`; o WebView resolve `admin.localhost` sozinho.
- `localhost` com `adb reverse`, e não `10.0.2.2`: a WebView só libera câmera e microfone em endereço seguro, e `localhost` conta como seguro.
- `-no-audio`: com o áudio do Mac, o emulador travou ao abrir o microfone. Sem ele, a gravação funciona em silêncio.

## Onde está cada coisa

Em `android/app/src/main/`:

- `MainActivity`: configuração, barras do sistema, voltar, sessão e falha de carregamento.
- `AppAddress` e `OutsideLinks`: o que fica no app e o que abre fora.
- `GoogleReturn`: confere o endereço `vegajus://google/…` que volta do navegador.
- `Popups`: janelas abertas pelo site.
- `FileChooser`: anexo, galeria e câmera.
- `Passkeys`: liga a passkey na WebView, só no app do painel.
- `AppLock`: a digital ao abrir. A versão de `src/painel/java` bloqueia; a de `src/cliente/java` não faz nada. `AwayTimer` conta o tempo fora.
- `Notice`: aviso curto (arquivo salvo). Em tela estreita fica acima da barra inferior do site.
- `PageSupport` e `assets/vegajus-app.js`: o que a WebView não faz sozinha, salvar arquivo gerado na página e imprimir. `Downloads` e `Printer` fazem a parte do Android.

## Marca

"Estrela distante" (21/12/2026): V em prata, estrela verde de quatro pontas no alto à esquerda e raios verdes saindo do vértice. Sempre parada. `icones/gerar-marca.py` gera tudo a partir das coordenadas dos mestres (`handoffs/logo-estrela/` no workspace); não edite os arquivos gerados à mão. Saídas: `res/drawable/marca.xml` (marca completa, seis raios finos), usada na abertura e nas telas de falha e bloqueio; `marca_icone.xml` (versão do favicon: traço grosso, estrela maior, três raios), a frente do ícone sobre `@color/fundo_icone`; `marca_monocromatica.xml`, para os ícones com tema do Android 13; no VegaJus Admin, `painel/res/drawable/marca_icone_painel.xml` e `marca_monocromatica_painel.xml`, a mesma com um escudo prateado (os dois ícones têm fundo grafite); e os SVG e PNG de `icones/`. Tudo cabe no círculo de 66 dp do quadro de 108 dp. Abertura, janela antes de o site carregar, barras e telas próprias usam `@color/grafite` `#2A2D33`, o mesmo grafite do ícone. Não há recorte da cor do fundo: um fundo novo não exige mudar o desenho.

## Google (entrar, Agenda/Meet e Ads)

O Google recusa login em janela embutida. O site manda o endereço do Google, a casca abre uma aba do navegador, e o navegador devolve a autorização por `vegajus://google/entrar` ou `vegajus://google/integracoes`. `GoogleReturn` só aceita o formato exato e abre no app a página de retorno do site, que confere o `state` guardado e conclui. O app não troca código por sessão. Qualquer endereço fora do formato só traz o app para a frente.

As regras do lado do site estão em `docs/autenticacao.md` do web client e exigem o app 1.2.0 ou mais novo. Desde a versão 11 do Android a aba fecha sozinha na volta; nas anteriores o navegador abre separado e a aba fica.

## Voltar e o site

O botão voltar pergunta ao site antes de sair da tela (`window.__vegajusVoltar()` em `assets/vegajus-app.js`): primeiro fecha o teclado, depois a lista, o menu ou a janela aberta e, por fim, a tela. Uma tela que precise tratar o voltar sozinha (a conversa do WhatsApp volta à lista) cancela o evento `vegajus:voltar`; no web client isso é o `use-app-back`.

## Limites

- **Conectar WhatsApp e Meta Ads** abre o login da Meta no navegador, que não devolve o resultado ao app: faça pelo computador.
- Encerrar o app à força no mesmo segundo em que a tela do Google abre perde o pedido, e a volta é recusada. É só começar de novo.
- No app do painel, quem entra com senha tem a sessão curta do navegador; só a passkey abre a longa.
- A prévia de PDF do site exige o "Android System WebView" atualizado na Play Store. Baixar o PDF funciona em qualquer versão.
