package app.still;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Quiet original vector scene. Draws once; no perpetual animation, sensors or network. */
final class CalmScene extends View {
 private final ThemePalette theme; private final Paint paint=new Paint(3);
 CalmScene(Context c,ThemePalette theme){super(c);this.theme=theme;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=Math.min(getWidth()/330f,getHeight()/250f);c.scale(scale,scale);paint.setStyle(Paint.Style.FILL);
  paint.setColor(theme.tint);c.drawCircle(0,-4,106,paint);paint.setColor(Themes.blend(theme.accent,theme.background,.68f));c.drawCircle(48,-48,26,paint);
  if(theme.id.equals("mountain")){paint.setColor(Themes.blend(theme.accent,theme.background,.5f));Path p=new Path();p.moveTo(-130,72);p.lineTo(-47,-61);p.lineTo(16,27);p.lineTo(62,-82);p.lineTo(134,72);p.close();c.drawPath(p,paint);paint.setColor(theme.card);Path snow=new Path();snow.moveTo(39,-43);snow.lineTo(62,-82);snow.lineTo(85,-39);snow.lineTo(62,-48);snow.close();c.drawPath(snow,paint);}
  else if(theme.id.equals("harry_potter")){paint.setColor(Themes.blend(theme.accent,theme.background,.48f));c.drawRoundRect(-65,15,65,80,6,6,paint);c.drawRect(-45,-25,-21,73,paint);c.drawRect(19,-42,43,74,paint);Path p=new Path();p.moveTo(-52,-25);p.lineTo(-33,-53);p.lineTo(-14,-25);p.close();p.moveTo(12,-42);p.lineTo(31,-73);p.lineTo(50,-42);p.close();c.drawPath(p,paint);paint.setColor(theme.accent);for(int[] star:new int[][]{{-76,-54},{-90,-8},{80,5}}){c.drawCircle(star[0],star[1],2,paint);}}
  else {paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setStrokeCap(Paint.Cap.ROUND);for(int y=25;y<100;y+=18){paint.setColor(Themes.blend(theme.accent,theme.background,.4f+(y-25)/200f));Path p=new Path();p.moveTo(-128,y);p.cubicTo(-66,y-31,-24,y+25,28,y);p.cubicTo(76,y-24,108,y+6,128,y-5);c.drawPath(p,paint);}}
  c.restore(); }
}
