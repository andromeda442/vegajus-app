package br.com.vegajus.app;

import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricManager.Authenticators;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

/**
 * Digital do app do painel: ao abrir e na volta depois de 1 minuto fora. Só biometria forte, sem cair no PIN. Enquanto
 * ela não vem, uma tela cobre o painel; e o painel nunca sai em captura nem na lista de apps recentes.
 *
 * O foco diz ao site se ele está liberado: coberta, a página não o tem; liberada, volta a ter ({@code document.hasFocus()}).
 * O login do painel espera por isso para pedir a passkey sem disputar com a digital daqui.
 */
final class AppLock {

    private static final long AWAY_LIMIT_MS = 60_000;

    private final AppCompatActivity activity;
    private final AwayTimer away = new AwayTimer(AWAY_LIMIT_MS);
    private final View cover;
    private final View page;
    private final BiometricPrompt prompt;
    private boolean locked = true;
    /** Uma janela por entrada no app: quem cancelou pede de novo pelo botão. */
    private boolean asked;

    AppLock(AppCompatActivity activity, ViewGroup root, View page) {
        this.activity = activity;
        this.page = page;
        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        cover = LayoutInflater.from(activity).inflate(R.layout.bloqueio, root, false);
        // Acima de qualquer camada que entre depois, como a tela de falha e as janelas do site.
        cover.setElevation(activity.getResources().getDisplayMetrics().density * 64);
        cover.setOutlineProvider(null);
        // Sem isto o Android recusa o foco com a tela em modo de toque, e a página coberta continua com ele.
        cover.setFocusableInTouchMode(true);
        root.addView(cover);
        prompt = new BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), new Answer());
        show();
    }

    boolean isLocked() {
        return locked;
    }

    /** Antes de a tela aparecer: na volta tardia, o painel já surge coberto. */
    void started() {
        if (away.returnedLate(SystemClock.elapsedRealtime())) locked = true;
        show();
    }

    void resumed() {
        if (!locked) return;
        // De novo a cada volta: a digital pode ter sido cadastrada nas configurações.
        int state = BiometricManager.from(activity).canAuthenticate(Authenticators.BIOMETRIC_STRONG);
        if (state == BiometricManager.BIOMETRIC_SUCCESS || state == BiometricManager.BIOMETRIC_STATUS_UNKNOWN) {
            text(R.string.bloqueio_texto, R.string.desbloquear, this::ask);
            if (!asked) ask();
        } else if (state == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            text(R.string.bloqueio_sem_digital, R.string.abrir_configuracoes, this::openSettings);
        } else {
            text(R.string.bloqueio_sem_sensor, R.string.tentar_de_novo, this::resumed);
        }
    }

    void stopped() {
        asked = false;
        if (!locked) away.left(SystemClock.elapsedRealtime());
    }

    private void ask() {
        asked = true;
        prompt.authenticate(
            new BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.app_name))
                .setSubtitle(activity.getString(R.string.bloqueio_pedido))
                .setNegativeButtonText(activity.getString(R.string.cancelar))
                .setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(false)
                .build()
        );
    }

    private void openSettings() {
        Intent enroll = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            ? new Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
                Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                Authenticators.BIOMETRIC_STRONG
            )
            : new Intent(Settings.ACTION_SECURITY_SETTINGS);
        try {
            activity.startActivity(enroll);
        } catch (RuntimeException unavailable) {
            activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void show() {
        cover.setVisibility(locked ? View.VISIBLE : View.GONE);
        // Leitor de tela e teclado não alcançam o painel coberto.
        ViewGroup root = (ViewGroup) cover.getParent();
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child == cover) continue;
            child.setImportantForAccessibility(
                locked ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            );
        }
        if (locked) cover.requestFocus();
    }

    private void text(int message, int label, Runnable action) {
        text(activity.getString(message));
        TextView button = cover.findViewById(R.id.bloqueio_botao);
        button.setText(label);
        button.setOnClickListener((view) -> action.run());
    }

    private void text(CharSequence message) {
        ((TextView) cover.findViewById(R.id.bloqueio_texto)).setText(message);
    }

    private final class Answer extends BiometricPrompt.AuthenticationCallback {

        @Override
        public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
            locked = false;
            show();
            page.requestFocus();
        }

        @Override
        public void onAuthenticationError(int code, @NonNull CharSequence message) {
            boolean closed =
                code == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                code == BiometricPrompt.ERROR_USER_CANCELED ||
                code == BiometricPrompt.ERROR_CANCELED;
            // Sensor bloqueado por tentativas, por exemplo: o Android já manda o texto em português.
            if (!closed) text(message);
        }
    }
}
