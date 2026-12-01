"""Verify the packaged manifest, not just the source XML, before any APK is installed."""
from pathlib import Path
import argparse,os,subprocess,re,tempfile,zipfile
from android_build_config import CONFIG, build_tools
parser=argparse.ArgumentParser();parser.add_argument('apk',type=Path);args=parser.parse_args()
tools=build_tools()
aapt=tools/'aapt'
manifest=subprocess.check_output([str(aapt),'dump','xmltree',str(args.apk),'AndroidManifest.xml'],text=True)
lines=manifest.splitlines();sdk_index=next(i for i,line in enumerate(lines) if 'E: uses-sdk ' in line);app_index=next(i for i,line in enumerate(lines) if 'E: application ' in line)
if sdk_index>=app_index:raise SystemExit('FAIL: uses-sdk occurs after application; Android may disable hardware rendering.')
app_block=[]
for line in lines[app_index+1:]:
 if 'E:' in line:break
 app_block.append(line)
if not any('android:hardwareAccelerated' in line and ('0xffffffff' in line or 'true' in line) for line in app_block):raise SystemExit('FAIL: application must explicitly enable hardware acceleration.')
if not any('targetSdkVersion' in line and hex(int(CONFIG['targetSdk'])) in line for line in lines[sdk_index:app_index]):raise SystemExit('FAIL: packaged target SDK must be '+CONFIG['targetSdk']+'.')
if not any('android:enableOnBackInvokedCallback' in line and ('0x0' in line or 'false' in line) for line in app_block):raise SystemExit('FAIL: preserve TV remote Back handling when targeting API 36.')
print('PASS packaged SDK order, SDK target and hardware acceleration')
badging=subprocess.check_output([str(aapt),'dump','badging',str(args.apk)],text=True)
if any(line.startswith(('uses-feature:', 'uses-implied-feature:')) and 'android.hardware.screen.landscape' in line for line in badging.splitlines()):raise SystemExit('FAIL: landscape must be optional so Play does not exclude TVs.')
if "uses-feature-not-required: name='android.hardware.screen.landscape'" not in badging:raise SystemExit('FAIL: packaged manifest must explicitly make landscape optional.')
print('PASS optional landscape hardware feature')
# EnumMap uses reflection on Android. Check the optimized DEX, since a debug/JVM
# test cannot catch R8 removing JmDNS's enum factories.
with tempfile.TemporaryDirectory(prefix='room-dex-check-') as folder:
 with zipfile.ZipFile(args.apk) as apk:
  dex=Path(folder)/'classes.dex';dex.write_bytes(apk.read('classes.dex'))
 # DEX strings use modified UTF-8, including surrogate encodings for emoji.
 # Preserve undecodable bytes as escapes; class/method tokens checked below
 # are ASCII and must still match exactly.
 output=subprocess.check_output([str(tools/'dexdump'),str(dex)],text=True,encoding='utf-8',errors='backslashreplace')
 blocks=re.split(r'(?m)^Class #\d+',output)
 fields=next((block for block in blocks if "Class descriptor  : 'Ljavax/jmdns/ServiceInfo$Fields;'" in block),None)
 if fields is None or "name          : 'values'" not in fields:raise SystemExit('FAIL: JmDNS enum factories were stripped; local discovery will crash on Android.')
 print('PASS optimized Bonjour enum factories')
