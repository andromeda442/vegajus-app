package br.com.vegajus.app;

import android.content.res.AssetManager;
import android.webkit.WebView;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import com.getcapacitor.Bridge;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Liga o `vegajus-app.js` ao Android. É um plugin do Capacitor só pela ordem: `load` roda antes de a página
 * carregar, que é quando o script precisa estar registrado.
 */
@CapacitorPlugin(name = "VegaJusPageSupport")
public class PageSupport extends Plugin {

    private Downloads downloads;
    private Printer printer;

    static PageSupport of(Bridge bridge) {
        return (PageSupport) bridge.getPlugin("VegaJusPageSupport").getInstance();
    }

    Downloads downloads() {
        return downloads;
    }

    @Override
    public void load() {
        downloads = new Downloads(getActivity(), new AppAddress(BuildConfig.APP_URL, BuildConfig.API_HOST));
        printer = new Printer(getActivity());
        if (
            !WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        ) return;

        WebView webView = bridge.getWebView();
        Set<String> origins = Set.of(BuildConfig.APP_URL);
        WebViewCompat.addWebMessageListener(webView, "VegaJusNative", origins, (view, message, origin, isMainFrame, reply) -> {
            if (isMainFrame && message.getData() != null) receive(message.getData());
        });
        WebViewCompat.addDocumentStartJavaScript(webView, script(getContext().getAssets()), origins);
    }

    /** Rastro da volta do Google, mostrado pelo site em Configurações › Download. */
    @PluginMethod
    public void diagnostics(PluginCall call) {
        call.resolve(new JSObject().put("text", Trail.of(getContext()).text()));
    }

    private void receive(String data) {
        try {
            JSONObject message = new JSONObject(data);
            if ("print".equals(message.optString("type"))) {
                printer.print(message.getString("html"), message.optString("title"));
            } else {
                downloads.receive(message);
            }
        } catch (JSONException e) {
            downloads.failed();
        }
    }

    private static String script(AssetManager assets) {
        try (InputStream file = assets.open("vegajus-app.js")) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int read; (read = file.read(buffer)) > 0; ) out.write(buffer, 0, read);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
