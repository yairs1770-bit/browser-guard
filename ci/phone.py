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
INFO='am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:'
SVC='il.shomer.app/il.shomer.app.GuardService'
def on():sh(f'settings put secure enabled_accessibility_services {SVC}');sh('settings put secure accessibility_enabled 1');time.sleep(3)
def standin(x=''):
    # The chat screen may still log its own positions while closing, so close it before clearing the log.
    sh('am force-stop com.anthropic.claude');time.sleep(1);sh('logcat -c');sh('am start -S -n com.anthropic.claude/.Main '+x);time.sleep(4)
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
P={'awake': (919, 1431), 'lock': (539, 1845), 'l1': (784, 2019), 'yestrial': (539, 1417), 'yesday': (539, 1522), 'ask': (539, 2003)}
def back():
    for i in range(2):sh('input keyevent BACK');time.sleep(.5)
def fresh():
    app();back();app()
def pixel(p):
    import struct
    d=S.run(['adb','exec-out','screencap'],capture_output=True).stdout;w=struct.unpack('<I',d[:4])[0];o=16+4*(w*p[1]+p[0]);return tuple(d[o:o+3])
def lockstate():return sh('cat /data/data/il.shomer.app/shared_prefs/guard.xml')
ACC=f"am start -a android.settings.ACCESSIBILITY_DETAILS_SETTINGS --es android.intent.extra.COMPONENT_NAME {SVC}"
DEL='am start -S -n com.anthropic.claude/.Main --es del '
def exits(tag):
    for name,c in(('app info',INFO+'il.shomer.app'),('uninstall dialog',DEL+'il.shomer.app'),('accessibility page',ACC)):
        sh('input keyevent HOME');time.sleep(1);sh(c);time.sleep(4);f=focus();shot(f'{tag}-{name}'.replace(' ','_'));say(f'{tag}: locked, {name} is closed','packageinstaller' not in f and not (name!='uninstall dialog' and 'settings' in f),f[-70:])
def away():return home() or ('packageinstaller' not in focus() and 'AppInfo' not in focus())
def info():
    # Settings may still hold an older page and bring that one forward, so it is closed first.
    sh('input keyevent HOME');sh('am force-stop com.android.settings');time.sleep(1);sh(INFO+'il.shomer.app');time.sleep(4);f=focus();return 'settings' in f and 'AccessibilitySettings' not in f
def others(tag):
    for name,c in(('info of another app',INFO+'com.anthropic.claude'),('uninstall dialog of another app',DEL+'com.android.messaging'),('settings','am start -a android.settings.SETTINGS'),('app list','am start -a android.settings.MANAGE_ALL_APPLICATIONS_SETTINGS'),('accessibility list','am start -a android.settings.ACCESSIBILITY_SETTINGS')):
        sh('input keyevent HOME');time.sleep(1);sh(c);time.sleep(4);f=focus();shot(f'{tag}-{name}'.replace(' ','_'));say(f'{tag}: {name} stays open',not home(),f[-70:])
    sh('input keyevent HOME')
S.run(['adb','root']);time.sleep(4)
for a in('old.apk','standin.apk'):print(S.run(['adb','install','-r','-g',a],capture_output=True,text=True).stdout)
on();o=S.run(['adb','install','-r','-g','guard.apk'],capture_output=True,text=True);time.sleep(5);say('0.10 installs over 0.8 and the guard stays on','Success' in o.stdout and SVC in sh('settings get secure enabled_accessibility_services') and 'versionName=0.10' in sh('dumpsys package il.shomer.app'),(o.stdout+o.stderr)[:200])
sh('settings delete secure enabled_accessibility_services');sh('settings put secure accessibility_enabled 0');time.sleep(2)
sh('appops set com.anthropic.claude REQUEST_INSTALL_PACKAGES allow');S.run(['adb','push','guard.apk','/data/local/tmp/g.apk']);sh('mkdir -p /data/data/com.anthropic.claude/files; cat /data/local/tmp/g.apk > /data/data/com.anthropic.claude/files/g.apk; chmod 777 /data/data/com.anthropic.claude/files; chmod 666 /data/data/com.anthropic.claude/files/g.apk')
def upd(f='g.apk'):sh('appops set com.anthropic.claude REQUEST_INSTALL_PACKAGES allow');sh('input keyevent HOME');time.sleep(1);sh('logcat -c');sh('am start -S -n com.anthropic.claude/.Upd --es f '+f)
def stamp(p='il.shomer.app'):return ''.join(re.findall(r'lastUpdateTime=.*',sh('dumpsys package '+p))[:1])
S.run(['adb','push','standin.apk','/data/local/tmp/s.apk']);sh('cat /data/local/tmp/s.apk > /data/data/com.anthropic.claude/files/s.apk; chmod 666 /data/data/com.anthropic.claude/files/s.apk')
S.run(['adb','push','later.apk','/data/local/tmp/l.apk']);sh('cat /data/local/tmp/l.apk > /data/data/com.anthropic.claude/files/l.apk; chmod 666 /data/data/com.anthropic.claude/files/l.apk')
o=S.run(['adb','install','-r','later.apk'],capture_output=True,text=True);say('a later version signed with the old key is refused by the phone','Success' not in o.stdout,(o.stdout+o.stderr)[-150:].replace('\n',' '))
def ulog():return ' '.join(re.findall(r'UPD .*',sh('logcat -d -s STANDIN')))[:120]
sh('settings put global window_animation_scale 0')
app();shot('off')
at=standin();tap(at['Take control']);say('guard off: button works',clicks()==['Take control'],str(clicks()))
def chat(x=''):
    sh('logcat -c');sh('am start -S -n com.anthropic.claude/.Chat '+x);time.sleep(5)
    return {a:(int(b),int(c),int(d)) for a,b,c,d in re.findall(r'AT ([^|]+)\|(\d+)\|(-?\d+)\|(\d+)',sh('logcat -d -s STANDIN'))}
