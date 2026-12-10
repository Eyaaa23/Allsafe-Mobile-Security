package infosecadventures.allsafe.challenges;

import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

public class NoteReceiver extends BroadcastReceiver {

    public static final String ACTION_PROCESS_NOTE = "infosecadventures.allsafe.action.PROCESS_NOTE";
    public static final String EXTRA_NOTE = "note";
    public static final int MAX_NOTE_LENGTH = 2048;
    private static final Uri NOTES_URI =
            Uri.parse("content://infosecadventures.allsafe.dataprovider/note");

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_PROCESS_NOTE.equals(intent.getAction())) {
            return;
        }

        String note = intent.getStringExtra(EXTRA_NOTE);
        if (note == null || note.trim().isEmpty() || note.length() > MAX_NOTE_LENGTH) {
            return;
        }

        // Save through Allsafe's already-private provider. No caller-controlled
        // destination, hardcoded API token, cleartext HTTP or note-bearing logs.
        ContentValues values = new ContentValues();
        values.put("user", "local");
        values.put("note", note);
        try {
            Uri saved = context.getContentResolver().insert(NOTES_URI, values);
            if (saved == null || ContentUris.parseId(saved) <= 0) {
                Log.w("ALLSAFE", "Local note could not be saved.");
            }
        } catch (RuntimeException e) {
            Log.e("ALLSAFE", "Local note storage failed.", e);
        }
    }
}
