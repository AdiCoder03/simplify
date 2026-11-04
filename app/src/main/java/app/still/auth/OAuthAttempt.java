package app.still.auth;

import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** Ephemeral PKCE attempt with a loopback-only callback. No embedded web view or client secret. */
public final class OAuthAttempt implements AutoCloseable {
    public final String state=random(),nonce=random(),verifier=random();
    public final String redirectUri;
    private final ServerSocket listener;
    private volatile boolean closed;
    public OAuthAttempt() throws IOException {
        listener=new ServerSocket(); listener.bind(new InetSocketAddress(InetAddress.getByAddress(new byte[]{127,0,0,1}),0)); listener.setSoTimeout(1000);
        redirectUri="http://127.0.0.1:"+listener.getLocalPort()+"/auth/callback";
    }
    public String authorizationUrl(String client,String host) throws Exception {
        Map<String,String> params=new LinkedHashMap<>(); params.put("client_id",client); if(client.equals("dynamic_agent_client")) params.put("agent_name_hint","Simplify");
        params.put("ext_agent_host_id",host); params.put("response_type","code"); params.put("redirect_uri",redirectUri);
        params.put("scope","openid profile email offline_access resource.invoke chatgpt.tokens.use.direct"); params.put("resource","https://api.openai.com/v1"); params.put("state",state); params.put("nonce",nonce); params.put("code_challenge_method","S256"); params.put("code_challenge",Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII))));
        return "https://auth.openai.com/api/accounts/authorize?"+HttpsTransport.form(params);
    }
    public Map<String,String> await() throws Exception {
        long deadline=System.currentTimeMillis()+300000;
        while(!closed&&System.currentTimeMillis()<deadline) {
            try(Socket socket=listener.accept()) {
                socket.setSoTimeout(3000); if(!socket.getInetAddress().isLoopbackAddress()) continue;
                String line=readLine(socket.getInputStream(),8192); String[] request=line.split(" ");
                String host=""; int headerBytes=0; boolean headersComplete=false;
                for(int i=0;i<40;i++) {
                    String header=readLine(socket.getInputStream(),4096); headerBytes+=header.length(); if(headerBytes>16384) throw new IOException("Callback headers too large");
                    if(header.isEmpty()) { headersComplete=true; break; }
                    if(header.toLowerCase(Locale.ROOT).startsWith("host:")) host=header.substring(5).trim();
                }
                if(!headersComplete||!host.equals("127.0.0.1:"+listener.getLocalPort())) { respond(socket,400,"Invalid callback host"); continue; }
                if(request.length!=3||!request[0].equals("GET")) { respond(socket,400,"Invalid request"); continue; }
                URI uri=new URI(request[1]);
                if(uri.isAbsolute()||!"/auth/callback".equals(uri.getPath())) { respond(socket,404,"Not found"); continue; }
                Map<String,String> values=parseQuery(uri.getRawQuery());
                if(!MessageDigest.isEqual(state.getBytes(StandardCharsets.UTF_8),values.getOrDefault("state","").getBytes(StandardCharsets.UTF_8))) { respond(socket,400,"This sign-in attempt does not match."); continue; }
                respond(socket,200,"<h2>Return to Simplify</h2><p>Your phone is finishing sign-in.</p><a href=\"simplify://auth/complete\">Open Simplify</a>");
                if(values.containsKey("error")) throw new IOException("Sign-in was not approved. Your existing connection is unchanged.");
                if(values.getOrDefault("code","").isBlank()) throw new IOException("No authorization code was returned.");
                return values;
            } catch(SocketTimeoutException ignored) {/* diagnostics:expected browser-callback polling timeout */}
        }
        throw new IOException(closed?"Sign-in cancelled.":"Sign-in timed out. Tap Continue with ChatGPT to try again.");
    }
    public static Map<String,String> parseQuery(String query) {
        Map<String,String> values=new HashMap<>(); if(query==null) return values;
        for(String part:query.split("&")) { String[] pair=part.split("=",2); String key=URLDecoder.decode(pair[0],StandardCharsets.UTF_8),value=pair.length==2?URLDecoder.decode(pair[1],StandardCharsets.UTF_8):""; if(values.putIfAbsent(key,value)!=null) throw new IllegalArgumentException("Duplicate OAuth parameter"); }
        return values;
    }
    private static String readLine(InputStream in,int max) throws IOException { ByteArrayOutputStream out=new ByteArrayOutputStream(); int b; while((b=in.read())!=-1&&b!='\n') { if(out.size()>=max) throw new IOException("Request line too long"); out.write(b); } return out.toString(StandardCharsets.US_ASCII.name()).trim(); }
    private static void respond(Socket socket,int status,String html) throws IOException { byte[] body=("<!doctype html><meta name=viewport content=\"width=device-width,initial-scale=1\"><title>Simplify</title>"+html).getBytes(StandardCharsets.UTF_8); OutputStream out=socket.getOutputStream(); out.write(("HTTP/1.1 "+status+" OK\r\nContent-Type: text/html; charset=utf-8\r\nCache-Control: no-store\r\nContent-Length: "+body.length+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII)); out.write(body); out.flush(); }
    private static String random() { byte[] value=new byte[32]; new SecureRandom().nextBytes(value); return Base64.getUrlEncoder().withoutPadding().encodeToString(value); }
    public void close() { closed=true; try { listener.close(); } catch(IOException ignored) {app.simplify.diagnostics.FailureLog.capture("OAuthAttempt","catch_2",ignored);} }
}
