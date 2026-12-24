import subprocess as S,time,re,os,sys
os.makedirs('res',exist_ok=True);R=[];n=0
def sh(c,t=60):
    try:return S.run(['adb','shell',c],capture_output=True,text=True,timeout=t).stdout
    except S.TimeoutExpired:return ''
def shot(name):
    global n;n+=1
    with open(f'res/{n:02d}-{name}.png','wb') as f:S.run(['adb','exec-out','screencap','-p'],stdout=f)
def say(name,ok,info=''):
    R.append(f"{'PASS' if ok else 'FAIL'} {name} {info}");print(R[-1],flush=True)
    open('res/result.txt','w').write('\n'.join(R))
def focus():
    m=re.findall(r'mCurrentFocus=.*',sh('dumpsys window'));return m[-1] if m else ''
def home():return 'auncher' in focus()
SVC='il.shomer.app/il.shomer.app.GuardService'
def on():sh(f'settings put secure enabled_accessibility_services {SVC}');sh('settings put secure accessibility_enabled 1');time.sleep(3)
def standin(x=''):
    sh('logcat -c');sh('am start -S -n com.anthropic.claude/.Main '+x);time.sleep(4)
    return {a:(int(b),int(c)) for a,b,c in re.findall(r'AT ([^|]+)\|(\d+)\|(\d+)',sh('logcat -d -s STANDIN'))}
def tap(p):sh(f'input tap {p[0]} {p[1]}');time.sleep(1)
def clicks():return re.findall(r'CLICK (.+)',sh('logcat -d -s STANDIN'))
def ui():
    # Reading the screen this way pauses accessibility services for a moment, so wait for the guard to return.
    sh('uiautomator dump /sdcard/u.xml');x=sh('cat /sdcard/u.xml');time.sleep(3);return x
