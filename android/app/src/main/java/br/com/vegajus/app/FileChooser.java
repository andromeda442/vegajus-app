package br.com.vegajus.app;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient.FileChooserParams;
import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Anexar arquivo: documentos e galeria, mais a câmera quando o campo aceita imagem. */
final class FileChooser {

    private final ComponentActivity activity;
    private final ActivityResultLauncher<Intent> picker;
    private final ActivityResultLauncher<String> cameraPermission;
    private ValueCallback<Uri[]> callback;
    private FileChooserParams params;
    private File photo;

    FileChooser(ComponentActivity activity) {
        this.activity = activity;
        picker = activity.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), this::finish);
        cameraPermission = activity.registerForActivityResult(new ActivityResultContracts.RequestPermission(), this::launch);
        deleteOldPhotos();
    }

    void show(ValueCallback<Uri[]> callback, FileChooserParams params) {
        answer(null);
        this.callback = callback;
        this.params = params;
        if (!BuildConfig.CAMERA || !acceptsImage(params.getAcceptTypes()) || cameraIntent() == null) {
            launch(false);
        } else if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launch(true);
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void launch(boolean withCamera) {
        if (callback == null) return;
        Intent camera = withCamera ? preparePhoto() : null;
        Intent intent;
        if (camera != null && params.isCaptureEnabled()) {
            intent = camera;
        } else {
            intent = Intent.createChooser(documentsIntent(), activity.getString(R.string.escolher_arquivo));
            if (camera != null) intent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[] { camera });
        }
        try {
            picker.launch(intent);
        } catch (ActivityNotFoundException e) {
            answer(null);
        }
    }

    private void finish(ActivityResult result) {
        if (result.getResultCode() != android.app.Activity.RESULT_OK) {
            answer(null);
            return;
        }
        Uri[] chosen = chosen(result.getData());
        if (chosen == null && photo != null && photo.length() > 0) chosen = new Uri[] { photoUri() };
        answer(chosen);
    }

    private static Uri[] chosen(Intent data) {
        if (data == null) return null;
        ClipData clip = data.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            Uri[] uris = new Uri[clip.getItemCount()];
            for (int i = 0; i < uris.length; i++) uris[i] = clip.getItemAt(i).getUri();
            return uris;
        }
        return data.getData() == null ? null : new Uri[] { data.getData() };
    }

    /** A página espera sempre uma resposta; sem ela, o campo de arquivo trava. */
    private void answer(Uri[] uris) {
        ValueCallback<Uri[]> waiting = callback;
        callback = null;
        params = null;
        photo = null;
        if (waiting != null) waiting.onReceiveValue(uris);
    }

    private Intent documentsIntent() {
        String[] types = mimeTypes(params.getAcceptTypes());
        // Com GET_CONTENT, o Android oferece só a galeria mesmo quando o campo aceita PDF.
        String action = onlyMedia(types) ? Intent.ACTION_GET_CONTENT : Intent.ACTION_OPEN_DOCUMENT;
        Intent intent = new Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
        if (types.length == 1) intent.setType(types[0]);
        else if (types.length > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types);
        return intent;
    }

    /** Vazio quando o campo aceita qualquer coisa ou uma extensão que o Android não conhece. */
    private static String[] mimeTypes(String[] accept) {
        Set<String> types = new LinkedHashSet<>();
        for (String item : accept) {
            String type = item.trim().toLowerCase(Locale.ROOT);
            if (type.isEmpty()) continue;
            if (type.startsWith(".")) type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(type.substring(1));
            if (type == null || type.equals("*/*")) return new String[0];
            types.add(type);
        }
        return types.toArray(new String[0]);
    }

    private static boolean onlyMedia(String[] types) {
        for (String type : types) {
            if (!type.startsWith("image/") && !type.startsWith("video/")) return false;
        }
        return types.length > 0;
    }

    private static boolean acceptsImage(String[] accept) {
        String[] types = mimeTypes(accept);
        for (String type : types) {
            if (type.startsWith("image/")) return true;
        }
        return types.length == 0;
    }

    private Intent cameraIntent() {
        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        return camera.resolveActivity(activity.getPackageManager()) == null ? null : camera;
    }

    private Intent preparePhoto() {
        Intent camera = cameraIntent();
        if (camera == null) return null;
        try {
            File folder = photosFolder();
            if (!folder.isDirectory() && !folder.mkdirs()) return null;
            photo = File.createTempFile("foto-", ".jpg", folder);
        } catch (IOException e) {
            return null;
        }
        Uri uri = photoUri();
        camera.putExtra(MediaStore.EXTRA_OUTPUT, uri);
        camera.setClipData(ClipData.newRawUri(null, uri));
        camera.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return camera;
    }

    private Uri photoUri() {
        return FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", photo);
    }

    private File photosFolder() {
        return new File(activity.getCacheDir(), "fotos");
    }

    /** Fotos de documentos não ficam guardadas no app depois do uso. */
    private void deleteOldPhotos() {
        File[] photos = photosFolder().listFiles();
        if (photos == null) return;
        for (File old : photos) old.delete();
    }
}
