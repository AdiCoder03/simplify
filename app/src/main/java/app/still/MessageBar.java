package app.still;
import android.app.Activity;
import android.graphics.Color;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
/** Compact shared composer. Visual controls are small; touch targets remain 48 dp. */
final class MessageBar extends LinearLayout {
 final EditText input; private final View microphone,send; private final boolean busy;
 MessageBar(Activity a,String draft,String hint,boolean busy,Runnable submit,Runnable speak) {
  super(a);this.busy=busy;setOrientation(HORIZONTAL);setGravity(Gravity.BOTTOM);setPadding(Ui.dp(a,6),Ui.dp(a,4),Ui.dp(a,4),Ui.dp(a,4));setBackground(Ui.surface(a,Ui.colors(a).card,26,true));
  input=new EditText(a);input.setText(draft);input.setHint(hint);input.setContentDescription("Request for Simplify");input.setTextColor(Ui.colors(a).ink);input.setHintTextColor(Ui.colors(a).muted);input.setTextSize(16);input.setMinHeight(Ui.dp(a,48));input.setMinLines(1);input.setMaxLines(4);input.setSingleLine(false);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);input.setImeOptions(EditorInfo.IME_ACTION_SEND);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});input.setPadding(Ui.dp(a,12),Ui.dp(a,12),Ui.dp(a,8),Ui.dp(a,12));input.setBackgroundColor(Color.TRANSPARENT);
  microphone=Ui.icon(a,"mic",Ui.colors(a).muted,speak);microphone.setContentDescription("Speak a request");microphone.setBackground(Ui.surface(a,Ui.colors(a).tint,24,false));addView(microphone);View gap=new View(a);addView(gap,new LayoutParams(Ui.dp(a,6),1));addView(input,new LayoutParams(0,-2,1));
  send=Ui.icon(a,busy?"clock":"send",Ui.colors(a).onAccent,submit);send.setContentDescription(busy?"Agent is working":"Send request");send.setBackground(Ui.surface(a,Ui.colors(a).accent,24,false));addView(send);
  input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){update();}public void afterTextChanged(Editable e){}});
  input.setOnFocusChangeListener((v,focused)->update());input.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_SEND||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN&&!event.isShiftPressed())){if(send.isEnabled())submit.run();return true;}return false;});update();
 }
 private void update(){boolean text=!input.getText().toString().trim().isEmpty();microphone.setVisibility(VISIBLE);send.setEnabled(text&&!busy);send.setAlpha(text&&!busy?1f:.4f);}
}
