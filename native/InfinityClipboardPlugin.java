package __CAPACITOR_PACKAGE__;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "InfinityClipboard")
public class InfinityClipboardPlugin extends Plugin {

  @PluginMethod
  public void write(PluginCall call) {
    final String text = call.getString("value", call.getString("string", ""));
    getActivity().runOnUiThread(() -> {
      try {
        ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) {
          call.reject("ClipboardManager unavailable");
          return;
        }
        ClipData clip = ClipData.newPlainText("text", text != null ? text : "");
        cm.setPrimaryClip(clip);
        JSObject ret = new JSObject();
        ret.put("ok", true);
        call.resolve(ret);
      } catch (Exception e) {
        call.reject("Clipboard write failed: " + e.getMessage());
      }
    });
  }

  @PluginMethod
  public void read(PluginCall call) {
    getActivity().runOnUiThread(() -> {
      try {
        ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) {
          JSObject ret = new JSObject();
          ret.put("value", "");
          ret.put("ok", true);
          call.resolve(ret);
          return;
        }
        ClipData clip = cm.getPrimaryClip();
        String result = "";
        if (clip != null && clip.getItemCount() > 0) {
          CharSequence cs = clip.getItemAt(0).coerceToText(getContext());
          if (cs != null) result = cs.toString();
        }
        JSObject ret = new JSObject();
        ret.put("value", result);
        ret.put("ok", true);
        call.resolve(ret);
      } catch (Exception e) {
        call.reject("Clipboard read failed: " + e.getMessage());
      }
    });
  }
}
