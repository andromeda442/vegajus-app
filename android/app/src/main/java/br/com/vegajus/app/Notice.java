package br.com.vegajus.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Aviso curto no rodapé da tela, com "Abrir" quando há um arquivo para mostrar. */
final class Notice {

    private static final long SHORT_MS = 4_000;
    private static final long WITH_ACTION_MS = 8_000;
    /** Medidas do web client: a barra inferior (3.5rem) some a partir de 768 px. */
    private static final int SITE_BAR_DP = 56;
    private static final int SITE_WIDE_DP = 768;

    private Notice() {}

    static void show(Activity activity, String text) {
        show(activity, text, null);
    }

    static void show(Activity activity, String text, Intent open) {
        if (activity.isFinishing()) return;
        ViewGroup root = activity.findViewById(android.R.id.content);
        View previous = root.findViewById(R.id.aviso);
        if (previous != null) root.removeView(previous);

        View notice = LayoutInflater.from(activity).inflate(R.layout.aviso, root, false);
        ((TextView) notice.findViewById(R.id.aviso_texto)).setText(text);
        TextView action = notice.findViewById(R.id.aviso_abrir);
        action.setVisibility(open == null ? View.GONE : View.VISIBLE);
        action.setOnClickListener((button) -> {
            root.removeView(notice);
            try {
                activity.startActivity(open);
            } catch (ActivityNotFoundException e) {
                show(activity, activity.getString(R.string.sem_aplicativo));
            }
        });
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        place.bottomMargin = siteBarHeight(root);
        root.addView(notice, place);
        notice.announceForAccessibility(text);
        notice.postDelayed(() -> root.removeView(notice), open == null ? SHORT_MS : WITH_ACTION_MS);
    }

    /** Altura da barra inferior do site, que só existe em tela estreita e com o teclado fechado. */
    private static int siteBarHeight(View root) {
        float density = root.getResources().getDisplayMetrics().density;
        if (root.getWidth() / density >= SITE_WIDE_DP) return 0;
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(root);
        if (insets != null && insets.isVisible(WindowInsetsCompat.Type.ime())) return 0;
        return Math.round(SITE_BAR_DP * density);
    }
}
