package br.com.vegajus.app;

import android.content.SharedPreferences;
import java.util.function.LongSupplier;

/**
 * Volta do Google ainda não mostrada. O Android pode refazer a tela ou encerrar o app entre a chegada do link e a
 * página aparecer, e o link não chega de novo: ele fica em disco até lá. Só entra aqui o que {@link GoogleReturn} aceitou.
 */
final class PendingReturn {

    /** Validade do state no servidor. */
    static final long VALIDITY_MS = 10 * 60_000;

    private static final String PAGE = "pagina";
    private static final String AT = "chegada";

    private final SharedPreferences store;
    private final GoogleReturn googleReturn;
    private final LongSupplier clock;

    PendingReturn(SharedPreferences store, GoogleReturn googleReturn, LongSupplier clock) {
        this.store = store;
        this.googleReturn = googleReturn;
        this.clock = clock;
    }

    /** Guarda o retorno e devolve a página que o conclui, ou {@code null} quando o link não é um retorno válido. */
    String receive(String link) {
        String page = googleReturn.pageFor(link);
        // commit, e não apply: o app pode ser encerrado logo em seguida.
        if (page != null) store.edit().putString(PAGE, page).putLong(AT, clock.getAsLong()).commit();
        return page;
    }

    /** Página que ainda falta mostrar, ou {@code null}. */
    String page() {
        String page = store.getString(PAGE, null);
        if (page == null) return null;
        long age = clock.getAsLong() - store.getLong(AT, 0);
        if (age >= 0 && age <= VALIDITY_MS) return page;
        clear();
        return null;
    }

    /** Uma página apareceu. Se era a do retorno, ele está usado e não volta. */
    void shown(String url) {
        if (url != null && url.equals(store.getString(PAGE, null))) clear();
    }

    private void clear() {
        store.edit().clear().commit();
    }
}
