package br.com.vegajus.app;

import android.net.Uri;
import android.os.Message;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeWebChromeClient;

/** Anexos e janelas novas; alertas, câmera e microfone ficam com o Capacitor. */
final class AppChromeClient extends BridgeWebChromeClient {

    private final FileChooser files;
    private final Popups popups;

    AppChromeClient(Bridge bridge, FileChooser files, Popups popups) {
        super(bridge);
        this.files = files;
        this.popups = popups;
    }

    @Override
    public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
        files.show(callback, params);
        return true;
    }

    @Override
    public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message result) {
        // Sem toque da pessoa é pop-up que ninguém pediu.
        if (!isUserGesture) return false;
        popups.open(this, result);
        return true;
    }

    @Override
    public void onCloseWindow(WebView window) {
        popups.close(window);
    }
}