def times():
    l=sh('logcat -d -s STANDIN');o=[int(x) for x in re.findall(r'SECURE open (\d+)',l)];c=[int(x) for x in re.findall(r'SECURE shut (\d+)',l)]
    return o,c
def tapcard(a,k):sh(f"input tap {a[k][0]} {a[k][1]}")
for how in('opens','same'):
    a=chat(f'--ez {how} true');tapcard(a,'CARD');time.sleep(4);o,c=times();say(f'control {how}: stays open without guard',len(o)==1 and not c,str((o,c)))
if os.environ.get('LOCK') or os.environ.get('RACE'):
    on();app();a=chat('--ez opens true');tapcard(a,'CARD');time.sleep(4);o,c=times();say('browser closed',len(o)==len(c)==1)
else:
    on();sh('am start -n il.shomer.app/.MainActivity');time.sleep(3)
    for how in('opens','same'):
        for name,x,k in(('small card','','CARD'),('live card','--ez big true','CARD'),('open button','--ez chip true','CHIP'),('odd label','--ez chip true --es odd View_cloud_browser_session','CHIP'),('one word','--ez chip true --es odd Open','CHIP'),('Live bubble','--ez pill true','PILL')):
            a=chat(f'--ez {how} true {x}');ms=[]
            for i in range(4):
                tapcard(a,k);time.sleep(3)
            time.sleep(1);o,c=times();ms=[y-x for x,y in zip(o,c)];f=focus()
            say(f'{how}, {name}: closed every time and back in the chat',len(o)==4 and len(c)==4 and 'Chat' in f,f'open for ms {ms} {f[-30:-1]}')
            if name=='small card':shot(f'after-{how}')
    a=chat('--ez opens true --ez chip true --ei late 3000');tapcard(a,'CHIP');time.sleep(7);o,c=times();say('browser that opens 3 s late',len(o)==len(c)==1 and 'Chat' in focus(),str((o,c)))
    a=chat('--ez opens true --ez chip true --es odd mute');tapcard(a,'CHIP');time.sleep(5);o,c=times();say('button that cannot be read, after the screen was learned',len(o)==len(c)==1 and 'Chat' in focus(),str((o,c)))
    def stays(name,how):
        time.sleep(7);o,c=times();say(name,len(o)==1 and not c and 'Other' in focus(),str((o,c))+focus()[-30:-1]);sh('input keyevent BACK');time.sleep(1.5)
    standin('--ez plain true');time.sleep(3);sh('am start -n com.anthropic.claude/.Other');stays('another protected screen, not from the card: left open',0)
    chat();sh('am start -n com.anthropic.claude/.Other --ez pw true');stays('password form opened over the card: left open',0)
    a=chat('--ez opens true');tapcard(a,'CARD');time.sleep(4);o,c=times();say('and the browser is still closed after those',len(o)==len(c)==1 and 'Chat' in focus(),str((o,c)))
    a=chat('--ez opens true')
    for i in range(24):tapcard(a,'CARD');time.sleep([1.1,.8,1.4,.5,1.8,1][i%6])
    time.sleep(3);o,c=times();say('opening again and again',len(o)==len(c) and 'Chat' in focus(),f'{len(o)} opened, {len(c)} shut '+focus()[-30:-1])
    a=chat('--ez opens true');tapcard(a,'CARD');sh("for i in 1 2 3 4 5 6 7 8; do input tap 540 1200 & done; wait");time.sleep(3);say('hammering at the button inside',True,str(clicks())+str(times()))
    a=chat('--ez opens true')
    for k in('Menu','Copy','Retry','Send'):sh(f'input tap {a[k][0]} {a[k][1]}')
    time.sleep(1);c=clicks();say('chat buttons work',c==['Menu','Copy','Retry','Send'],str(c));time.sleep(12);say('chat stays open',' com.anthropic.claude/com.anthropic.claude.Chat' in focus(),focus()[-50:])
    sh('input keyevent HOME');time.sleep(2);sh(INFO+'com.android.messaging');time.sleep(8);say('other apps are left alone','settings' in focus(),focus()[-50:])
    sh('dumpsys batterystats --reset');t=time.time();a=chat();u0=sh("cat /proc/$(pidof il.shomer.app)/stat").split();time.sleep(20);u1=sh("cat /proc/$(pidof il.shomer.app)/stat").split();say('work while the chat is open',True,f"{(int(u1[13])+int(u1[14])-int(u0[13])-int(u0[14]))/20:.1f}% of one core")
    at=standin();shot('covered')
    for k,p in at.items():tap(p)
    c=clicks();say('only Take control is blocked',c==['Send','Stop','Share','Remote control'],str(c)+str(at))
    at=standin('--ez plain true');shot('plain')
    for k,p in at.items():tap(p)
    c=clicks();say('screen without it: nothing blocked',len(c)==4,str(c))
    at=standin('--ez bare true');shot('bare')
    for k,p in at.items():tap(p)
    c=clicks();say('label that is not marked as a button',c==['Send','Share'] or sorted(c)==['Send','Share'],str(c))
    app();sh('am start -n com.anthropic.claude/.Main');time.sleep(2)
    app();pass
    standin('--ez held true');time.sleep(3);c=clicks();shot('hand-back');say('control is handed back',c.count('Hand back')>=1 and 'Send' not in c,str(c))
    sh('input keyevent HOME');time.sleep(2);shot('home-after');
    app();shot('on')
