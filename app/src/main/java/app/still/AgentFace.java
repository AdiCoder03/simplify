package app.still;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Original vector portrait: curly hair, owl-style glasses and a gentle expression. */
final class AgentFace extends View{
 private final Paint p=new Paint(3);private final String kind;
 AgentFace(Context c,String kind){super(c);this.kind=kind;setContentDescription("Your agent’s friendly face");}
 private void fill(Canvas c,int color,float x,float y,float r){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(x,y,r,p);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);ThemePalette t=Themes.current(getContext());c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=Math.min(getWidth(),getHeight())/190f;c.scale(scale,scale);fill(c,t.tint,0,0,86);int hair=0xff352726,light=0xff5B3F37,skin=0xffD8A184;fill(c,hair,0,-13,64);for(int i=0;i<18;i++){double a=Math.PI*2*i/18;float x=(float)Math.cos(a)*57,y=-15+(float)Math.sin(a)*56;fill(c,i%3==0?light:hair,x,y,13);}
 p.setStyle(Paint.Style.FILL);p.setColor(t.accent);Path shoulders=new Path();shoulders.moveTo(-67,80);shoulders.cubicTo(-60,39,-32,34,0,35);shoulders.cubicTo(32,34,60,39,67,80);shoulders.close();c.drawPath(shoulders,p);p.setColor(skin);c.drawRoundRect(-13,29,13,56,9,9,p);fill(c,skin,0,-5,44);fill(c,skin,-43,2,8);fill(c,skin,43,2,8);
 p.setColor(hair);Path fringe=new Path();fringe.moveTo(-43,-14);fringe.cubicTo(-47,-64,32,-65,43,-19);fringe.cubicTo(18,-24,8,-36,-2,-31);fringe.cubicTo(-22,-11,-25,-19,-43,-14);fringe.close();c.drawPath(fringe,p);for(int i=0;i<8;i++)fill(c,i%2==0?light:hair,-38+i*11,-39-(float)Math.sin(i)*7,10);
 p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.1f);p.setColor(0xff4A3434);c.drawRoundRect(-40,-16,-3,12,13,13,p);c.drawRoundRect(3,-16,40,12,13,13,p);c.drawArc(-7,-7,7,3,190,160,false,p);c.drawLine(-40,-10,-47,-17,p);c.drawLine(40,-10,47,-17,p);
 p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(2.2f);p.setColor(0xff44302D);c.drawArc(-31,-13,-13,-8,205,125,false,p);c.drawArc(13,-13,31,-8,210,125,false,p);p.setStyle(Paint.Style.FILL);p.setColor(0xffFFF8EF);c.drawOval(-30,-5,-14,5,p);c.drawOval(14,-5,30,5,p);fill(c,0xff654A38,-22,0,4.4f);fill(c,0xff654A38,22,0,4.4f);fill(c,0xff302B2A,-22,0,2.4f);fill(c,0xff302B2A,22,0,2.4f);fill(c,0xffFFFFFF,-23.2f,-1.5f,1.2f);fill(c,0xffFFFFFF,20.8f,-1.5f,1.2f);p.setStyle(Paint.Style.STROKE);p.setColor(0xffA36F59);c.drawArc(-6,2,6,16,5,110,false,p);p.setColor(0xff9F4F54);c.drawArc(-13,15,13,28,12,150,false,p);p.setColor(0x447F3C43);p.setStrokeWidth(4);c.drawLine(-31,17,-23,19,p);c.drawLine(23,19,31,17,p);
 p.setColor(t.onAccent);p.setStrokeWidth(2);c.drawArc(-23,39,23,65,10,160,false,p);c.restore();}
}
