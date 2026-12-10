package infosecadventures.allsafe.challenges;

import android.Manifest;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Environment;
import android.os.IBinder;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The service is non-exported. Recordings stay in the app-specific Music
 * directory, not public Downloads, and stop after ten seconds.
 */
public class RecorderService extends Service implements MediaRecorder.OnInfoListener {

    private MediaRecorder mediaRecorder;
    private boolean recording;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        if (mediaRecorder == null) {
            startRecording();
        }
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startRecording() {
        try {
            File directory = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
            if (directory == null) {
                directory = getFilesDir();
            }
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("Cannot prepare private recording directory");
            }
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmssSSS", Locale.US).format(new Date());
            File output = new File(directory, "allsafe_rec_" + stamp + ".m4a");

            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setAudioEncodingBitRate(64000);
            mediaRecorder.setAudioSamplingRate(16000);
            mediaRecorder.setMaxDuration(10000);
            mediaRecorder.setOnInfoListener(this);
            mediaRecorder.setOutputFile(output.getAbsolutePath());
            mediaRecorder.prepare();
            mediaRecorder.start();
            recording = true;
            Toast.makeText(this, "Recording started (10 seconds).", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("ALLSAFE", "Could not start private audio recording.");
            releaseRecorder();
            stopSelf();
        }
    }

    private void releaseRecorder() {
        MediaRecorder recorder = mediaRecorder;
        mediaRecorder = null;
        if (recorder == null) {
            return;
        }
        if (recording) {
            try {
                recorder.stop();
            } catch (RuntimeException ignored) {
                // A failed or interrupted recording can be too short to finalize.
            }
        }
        recording = false;
        recorder.reset();
        recorder.release();
    }

    @Override
    public void onInfo(MediaRecorder mr, int what, int extra) {
        if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED
                || what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        releaseRecorder();
        super.onDestroy();
    }
}
