package app.still;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Original vector portrait: long wavy hair, an elongated tapered face, owl-style glasses and a gentle expression. */
final class AgentFace extends View{
 private final Paint p=new Paint(3);private final String kind;
 AgentFace(Context c,String kind){super(c);this.kind=kind;setContentDescription("Your agent’s friendly face");}
 private void fill(Canvas c,int color,float x,float y,float r){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(x,y,r,p);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);ThemePalette t=Themes.current(getContext());c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=Math.min(getWidth(),getHeight())/190f;c.scale(scale,scale);fill(c,t.tint,0,0,86);int hair=0xff352726,light=0xff5B3F37,skin=0xffD8A184;p.setColor(hair);Path waves=new Path();waves.moveTo(0,-73);waves.cubicTo(-39,-80,-62,-51,-58,-18);waves.cubicTo(-50,8,-77,24,-61,46);waves.cubicTo(-45,63,-71,72,-64,82);waves.cubicTo(-43,91,-28,76,-30,56);waves.lineTo(31,56);waves.cubicTo(28,78,47,91,65,80);waves.cubicTo(72,65,49,58,61,39);waves.cubicTo(77,16,51,4,57,-22);waves.cubicTo(65,-57,32,-77,0,-73);waves.close();c.drawPath(waves,p);
 p.setColor(t.accent);Path shoulders=new Path();shoulders.moveTo(-53,84);shoulders.cubicTo(-49,60,-27,52,0,51);shoulders.cubicTo(27,52,49,60,53,84);shoulders.close();c.drawPath(shoulders,p);p.setColor(0xffB97D65);c.drawRoundRect(-11,34,11,65,8,8,p);p.setColor(skin);
 Path face=new Path();face.moveTo(0,-53);face.cubicTo(-29,-55,-39,-31,-37,-9);face.cubicTo(-36,13,-24,37,0,49);face.cubicTo(24,37,36,13,37,-9);face.cubicTo(39,-31,29,-55,0,-53);face.close();c.drawPath(face,p);fill(c,skin,-36,5,5);fill(c,skin,36,5,5);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(0xffA96F59);Path jaw=new Path();jaw.moveTo(-20,36);jaw.cubicTo(-12,43,-5,47,0,49);jaw.cubicTo(5,47,12,43,20,36);c.drawPath(jaw,p);p.setStyle(Paint.Style.FILL);
 p.setColor(hair);Path fringe=new Path();fringe.moveTo(-39,-3);fringe.cubicTo(-52,-52,-21,-73,8,-59);fringe.cubicTo(39,-63,49,-32,37,-8);fringe.cubicTo(27,-31,13,-34,6,-46);fringe.cubicTo(-7,-29,-27,-33,-39,-3);fringe.close();c.drawPath(fringe,p);
 p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(3);p.setColor(light);
 Path leftWave=new Path();leftWave.moveTo(-12,-63);leftWave.cubicTo(-52,-57,-46,-23,-44,-7);leftWave.cubicTo(-40,14,-63,24,-48,45);leftWave.cubicTo(-34,61,-51,72,-48,79);c.drawPath(leftWave,p);
 Path rightWave=new Path();rightWave.moveTo(17,-59);rightWave.cubicTo(53,-44,42,-20,45,-3);rightWave.cubicTo(51,13,59,24,48,40);rightWave.cubicTo(36,58,57,66,50,77);c.drawPath(rightWave,p);
 c.save();c.scale(1f,1f);
 p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.1f);p.setColor(0xff4A3434);c.drawCircle(-20,-2,17,p);c.drawCircle(20,-2,17,p);c.drawArc(-7,-7,7,3,190,160,false,p);c.drawLine(-40,-10,-47,-17,p);c.drawLine(40,-10,47,-17,p);
 p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(2.2f);p.setColor(0xff44302D);c.drawArc(-31,-13,-13,-8,205,125,false,p);c.drawArc(13,-13,31,-8,210,125,false,p);p.setStyle(Paint.Style.FILL);p.setColor(0xffFFF8EF);
 for(int side:new int[]{-1,1}){c.save();c.translate(side*20,0);Path eye=new Path();eye.moveTo(-9,-1);eye.cubicTo(-4,-7,4,-7,9,-1);eye.cubicTo(4,5,-4,5,-9,-1);eye.close();c.drawPath(eye,p);c.save();c.clipPath(eye);p.setShader(new RadialGradient(0,-1,5,new int[]{0xffA47B4E,0xff654631,0xff322B28},null,Shader.TileMode.CLAMP));c.drawCircle(0,-1,5,p);p.setShader(null);fill(c,0xff211F20,0,-1,2.7f);fill(c,0xffFFFFFF,-1.3f,-2.7f,1.2f);fill(c,0x99FFFFFF,1.7f,.7f,.65f);c.restore();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setColor(0xff4A302D);Path lid=new Path();lid.moveTo(-9,-1);lid.cubicTo(-4,-7,4,-7,9,-1);c.drawPath(lid,p);p.setStrokeWidth(.85f);p.setColor(0xffA36F59);Path lower=new Path();lower.moveTo(-8,0);lower.cubicTo(-3,5,3,5,8,0);c.drawPath(lower,p);c.restore();p.setStyle(Paint.Style.FILL);p.setColor(0xffFFF8EF);}
 p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setColor(0xffA36F59);c.drawArc(-6,2,6,16,5,110,false,p);p.setColor(0xff9F4F54);c.drawArc(-13,15,13,28,12,150,false,p);p.setColor(0x447F3C43);p.setStrokeWidth(4);c.drawLine(-31,17,-23,19,p);c.drawLine(23,19,31,17,p);
 p.setColor(t.onAccent);p.setStrokeWidth(2);c.drawArc(-23,53,23,74,10,160,false,p);c.restore();c.restore();}
}
