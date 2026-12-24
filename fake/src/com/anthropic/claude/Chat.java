package com.anthropic.claude;
import android.app.Activity; import android.animation.*; import android.content.Intent; import android.graphics.Color; import android.graphics.drawable.*; import android.os.*; import android.util.Log; import android.view.*; import android.widget.*;
/** Test stand-in for a chat with a browser card that scrolls, grows and shrinks, and a floating "Live" bubble. */
public class Chat extends Activity {
  final Handler h=new Handler(); ScrollView sv; LinearLayout card, chip; View pic; int st; TextView sub; boolean big; float d;
  int p(int v){return Math.round(v*d);}
  TextView t(String s,final String log){TextView v=new TextView(this);v.setText(s);v.setTextSize(17);v.setPadding(p(16),p(10),p(16),p(10));if(log!=null)on(v,log);return v;}
  boolean same,sec;
  void on(View v,final String log){v.setOnClickListener(new View.OnClickListener(){public void onClick(View x){Log.i("STANDIN","CLICK "+log);
    if(log.equals("CARD")||log.equals("PILL")){if(same)secure(true);else if(getIntent().getBooleanExtra("opens",false))h.postDelayed(new Runnable(){public void run(){startActivity(new Intent(Chat.this,Secure.class));}},getIntent().getIntExtra("late",0));}}});}
  FrameLayout over;
  /** The other way an app can do it: the browser is drawn inside the same window, which becomes uncapturable meanwhile. */
  void secure(boolean on){sec=on;if(on){getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);over=new FrameLayout(this);over.setBackgroundColor(0xFF222222);over.setClickable(true);addContentView(over,new ViewGroup.LayoutParams(-1,-1));Log.i("STANDIN","SECURE open "+SystemClock.uptimeMillis());}
    else{getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);((ViewGroup)over.getParent()).removeView(over);Log.i("STANDIN","SECURE shut "+SystemClock.uptimeMillis());}}
  @Override public void onBackPressed(){if(sec)secure(false);else super.onBackPressed();}
  GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(p(r));return g;}
  @Override protected void onCreate(Bundle b){super.onCreate(b);d=getResources().getDisplayMetrics().density;getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);build(getIntent());}
  void build(Intent i){same=i.getBooleanExtra("same",false);
    LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.WHITE);root.setPadding(0,p(40),0,0);
    Button top=new Button(this);top.setText("Menu");on(top,"Menu");root.addView(top);
    FrameLayout f=new FrameLayout(this);root.addView(f,new LinearLayout.LayoutParams(-1,0,1));
    sv=new ScrollView(this);f.addView(sv,-1,-1);LinearLayout l=new LinearLayout(this);l.setOrientation(1);sv.addView(l);
    for(int k=0;k<14;k++)l.addView(t("Ordinary text number "+k+". A cloud browser is mentioned here, and it stays tappable.","text"));
    card=new LinearLayout(this);card.setOrientation(1);card.setBackground(bg(0xFFE3E7EC,18));on(card,"CARD");
    pic=new View(this);pic.setBackgroundColor(0xFF9DB7E8);card.addView(pic,-1,p(168));TextView site=t("he.wikipedia.org",null);site.setPadding(p(16),p(10),p(16),0);card.addView(site);sub=t("Live",null);sub.setPadding(p(16),0,p(16),p(10));card.addView(sub);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(p(16),p(8),p(16),p(8));l.addView(card,lp);
    chip=new LinearLayout(this);chip.setBackground(bg(0xFFE3E7EC,24));final String odd=i.getStringExtra("odd");chip.addView(t(odd==null?"Cloud browser":odd.replace("_"," "),null));TextView op=t(odd==null?"Open":" ",null);if("mute".equals(odd))chip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);op.setTextColor(0xFF1A73E8);chip.addView(op);on(chip,"CARD");
    LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.setMargins(p(16),p(8),p(16),p(8));l.addView(chip,cp);at(chip,"CHIP");
    LinearLayout row=new LinearLayout(this);for(final String s:new String[]{"Copy","Retry"}){Button x=new Button(this);x.setText(s);on(x,s);row.addView(x);}l.addView(row);
    for(int k=0;k<14;k++)l.addView(t("More text "+k+". It keeps going so that there is something to scroll.","text"));
    if(i.getBooleanExtra("pill",false)){LinearLayout q=new LinearLayout(this);q.setBackground(bg(0xFFDDE3EA,20));TextView dot=t("\u25CF",null);dot.setTextColor(0xFF1E8E3E);dot.setPadding(p(12),p(8),0,p(8));q.addView(dot);q.addView(t("Live",null));on(q,"PILL");f.addView(q,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));at(q,"PILL");}
    else{Button a=new Button(this);a.setText("\u2193");a.setPadding(0,0,0,0);on(a,"DOWN");FrameLayout.LayoutParams z=new FrameLayout.LayoutParams(p(48),p(48),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);z.bottomMargin=p(i.getIntExtra("arrow",8));f.addView(a,z);at(a,"DOWN");}
    LinearLayout in=new LinearLayout(this);EditText e=new EditText(this);e.setHint("Ask");in.addView(e,new LinearLayout.LayoutParams(0,p(56),1));Button s=new Button(this);s.setText("Send");on(s,"Send");in.addView(s);root.addView(in);at(s,"Send");
    setContentView(root);st=i.getBooleanExtra("chip",false)?2:i.getBooleanExtra("big",false)?1:0;size(st);
    final int speed=i.getIntExtra("speed",0);final boolean morph=i.getBooleanExtra("morph",false);
    h.postDelayed(new Runnable(){public void run(){View c0=st==2?chip:card;int m=c0.getTop()-sv.getHeight()/2+c0.getHeight()/2;sv.scrollTo(0,m);
      if(speed>0){int a=sv.getHeight()*3/5;ValueAnimator v=ValueAnimator.ofInt(m-a,m+a);v.setDuration(2L*a*1000/speed);v.setRepeatCount(-1);v.setRepeatMode(2);v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener(){public void onAnimationUpdate(ValueAnimator q){sv.scrollTo(0,(Integer)q.getAnimatedValue());}});v.start();}
      if(morph)h.postDelayed(new Runnable(){public void run(){size(st=(st+1)%3);h.postDelayed(this,700);}},700);}},600);
    at(card,"CARD");at(top,"Menu");for(int k=0;k<row.getChildCount();k++)at(row.getChildAt(k),""+((Button)row.getChildAt(k)).getText());
  }
  void size(int k){boolean b=k==1;card.setVisibility(k==2?8:0);chip.setVisibility(k==2?0:8);pic.setVisibility(b?0:8);sub.setText(b?"Live":"Cloud browser");}
  void at(final View v,final String s){h.postDelayed(new Runnable(){public void run(){int[] q=new int[2];v.getLocationOnScreen(q);Log.i("STANDIN","AT "+s+"|"+(q[0]+v.getWidth()/2)+"|"+(q[1]+v.getHeight()/2)+"|"+v.getHeight());h.postDelayed(this,500);}},900);}
}
