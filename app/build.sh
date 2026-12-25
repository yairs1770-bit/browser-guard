set -e; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; rm -rf out; mkdir -p out/c out/t
javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath $J -d out/c src/il/shomer/app/*.java 2>&1 | grep -v -E 'Picked|warning' || true
dalvik-exchange --dex --min-sdk-version=24 --output=out/classes.dex out/c 2>&1 | grep -v Picked || true
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J --min-sdk-version 34 --target-sdk-version 34 -0 arsc -F out/u.apk
(cd out && aapt add u.apk classes.dex >/dev/null); python3 patch.py out/u.apk out/p.apk; zipalign -f 4 out/p.apk out/a.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass ${KEYPASS:-changeit} -keypass ${KEYPASS:-changeit} -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Shomer 2>/dev/null
apksigner sign --ks key.jks --ks-pass pass:${KEYPASS:-changeit} --out out/Shomer.apk out/a.apk 2>&1 | grep -v Picked || true
