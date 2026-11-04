package app.simplify.savour;

import android.content.*;
import android.net.Uri;
import java.net.URI;
import java.util.Locale;

/** Open saved official restaurant/dish links. Never claims to have built a cart or paid. */
public final class OrderingLinks {
    public static void validate(String text,String platform) {
        if(text.isBlank()) return;
        try { URI uri=new URI(text); String host=uri.getHost(); if(!uri.getScheme().equalsIgnoreCase("https")||host==null||uri.getUserInfo()!=null||uri.getPort()!=-1&&uri.getPort()!=443||text.length()>2000) throw new Exception(); host=host.toLowerCase(Locale.ROOT); String domain=platform.equals("swiggy")?"swiggy.com":"zomato.com"; if(!host.equals(domain)&&!host.endsWith("."+domain)) throw new Exception(); }
        catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("OrderingLinks","catch_1",e); throw new IllegalArgumentException("Use a full https://"+platform+".com restaurant or dish link."); }
    }
    public static void open(Context context,String text,String platform) {
        validate(text,platform); if(text.isBlank()) throw new IllegalArgumentException("Add a restaurant or dish link first.");
        context.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(text)).addCategory(Intent.CATEGORY_BROWSABLE));
    }
}
