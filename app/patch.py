# The old build tools do not know android:canTakeScreenshot (0x0101060f), so a stand-in attribute is written and its id replaced.
import zipfile,sys
a,b=sys.argv[1:]
z=zipfile.ZipFile(a);o=zipfile.ZipFile(b,"w");n=0
for i in z.infolist():
    d=z.read(i)
    if i.filename=="res/xml/guard.xml":
        n=d.count(bytes.fromhex("d9030101")) ; d=d.replace(bytes.fromhex("d9030101"),bytes.fromhex("0f060101"))
    o.writestr(i,d,i.compress_type)
o.close();assert n==1,n
