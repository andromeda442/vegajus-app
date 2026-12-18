package br.com.vegajus.app;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.MimeTypeMap;
import android.webkit.URLUtil;
import android.webkit.WebSettings;
import androidx.core.app.ActivityCompat;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

/** Salva em Downloads: os arquivos gerados na página chegam em pedaços; os da rede vão pelo gerenciador do Android. */
final class Downloads implements DownloadListener {

    private final Activity activity;
    private final AppAddress address;
    /** Um de cada vez, na ordem em que a página mandou. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<String, Incoming> incoming = new HashMap<>();

    private record Incoming(String name, String mime, File file, OutputStream out) {}

    Downloads(Activity activity, AppAddress address) {
        this.activity = activity;
        this.address = address;
    }

    void receive(JSONObject message) {
        String type = message.optString("type");
        if (type.equals("file-url")) {
            fromNetwork(message.optString("url"), message.optString("name"), null);
            return;
        }
        worker.execute(() -> {
            String id = message.optString("id");
            try {
                switch (type) {
                    case "file-start" -> start(id, message.optString("name"), message.optString("mime"));
                    case "file-chunk" -> {
                        Incoming file = incoming.get(id);
                        if (file != null) file.out.write(Base64.decode(message.optString("data"), Base64.DEFAULT));
                    }
                    case "file-end" -> finish(id);
                    default -> throw new IOException(type);
                }
            } catch (IOException | RuntimeException e) {
                discard(incoming.remove(id));
                failed();
            }
        });
    }

    /** Link comum que o servidor responde como anexo. */
    @Override
    public void onDownloadStart(String url, String userAgent, String disposition, String mime, long length) {
        if (URLUtil.isNetworkUrl(url)) fromNetwork(url, URLUtil.guessFileName(url, disposition, mime), mime);
    }

    void failed() {
        notice(activity.getString(R.string.falha_download), null);
    }

    private void start(String id, String name, String mime) throws IOException {
        String type = mime.split(";")[0].trim();
        String safe = FileNames.safe(name, MimeTypeMap.getSingleton().getExtensionFromMimeType(type));
        File file = File.createTempFile("download-", null, activity.getCacheDir());
        incoming.put(id, new Incoming(safe, type.isEmpty() ? "application/octet-stream" : type, file, new FileOutputStream(file)));
    }

    private void finish(String id) throws IOException {
        Incoming file = incoming.remove(id);
        if (file == null) return;
        try {
            file.out.close();
            Uri saved = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? saveToMediaStore(file) : saveToPublicFolder(file);
            notice(activity.getString(R.string.salvo_em_downloads, file.name), saved == null ? null : openIntent(saved, file.mime));
        } finally {
            discard(file);
        }
    }

    private Uri saveToMediaStore(Incoming file) throws IOException {
        ContentResolver resolver = activity.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, file.name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, file.mime);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("sem destino");
        try (OutputStream out = resolver.openOutputStream(uri)) {
            copy(file.file, out);
        } catch (IOException e) {
            resolver.delete(uri, null, null);
            throw e;
        }
        values.clear();
        values.put(MediaStore.MediaColumns.IS_PENDING, 0);
        resolver.update(uri, values, null, null);
        return uri;
    }

    /** Android 9 e anteriores. */
    private Uri saveToPublicFolder(Incoming file) throws IOException {
        if (!mayWriteToPublicFolder()) throw new IOException("sem permissão");
        File folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("sem pasta");
        File target = new File(folder, file.name);
        for (int copy = 1; target.exists(); copy++) target = new File(folder, "(" + copy + ") " + file.name);
        try (OutputStream out = new FileOutputStream(target)) {
            copy(file.file, out);
        }
        activity.getSystemService(DownloadManager.class).addCompletedDownload(
            target.getName(), target.getName(), true, file.mime, target.getPath(), target.length(), true);
        return null;
    }

    /** Pede a permissão que falta; a pessoa repete o download depois de aceitar. */
    private boolean mayWriteToPublicFolder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return true;
        String permission = Manifest.permission.WRITE_EXTERNAL_STORAGE;
        if (activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) return true;
        ActivityCompat.requestPermissions(activity, new String[] { permission }, 0);
        return false;
    }

    private void fromNetwork(String url, String name, String mime) {
        if (!URLUtil.isNetworkUrl(url) || !mayWriteToPublicFolder()) {
            failed();
            return;
        }
        String safe = FileNames.safe(name == null || name.isEmpty() ? URLUtil.guessFileName(url, null, mime) : name, null);
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url))
                .setTitle(safe)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safe)
                .addRequestHeader("User-Agent", WebSettings.getDefaultUserAgent(activity));
            if (mime != null && !mime.isEmpty()) request.setMimeType(mime);
            // A sessão só acompanha pedidos ao próprio VegaJus.
            String cookie = address.targetOf(url) == AppAddress.Target.INSIDE ? CookieManager.getInstance().getCookie(url) : null;
            if (cookie != null) request.addRequestHeader("Cookie", cookie);
            activity.getSystemService(DownloadManager.class).enqueue(request);
            notice(activity.getString(R.string.baixando, safe), null);
        } catch (RuntimeException e) {
            failed();
        }
    }

    private static Intent openIntent(Uri uri, String mime) {
        return new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    private void notice(String text, Intent open) {
        activity.runOnUiThread(() -> Notice.show(activity, text, open));
    }

    private static void discard(Incoming file) {
        if (file == null) return;
        try {
            file.out.close();
        } catch (IOException ignored) {
            // O arquivo temporário é apagado logo abaixo.
        }
        file.file.delete();
    }

    private static void copy(File from, OutputStream to) throws IOException {
        if (to == null) throw new IOException("sem destino");
        try (InputStream in = new FileInputStream(from)) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) > 0; ) to.write(buffer, 0, read);
        }
    }
}
