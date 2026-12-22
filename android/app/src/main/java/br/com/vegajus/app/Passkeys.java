package br.com.vegajus.app;

import android.os.Build;
import android.webkit.WebView;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

/**
 * Passkey ("Entrar com a digital") dentro da WebView, no app do cliente e no painel. O Android só a libera quando o
 * assetlinks.json do site (app.vegajus.com.br ou admin.vegajus.com.br) cita este
 * pacote e a chave do APK. O servidor recebe como origem {@code android:apk-key-hash:…}, e não o endereço https.
 */
final class Passkeys {

    private Passkeys() {}

    /**
     * {@code false} quando o Android ou a WebView do aparelho não tem o recurso: o site do cliente esconde o botão, o painel
     * mostra um aviso, e os outros logins seguem valendo.
     */
    static boolean enable(WebView webView) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION)) return false;
        WebSettingsCompat.setWebAuthenticationSupport(webView.getSettings(), WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_APP);
        return true;
    }
}
