package com.anthropic.claude;
import android.app.Activity; import android.os.Bundle; import android.util.Log; import android.view.*; import android.widget.*;
/** Test stand-in for the browser window: it may not be captured, and its button is hidden from other apps. */
public class Secure extends Activity {
  @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(17);Button x=new Button(this);x.setText("Grab");x.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    x.setOnClickListener(new View.OnClickListener(){public void onClick(View v){Log.i("STANDIN","CLICK Grab");}});l.addView(x);EditText e=new EditText(this);if(getIntent().getBooleanExtra("pw",false))e.setInputType(129);l.addView(e);setContentView(l);Log.i("STANDIN","SECURE open "+android.os.SystemClock.uptimeMillis());}
  @Override protected void onPause(){super.onPause();Log.i("STANDIN","SECURE shut "+android.os.SystemClock.uptimeMillis());}
}
