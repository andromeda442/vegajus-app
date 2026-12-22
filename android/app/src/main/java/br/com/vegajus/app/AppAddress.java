package br.com.vegajus.app;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/** Decide onde cada endereço abre: na tela do app, fora dele ou em lugar nenhum. */
final class AppAddress {

    enum Target {
        INSIDE,
        OUTSIDE,
        BLOCKED
    }

    private static final Set<String> OUTSIDE_SCHEMES = Set.of("http", "https", "tel", "mailto", "sms", "smsto", "whatsapp", "geo");
    private static final Set<String> LOCAL_SCHEMES = Set.of("about", "blob", "data");

    /**
     * Download público dos apps: a API responde com 302 para um link assinado do S3 privado. Abre no navegador, que
     * baixa o APK e mostra os erros (429, 503) sem trocar a tela do app pela de falha.
     */
    private static final String PUBLIC_APPS_PATH = "/api/public/apps/";

    private final URI app;
    private final String apiHost;

    AppAddress(String appUrl, String apiHost) {
        this.app = URI.create(appUrl);
        this.apiHost = apiHost;
    }

    Target targetOf(String url) {
        URI uri = parse(url);
        if (uri == null || uri.getScheme() == null) return Target.BLOCKED;
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        if (LOCAL_SCHEMES.contains(scheme)) return Target.INSIDE;
        if (isApp(uri) || isApi(uri)) return isPublicAppDownload(uri) ? Target.OUTSIDE : Target.INSIDE;
        return OUTSIDE_SCHEMES.contains(scheme) ? Target.OUTSIDE : Target.BLOCKED;
    }

    /** Endereço da própria tela do app, aceito também quando chega de fora (link do Android). */
    boolean isApp(String url) {
        URI uri = parse(url);
        return uri != null && isApp(uri);
    }

    private boolean isApp(URI uri) {
        return sameScheme(uri) && app.getHost().equalsIgnoreCase(uri.getHost()) && app.getPort() == uri.getPort();
    }

    private boolean isApi(URI uri) {
        return sameScheme(uri) && apiHost.equalsIgnoreCase(uri.getHost());
    }

    private static boolean isPublicAppDownload(URI uri) {
        String path = uri.getPath();
        return path != null && path.startsWith(PUBLIC_APPS_PATH);
    }

    private boolean sameScheme(URI uri) {
        return app.getScheme().equalsIgnoreCase(uri.getScheme());
    }

    private static URI parse(String url) {
        if (url == null) return null;
        try {
            return new URI(url);
        } catch (URISyntaxException e) {
            return parseWithoutQuery(url);
        }
    }

    /** Links reais trazem caracteres que o java.net.URI recusa; o destino depende só do começo. */
    private static URI parseWithoutQuery(String url) {
        int end = url.length();
        for (char mark : new char[] { '?', '#' }) {
            int at = url.indexOf(mark);
            if (at >= 0) end = Math.min(end, at);
        }
        try {
            return new URI(url.substring(0, end).replace(" ", "%20"));
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
