package br.com.vegajus.app;

import android.app.Activity;
import android.os.Message;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Janelas abertas pelo site com `window.open` ou `target="_blank"`. As do próprio VegaJus (relatório para
 * imprimir) aparecem sobre a tela com um botão Fechar; as que vão para outro site seguem para fora do app.
 */
final class Popups {

    private static final long REVEAL_DELAY_MS = 400;

    private final Activity activity;
    private final ViewGroup root;
    private final AppAddress address;
    private final OutsideLinks outside;
    private final Deque<Popup> open = new ArrayDeque<>();

    private record Popup(View screen, WebView page) {}

    Popups(Activity activity, ViewGroup root, AppAddress address, OutsideLinks outside) {
        this.activity = activity;
        this.root = root;
        this.address = address;
        this.outside = outside;
    }

    void open(WebChromeClient chrome, Message result) {
        View screen = LayoutInflater.from(activity).inflate(R.layout.popup, root, false);
        WebView page = new WebView(activity);
        ((FrameLayout) screen.findViewById(R.id.popup_pagina)).addView(page);
        Popup popup = new Popup(screen, page);
        open.push(popup);

        WebSettings settings = page.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setSupportMultipleWindows(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        page.setWebChromeClient(chrome);
        page.setWebViewClient(
            new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                    return request.isForMainFrame() && leave(view, request.getUrl().toString());
                }

                @Override
                public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                    close(view);
                    return true;
                }
            }
        );
        screen.findViewById(R.id.popup_fechar).setOnClickListener((button) -> close(page));

        // Espera um instante: link de fora fecha a janela antes de ela aparecer.
        screen.setVisibility(View.INVISIBLE);
        root.addView(screen, new FrameLayout.LayoutParams(-1, -1, Gravity.FILL));
        screen.postDelayed(() -> screen.setVisibility(View.VISIBLE), REVEAL_DELAY_MS);

        ((WebView.WebViewTransport) result.obj).setWebView(page);
        result.sendToTarget();
    }

    private boolean leave(WebView page, String url) {
        AppAddress.Target target = address.targetOf(url);
        if (target == AppAddress.Target.INSIDE) return false;
        outside.open(url);
        // Fechar dentro do aviso da própria WebView a destruiria no meio da chamada.
        page.post(() -> close(page));
        return true;
    }

    boolean closeTop() {
        Popup top = open.peek();
        if (top == null) return false;
        close(top.page);
        return true;
    }

    void closeAll() {
        while (closeTop());
    }

    void close(WebView page) {
        for (Popup popup : open) {
            if (popup.page != page) continue;
            open.remove(popup);
            root.removeView(popup.screen);
            page.destroy();
            return;
        }
    }
}
