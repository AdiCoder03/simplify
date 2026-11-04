package app.still;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.animation.DecelerateInterpolator;
import android.view.*;
import android.widget.*;

final class Ui {
    static ThemePalette colors(android.content.Context context) { return Themes.current(context); }
    static int dp(Activity a,int n) { return Math.round(n*a.getResources().getDisplayMetrics().density); }
    static LinearLayout column(Activity a) { LinearLayout l=new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); return l; }
    static TextView text(Activity a,String s,int size,int color) { TextView t=new TextView(a); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setIncludeFontPadding(false); t.setLineSpacing(dp(a,3),1); t.setPadding(0,dp(a,5),0,dp(a,5)); return t; }
    static TextView title(Activity a,String s,int size,int color) { TextView t=text(a,s,size,color); t.setTypeface(Typeface.create(colors(a).id.equals("harry_potter")?"serif":"sans-serif-medium",0)); t.setLetterSpacing(-0.025f); return t; }
    static GradientDrawable shape(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d; }
    static Drawable surface(Activity a,int color,int radius,boolean stroke) {
        GradientDrawable d=shape(color,dp(a,radius)); if(stroke) d.setStroke(dp(a,1),colors(a).line);
        return new RippleDrawable(ColorStateList.valueOf((colors(a).accent & 0x00ffffff)|0x22000000),d,shape(Color.WHITE,dp(a,radius)));
    }
    static Button button(Activity a,String title,Runnable action) { return action(a,title,action,true); }
    static Button secondary(Activity a,String title,Runnable action) { return action(a,title,action,false); }
    private static Button action(Activity a,String title,Runnable action,boolean primary) {
        Button b=new Button(a); b.setText(title); b.setAllCaps(false); b.setTextSize(15); b.setTypeface(Typeface.create("sans-serif-medium",0)); b.setTextColor(primary?colors(a).onAccent:colors(a).accentText);
        b.setMinHeight(dp(a,54)); b.setMinimumHeight(dp(a,54)); b.setPadding(dp(a,16),dp(a,10),dp(a,16),dp(a,10)); b.setStateListAnimator(null);
        b.setBackground(surface(a,primary?colors(a).accent:colors(a).tint,18,false));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(a,5),0,dp(a,5)); b.setLayoutParams(lp);
        b.setOnClickListener(v->action.run()); return b;
    }
    static View space(Activity a,int height) { View v=new View(a); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(a,height))); return v; }
    static LinearLayout row(Activity a) { LinearLayout l=new LinearLayout(a); l.setBaselineAligned(false); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    static View icon(Activity a,String kind,int color,Runnable action) {
        View v=new View(a) {
            final Paint p=new Paint(3);
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas); canvas.save(); canvas.translate(getWidth()/2f,getHeight()/2f); float scale=dp(a,22)/24f; canvas.scale(scale,scale);
                p.setColor(color); p.setStrokeWidth(1.7f); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
                if(kind.equals("plus")) { canvas.drawLine(-6,0,6,0,p); canvas.drawLine(0,-6,0,6,p); }
                else if(kind.equals("check")) { canvas.drawCircle(0,0,9,p); Path path=new Path(); path.moveTo(-4,0); path.lineTo(-1,3); path.lineTo(5,-4); canvas.drawPath(path,p); }
                else if(kind.equals("circle")) canvas.drawCircle(0,0,9,p);
                else if(kind.equals("clock")) { canvas.drawCircle(0,0,9,p); canvas.drawLine(0,0,0,-5,p); canvas.drawLine(0,0,4,2,p); }
                else if(kind.equals("more")) { p.setStyle(Paint.Style.FILL); for(int y=-6;y<=6;y+=6) canvas.drawCircle(0,y,1.5f,p); }
                else if(kind.equals("close")) { canvas.drawLine(-5,-5,5,5,p); canvas.drawLine(-5,5,5,-5,p); }
                else if(kind.equals("settings")) { canvas.drawLine(-8,-5,8,-5,p); canvas.drawLine(-8,5,8,5,p); p.setStyle(Paint.Style.FILL); canvas.drawCircle(-3,-5,3,p); canvas.drawCircle(4,5,3,p); }
                else if(kind.equals("send")) { Path arrow=new Path(); arrow.moveTo(-7,-6); arrow.lineTo(8,0); arrow.lineTo(-7,6); arrow.lineTo(-4,0); arrow.close(); canvas.drawPath(arrow,p); canvas.drawLine(-4,0,7,0,p); }
                else if(kind.equals("voice")) { for(int x=-8;x<=8;x+=4){float h=x==0?9:Math.abs(x)==4?6:3;canvas.drawLine(x,-h,x,h,p);} }
                else if(kind.equals("mic")) { canvas.drawRoundRect(-3,-9,3,3,3,3,p); canvas.drawArc(-6,-4,6,6,0,180,false,p); canvas.drawLine(0,6,0,10,p); canvas.drawLine(-3,10,3,10,p); }
                else { canvas.drawArc(-9,-6,9,6,0,180,false,p); canvas.drawArc(-6,-9,6,3,0,180,false,p); }
                canvas.restore();
            }
        };
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(a,48),dp(a,48)));
        if(action!=null) { v.setBackground(surface(a,Color.TRANSPARENT,24,false)); v.setOnClickListener(w->action.run()); v.setFocusable(true); }
        else v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }
    static void appear(View v) {
        if(!android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        v.setAlpha(0); v.setTranslationY(12*v.getResources().getDisplayMetrics().density);
        v.animate().alpha(1).translationY(0).setDuration(200).setInterpolator(new DecelerateInterpolator()).start();
    }
    static void bars(Activity a) {
        ThemePalette p=colors(a); a.getWindow().setStatusBarColor(p.background); a.getWindow().setNavigationBarColor(p.background);
        a.getWindow().setBackgroundDrawable(new ColorDrawable(p.background));
        a.getWindow().setNavigationBarContrastEnforced(false);
        int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        a.getWindow().getDecorView().getWindowInsetsController().setSystemBarsAppearance(p.dark?0:mask,mask);
        a.getWindow().getDecorView().post(()->{ if(!a.isDestroyed()) a.getWindow().getDecorView().getWindowInsetsController().setSystemBarsAppearance(p.dark?0:mask,mask); });
    }
    static LinearLayout card(Activity a,LinearLayout parent) {
        LinearLayout c=column(a); int p=dp(a,18); c.setPadding(p,p,p,p); c.setBackground(surface(a,colors(a).card,24,true));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(a,6),0,dp(a,6)); parent.addView(c,lp); return c;
    }
    static LinearLayout screen(Activity a) {
        ScrollView scroll=new ScrollView(a); scroll.setFillViewport(true); scroll.setVerticalScrollBarEnabled(false); scroll.setBackgroundColor(colors(a).background);
        LinearLayout root=column(a); int p=dp(a,24); root.setPadding(p,p,p,p); scroll.addView(root); a.setContentView(scroll); bars(a);
        scroll.setOnApplyWindowInsetsListener((v,i)->{ root.setPadding(p,p+i.getInsets(WindowInsets.Type.systemBars()).top,p,p+i.getInsets(WindowInsets.Type.systemBars()).bottom); return i; }); return root;
    }
}
