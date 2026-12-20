package br.com.vegajus.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.TextView;

/** Aviso do app no lugar da página de erro da WebView, com "Tentar de novo". */
final class FailureScreen {

    private final View screen;
    private final WebView webView;
    private String failedUrl;

    FailureScreen(ViewGroup root, WebView webView) {
        this.webView = webView;
        screen = LayoutInflater.from(root.getContext()).inflate(R.layout.falha, root, false);
        screen.setVisibility(View.GONE);
        screen.findViewById(R.id.falha_tentar).setOnClickListener((button) -> retry());
        root.addView(screen);
    }

    void show(String url, boolean offline) {
        failedUrl = url;
        text(R.id.falha_titulo, offline ? R.string.sem_conexao_titulo : R.string.falha_titulo);
        text(R.id.falha_texto, offline ? R.string.sem_conexao_texto : R.string.falha_texto);
        screen.findViewById(R.id.falha_tentar).setEnabled(true);
        screen.setVisibility(View.VISIBLE);
        screen.bringToFront();
    }

    boolean isShown() {
        return screen.getVisibility() == View.VISIBLE;
    }

    /** A página apareceu. Se a última tentativa falhou, o que apareceu foi o erro da WebView: o aviso fica. */
    void pageShown() {
        if (failedUrl == null) screen.setVisibility(View.GONE);
    }

    /** Abre outro endereço; se o aviso estiver na tela, ele sai quando a página aparecer. */
    void leaveTo(String url) {
        failedUrl = null;
        webView.loadUrl(url);
    }

    private void retry() {
        screen.findViewById(R.id.falha_tentar).setEnabled(false);
        leaveTo(failedUrl);
    }

    private void text(int view, int value) {
        ((TextView) screen.findViewById(view)).setText(value);
    }
}
