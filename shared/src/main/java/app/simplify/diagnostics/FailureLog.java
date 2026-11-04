package app.simplify.diagnostics;

import android.content.Context;
import java.io.File;
import org.json.JSONObject;

/** Process-local facade. Every product APK owns its own private journal. */
public final class FailureLog {
    private static volatile FailureJournal journal;private static boolean handlerInstalled;
    public static synchronized void install(Context context){
        if(journal==null){journal=new FailureJournal(new File(context.getApplicationContext().getNoBackupFilesDir(),"failures-v1.json"));scanExits(context);}
        if(!handlerInstalled){Thread.UncaughtExceptionHandler prior=Thread.getDefaultUncaughtExceptionHandler();Thread.setDefaultUncaughtExceptionHandler(uncaughtHandler(prior));handlerInstalled=true;}
    }
    public static Thread.UncaughtExceptionHandler uncaughtHandler(Thread.UncaughtExceptionHandler prior){return (thread,failure)->{try{capture("runtime","uncaught",failure);}finally{if(prior!=null)prior.uncaughtException(thread,failure);}};}
    private static void scanExits(Context context){try{
        var checkpoint=context.getSharedPreferences("diagnostic_exit_checkpoint",0);long seen=checkpoint.getLong("at",0),latest=seen;
        var manager=context.getSystemService(android.app.ActivityManager.class);
        for(var exit:manager.getHistoricalProcessExitReasons(context.getPackageName(),0,10)){
            latest=Math.max(latest,exit.getTimestamp());if(exit.getTimestamp()<=seen)continue;int reason=exit.getReason();
            if(java.util.Set.of(android.app.ApplicationExitInfo.REASON_CRASH,android.app.ApplicationExitInfo.REASON_CRASH_NATIVE,android.app.ApplicationExitInfo.REASON_ANR,android.app.ApplicationExitInfo.REASON_LOW_MEMORY,android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE,android.app.ApplicationExitInfo.REASON_DEPENDENCY_DIED).contains(reason))signal("runtime","previous_exit","reason_"+reason,null,"");
        }
        if(!checkpoint.edit().putLong("at",latest).commit())signal("runtime","exit_checkpoint","save_failed",null,"");
    }catch(Exception unavailable){capture("runtime","exit_history",unavailable);}}
    public static String capture(String component,String operation,Throwable failure){return signal(component,operation,"exception",failure,"");}
    public static String signal(String component,String operation,String code,Throwable failure,String correlation){
        try{FailureJournal current=journal;if(current!=null)return current.record(component,operation,code,failure,correlation);android.util.Log.e("SimplifyFailure","diagnostics.not_initialized");}
        catch(Throwable loggingFailure){/* Logging must not replace the original result/crash. */}return "";
    }
    public static JSONObject read(Context context){install(context);return journal.read();}
    public static boolean clear(Context context){install(context);return journal.clear();}
}
