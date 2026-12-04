package app.msgramm.mod;

import android.net.Uri;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

/**
 * msvgram JavaScript plugins. A plugin is a single .js file kept in files/msv_plugins.
 * Scripts run in Rhino (interpreted mode) and get a global object "msv":
 *   msv.toast(text)   - shows a short message
 *   msv.log(text)     - writes to the app log
 *   msv.version       - mod version string
 * A plugin may define onStart() which is called when the app starts.
 */
public class Plugins {

    public static final String VERSION = "Альфа 3.1";

    public static class Item {
        public String file;
        public boolean enabled;
        public String name() {
            return file.endsWith(".js") ? file.substring(0, file.length() - 3) : file;
        }
    }

    public static class Api {
        public String version = VERSION;

        public void toast(final String text) {
            AndroidUtilities.runOnUIThread(() -> android.widget.Toast.makeText(ApplicationLoader.applicationContext, text, android.widget.Toast.LENGTH_LONG).show());
        }

        public void log(String text) {
            FileLog.d("msv-plugin: " + text);
        }
    }

    private static File dir() {
        File d = new File(ApplicationLoader.applicationContext.getFilesDir(), "msv_plugins");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static ArrayList<Item> list() {
        ArrayList<Item> out = new ArrayList<>();
        File[] files = dir().listFiles();
        if (files == null) {
            return out;
        }
        Arrays.sort(files);
        for (File f : files) {
            if (f.getName().endsWith(".js")) {
                Item it = new Item();
                it.file = f.getName();
                it.enabled = Ghost.get("plugin_on_" + it.file, true);
                out.add(it);
            }
        }
        return out;
    }

    public static void setEnabled(Item it, boolean on) {
        it.enabled = on;
        Ghost.set("plugin_on_" + it.file, on);
    }

    /** Copies a picked file into the plugin folder. Returns the saved name or null. */
    public static String install(Uri uri, String suggestedName) {
        try {
            String name = suggestedName == null ? "plugin.js" : suggestedName.replaceAll("[^A-Za-z0-9._-]", "_");
            if (!name.endsWith(".js")) {
                name = name + ".js";
            }
            InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri);
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
                if (bos.size() > 1024 * 1024) {
                    in.close();
                    return null;
                }
            }
            in.close();
            FileOutputStream out = new FileOutputStream(new File(dir(), name));
            out.write(bos.toByteArray());
            out.close();
            return name;
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    public static void delete(Item it) {
        new File(dir(), it.file).delete();
    }

    /** Runs one plugin. Returns null on success or an error text. */
    public static String run(Item it) {
        org.mozilla.javascript.Context cx = org.mozilla.javascript.Context.enter();
        try {
            cx.setOptimizationLevel(-1);
            Scriptable scope = cx.initStandardObjects();
            Object api = org.mozilla.javascript.Context.javaToJS(new Api(), scope);
            ScriptableObject.putProperty(scope, "msv", api);
            File f = new File(dir(), it.file);
            byte[] data = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int off = 0;
            while (off < data.length) {
                int r = in.read(data, off, data.length - off);
                if (r < 0) {
                    break;
                }
                off += r;
            }
            in.close();
            cx.evaluateString(scope, new String(data, "UTF-8"), it.file, 1, null);
            Object start = scope.get("onStart", scope);
            if (start instanceof Function) {
                ((Function) start).call(cx, scope, scope, new Object[0]);
            }
            return null;
        } catch (Throwable t) {
            FileLog.e(t);
            return String.valueOf(t.getMessage());
        } finally {
            org.mozilla.javascript.Context.exit();
        }
    }

    private static boolean started;

    /** Called once when the app starts: runs all enabled plugins in the background. */
    public static void startAll() {
        if (started) {
            return;
        }
        started = true;
        new Thread(() -> {
            for (Item it : list()) {
                if (it.enabled) {
                    run(it);
                }
            }
        }, "msv-plugins").start();
    }
}
