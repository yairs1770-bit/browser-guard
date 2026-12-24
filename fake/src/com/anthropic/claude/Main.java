package com.anthropic.claude;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.util.Log; import android.view.View; import android.widget.*;
/** A stand-in used only for testing: it shows buttons and logs which ones were really pressed. */
public class Main extends Activity {
  LinearLayout box;
  @Override protected void onCreate(Bundle b){super.onCreate(b);build(getIntent());}
  @Override protected void onNewIntent(Intent i){build(i);}
  void build(Intent i){
    String d=i.getStringExtra("del");if(d!=null)startActivity(new Intent(Intent.ACTION_DELETE,android.net.Uri.parse("package:"+d)));
    ScrollView sv=new ScrollView(this);box=new LinearLayout(this);box.setOrientation(1);box.setPadding(40,160,40,40);sv.addView(box);setContentView(sv);
    TextView t=new TextView(this);t.setText("Press \"Take control\" to browse yourself. This is an ordinary message.");t.setTextSize(18);t.setClickable(true);box.addView(t);
    String[] n=i.getBooleanExtra("held",false)?new String[]{"Send","Hand back","Share"}:i.getBooleanExtra("plain",false)?new String[]{"Send","Stop","Share","Remote control"}:new String[]{"Send","Take control","Stop","Share","Remote control"};
    if(i.getBooleanExtra("bare",false)){n=new String[]{"Send","Share"};final TextView v=new TextView(this);v.setText("Take control");v.setTextSize(18);v.setPadding(0,60,0,60);v.setGravity(17);box.addView(v);
      v.setOnTouchListener(new View.OnTouchListener(){public boolean onTouch(View a,android.view.MotionEvent e){if(e.getAction()==0)Log.i("STANDIN","CLICK bare");return false;}});
      v.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){public void onLayoutChange(View w,int a,int c,int d,int e,int f,int g,int h,int j){int[] p=new int[2];w.getLocationOnScreen(p);Log.i("STANDIN","AT bare|"+(p[0]+w.getWidth()/2)+"|"+(p[1]+w.getHeight()/2));}});}
    for(final String s:n)add(s);
  }
  void add(final String s){final Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){Log.i("STANDIN","CLICK "+s);if(s.equals("Hand back"))build(new Intent());}});
    box.addView(b,new LinearLayout.LayoutParams(-1,150));
    b.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){public void onLayoutChange(View v,int a,int c,int d,int e,int f,int g,int h,int j){int[] p=new int[2];b.getLocationOnScreen(p);Log.i("STANDIN","AT "+s+"|"+(p[0]+b.getWidth()/2)+"|"+(p[1]+b.getHeight()/2));}});}
}
