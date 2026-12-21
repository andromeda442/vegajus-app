package br.com.vegajus.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.activity.OnBackPressedCallback;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebViewClient;
import com.getcapacitor.CapConfig;
import org.json.JSONException;
import org.json.JSONObject;

/** Tela única do app: a WebView com o VegaJus (o app do cliente ou o painel, conforme a variante) e o que o Android precisa completar em volta dela. */
public class MainActivity extends BridgeActivity {

    private static final long SPLASH_LIMIT_MS = 8_000;

    private final AppAddress address = new AppAddress(BuildConfig.APP_URL, BuildConfig.API_HOST);
    private final GoogleReturn googleReturn = new GoogleReturn(BuildConfig.ESQUEMA, BuildConfig.APP_URL);
    private OutsideLinks outside;
    private Popups popups;
    private FailureScreen failure;
    private AppLock lock;
    private boolean firstPageShown;
    private boolean passkeyMissing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splash = SplashScreen.installSplashScreen(this);
        long splashStart = SystemClock.elapsedRealtime();
        splash.setKeepOnScreenCondition(() -> !firstPageShown && !locked() && SystemClock.elapsedRealtime() - splashStart < SPLASH_LIMIT_MS);

        config = capacitorConfig();
        registerPlugin(PageSupport.class);
        super.onCreate(savedInstanceState);
        if (bridge == null) {
            // Sem WebView instalada: o Capacitor já mostrou o aviso dele.
            firstPageShown = true;
            return;
        }

        ViewGroup root = findViewById(android.R.id.content);
        keepInsideSystemBars(root);

        WebView webView = bridge.getWebView();
        outside = new OutsideLinks(this, address);
        failure = new FailureScreen(root, webView);
        popups = new Popups(this, root, address, outside);
        lock = new AppLock(this, root, webView);
        webView.getSettings().setSupportMultipleWindows(true);
        webView.setDownloadListener(PageSupport.of(bridge).downloads());
        webView.setWebChromeClient(new AppChromeClient(bridge, new FileChooser(this), popups));
        bridge.setWebViewClient(new AppWebViewClient());
        passkeyMissing = BuildConfig.PASSKEY && !Passkeys.enable(webView);

        getOnBackPressedDispatcher().addCallback(
            this,
            new OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    if (lock.isLocked()) {
                        moveTaskToBack(true);
                        return;
                    }
                    if (popups.closeTop()) return;
                    if (failure.isShown()) {
                        moveTaskToBack(true);
                        return;
                    }
                    // Modal, menu ou conversa aberta fecha primeiro; só depois a tela volta.
                    webView.evaluateJavascript("!!(window.__vegajusVoltar && window.__vegajusVoltar())", (handled) -> {
                        if ("true".equals(handled)) return;
                        if (webView.canGoBack()) webView.goBack();
                        else moveTaskToBack(true);
                    });
                }
            }
        );

        // Recriada pelo Android ou reaberta pelos recentes, a tela recebe de novo o mesmo link, que já foi usado.
        boolean reopened = savedInstanceState != null || (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0;
        if (!reopened) openLink(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // O Capacitor também passa por aqui no meio do onCreate, antes de a tela estar pronta.
        if (failure != null) openLink(intent);
    }

    /** Link que chegou de fora: a volta do Google ou uma página do app. O que não confere só traz a tela. */
    private void openLink(Intent intent) {
        String link = Intent.ACTION_VIEW.equals(intent.getAction()) ? intent.getDataString() : null;
        String page = address.isApp(link) ? link : googleReturn.pageFor(link);
        if (page != null) failure.leaveTo(page);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (lock != null) lock.started();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (lock != null) lock.resumed();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (lock != null) lock.stopped();
    }

    private boolean locked() {
        return lock != null && lock.isLocked();
    }

    @Override
    public void onPause() {
        super.onPause();
        // Grava a sessão em disco agora: o Android pode encerrar o app a qualquer momento depois daqui.
        CookieManager.getInstance().flush();
    }

    private CapConfig capacitorConfig() {
        JSONObject plugins = new JSONObject();
        try {
            plugins.put("SystemBars", new JSONObject().put("insetsHandling", "disable").put("style", "DARK"));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return new CapConfig.Builder(this)
            .setServerUrl(BuildConfig.APP_URL)
            .setAppendedUserAgentString(BuildConfig.NAVEGADOR + "/" + BuildConfig.VERSION_NAME)
            .setBackgroundColor("#0A0B0D")
            .setWebContentsDebuggingEnabled(BuildConfig.INSPECIONAVEL)
            .setLoggingEnabled(BuildConfig.INSPECIONAVEL)
            .setPluginsConfiguration(plugins)
            .create();
    }

    /** O site ocupa só a área livre; as barras do sistema ficam em grafite e o teclado empurra a tela. */
    private static void keepInsideSystemBars(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            int types = WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout();
            Insets bars = insets.getInsets(types);
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard.bottom));
            return new WindowInsetsCompat.Builder(insets)
                .setInsets(types, Insets.NONE)
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.NONE)
                .build();
        });
    }

    private final class AppWebViewClient extends BridgeWebViewClient {

        AppWebViewClient() {
            super(bridge);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            String url = request.getUrl().toString();
            AppAddress.Target target = address.targetOf(url);
            // Quadro embutido de outro site continua na página; só esquema desconhecido é barrado.
            if (!request.isForMainFrame()) return target == AppAddress.Target.BLOCKED;
            if (target == AppAddress.Target.OUTSIDE) outside.open(url);
            return target != AppAddress.Target.INSIDE;
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            popups.closeAll();
        }

        @Override
        public void onPageCommitVisible(WebView view, String url) {
            super.onPageCommitVisible(view, url);
            firstPageShown = true;
            failure.pageShown();
            if (passkeyMissing && !failure.isShown()) {
                passkeyMissing = false;
                Notice.show(MainActivity.this, getString(R.string.sem_passkey));
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (!request.isForMainFrame()) return;
            boolean offline = error.getErrorCode() != WebViewClient.ERROR_FAILED_SSL_HANDSHAKE;
            fail(request, offline);
        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
            super.onReceivedHttpError(view, request, response);
            if (request.isForMainFrame()) fail(request, false);
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            // O Android encerrou a página por falta de memória: recomeça em vez de fechar o app.
            recreate();
            return true;
        }

        private void fail(WebResourceRequest request, boolean offline) {
            firstPageShown = true;
            failure.show(request.getUrl().toString(), offline);
        }
    }
}
