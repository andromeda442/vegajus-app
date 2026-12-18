package br.com.vegajus.app;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** `window.print()` do site: monta o documento numa WebView à parte e abre a impressão do Android (que salva em PDF). */
final class Printer {

    private static final long FONT_WAIT_MS = 400;

    private final Activity activity;
    private final Handler clock = new Handler(Looper.getMainLooper());
    /** O Android lê o documento depois que a chamada termina: a página precisa continuar viva. */
    private WebView page;

    Printer(Activity activity) {
        this.activity = activity;
    }

    void print(String html, String title) {
        if (page != null) page.destroy();
        page = new WebView(activity);
        page.setWebViewClient(
            new WebViewClient() {
                private boolean done;

                @Override
                public void onPageFinished(WebView view, String url) {
                    if (done) return;
                    done = true;
                    // Pela WebView não serve: fora da tela, ela guarda o agendamento e nunca executa.
                    clock.postDelayed(() -> start(view, title), FONT_WAIT_MS);
                }
            }
        );
        page.loadDataWithBaseURL(BuildConfig.APP_URL + "/", html, "text/html", "UTF-8", null);
    }

    private void start(WebView view, String title) {
        if (view != page || activity.isFinishing()) return;
        String name = title == null || title.isBlank() ? activity.getString(R.string.impressao_nome) : title;
        PrintAttributes a4 = new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build();
        activity.getSystemService(PrintManager.class).print(name, view.createPrintDocumentAdapter(name), a4);
    }
}