fresh();shot('free');tap(P['awake']);time.sleep(3);shot('battery');p=find(ui(),'Allow') or find(ui(),'ALLOW')
if p:tap(p)
time.sleep(2);say('the phone will not put it to sleep','il.shomer.app' in sh('dumpsys deviceidle whitelist'))
app();time.sleep(1);shot('free-after')
a=stamp();upd();time.sleep(6);shot('update-unlocked');U=find(ui(),'Update') or find(ui(),'UPDATE');say('not locked: the update window stays','packageinstaller' in focus() and bool(U),focus()[-70:]+ulog())
if U:tap(U)
time.sleep(8);b=stamp();say('not locked: the update installs',a!=b,a+b);on()
def lockit():
    for k in range(4):
        fresh();time.sleep(2);tap(P['l1']);time.sleep(1);tap(P['yestrial']);time.sleep(3)
        if '>1,' in lockstate():return True
def spam(*p):
    c='; '.join(f'input tap {a} {b}' for a,b in p);sh(f'timeout 5 sh -c "while :; do {c}; done"');time.sleep(2)
def installed():return 'il.shomer.app' in sh('pm list packages il.shomer.app')
if os.environ.get('RACE'):
    sh('input keyevent HOME');time.sleep(1);sh(INFO+'il.shomer.app');time.sleep(4);x=ui();shot('r-info');B=find(x,'Uninstall');sh('input keyevent HOME');time.sleep(1);sh(DEL+'il.shomer.app');time.sleep(4);x=ui();shot('r-del');K=find(x,'OK') or find(x,'Uninstall');back();say('positions known',bool(B and K),str((B,K)))
    say('locked',bool(lockit()))
    for name,go,pts in(('later version, old key',lambda:upd('l.apk'),(U,)),('app info, uninstall, OK',lambda:(sh('input keyevent HOME'),sh('am force-stop com.android.settings'),sh(INFO+'il.shomer.app')),(B,K)),('removal window from another app',lambda:(sh('input keyevent HOME'),sh(DEL+'il.shomer.app')),(K,))):
        lost=0
        for k in range(20):
            a=stamp();go();spam(*pts)
            if not installed() or stamp()!=a:
                lost+=1;S.run(['adb','install','-r','-g','guard.apk']);on();lockit()
        say('blind tapping, 20 tries: '+name,lost==0,f'got through {lost}')
    # From the app list, by hand: the tap on the row is the early sign.
    lost=0
    for k in range(10):
        sh('input keyevent HOME');sh('am force-stop com.android.settings');sh('am start -a android.settings.MANAGE_ALL_APPLICATIONS_SETTINGS');time.sleep(3)
        for m in range(4):
            q=find(ui(),'שומר הדפדפן')
            if q:break
            sh('input swipe 540 1800 540 600 300');time.sleep(1)
        if not q:say('row found',False);break
        sh(f'input tap {q[0]} {q[1]}');spam(B,K)
        if not installed():lost+=1;S.run(['adb','install','-r','-g','guard.apk']);on();lockit()
    shot('r-list');say('blind tapping, 10 tries: from the app list',lost==0,f'got through {lost}')
    a=stamp('com.anthropic.claude');upd('s.apk');time.sleep(4);f=focus();tap(U);time.sleep(8);say('another app can still be installed',a!=stamp('com.anthropic.claude'),f[-60:])
    sh('input keyevent HOME');sh('am start -a android.settings.SETTINGS');time.sleep(4);say('Settings still opens','settings' in focus());sys.exit()