def find(x,t):
    for m in re.finditer(r'<node [^>]*>',x):
        s=m.group(0)
        if f'text="{t}"' in s or f'content-desc="{t}"' in s:
            a=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s).groups()));return((a[0]+a[2])//2,(a[1]+a[3])//2)
def press(t):
    for i in range(4):
        p=find(ui(),t)
        if p:tap(p);return True
        sh('input swipe 540 1700 540 1100 300');time.sleep(1)
    return False
def app():sh('am start -n il.shomer.app/.MainActivity');time.sleep(4)
P={'go': (539, 1031), 'lock': (831, 1629), 'yes': (539, 1309), 'fake': (539, 1206), 'close': (539, 1476), 'ask': (815, 1629), 'day': (841, 1814), 'dayyes': (539, 1309)}
def back():
    for i in range(2):sh('input keyevent BACK');time.sleep(.5)
def fresh():
    app();back();app()
def pixel(p):
    import struct
    d=S.run(['adb','exec-out','screencap'],capture_output=True).stdout;w=struct.unpack('<I',d[:4])[0];o=16+4*(w*p[1]+p[0]);return tuple(d[o:o+3])
def lockstate():return sh('cat /data/data/il.shomer.app/shared_prefs/guard.xml')
INFO='am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:'
ACC=f"am start -a android.settings.ACCESSIBILITY_DETAILS_SETTINGS --es android.intent.extra.COMPONENT_NAME {SVC}"
DEL='am start -S -n com.anthropic.claude/.Main --es del '
def exits(tag):
    for name,c in(('app info',INFO+'il.shomer.app'),('uninstall dialog',DEL+'il.shomer.app'),('accessibility page',ACC)):
        sh('input keyevent HOME');time.sleep(1);sh(c);time.sleep(4);f=focus();shot(f'{tag}-{name}'.replace(' ','_'));say(f'{tag}: locked, {name} is closed',home(),f[-70:])
def others(tag):
    for name,c in(('info of another app',INFO+'com.anthropic.claude'),('uninstall dialog of another app',DEL+'com.android.messaging'),('settings','am start -a android.settings.SETTINGS'),('app list','am start -a android.settings.MANAGE_ALL_APPLICATIONS_SETTINGS'),('accessibility list','am start -a android.settings.ACCESSIBILITY_SETTINGS')):
        sh('input keyevent HOME');time.sleep(1);sh(c);time.sleep(4);f=focus();shot(f'{tag}-{name}'.replace(' ','_'));say(f'{tag}: {name} stays open',not home(),f[-70:])
    sh('input keyevent HOME')
S.run(['adb','root']);time.sleep(4)
for a in('guard.apk','standin.apk'):print(S.run(['adb','install','-r','-g',a],capture_output=True,text=True).stdout)
sh('settings put global window_animation_scale 0')
app();shot('off')
at=standin();tap(at['Take control']);say('guard off: button works',clicks()==['Take control'],str(clicks()))
on()
def chat(x=''):
    sh('logcat -c');sh('am start -S -n com.anthropic.claude/.Chat '+x);time.sleep(5)
    return {a:(int(b),int(c),int(d)) for a,b,c,d in re.findall(r'AT ([^|]+)\|(\d+)\|(-?\d+)\|(\d+)',sh('logcat -d -s STANDIN'))}
def storm(y,n=60):
    sh('logcat -c');sh(f'for i in $(seq {n}); do input tap 300 {y} & sleep 0.09; done; wait',120);time.sleep(1);c=clicks();return c.count('CARD'),c.count('text'),len(c)
def cards(on_):
    w='guarded' if on_ else 'control'
    for name,x in(('small',''),('live','--ez big true'),('open button','--ez chip true')):
        a=chat(x);q=a['CHIP' if 'chip' in x else 'CARD'];shot(f'{w}-card-{name}'.replace(' ','_'));y,H=q[1],q[2]
        for f in(-.42,0,.42):sh(f"input tap {q[0]} {int(y+H*f)}")
        for k in('Menu','Copy','Retry','Send'):sh(f'input tap {a[k][0]} {a[k][1]}')
        sh(f"input tap 300 {int(y-H/2-110)}");time.sleep(1);c=clicks()
        if on_:say(f'{name} card: does not open, the rest works','CARD' not in c and [k for k in c if k!='text']==['Menu','Copy','Retry','Send'] and 'text' in c,str(c))
        else:say(f'control {name}: opens without guard',c.count('CARD')==3,str(c))
    a=chat('--ez pill true');sh(f"input tap {a['PILL'][0]} {a['PILL'][1]}");shot(f'{w}-pill');time.sleep(1);c=clicks()
    say(f'{w} Live bubble',('PILL' in c)!=on_,str(c))
    a=chat('--ez big true --ei arrow 330');sh(f"input tap {a['DOWN'][0]} {a['DOWN'][1]}");shot(f'{w}-arrow');time.sleep(1);c=clicks();say(f'{w} arrow lying on the card works',c==['DOWN'],str(c))
    for name,x in(('slow scroll 800','--ei speed 800'),('scroll 2500','--ei speed 2500'),('fast scroll 6000','--ei speed 6000'),('fast scroll, live','--ez big true --ei speed 4500'),('open button, scroll 2500','--ez chip true --ei speed 2500'),('growing and shrinking','--ez morph true'),('all together','--ez morph true --ei speed 2500')):
        chat(x);r=storm(1150);say(f'{w} {name}',(r[0]==0) if on_ else r[0]>0,f'card opened {r[0]}, text taps {r[1]}, all {r[2]} of 60')

sh(f'settings delete secure enabled_accessibility_services');time.sleep(2);cards(False);on();cards(True)
at=standin();shot('covered')
for k,p in at.items():tap(p)
c=clicks();say('only Take control is blocked',c==['Send','Stop','Share','Remote control'],str(c))
at=standin('--ez plain true');shot('plain')
for k,p in at.items():tap(p)
c=clicks();say('screen without it: nothing blocked',len(c)==4,str(c))
at=standin('--ez bare true');shot('bare')
for k,p in at.items():tap(p)
c=clicks();say('label that is not marked as a button',c==['Send','Share'] or sorted(c)==['Send','Share'],str(c))
app();sh('am start -n com.anthropic.claude/.Main');time.sleep(2)
app();d=(P['go'][0],P['go'][1])
standin('--ez held true');time.sleep(3);c=clicks();shot('hand-back');say('control is handed back',c.count('Hand back')>=1 and 'Send' not in c,str(c))
sh('input keyevent HOME');time.sleep(2);shot('home-after');
app();shot('on')
fresh();tap(P['go']);time.sleep(3);shot('self-test');e=(P['fake'][0]-230,P['fake'][1]);c=pixel(e);say('self-test: covered',c[2]>200 and c[0]<80,str(c))
tap(P['fake']);shot('self-test-tapped');tap(P['close'])
for i in range(3):
    fresh();tap(P['go']);time.sleep(3);c=pixel(e);say(f'self-test again {i+1}',c[2]>200 and c[0]<80,str(c));tap(P['close'])
fresh();tap(P['lock']);shot('ask-lock');tap(P['yes']);time.sleep(2);shot('locked')
if os.environ.get('QUICK'):
    crash=sh('logcat -d -b crash');say('no crash','il.shomer.app' not in crash,crash[:300]);sys.exit()
s=lockstate();say('state is trial lock','>1,' in s,re.sub(r'\s+',' ',s)[-160:])
exits('en');others('en')
S.run(['adb','install','-r','guard.apk']);time.sleep(4);say('update over it is allowed and guard returns',SVC in sh('settings get secure enabled_accessibility_services'));on()
sh('setprop persist.sys.locale he-IL; stop; sleep 2; start');time.sleep(20)
for i in range(40):
    if sh('getprop sys.boot_completed').strip()=='1' and home():break
    time.sleep(3)
time.sleep(15);sh('input keyevent 82');sh('wm dismiss-keyguard');time.sleep(3)
at=standin();tap(at['Take control']);say('after restart, in Hebrew: still blocked',clicks()==[],str(clicks()));shot('he-covered')
exits('he');others('he')
# Uninstalling from the home screen: open the drawer and hold the icon.
sh('input keyevent HOME');time.sleep(1);sh('input swipe 540 1900 540 500 250');time.sleep(3);x=ui();p=find(x,'שומר הדפדפן')
if p:
    sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1300');time.sleep(2);shot('he-hold-icon');x=ui()
    q=find(x,'הסרת התקנה') or find(x,'הסרה') or find(x,'Uninstall') or find(x,'פרטי אפליקציה') or find(x,'פרטי האפליקציה') or find(x,'App info')
    if q:tap(q);time.sleep(3);shot('he-hold-icon-result');say('home screen menu route is closed',home(),focus()[-70:])
    else:say('home screen menu route',False,'menu not read')
else:say('icon in drawer',False)
say('still installed','il.shomer.app' in sh('pm list packages'))
app();fresh();tap(P['ask']);t0=time.time();say('open request','>2,' in lockstate());time.sleep(2);shot('waiting')
time.sleep(max(0,480-(time.time()-t0)));sh(INFO+'il.shomer.app');time.sleep(4);say('8 minutes in: still held',home(),focus()[-60:])
time.sleep(max(0,665-(time.time()-t0)));app();shot('opened');sh(INFO+'il.shomer.app');time.sleep(4);shot('info-open');say('after 10 minutes: settings page opens',not home(),focus()[-60:])

fresh();tap(P['day']);shot('ask-day');tap(P['dayyes']);time.sleep(2);shot('day-locked');s=lockstate();say('day lock on',',1,1<' in s and '>1,' in s)
sh(INFO+'il.shomer.app');time.sleep(4);say('day lock: settings page closed',home());fresh();tap(P['ask']);time.sleep(1);shot('day-waiting');m=re.search(r'>2,(\d+),',lockstate());say('day lock waits 24 hours',bool(m) and int(m.group(1))>86000000)
sh('input keyevent HOME');o=S.run(['adb','uninstall','il.shomer.app'],capture_output=True,text=True).stdout;say('removable from a computer (known way out)','Success' in o)
crash=sh('logcat -d -b crash');open('res/crash.txt','w').write(crash);say('no crash','il.shomer.app' not in crash)
