package app.simplify.ui;
import android.app.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.*;
/** Local provider-only photo viewer, excluded from screenshots/recents previews. */
public final class PhotoViewerActivity extends Activity{
 @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);LinearLayout root=DomainUi.screen(this);root.addView(DomainUi.button(this,"‹ Back",this::finish,false));ImageView photo=new ImageView(this);photo.setAdjustViewBounds(true);photo.setContentDescription("Local progress photo");root.addView(photo);try(var input=getContentResolver().openInputStream(getIntent().getData())){photo.setImageBitmap(BitmapFactory.decodeStream(input));}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("PhotoViewerActivity","catch_1",e);root.addView(DomainUi.text(this,"The local photo could not be opened.",15,false));}}
}
