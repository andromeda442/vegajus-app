package br.com.vegajus.app;

import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.app.AppCompatActivity;

/** O app do cliente não tem bloqueio ao abrir; quem tem é o do painel (src/painel). */
final class AppLock {

    AppLock(AppCompatActivity activity, ViewGroup root, View page) {}

    void started() {}

    void resumed() {}

    void stopped() {}

    boolean isLocked() {
        return false;
    }
}
