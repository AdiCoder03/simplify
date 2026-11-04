package app.still.auth;

import javax.net.ssl.HttpsURLConnection;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** A small injectable transport. Credentials never follow redirects or go to arbitrary hosts. */
public interface HttpsTransport {
    Reply send(String method,String url,Map<String,String> headers,byte[] body) throws Exception;
    final class Reply implements AutoCloseable {
        public final int status; public final InputStream body; private final Runnable close;
        public Reply(int status,InputStream body,Runnable close) { this.status=status; this.body=body; this.close=close; }
        public String text() throws IOException { ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buffer=new byte[4096]; int n; while((n=body.read(buffer))!=-1) { if(out.size()+n>1_048_576) throw new IOException("Response too large"); out.write(buffer,0,n); } return out.toString(StandardCharsets.UTF_8.name()); }
        public void close() throws IOException { try { body.close(); } finally { close.run(); } }
    }
    static HttpsTransport system() {
        return (method,url,headers,body)->{
            URI uri=URI.create(url);
            if(!uri.getScheme().equals("https")||!Set.of("auth.openai.com","api.openai.com").contains(uri.getHost())||uri.getUserInfo()!=null||uri.getPort()!=-1) throw new IOException("Untrusted service address");
            HttpsURLConnection connection=(HttpsURLConnection)uri.toURL().openConnection();
            connection.setInstanceFollowRedirects(false); connection.setConnectTimeout(15000); connection.setReadTimeout(45000); connection.setRequestMethod(method);
            connection.setRequestProperty("Accept","application/json"); for(var entry:headers.entrySet()) connection.setRequestProperty(entry.getKey(),entry.getValue());
            try {
                if(body!=null) { connection.setDoOutput(true); connection.setFixedLengthStreamingMode(body.length); try(OutputStream out=connection.getOutputStream()) { out.write(body); } }
                int status=connection.getResponseCode(); InputStream input=status>=400?connection.getErrorStream():connection.getInputStream();
                return new Reply(status,input==null?new ByteArrayInputStream(new byte[0]):input,connection::disconnect);
            } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("HttpsTransport","catch_1",e); connection.disconnect(); throw e; }
        };
    }
    static String form(Map<String,String> values) {
        StringJoiner joiner=new StringJoiner("&"); for(var e:values.entrySet()) joiner.add(URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)); return joiner.toString();
    }
    static JSONObject json(HttpsTransport transport,String method,String url,Map<String,String> headers,String body) throws Exception {
        try(Reply response=transport.send(method,url,headers,body==null?null:body.getBytes(StandardCharsets.UTF_8))) {
            String text=response.text();
            if(response.status<200||response.status>=300) {
                String code=""; try { JSONObject error=new JSONObject(text); Object e=error.opt("error"); code=e instanceof JSONObject?((JSONObject)e).optString("code",""):error.optString("error",""); } catch(Exception ignored) {app.simplify.diagnostics.FailureLog.capture("HttpsTransport","catch_2",ignored);}
                throw new ServiceException(response.status,code);
            }
            return new JSONObject(text);
        }
    }
    final class ServiceException extends IOException {
        public final int status; public final String code;
        public ServiceException(int status,String code) { super(status==401?"Your ChatGPT connection needs a fresh sign-in.":status==429||code.startsWith("subscription_sharing_usage_")?"Your ChatGPT plan usage is currently unavailable. Review usage in ChatGPT settings.":"The AI service could not complete this request ("+status+")."); this.status=status; this.code=code; app.simplify.diagnostics.FailureLog.signal("ai_transport","response","http_"+status,this,""); }
    }
}
