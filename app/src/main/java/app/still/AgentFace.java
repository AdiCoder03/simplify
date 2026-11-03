package app.still;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Friendly original avatar; decorative only, never a representation of sensed emotion. */
final class AgentFace extends View{
 private final Paint p=new Paint(3);private final String kind;
 AgentFace(Context c,String kind){super(c);this.kind=kind;setContentDescription("Your agent’s friendly face");}
 @Override protected void onDraw(Canvas c){super.onDraw(c);ThemePalette t=Themes.current(getContext());c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=Math.min(getWidth(),getHeight())/180f;c.scale(scale,scale);p.setColor(t.tint);p.setStyle(Paint.Style.FILL);c.drawCircle(0,0,71,p);p.setColor(t.accent);if(kind.equals("star")){Path star=new Path();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float r=i%2==0?66:49;float x=(float)Math.cos(a)*r,y=(float)Math.sin(a)*r;if(i==0)star.moveTo(x,y);else star.lineTo(x,y);}star.close();c.drawPath(star,p);}else{c.drawCircle(0,0,56,p);if(kind.equals("orbit")){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawOval(-78,-27,78,27,p);p.setStyle(Paint.Style.FILL);}}p.setColor(t.onAccent);c.drawCircle(-18,-7,3.5f,p);c.drawCircle(18,-7,3.5f,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setStrokeCap(Paint.Cap.ROUND);c.drawArc(-16,0,16,20,15,150,false,p);c.restore();}
}
