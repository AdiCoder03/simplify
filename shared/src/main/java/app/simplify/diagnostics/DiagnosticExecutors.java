package app.simplify.diagnostics;
import java.util.concurrent.*;
/** Executor.submit/scheduled tasks capture exceptions in Futures, bypassing uncaught handlers. */
public final class DiagnosticExecutors {
    private static void observe(String component,Runnable task,Throwable failure){
        if(failure==null&&task instanceof Future<?>){Future<?> result=(Future<?>)task;if(result.isDone()&&!result.isCancelled())try{result.get();}
            catch(CancellationException cancelled){/* diagnostics:expected explicit cancellation */}
            catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
            catch(ExecutionException failed){failure=failed.getCause()==null?failed:failed.getCause();}}
        if(failure!=null)FailureLog.signal(component,"async_task","future_failed",failure,"");
    }
    public static ExecutorService single(String component){return fixed(component,1);}
    public static ExecutorService fixed(String component,int count){return new ThreadPoolExecutor(count,count,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<>()){
        @Override protected void afterExecute(Runnable task,Throwable failure){try{super.afterExecute(task,failure);}finally{observe(component,task,failure);}}
    };}
    public static ScheduledExecutorService scheduled(String component){ScheduledThreadPoolExecutor pool=new ScheduledThreadPoolExecutor(1){
        @Override protected void afterExecute(Runnable task,Throwable failure){try{super.afterExecute(task,failure);}finally{observe(component,task,failure);}}
    };pool.setRemoveOnCancelPolicy(true);return pool;}
}
