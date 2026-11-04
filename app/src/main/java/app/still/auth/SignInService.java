package app.still.auth;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.IBinder;
import app.still.R;
import java.util.concurrent.*;

/** User-started account synchronization keeps the local callback alive while the browser is open. */
public final class SignInService extends Service {
    public static final String READY="app.still.AUTH_READY",STOP="app.still.AUTH_STOP";
    private final ExecutorService worker=app.simplify.diagnostics.DiagnosticExecutors.single("SignInService");
    private volatile OAuthAttempt attempt; private boolean running;
    public IBinder onBind(Intent i) { return null; }
    public int onStartCommand(Intent intent,int flags,int startId) {
        if(intent!=null&&STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if(running) return START_NOT_STICKY; running=true;
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("account_sync","Account connection",NotificationManager.IMPORTANCE_LOW));
        PendingIntent cancel=PendingIntent.getService(this,0,new Intent(this,SignInService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        Notification notification=new Notification.Builder(this,"account_sync").setSmallIcon(R.drawable.ic_notification).setContentTitle("Connecting Simplify to ChatGPT").setContentText("Complete sign-in in your browser. Your reminders keep working.").setOngoing(true).addAction(new Notification.Action.Builder(null,"Cancel",cancel).build()).build();
        startForeground(1002,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        boolean newAccount=intent!=null&&intent.getBooleanExtra("new_account",false);
        worker.submit(()->{
            try {
                ChatGptAccount account=ChatGptAccount.get(this); String client=account.clientForSignIn(newAccount); attempt=new OAuthAttempt();
                String url=attempt.authorizationUrl(client,account.hostId());
                sendBroadcast(new Intent(READY).setPackage(getPackageName()).putExtra("url",url));
                var callback=attempt.await(); if(Thread.currentThread().isInterrupted()) return;
                account.completeSignIn(attempt,client,callback);
                getSharedPreferences("agent_ui",MODE_PRIVATE).edit().putString("auth_result","Connected. Your ChatGPT plan can now power Simplify.").apply();
            } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("SignInService","catch_1",e);
                getSharedPreferences("agent_ui",MODE_PRIVATE).edit().putString("auth_result",e instanceof SecurityException?e.getMessage():"Could not finish sign-in. Return to Simplify and try again.").apply();
            } finally { if(attempt!=null) attempt.close(); stopSelf(); }
        });
        return START_NOT_STICKY;
    }
    public void onDestroy() { if(attempt!=null) attempt.close(); worker.shutdownNow(); stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy(); }
}