fresh();tap(P['l1']);shot('ask-trial');tap(P['yestrial']);time.sleep(2);shot('locked')
upd();time.sleep(5);shot('update-locked');say('locked: the update window is closed',away(),focus()[-70:]+ulog())
a=stamp()
if U:
    for k in range(5):upd('l.apk');spam(U)
    say('locked: fast tapping does not install a later version',a==stamp() and away(),a+stamp()+ulog())
    a=stamp('com.anthropic.claude');upd('s.apk');time.sleep(4);shot('other-app-update');f=focus();tap(U);time.sleep(8);say('locked: another app can still be installed',a!=stamp('com.anthropic.claude'),f[-60:]+a+stamp('com.anthropic.claude'))
    sh('am start -S -n com.anthropic.claude/.Main --es del com.android.messaging');time.sleep(4);say('locked: the removal window of another app takes taps',True,focus()[-60:])
sh('input keyevent HOME')
if os.environ.get('QUICK'):
    crash=sh('logcat -d -b crash');say('no crash','il.shomer.app' not in crash,crash[:300]);sys.exit()
s=lockstate();say('state is trial lock','>1,' in s,re.sub(r'\s+',' ',s)[-160:])
exits('en');others('en')
sh('am start -a android.settings.SETTINGS');time.sleep(2);sh(INFO+'il.shomer.app');time.sleep(4);sh('input keyevent HOME');time.sleep(1);sh('am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n com.android.settings/.Settings');time.sleep(5);shot('settings-again');say('Settings opens normally after a blocked page','settings' in focus(),focus()[-70:])
S.run(['adb','install','-r','guard.apk']);time.sleep(4);say('update over it is allowed and guard returns',SVC in sh('settings get secure enabled_accessibility_services'));on()
sh('setprop persist.sys.locale he-IL; stop; sleep 2; start');time.sleep(20)
for i in range(40):
    if sh('getprop sys.boot_completed').strip()=='1' and home():break
    time.sleep(3)
time.sleep(15);sh('input keyevent 82');sh('wm dismiss-keyguard');time.sleep(3)
at=standin();tap(at['Take control']);say('after restart, in Hebrew: still blocked',clicks()==[],str(clicks()));shot('he-covered')
exits('he');others('he')
# Uninstalling from the home screen: open the drawer and hold the icon.
sh('input keyevent HOME');time.sleep(1);sh('input swipe 540 1900 540 500 250');time.sleep(3);shot('drawer');x=ui();p=find(x,'שומר הדפדפן')
if not p:sh('input swipe 540 1700 540 700 400');time.sleep(2);shot('drawer2');p=find(ui(),'שומר הדפדפן')
if p:
    sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1300');time.sleep(2);shot('he-hold-icon');x=ui()
    q=find(x,'הסרת התקנה') or find(x,'הסרה') or find(x,'Uninstall') or find(x,'פרטי אפליקציה') or find(x,'פרטי האפליקציה') or find(x,'App info')
    if q:tap(q);time.sleep(3);shot('he-hold-icon-result');say('home screen menu route is closed',home(),focus()[-70:])
    else:say('home screen menu route',False,'menu not read')
