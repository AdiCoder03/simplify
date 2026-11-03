package app.still;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Small original vector scenes, with no bitmap downloads or runtime rendering work. */
final class ThemeArtwork extends View {
    private final ThemePalette theme; private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    ThemeArtwork(Context context,ThemePalette theme) { super(context); this.theme=theme; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas); canvas.save(); canvas.translate(getWidth()*0.56f,0); canvas.scale(getWidth()*0.44f/180f,getHeight()/150f);
        paint.setColor(theme.heroText); paint.setAlpha(24); paint.setStyle(Paint.Style.FILL);
        if(theme.id.equals("mountain")) {
            Path ridge=new Path(); ridge.moveTo(0,150); ridge.lineTo(45,38); ridge.lineTo(87,103); ridge.lineTo(130,15); ridge.lineTo(190,150); ridge.close(); canvas.drawPath(ridge,paint);
            paint.setAlpha(30); Path snow=new Path(); snow.moveTo(107,59); snow.lineTo(130,15); snow.lineTo(151,62); snow.lineTo(133,51); snow.lineTo(124,61); snow.close(); canvas.drawPath(snow,paint);
        } else if(theme.id.equals("beach")) {
            canvas.drawCircle(132,35,22,paint); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2);
            for(int y=80;y<150;y+=17) { Path wave=new Path(); wave.moveTo(-10,y); wave.cubicTo(35,y-20,65,y+20,105,y); wave.cubicTo(145,y-20,165,y+15,195,y); canvas.drawPath(wave,paint); }
        } else if(theme.id.equals("harry_potter")) {
            canvas.drawCircle(144,30,16,paint); canvas.drawRect(51,81,158,150,paint); canvas.drawRect(73,51,89,150,paint); canvas.drawRect(119,36,137,150,paint);
            Path roof=new Path(); roof.moveTo(68,51); roof.lineTo(81,30); roof.lineTo(94,51); roof.close(); roof.moveTo(113,36); roof.lineTo(128,12); roof.lineTo(143,36); roof.close(); canvas.drawPath(roof,paint);
            paint.setAlpha(65); for(int[] star:new int[][]{{25,25},{45,60},{102,24},{165,65},{17,90}}) { canvas.drawLine(star[0]-3,star[1],star[0]+3,star[1],paint); canvas.drawLine(star[0],star[1]-3,star[0],star[1]+3,paint); }
        } else { paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1); for(int radius=24;radius<=140;radius+=23) canvas.drawCircle(170,30,radius,paint); }
        canvas.restore();
    }
}
