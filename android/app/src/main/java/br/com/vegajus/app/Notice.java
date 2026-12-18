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

/** Aviso curto no rodapé da tela, com "Abrir" quando há um arquivo para mostrar. */
final class Notice {

    private static final long SHORT_MS = 4_000;
    private static final long WITH_ACTION_MS = 8_000;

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
        root.addView(notice, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        notice.announceForAccessibility(text);
        notice.postDelayed(() -> root.removeView(notice), open == null ? SHORT_MS : WITH_ACTION_MS);
    }
}
