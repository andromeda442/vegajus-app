package br.com.vegajus.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

/**
 * Cobre a tela enquanto a página da volta do Google carrega. Sem isto a tela de login anterior continua à vista, e um
 * toque em "Entrar com Google" cancela a volta.
 */
final class ReturnCover {

    /** Rede parada: devolve a tela em vez de prender a pessoa. */
    private static final long LIMIT_MS = 20_000;

    private final View cover;
    private final Runnable giveUp;

    ReturnCover(ViewGroup root, Trail trail) {
        cover = LayoutInflater.from(root.getContext()).inflate(R.layout.volta, root, false);
        root.addView(cover);
        giveUp = () -> {
            trail.add("a volta demorou demais para aparecer");
            hide();
        };
    }

    void show() {
        cover.removeCallbacks(giveUp);
        cover.setVisibility(View.VISIBLE);
        cover.bringToFront();
        cover.postDelayed(giveUp, LIMIT_MS);
    }

    void hide() {
        cover.removeCallbacks(giveUp);
        cover.setVisibility(View.GONE);
    }

    boolean isShown() {
        return cover.getVisibility() == View.VISIBLE;
    }
}
