package br.com.vegajus.app;

import android.content.SharedPreferences;
import java.util.function.LongSupplier;

/**
 * Volta do Google ainda não mostrada. O Android pode refazer a tela ou encerrar o app entre a chegada do link e a
 * página aparecer, e o link não chega de novo: ele fica em disco até lá. Só entra aqui o que {@link GoogleReturn} aceitou.
 * O mesmo link entregue outra vez à mesma tela não conta: a página que o conclui já foi aberta, e ele vale uma vez.
 */
final class PendingReturn {

    /** Validade do state no servidor. */
    static final long VALIDITY_MS = 10 * 60_000;

    private static final String PAGE = "pagina";
    private static final String AT = "chegada";

    private final SharedPreferences store;
    private final GoogleReturn googleReturn;
    private final LongSupplier clock;
    private final Trail trail;
    /** Retorno que esta tela já mandou abrir. */
    private String opened;

    PendingReturn(SharedPreferences store, GoogleReturn googleReturn, LongSupplier clock, Trail trail) {
        this.store = store;
        this.googleReturn = googleReturn;
        this.clock = clock;
        this.trail = trail;
    }

    /** Guarda o retorno e devolve a página a abrir, ou {@code null} quando o link é inválido ou repetido. */
    String receive(String link) {
        String page = googleReturn.pageFor(link);
        if (page == null) {
            trail.add("link recusado: " + googleReturn.refusal(link));
            return null;
        }
        if (page.equals(opened)) {
            trail.add("link repetido: o app só veio para a frente");
            return null;
        }
        trail.add("link aceito: " + Trail.page(page));
        // commit, e não apply: o app pode ser encerrado logo em seguida.
        store.edit().putString(PAGE, page).putLong(AT, clock.getAsLong()).commit();
        opened = page;
        return page;
    }

    /** Página que ainda falta mostrar, ou {@code null}. */
    String page() {
        String page = store.getString(PAGE, null);
        if (page == null) return null;
        long age = clock.getAsLong() - store.getLong(AT, 0);
        if (age >= 0 && age <= VALIDITY_MS) {
            trail.add("volta guardada reaberta");
            opened = page;
            return page;
        }
        trail.add("volta guardada venceu");
        clear();
        return null;
    }

    /** Uma página apareceu. Se era a do retorno, ele está usado e não volta. */
    void shown(String url) {
        if (url != null && url.equals(store.getString(PAGE, null))) clear();
    }

    /** A página não abriu ou foi encerrada: o mesmo link pode tentar de novo. */
    void lost() {
        opened = null;
    }

    private void clear() {
        store.edit().clear().commit();
    }
}