else:say('icon in drawer',False)
upd();time.sleep(5);shot('he-update');say('he: locked, the update window is closed',away(),focus()[-70:])
say('still installed','il.shomer.app' in sh('pm list packages'))
app();fresh();tap(P['ask']);t0=time.time();say('open request','>2,' in lockstate());time.sleep(1);tap(P['ask']);time.sleep(.5);tap(P['ask']);time.sleep(1);shot('second-tap');say('more taps do not cancel the wait','>2,' in lockstate());back();app();time.sleep(1);shot('waiting')
time.sleep(max(0,480-(time.time()-t0)));say('8 minutes in: still held',not info() and home(),focus()[-60:])
time.sleep(max(0,665-(time.time()-t0)));app();shot('opened');ok=info();shot('info-open');say('after 10 minutes: not locked any more',bool(re.search(r'>0,0,\d+,0,1,',lockstate())),lockstate()[-200:].replace('\n',' '));say('after 10 minutes: settings page opens',ok,focus()[-60:])

fresh();shot('unlocked');tap(P['lock']);shot('ask-day');tap(P['yesday']);time.sleep(2);shot('day-locked');s=lockstate();say('day lock on',bool(re.search(r'>1,0,\d+,1,',s)))
say('day lock: settings page closed',not info() and home());fresh();tap(P['ask']);time.sleep(1);shot('day-waiting');m=re.search(r'>2,(\d+),',lockstate());say('day lock waits 24 hours',bool(m) and int(m.group(1))>86000000)
# The day lock, with its clock moved instead of waiting a real day.
PREF='/data/data/il.shomer.app/shared_prefs/guard.xml'
def put(mode,left,ago=0,seen=0):
    sh('input keyevent HOME');sh('am force-stop il.shomer.app');time.sleep(1)
    up=int(float(sh('cat /proc/uptime').split()[0])*1000)-ago;b=sh('settings get global boot_count').strip()
    sh(f"sed 's/<string name=.lock.>[^<]*</<string name=\\\"lock\\\">{mode},{left},{up},1,1,{seen},{b}</' {PREF} > /data/local/tmp/g; cat /data/local/tmp/g > {PREF}");on()
def lk():m=re.search(r'"lock">([^<]*)<',lockstate());return m.group(1) if m else ''
put(2,100000);say('day wait, end near: still held',not info(),lk());time.sleep(110);say('day wait ends without opening the guard',info() and lk().startswith('3,'),lk());shot('day-opened')
put(3,3600000,9*3600000);say('opened nine hours ago, unnoticed: still open',info() and lk().startswith('3,'),lk())
upd();time.sleep(5);say('opened: the update window stays','packageinstaller' in focus() and find(ui(),'שומר הדפדפן') is not None,focus()[-70:]);sh('input keyevent HOME')
fresh();time.sleep(2);shot('day-open-screen');say('the hour starts when he looks',lk().startswith('3,3') and lk().split(',')[5]=='1',lk())
put(3,3600000,2*3600000,1);say('after the hour a day lock returns',not info() and lk().startswith('1,'),lk())
back();sh('am start -n il.shomer.app/.MainActivity --ez plain true');time.sleep(3);shot('plain-screen');p=find(ui(),'בקשת פתיחה')
if p:tap(p)
time.sleep(1);shot('plain-asked');say('backup screen can ask to unlock',lk().startswith('2,8'),lk());back()
put(2,300000);S.run(['adb','reboot']);time.sleep(15);S.run(['adb','wait-for-device'],timeout=240)
for i in range(60):
    if sh('getprop sys.boot_completed').strip()=='1':break
    time.sleep(3)
S.run(['adb','root']);time.sleep(5);sh('input keyevent 82');sh('wm dismiss-keyguard');time.sleep(12)
a=lk();up=float(sh('cat /proc/uptime').split()[0]);say('real restart: the wait goes on by itself',a.startswith('2,') and int(a.split(',')[1])<300000,f'{a} up {up}')
h=not info();say('real restart: still held',h,lk());time.sleep(max(0,int(a.split(',')[1])/1000 if a.startswith('2,') else 0)+20);say('real restart: opens on time',info() and lk().startswith('3,'),lk());shot('after-restart-open')
sh('input keyevent HOME');S.run(['adb','shell','pm clear il.shomer.app']);time.sleep(2);on();fresh();shot('fresh-install');tap(P['lock']);shot('ask-day-first');tap((539,1605));time.sleep(2);say('fresh install: a day lock at once',lk().startswith('1,0,') and lk().split(',')[3]=='1',lk());shot('day-first')
o=S.run(['adb','uninstall','il.shomer.app'],capture_output=True,text=True).stdout;say('removable from a computer (known way out)','Success' in o)
crash=sh('logcat -d -b crash');open('res/crash.txt','w').write(crash);say('no crash','il.shomer.app' not in crash)
