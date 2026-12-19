package __CAPACITOR_PACKAGE__;

import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;

@CapacitorPlugin(name = "InfinityShare")
public class InfinitySharePlugin extends Plugin {

  @PluginMethod
  public void canShare(PluginCall call) {
    JSObject ret = new JSObject();
    ret.put("value", true);
    call.resolve(ret);
  }

  @PluginMethod
  public void share(PluginCall call) {
    final String title = call.getString("title", "");
    final String text = call.getString("text", "");
    final String url = call.getString("url", "");
    final String fileBase64 = call.getString("fileBase64", null);
    final String fileName = call.getString("fileName", "shared-file");
    final String fileMime = call.getString("fileMime", "application/octet-stream");
    final String dialogTitle = call.getString("dialogTitle", title != null && !title.isEmpty() ? title : "Share");

    getActivity().runOnUiThread(() -> {
      try {
        Intent sendIntent;
        if (fileBase64 != null && !fileBase64.isEmpty()) {
          String safeName = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
          if (safeName.isEmpty()) safeName = "shared-file";
          File cacheDir = new File(getContext().getCacheDir(), "infinity_share");
          if (!cacheDir.exists()) cacheDir.mkdirs();
          File outFile = new File(cacheDir, safeName);

          String cleanB64 = fileBase64;
          int commaIdx = cleanB64.indexOf(',');
          if (cleanB64.startsWith("data:") && commaIdx != -1) {
            cleanB64 = cleanB64.substring(commaIdx + 1);
          }
          byte[] bytes = Base64.decode(cleanB64, Base64.DEFAULT);
          try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(bytes);
          }

          Uri contentUri = FileProvider.getUriForFile(
              getContext(),
              getContext().getPackageName() + ".fileprovider",
              outFile
          );
          sendIntent = new Intent(Intent.ACTION_SEND);
          sendIntent.setType((fileMime != null && !fileMime.isEmpty()) ? fileMime : "*/*");
          sendIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
          sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
          if (title != null && !title.isEmpty()) sendIntent.putExtra(Intent.EXTRA_SUBJECT, title);
          if (text != null && !text.isEmpty()) sendIntent.putExtra(Intent.EXTRA_TEXT, text);
        } else {
          sendIntent = new Intent(Intent.ACTION_SEND);
          sendIntent.setType("text/plain");
          if (title != null && !title.isEmpty()) {
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, title);
          }
          String combined = "";
          if (text != null && !text.isEmpty() && url != null && !url.isEmpty()) {
            combined = text + "\n" + url;
          } else if (text != null && !text.isEmpty()) {
            combined = text;
          } else if (url != null && !url.isEmpty()) {
            combined = url;
          }
          sendIntent.putExtra(Intent.EXTRA_TEXT, combined);
        }

        Intent chooser = Intent.createChooser(sendIntent, dialogTitle);
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(chooser);

        JSObject ret = new JSObject();
        ret.put("ok", true);
        call.resolve(ret);
      } catch (Exception e) {
        call.reject("Share failed: " + e.getMessage());
      }
    });
  }
}
