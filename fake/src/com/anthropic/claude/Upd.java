package com.anthropic.claude;
import android.app.*; import android.content.*; import android.content.pm.PackageInstaller; import android.os.Bundle; import android.util.Log; import java.io.*;
/** Asks the phone to install files/g.apk, the way a file manager does. */
public class Upd extends Activity {
  @Override protected void onCreate(Bundle b){super.onCreate(b);if(b==null)go();}
  void go(){try{
    PackageInstaller p=getPackageManager().getPackageInstaller();int id=p.createSession(new PackageInstaller.SessionParams(1));PackageInstaller.Session s=p.openSession(id);
    InputStream i=new FileInputStream(new File(getFilesDir(),getIntent().getStringExtra("f")==null?"g.apk":getIntent().getStringExtra("f")));OutputStream o=s.openWrite("a",0,-1);byte[] d=new byte[65536];int n;while((n=i.read(d))>0)o.write(d,0,n);s.fsync(o);o.close();i.close();
    s.commit(PendingIntent.getActivity(this,id,new Intent(this,Upd.class),0x02000000|PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
  }catch(Exception e){Log.i("STANDIN","UPD "+e);}}
  @Override protected void onNewIntent(Intent i){int st=i.getIntExtra(PackageInstaller.EXTRA_STATUS,99);Log.i("STANDIN","UPD status "+st+" "+i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
    if(st==-1)startActivity((Intent)i.getParcelableExtra(Intent.EXTRA_INTENT));}
}
