package __CAPACITOR_PACKAGE__;

import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Base64;

import androidx.activity.result.ActivityResult;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.OutputStream;
import java.util.List;

@CapacitorPlugin(name = "InfinityFolderPicker")
public class InfinityFolderPickerPlugin extends Plugin {
    private static final String PREFS = "infinity_folder_access";
    private static final String KEY_TREE_URI = "tree_uri";

    @PluginMethod
    public void pickDirectory(PluginCall call) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        String saved = getSavedTreeUri();
        if (saved != null && !saved.isEmpty()) {
            try {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(saved));
            } catch (Exception ignored) {
            }
        }
        startActivityForResult(call, intent, "folderPickerResult");
    }

    @ActivityCallback
    private void folderPickerResult(PluginCall call, ActivityResult result) {
        if (call == null) return;
        if (result == null || result.getResultCode() != android.app.Activity.RESULT_OK
                || result.getData() == null || result.getData().getData() == null) {
            call.reject("Folder selection cancelled", "CANCELLED");
            return;
        }
        Uri treeUri = result.getData().getData();
        int flags = result.getData().getFlags()
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if (flags == 0) {
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        }
        try {
            getContext().getContentResolver().takePersistableUriPermission(treeUri, flags);
            getContext().getSharedPreferences(PREFS, 0).edit()
                    .putString(KEY_TREE_URI, treeUri.toString()).apply();
            JSObject response = new JSObject();
            response.put("uri", treeUri.toString());
            response.put("name", queryDisplayName(treeUri));
            call.resolve(response);
        } catch (SecurityException e) {
            call.reject("Could not retain folder permission: " + e.getMessage(), "PERMISSION_DENIED");
        } catch (Exception e) {
            call.reject("Could not retain folder permission: " + e.getMessage());
        }
    }

    @PluginMethod
    public void getSelectedDirectory(PluginCall call) {
        String value = getSavedTreeUri();
        JSObject result = new JSObject();
        if (value == null || value.isEmpty()) {
            result.put("selected", false);
            call.resolve(result);
            return;
        }
        Uri uri = Uri.parse(value);
        boolean hasPermission = hasPersistedWritePermission(uri);
        result.put("selected", hasPermission);
        result.put("hasPermission", hasPermission);
        if (hasPermission) {
            result.put("uri", value);
            result.put("name", queryDisplayName(uri));
        }
        call.resolve(result);
    }

    @PluginMethod
    public void writeFile(PluginCall call) {
        String rawFilename = call.getString("filename");
        String base64 = call.getString("base64");
        String mimeType = call.getString("mimeType");
        if (mimeType == null || mimeType.isEmpty()) mimeType = "application/octet-stream";
        if (rawFilename == null || rawFilename.trim().isEmpty() || base64 == null) {
            call.reject("filename and base64 are required");
            return;
        }
        String filename = rawFilename.trim();
        if (filename.contains("/") || filename.contains("\\") || filename.equals("..") || filename.equals(".")) {
            call.reject("Invalid filename: must be a plain file name without path separators");
            return;
        }

        String saved = getSavedTreeUri();
        if (saved == null || saved.isEmpty()) {
            call.reject("No destination folder selected. Select a folder first.", "NO_FOLDER");
            return;
        }
        Uri treeUri = Uri.parse(saved);
        if (!hasPersistedWritePermission(treeUri)) {
            call.reject("Folder permission was revoked. Please select the folder again.", "PERMISSION_DENIED");
            return;
        }

        ContentResolver resolver = getContext().getContentResolver();
        OutputStream output = null;
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            String documentId = DocumentsContract.getTreeDocumentId(treeUri);
            Uri directoryUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId);

            // Look for an existing file with the same name in the selected directory.
            Uri existingFileUri = findChildDocument(resolver, treeUri, documentId, filename);
            Uri targetUri = null;

            if (existingFileUri != null) {
                // First try overwriting in place with truncate mode ("wt").
                try {
                    output = resolver.openOutputStream(existingFileUri, "wt");
                    if (output != null) {
                        targetUri = existingFileUri;
                    }
                } catch (Exception ignored) {
                    output = null;
                }
                // Fallback: delete and recreate if the provider does not allow in-place truncate.
                if (targetUri == null) {
                    try {
                        DocumentsContract.deleteDocument(resolver, existingFileUri);
                    } catch (Exception ignored) {
                    }
                }
            }

            if (targetUri == null) {
                targetUri = DocumentsContract.createDocument(resolver, directoryUri, mimeType, filename);
                if (targetUri == null) {
                    throw new IllegalStateException("Android could not create the file");
                }
                output = resolver.openOutputStream(targetUri, "wt");
                if (output == null) {
                    output = resolver.openOutputStream(targetUri, "w");
                }
                if (output == null) {
                    throw new IllegalStateException("Could not open the destination file");
                }
            }

            output.write(bytes);
            output.flush();
            output.close();
            output = null;

            JSObject response = new JSObject();
            response.put("success", true);
            response.put("uri", targetUri.toString());
            response.put("filename", filename);
            call.resolve(response);
        } catch (SecurityException e) {
            call.reject("Folder permission was revoked. Please select the folder again.", "PERMISSION_DENIED");
        } catch (Exception e) {
            call.reject("Unable to save file: " + e.getMessage());
        } finally {
            if (output != null) {
                try {
                    output.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    @PluginMethod
    public void clearSelectedDirectory(PluginCall call) {
        String saved = getSavedTreeUri();
        if (saved != null && !saved.isEmpty()) {
            try {
                getContext().getContentResolver().releasePersistableUriPermission(
                        Uri.parse(saved),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {
            }
        }
        getContext().getSharedPreferences(PREFS, 0).edit().remove(KEY_TREE_URI).apply();
        call.resolve();
    }

    private String getSavedTreeUri() {
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS, 0);
        return prefs.getString(KEY_TREE_URI, null);
    }

    private boolean hasPersistedWritePermission(Uri treeUri) {
        try {
            List<UriPermission> permissions = getContext().getContentResolver().getPersistedUriPermissions();
            String target = treeUri.toString();
            for (UriPermission perm : permissions) {
                if (perm.getUri().toString().equals(target) && perm.isWritePermission()) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private Uri findChildDocument(ContentResolver resolver, Uri treeUri, String parentDocId, String displayName) {
        Cursor children = null;
        try {
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId);
            children = resolver.query(
                    childrenUri,
                    new String[]{
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME
                    },
                    null, null, null);
            if (children != null) {
                while (children.moveToNext()) {
                    if (displayName.equals(children.getString(1))) {
                        return DocumentsContract.buildDocumentUriUsingTree(treeUri, children.getString(0));
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (children != null) children.close();
        }
        return null;
    }

    private String queryDisplayName(Uri uri) {
        Cursor cursor = null;
        try {
            String documentId = DocumentsContract.getTreeDocumentId(uri);
            Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(uri, documentId);
            cursor = getContext().getContentResolver().query(
                    documentUri,
                    new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},
                    null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.trim().isEmpty()) return name;
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        String segment = uri.getLastPathSegment();
        return segment == null ? "Selected Folder" : segment;
    }
}
