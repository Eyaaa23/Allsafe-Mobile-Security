package infosecadventures.allsafe.challenges;

import android.Manifest;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.IBinder;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RecorderService extends Service implements MediaRecorder.OnInfoListener {
    private MediaRecorder mediaRecorder;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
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
            File directory = new File(getFilesDir(), "recordings");
            if (!directory.isDirectory() && !directory.mkdirs()) {
                throw new IOException("Private recording directory unavailable");
            }
            String date = new SimpleDateFormat("yyyyMMdd_HHmmssSSS", Locale.US)
                    .format(new Date());
            File output = new File(directory, "allsafe_rec_" + date + ".m4a");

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
            Toast.makeText(this, "Local audio recording started (10 seconds).",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("ALLSAFE", "Unable to start private recording.", e);
            releaseRecorder();
            stopSelf();
            Toast.makeText(this, "Audio recording unavailable.", Toast.LENGTH_SHORT).show();
        }
    }

    private void releaseRecorder() {
        MediaRecorder current = mediaRecorder;
        mediaRecorder = null;
        if (current == null) {
            return;
        }
        try {
            current.stop();
        } catch (RuntimeException ignored) {
            // Failed or unfinished recording; always release the microphone.
        }
        try {
            current.reset();
        } finally {
            current.release();
        }
    }

    @Override
    public void onInfo(MediaRecorder recorder, int what, int extra) {
        if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
            releaseRecorder();
            stopSelf();
            Toast.makeText(this, "Private audio recording finished.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroy() {
        releaseRecorder();
        super.onDestroy();
    }
}
