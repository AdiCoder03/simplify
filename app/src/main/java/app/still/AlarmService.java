package app.still;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.os.*;
import java.util.List;

/** Audio runs independently of the screen; durable ringing state survives process recreation. */
public final class AlarmService extends Service {
    private MediaPlayer player;
    private Vibrator vibrator;
    private PowerManager.WakeLock wake;
    private AudioFocusRequest focus;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable renew=new Runnable() { public void run() { if(wake!=null) wake.acquire(10*60_000L); handler.postDelayed(this,9*60_000L); } };
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onCreate() {
        super.onCreate(); AlarmEngine.channels(this);
        wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Simplify:activeAlarm");
        wake.setReferenceCounted(false); renew.run();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        List<Task> tasks=AlarmEngine.ringing(this);
        if(tasks.isEmpty()) { stopSelf(); return START_NOT_STICKY; }
        Task task=tasks.get(0);
        Intent screen=new Intent(this,AlarmActivity.class).putExtra("id",task.id);
        PendingIntent content=PendingIntent.getActivity(this,task.id,screen,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,AlarmEngine.CHANNEL)
            .setSmallIcon(app.still.R.drawable.ic_notification).setContentTitle(task.title)
            .setContentText(tasks.size()>1?tasks.size()+" reminders need your attention":"Mark done or snooze for "+app.still.agent.AndroidAgentRepository.snoozeMinutes(this)+" minutes")
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(content)
            .addAction(new Notification.Action.Builder(null,"Done",AlarmEngine.pending(this,task.id,AlarmEngine.DONE)).build())
            .addAction(new Notification.Action.Builder(null,"Snooze "+app.still.agent.AndroidAgentRepository.snoozeMinutes(this)+" min",AlarmEngine.pending(this,task.id,AlarmEngine.SNOOZE)).build());
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT<34||nm.canUseFullScreenIntent()) b.setFullScreenIntent(content,true);
        startForeground(1001,b.build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        // Let Android publish the foreground-service state before requesting audio focus.
        handler.postDelayed(this::startAudio,250); return START_STICKY;
    }
    private void startAudio() {
        if(player!=null) return;
        AudioManager audio=getSystemService(AudioManager.class);
        int percent=getSharedPreferences("settings",MODE_PRIVATE).getInt("volume",70);
        int wanted=Math.max(1,Math.round(audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)*percent/100f));
        try { audio.setStreamVolume(AudioManager.STREAM_ALARM,wanted,0); } catch(SecurityException ignored) {app.simplify.diagnostics.FailureLog.capture("AlarmService","catch_1",ignored);}
        AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        if(focus==null) focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).setOnAudioFocusChangeListener(change->{
            if(player==null) return;
            if(change==AudioManager.AUDIOFOCUS_GAIN) { if(!player.isPlaying()) player.start(); }
            else if(player.isPlaying()) player.pause();
        }).build();
        if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            getSharedPreferences("settings",MODE_PRIVATE).edit().putString("audio_error","Waiting for alarm audio access. Check notifications and test audio before relying on reminders.").apply();
            handler.postDelayed(this::startAudio,1000); return;
        }
        try {
            player=new MediaPlayer(); player.setAudioAttributes(attributes);
            android.content.res.AssetFileDescriptor fd=getResources().openRawResourceFd(R.raw.alarm);
            player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength()); fd.close();
            player.setLooping(true); player.prepare(); player.start();
            getSharedPreferences("settings",MODE_PRIVATE).edit().remove("audio_error").apply();
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AlarmService","catch_2",e);
            if(player!=null) player.release(); player=null;
            getSharedPreferences("settings",MODE_PRIVATE).edit().putString("audio_error","Alarm audio failed. Test your alarm settings before relying on reminders.").apply();
        }
        if(getSharedPreferences("settings",MODE_PRIVATE).getBoolean("vibrate",true)) {
            vibrator=getSystemService(VibratorManager.class).getDefaultVibrator();
            vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,400,300,400,3500},0),attributes);
        }
    }
    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if(player!=null) { player.release(); player=null; }
        if(vibrator!=null) vibrator.cancel();
        if(focus!=null) getSystemService(AudioManager.class).abandonAudioFocusRequest(focus);
        if(wake!=null&&wake.isHeld()) wake.release();
        stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy();
    }
}
