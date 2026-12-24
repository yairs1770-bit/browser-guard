package il.shomer.app;
import java.util.*;
public class L{static int bad;static void t(String n,boolean b){if(!b){bad++;System.out.println("FAIL "+n);}}
static boolean x(String p,int n,String...a){return Exits.blocks(p,Arrays.asList(a),n);}
public static void main(String[] z){final long H=3600000L,M=60000L;Lock y=Lock.parse("");y.tick(M);y.lock();t("first is trial",y.holds()&&!y.full);y.ask();y=Lock.parse(y.text());y.tick(6*M);t("trial 5 min holds",y.holds());
y.tick(12*M);t("trial opens at 10",y.mode==3&&y.passed);Lock y2=Lock.parse(y.text());y2.tick(80*M);t("trial ends by itself",y2.mode==0);y2.lock();t("then a day",y2.full);y.lock();t("day from open",y.full);y.ask();t("24h",y.left==24*H);
Lock w=Lock.parse("2,600000,0");t("bad text is unlocked",w.mode==0);Lock l=Lock.parse("");l.passed=true;t("none",l.mode==0&&!l.holds());l.ask();t("ask needs lock",l.mode==0);
l.tick(5*H);l.lock();t("locked",l.holds());l.ask();l=Lock.parse(l.text());l.tick(28*H);t("23h still holds",l.holds()&&l.left==H);
l.tick(H/2);t("reboot counts uptime only",l.holds()&&l.left==H/2);l.tick(H+1);t("open",l.mode==3&&!l.holds());l.tick(2*H+2);t("relocks",l.mode==1);
l.ask();l.lock();t("cancel",l.mode==1);l.ask();l.tick(l.last+90*H);t("long gap relocks",l.mode==1);
String s="com.android.settings",N="שומר הדפדפן";
t("service page",x("com.samsung.accessibility",30,N,"מופעל","חוסם את הכפתור Take control בדפדפן של Claude."));
t("app info",x(s,60,N,"הסר התקנה","עצירה כפויה"));t("app info en",x(s,60,N,"Uninstall","Force stop"));
t("stop dialog",x(s,9,"להפסיק את שומר הדפדפן?","ביטול"));t("uninstall",x("com.google.android.packageinstaller",9,N,"האם להסיר את האפליקציה הזאת?"));
t("launcher dialog",x("com.sec.android.app.launcher",12,N,"להסיר את ההתקנה?"));t("home screen",!x("com.sec.android.app.launcher",90,N,"הסר התקנה"));
t("app list",!x(s,80,N,"WhatsApp","Claude"));t("other app",!x(s,60,"WhatsApp","הסר התקנה","עצירה כפויה"));t("update",!x("com.google.android.packageinstaller",9,N,"לעדכן את האפליקציה הזאת?","עדכון","ביטול"));
t("play",x("com.android.vending",70,N,"הסרת התקנה"));t("play list",!x("com.android.vending",70,N,"WhatsApp"));t("play other",!x("com.android.vending",70,"WhatsApp","הסרת התקנה"));t("chat",!x("com.anthropic.claude",9,N,"הסר"));System.out.println(bad==0?"lock ok":"BAD "+bad);}}
