package il.shomer.app;
import java.util.*;
public class L{static int bad;static void t(String n,boolean b){if(!b){bad++;System.out.println("FAIL "+n);}}
static boolean x(String p,int n,String...a){return Exits.blocks(p,Arrays.asList(a),n);}
public static void main(String[] z){final long H=3600000L,M=60000L;Lock y=Lock.parse("");y.tick(M);y.lock(false);t("first is trial",y.holds()&&!y.full);y.ask();y=Lock.parse(y.text());y.tick(6*M);t("trial 5 min holds",y.holds());
y.tick(12*M);t("trial opens at 10 and is simply unlocked",y.mode==0&&y.passed&&!y.holds());t("open trial from 0.8",Lock.parse("3,3000000,5,0,1").mode==0&&Lock.parse("3,3000000,5,0,1").passed);Lock y2=Lock.parse(y.text());y2.tick(80*M);t("stays unlocked",y2.mode==0);y2.lock(true);t("then a day",y2.full);y.lock(true);t("day from open",y.full);y.ask();t("24h",y.left==24*H);
Lock w=Lock.parse("2,600000,0");t("bad text is unlocked",w.mode==0);Lock l=Lock.parse("");l.passed=true;t("none",l.mode==0&&!l.holds());l.ask();t("ask needs lock",l.mode==0);
l.tick(5*H);l.lock(true);t("locked",l.holds());l.ask();l=Lock.parse(l.text());l.tick(28*H);t("23h still holds",l.holds()&&l.left==H);
l.tick(H/2);t("reboot counts uptime only",l.holds()&&l.left==H/2);l.tick(H+1);t("open",l.mode==3&&!l.holds());l.tick(60*H);t("opened at night: still open",l.mode==3&&!l.holds());l.see();l=Lock.parse(l.text());l.tick(60*H+59*M);l.see();t("seeing twice does not extend",l.mode==3&&l.left==M);l.tick(61*H+1);t("relocks",l.mode==1);
l.ask();l.lock(true);t("cancel",l.mode==1);l.ask();l.tick(l.last+90*H);t("long gap opens",l.mode==3);
t("too long a wait is cut",Lock.parse("2,999999999999,0,1,1").left==24*H&&Lock.parse("2,999999999999,0,0,0").left==10*M);t("odd mode is unlocked",Lock.parse("7,5,0,1,1").mode==0);
Lock o=Lock.parse("2,480000,1000,0,0");o.tick(1000+480001);t("wait begun in 0.8 goes on",o.mode==0&&o.passed);
Random g=new Random(7);for(int full=0;full<2;full++)for(int k=0;k<20000;k++){long need=full==1?24*H:10*M,up=g.nextInt(90000000),on=0;int bt=5;Lock q=Lock.parse("1,0,"+up+","+full+","+full);q.tick(up,bt);q.ask();int n=0;
while(q.mode==2&&n++<200000){long d=1+(long)(g.nextDouble()*(g.nextInt(4)==0?need/3:need/40));if(g.nextInt(12)==0){up=0;q=Lock.parse(q.text());long b=d;up=b;q.tick(up,++bt);on+=b;}else{up+=d;q.tick(up,bt);on+=d;if(g.nextInt(3)==0)q=Lock.parse(q.text());}if(q.mode==2&&on>=need||q.mode!=2&&on<need){t("random run "+full+" "+k,false);break;}}
if(q.mode!=(full==1?3:0)||!q.passed){t("never opened "+full+" "+k,false);break;}}
String s="com.android.settings",N="שומר הדפדפן";
t("service page",x("com.samsung.accessibility",30,N,"מופעל","סוגר את הדפדפן של Claude ברגע שהוא נפתח."));
t("app info",x(s,60,N,"הסר התקנה","עצירה כפויה"));t("app info en",x(s,60,N,"Uninstall","Force stop"));
t("stop dialog",x(s,9,"להפסיק את שומר הדפדפן?","ביטול"));t("uninstall",x("com.google.android.packageinstaller",9,N,"האם להסיר את האפליקציה הזאת?"));
t("launcher dialog",x("com.sec.android.app.launcher",12,N,"להסיר את ההתקנה?"));t("home screen",!x("com.sec.android.app.launcher",90,N,"הסר התקנה"));
t("app list",!x(s,80,N,"WhatsApp","Claude"));t("other app",!x(s,60,"WhatsApp","הסר התקנה","עצירה כפויה"));t("update",x("com.google.android.packageinstaller",9,N,"לעדכן את האפליקציה הזאת?","עדכון","ביטול"));t("update of another app",!x("com.google.android.packageinstaller",9,"WhatsApp","לעדכן את האפליקציה הזאת?","עדכון","ביטול"));t("tap on uninstall",Exits.leads(Arrays.<CharSequence>asList("הסרת התקנה"),null));t("tap on our row",Exits.leads(Arrays.<CharSequence>asList("שומר הדפדפן","99 KB"),null));t("tap on another row",!Exits.leads(Arrays.<CharSequence>asList("WhatsApp"),"הודעות"));t("other dialogs of the installer",!x("com.google.android.packageinstaller",9,"הסרת התקנה","Claude"));
Lock z1=Lock.parse("");z1.lock(true);t("a day at once, with no trial",z1.full&&z1.holds());z1.ask();t("day wait",z1.left==24*H);z1.lock(false);t("cancelling keeps the day",z1.full&&z1.mode==1);

t("play",x("com.android.vending",70,N,"הסרת התקנה"));t("play list",!x("com.android.vending",70,N,"WhatsApp"));t("play other",!x("com.android.vending",70,"WhatsApp","הסרת התקנה"));t("chat",!x("com.anthropic.claude",9,N,"הסר"));System.out.println(bad==0?"lock ok":"BAD "+bad);}}
