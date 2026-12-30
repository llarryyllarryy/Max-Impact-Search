package com.larry.maximpactsearch;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;

/**
 * Makes <input type="file"> work inside the WebView (needed for the 📎 button of the Eco Friendly AI).
 * Without a WebChromeClient that implements onShowFileChooser(), tapping the button does nothing.
 *
 * No extra permissions are needed: the system file picker (Intent.ACTION_GET_CONTENT) hands the app
 * only the one file the user picks.
 *
 * Use in MainActivity:
 *
 *   private FileChooserClient chooser;
 *
 *   // in onCreate, after the WebView settings:
 *   chooser = new FileChooserClient(this);
 *   webView.setWebChromeClient(chooser);
 *
 *   // in MainActivity (new method):
 *   @Override
 *   protected void onActivityResult(int requestCode, int resultCode, Intent data) {
 *       if (chooser != null && chooser.handleResult(requestCode, resultCode, data)) return;
 *       super.onActivityResult(requestCode, resultCode, data);
 *   }
 *
 * If you already have your own WebChromeClient (e.g. for the microphone / voice search), extend this
 * class instead of WebChromeClient and keep your other overrides (call super for the ones you don't change).
 */
public class FileChooserClient extends WebChromeClient {
    private static final int REQUEST_FILE = 4711;

    private final Activity activity;
    private ValueCallback<Uri[]> pending;

    public FileChooserClient(Activity activity) {
        this.activity = activity;
    }

    @Override
    public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
        // an earlier chooser that was never answered must be completed, or the page's input stays dead
        if (pending != null) pending.onReceiveValue(null);
        pending = callback;

        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        // the page's accept="image/*,application/pdf,text/*,..." list, so the picker only shows those
        String[] types = params.getAcceptTypes();
        java.util.ArrayList<String> mimes = new java.util.ArrayList<>();
        for (String t : types) {
            // WebView passes extensions like ".txt" too; the picker only understands MIME types
            if (t != null && t.contains("/")) mimes.add(t);
        }
        if (!mimes.isEmpty()) intent.putExtra(Intent.EXTRA_MIME_TYPES, mimes.toArray(new String[0]));
        try {
            activity.startActivityForResult(Intent.createChooser(intent, "Choose a file"), REQUEST_FILE);
        } catch (Exception e) {
            pending = null;
            callback.onReceiveValue(null);
            return false;
        }
        return true;
    }

    /** Call from Activity.onActivityResult. Returns true if the result was for the file picker. */
    public boolean handleResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_FILE) return false;
        if (pending != null) {
            Uri[] result = (resultCode == Activity.RESULT_OK && data != null && data.getData() != null)
                    ? new Uri[]{data.getData()} : null;
            pending.onReceiveValue(result);   // null = user cancelled; the page just stays as it was
            pending = null;
        }
        return true;
    }
}
