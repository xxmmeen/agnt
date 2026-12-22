package com.agentidem.mobile;

import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import androidx.activity.result.ActivityResult;
import androidx.media3.common.MediaItem;
import androidx.media3.transformer.*;
import java.io.File;

@CapacitorPlugin(name = "VideoEditor")
public class VideoEditorPlugin extends Plugin {
    @PluginMethod
    public void pickVideo(PluginCall call) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(call, intent, "videoPicked");
    }

    @ActivityCallback
    private void videoPicked(PluginCall call, ActivityResult result) {
        if (result.getResultCode() != android.app.Activity.RESULT_OK ||
            result.getData() == null || result.getData().getData() == null) {
            call.reject("Sélection annulée");
            return;
        }
        Uri uri = result.getData().getData();
        getContext().getContentResolver().takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        JSObject ret = new JSObject();
        ret.put("uri", uri.toString());
        call.resolve(ret);
    }

    @PluginMethod
    public void exportVideo(PluginCall call) {
        String source = call.getString("uri");
        if (source == null || source.isEmpty()) {
            call.reject("Vidéo source manquante");
            return;
        }

        File dir = getContext().getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        if (dir == null) dir = getContext().getCacheDir();
        File output = new File(dir, "AgentIdem-" + System.currentTimeMillis() + ".mp4");

        Transformer transformer = new Transformer.Builder(getContext())
            .addListener(new Transformer.Listener() {
                @Override
                public void onCompleted(Composition composition, ExportResult result) {
                    JSObject ret = new JSObject();
                    ret.put("path", output.getAbsolutePath());
                    ret.put("message", "Export vidéo terminé");
                    call.resolve(ret);
                }

                @Override
                public void onError(Composition composition, ExportResult result,
                                    ExportException exception) {
                    call.reject("Erreur export vidéo : " + exception.getMessage());
                }
            }).build();

        transformer.start(
            new EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(source))).build(),
            output.getAbsolutePath()
        );
    }
}
