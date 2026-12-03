package app.msgramm.mod;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

/**
 * Ghost mode of Msgramm.
 * Everything is decided in ONE place: ConnectionsManager asks shouldDrop(request) before a request
 * goes to the server. A dropped request is simply never sent, so the other side sees nothing.
 */
public class Ghost {

    public static final String KEY_ENABLED = "ghost_enabled";
    public static final String KEY_NO_READ = "ghost_no_read";
    public static final String KEY_NO_TYPING = "ghost_no_typing";
    public static final String KEY_NO_ONLINE = "ghost_no_online";
    public static final String KEY_NO_LISTEN = "ghost_no_listen";
    public static final String KEY_NO_STORY = "ghost_no_story";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("msgramm_ghost", Context.MODE_PRIVATE);
    }

    public static boolean get(String key, boolean def) {
        try {
            return prefs().getBoolean(key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    public static void set(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
    }

    public static int getInt(String key, int def) {
        try {
            return prefs().getInt(key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    public static void setInt(String key, int value) {
        prefs().edit().putInt(key, value).apply();
    }

    public static boolean isEnabled() {
        return get(KEY_ENABLED, false);
    }

    private static boolean on(String key) {
        return isEnabled() && get(key, true);
    }

    /** true = do not send this request to the server. */
    public static boolean shouldDrop(TLObject req) {
        if (req == null || ApplicationLoader.applicationContext == null) {
            return false;
        }
        try {
            if (!isEnabled()) {
                return false;
            }
            // read receipts ("two ticks" for the other side)
            if (req instanceof TLRPC.TL_messages_readHistory
                    || req instanceof TLRPC.TL_channels_readHistory
                    || req instanceof TLRPC.TL_messages_readEncryptedHistory
                    || req instanceof TLRPC.TL_messages_readDiscussion) {
                return on(KEY_NO_READ);
            }
            // "typing..." and similar actions
            if (req instanceof TLRPC.TL_messages_setTyping
                    || req instanceof TLRPC.TL_messages_setEncryptedTyping) {
                return on(KEY_NO_TYPING);
            }
            // "online" status (only the "I am online" signal is dropped)
            if (req instanceof TL_account.updateStatus) {
                return on(KEY_NO_ONLINE) && !((TL_account.updateStatus) req).offline;
            }
            // voice messages / video circles listened, other content opened
            if (req instanceof TLRPC.TL_messages_readMessageContents
                    || req instanceof TLRPC.TL_channels_readMessageContents) {
                return on(KEY_NO_LISTEN);
            }
            // stories views
            if (req instanceof TL_stories.TL_stories_readStories
                    || req instanceof TL_stories.TL_stories_incrementStoryViews) {
                return on(KEY_NO_STORY);
            }
        } catch (Throwable ignore) {
        }
        return false;
    }
}
