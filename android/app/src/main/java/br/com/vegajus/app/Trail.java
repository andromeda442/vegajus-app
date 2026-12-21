package br.com.vegajus.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * Últimos acontecimentos da volta do Google neste aparelho, para a pessoa copiar em Configurações › Download quando o
 * login falha. Nunca recebe endereço inteiro: `code`, `state` e os códigos que o site põe no caminho ficam de fora.
 */
final class Trail {

    static final int LIMIT = 40;

    private static final Set<String> RETURNS = Set.of("/entrar/google/retorno", "/integracoes/google/retorno");
    private static final String LINES = "linhas";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");
    // A tela escreve e a página lê por outra linha de execução, cada uma com o seu Trail.
    private static final Object LOCK = new Object();

    private final SharedPreferences store;
    private final LongSupplier clock;

    Trail(SharedPreferences store, LongSupplier clock) {
        this.store = store;
        this.clock = clock;
    }

    static Trail of(Context context) {
        return new Trail(context.getSharedPreferences("rastro", Context.MODE_PRIVATE), System::currentTimeMillis);
    }

    void add(String event) {
        String time = TIME.format(Instant.ofEpochMilli(clock.getAsLong()).atZone(ZoneId.systemDefault()));
        synchronized (LOCK) {
            String all = text();
            String next = (all.isEmpty() ? "" : all + "\n") + time + " " + event.replace('\n', ' ');
            String[] lines = next.split("\n");
            if (lines.length > LIMIT) next = String.join("\n", Arrays.copyOfRange(lines, lines.length - LIMIT, lines.length));
            // commit, e não apply: o que interessa é justamente o que veio antes de o app ser encerrado.
            store.edit().putString(LINES, next).commit();
        }
    }

    String text() {
        return store.getString(LINES, "");
    }

    /** Página do site sem o que pode identificar alguém: só as da volta do Google aparecem inteiras. */
    static String page(String url) {
        URI uri = parse(url);
        String path = uri == null ? null : uri.getRawPath();
        if (path == null || path.isEmpty()) return "/";
        if (RETURNS.contains(path)) return path;
        int second = path.indexOf('/', 1);
        // O resto do caminho pode ser um código (/assinar/<token>).
        return second < 0 ? path : path.substring(0, second) + "/…";
    }

    /** Uma das duas páginas que concluem a volta do Google. */
    static boolean isReturn(String url) {
        return RETURNS.contains(page(url));
    }

    /** Só o servidor do endereço, ou o tipo dele quando não é página (telefone, e-mail). */
    static String site(String url) {
        URI uri = parse(url);
        if (uri != null && uri.getHost() != null) return uri.getHost();
        int colon = url == null ? -1 : url.indexOf(':');
        return colon < 0 ? "?" : url.substring(0, colon);
    }

    private static URI parse(String url) {
        if (url == null) return null;
        // O que vem depois do caminho não interessa e pode ter caracteres que o java.net.URI recusa.
        try {
            return new URI(url.split("[?#]", 2)[0]);
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
