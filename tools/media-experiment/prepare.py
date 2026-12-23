"""Prepare an Apktool -s decode of the unmodified ARM64 release, in a scratch folder."""
from pathlib import Path
import hashlib, re, sys
source, root = map(Path, sys.argv[1:])
if hashlib.sha256(source.read_bytes()).hexdigest() != '17b40a124b8b238e25c6e5831e66dca49772f35bea145e5e6ec5499668848957':
    raise ValueError('Unsupported release. Check the session fields before updating.')
p = root/'AndroidManifest.xml'
s = p.read_text(encoding='utf8')
assert 'package="com.nuvio.app"' in s and 'android:debuggable=' not in s
s = s.replace('package="com.nuvio.app"', 'package="com.nuvio.app.media"', 1)
s = s.replace('com.nuvio.app.DYNAMIC_RECEIVER_', 'com.nuvio.app.media.DYNAMIC_RECEIVER_')
s = s.replace('android:authorities="com.nuvio.app.', 'android:authorities="com.nuvio.app.media.')
s = s.replace('<application ', '''<queries><package android:name="com.google.android.projection.gearhead"/></queries>
    <application android:debuggable="true" ''', 1)
s = s.replace('</application>', '''    <meta-data android:name="com.google.android.gms.car.application" android:resource="@xml/nuvio_auto_media"/>
        <service android:name="experiment.media.NowPlayingBrowser" android:exported="true">
            <intent-filter>
                <action android:name="android.media.browse.MediaBrowserService"/>
            </intent-filter>
        </service>
    </application>''')
p.write_text(s, encoding='utf8')
(root/'res/xml/nuvio_auto_media.xml').write_text('<automotiveApp><uses name="media"/></automotiveApp>',encoding='utf8')
for p in root.glob('res/values*/strings.xml'):
    s = p.read_text(encoding='utf8')
    if 'name="app_name"' in s:
        p.write_text(re.sub(r'(<string name="app_name"[^>]*>)[^<]*',r'\1Nuvio Media Debug',s),encoding='utf8')
# Preserve the compiled resource namespace used by code in the original APK.
p = root/'apktool.yml'
s = p.read_text(encoding='utf8').replace('  packageId: 127','  packageId: 127\n  packageName: com.nuvio.app')
p.write_text(s,encoding='utf8')
