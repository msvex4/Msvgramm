package app.msgramm.mod;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.Utilities;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.HashSet;
import java.util.List;

/**
 * Keeps messages that the other person deleted.
 * When the server says "message deleted", MessagesController asks intercept(): we remember the id as
 * deleted and the message is NOT removed from the database, so it stays in the chat.
 * The chat cell asks isDeleted() and writes "удалено" next to the time.
 */
public class AntiDelete {

    public static final String KEY_KEEP_DELETED = "keep_deleted";

    private static final HashSet<String> deleted = new HashSet<>();
    private static boolean loaded = false;
    private static boolean saveScheduled = false;

    private static File file() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "msgramm_deleted.txt");
    }

    private static String key(int account, long channelId, int id) {
        return account + ":" + channelId + ":" + id;
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            File f = file();
            if (!f.exists()) {
                return;
            }
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isEmpty()) {
                    deleted.add(line);
                }
            }
            r.close();
        } catch (Throwable ignore) {
        }
    }

    private static void scheduleSave() {
        synchronized (deleted) {
            if (saveScheduled) {
                return;
            }
            saveScheduled = true;
        }
        Utilities.globalQueue.postRunnable(() -> {
            StringBuilder sb = new StringBuilder();
            synchronized (deleted) {
                saveScheduled = false;
                for (String s : deleted) {
                    sb.append(s).append('\n');
                }
            }
            try {
                FileWriter w = new FileWriter(file(), false);
                w.write(sb.toString());
                w.close();
            } catch (Throwable ignore) {
            }
        }, 1500);
    }

    public static boolean isEnabled() {
        return ApplicationLoader.applicationContext != null && Ghost.get(KEY_KEEP_DELETED, true);
    }

    /**
     * @param channelId channel id for channels / supergroups, 0 for private chats and small groups
     * @return true = the deletion is swallowed (messages stay), false = let Telegram delete as usual
     */
    public static boolean intercept(int account, long channelId, List<Integer> ids) {
        try {
            if (!isEnabled() || ids == null || ids.isEmpty()) {
                return false;
            }
            load();
            synchronized (deleted) {
                for (int i = 0; i < ids.size(); i++) {
                    deleted.add(key(account, channelId, ids.get(i)));
                }
            }
            scheduleSave();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isDeleted(int account, MessageObject message) {
        try {
            if (message == null || message.messageOwner == null || !isEnabled()) {
                return false;
            }
            load();
            synchronized (deleted) {
                if (deleted.isEmpty()) {
                    return false;
                }
                return deleted.contains(key(account, message.getChannelId(), message.getId()));
            }
        } catch (Throwable t) {
            return false;
        }
    }
}
