package br.com.vegajus.app;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Volta do Google pelo navegador: {@code vegajus://google/entrar?code=…&state=…}. Qualquer site ou aplicativo pode
 * chamar este endereço, então aqui só passa o formato exato; quem autoriza é o site, que confere o state guardado no
 * app. Mesmas regras do desktop ({@code src/retorno.js}).
 */
final class GoogleReturn {

    private static final int LIMIT = 2048;

    // Agenda/Meet e Google Ads dividem a página de retorno, como no navegador.
    private static final Map<String, String> PAGES = Map.of("/entrar", "/entrar/google/retorno", "/integracoes", "/integracoes/google/retorno");

    private static final Map<String, Pattern> PARAMETERS = Map.of(
        "code",
        Pattern.compile("[\\w\\-./~+=]{1,512}"),
        // O site marca com "desktop." o pedido que nasceu num aplicativo (desktop-google-return.ts).
        "state",
        Pattern.compile("desktop\\.[\\w\\-.~=]{1,1500}"),
        "error",
        Pattern.compile("[a-z_]{1,64}")
    );

    private final String scheme;
    private final String appUrl;

    GoogleReturn(String scheme, String appUrl) {
        this.scheme = scheme;
        this.appUrl = appUrl;
    }

    /** Página do app que conclui o retorno, ou {@code null} quando o endereço não é um retorno válido. */
    String pageFor(String link) {
        return read(link).page;
    }

    /** Por que o endereço foi recusado, sem nada do conteúdo dele, ou {@code null} quando ele vale. */
    String refusal(String link) {
        return read(link).refusal;
    }

    /** Endereço no esquema do app: uma volta do Google, ainda que fora do formato. O painel não tem esquema. */
    boolean isOurs(String link) {
        return link != null && !scheme.isEmpty() && link.startsWith(scheme + ":");
    }

    private record Reading(String page, String refusal) {
        static Reading refused(String reason) {
            return new Reading(null, reason);
        }
    }

    private Reading read(String link) {
        if (link == null) return Reading.refused("sem endereço");
        if (link.length() > LIMIT) return Reading.refused("endereço longo demais");
        URI uri;
        try {
            uri = new URI(link);
        } catch (URISyntaxException e) {
            return Reading.refused("endereço ilegível");
        }
        if (!scheme.equals(uri.getScheme()) || !"google".equals(uri.getRawAuthority()) || uri.getRawFragment() != null) {
            return Reading.refused("outro endereço");
        }
        String page = PAGES.get(uri.getRawPath());
        Map<String, String> values = parameters(uri.getRawQuery());
        // Sempre o state, com a autorização ou com a recusa, nunca as duas.
        if (page == null) return Reading.refused("página desconhecida");
        if (values == null) return Reading.refused("parâmetro fora do formato");
        if (!values.containsKey("state")) return Reading.refused("sem state");
        if (values.containsKey("code") == values.containsKey("error")) return Reading.refused("sem code nem error, ou com os dois");

        StringBuilder target = new StringBuilder(appUrl).append(page);
        char separator = '?';
        for (Map.Entry<String, String> value : values.entrySet()) {
            target.append(separator).append(value.getKey()).append('=').append(URLEncoder.encode(value.getValue(), StandardCharsets.UTF_8));
            separator = '&';
        }
        return new Reading(target.toString(), null);
    }

    /** {@code null} quando há parâmetro desconhecido, repetido ou fora do formato. */
    private static Map<String, String> parameters(String query) {
        if (query == null) return null;
        Map<String, String> values = new LinkedHashMap<>();
        for (String pair : query.split("&", -1)) {
            int equals = pair.indexOf('=');
            if (equals < 0) return null;
            String name = pair.substring(0, equals);
            Pattern format = PARAMETERS.get(name);
            if (format == null) return null;
            String value;
            try {
                value = URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                return null;
            }
            if (!format.matcher(value).matches() || values.put(name, value) != null) return null;
        }
        return values;
    }
}
