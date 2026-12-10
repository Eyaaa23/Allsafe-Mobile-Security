package infosecadventures.allsafe.challenges;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import infosecadventures.allsafe.R;

/**
 * An app-private receiver. Notes are stored locally, never sent over a network
 * and never written to Logcat or included in the notification.
 */
public class NoteReceiver extends BroadcastReceiver {

    public static final String ACTION_PROCESS_NOTE = "infosecadventures.allsafe.action.PROCESS_NOTE";
    public static final String EXTRA_NOTE = "note";
    private static final String NOTES_FILE = "allsafe-notes.txt";
    private static final String CHANNEL_ID = "ALLSAFE_PRIVATE_NOTES";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_PROCESS_NOTE.equals(intent.getAction())) {
            return;
        }
        String note = intent.getStringExtra(EXTRA_NOTE);
        if (note == null || note.trim().isEmpty() || note.length() > 4000) {
            return;
        }

        // Delimit individual notes without allowing a note to forge more rows.
        String singleLine = note.replace('\r', ' ').replace('\n', ' ');
        try (FileOutputStream file = context.openFileOutput(NOTES_FILE, Context.MODE_APPEND)) {
            file.write((singleLine + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.e("ALLSAFE", "Could not save note in private storage.");
            return;
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "Allsafe private notes", NotificationManager.IMPORTANCE_DEFAULT));
        }

        NotificationManagerCompat notifications = NotificationManagerCompat.from(context);
        if (!notifications.areNotificationsEnabled()) {
            return;
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle("Allsafe")
                .setContentText("Note saved privately.")
                .setAutoCancel(true);

        try {
            notifications.notify(1, builder.build());
        } catch (SecurityException ignored) {
            // Android 13+ notification permission may be denied. The note is already saved.
        }
    }
}
