package br.com.vegajus.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.customtabs.CustomTabsIntent;

/** Abre fora do app o que não é do VegaJus: no aplicativo dono do link ou numa aba do navegador do aparelho. */
final class OutsideLinks {

    private final Activity activity;
    private final AppAddress address;
    private final Trail trail;

    OutsideLinks(Activity activity, AppAddress address, Trail trail) {
        this.activity = activity;
        this.address = address;
        this.trail = trail;
    }

    void open(String url) {
        if (address.targetOf(url) != AppAddress.Target.OUTSIDE) return;
        trail.add("saída do app: " + Trail.site(url));
        Uri uri = Uri.parse(url);
        boolean web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        Intent view = new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (web) {
            view.addCategory(Intent.CATEGORY_BROWSABLE);
            // WhatsApp, Google Docs e afins abrem no próprio aplicativo, quando instalado.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (start(view.addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)) || openTab(uri)) return;
            } else if (start(view)) {
                return;
            }
        } else if (start(view)) {
            return;
        }
        trail.add("nenhum aplicativo abriu a saída");
        Notice.show(activity, activity.getString(R.string.sem_aplicativo));
    }

    private boolean openTab(Uri uri) {
        int color = activity.getColor(R.color.grafite);
        CustomTabsIntent tab = new CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(new CustomTabColorSchemeParams.Builder().setToolbarColor(color).build())
            .setShowTitle(true)
            .build();
        try {
            tab.launchUrl(activity, uri);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    private boolean start(Intent intent) {
        try {
            activity.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
