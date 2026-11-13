from pathlib import Path
import xml.etree.ElementTree as E
import subprocess, zipfile, shutil, os, argparse, json, hashlib
from android_build_config import CONFIG, sdk_root, build_tools
parser=argparse.ArgumentParser(description='Reproducible SDK build from locally cached AndroidX dependencies.')
parser.add_argument('--release',action='store_true',help='Optimize and shrink with R8; disable debug features.')
parser.add_argument('--local-signing',action='store_true',help='Explicitly use the development key for local release testing, never store distribution.')
parser.add_argument('--output-dir',type=Path,help='Isolate build outputs, for example artifacts/play-build.')
options=parser.parse_args()
if options.release and not options.local_signing:
 for name in ['ROOM_SIGNING_KEYSTORE','ROOM_SIGNING_ALIAS','ROOM_SIGNING_STORE_PASSWORD','ROOM_SIGNING_KEY_PASSWORD']:
  if not os.environ.get(name):parser.error(name+' is required for a distribution build; --local-signing is available for local verification.')
version_file=Path(__file__).resolve().parents[1]/'launcher/version.properties'
version_values=dict(line.split('=',1) for line in version_file.read_text().splitlines() if line and not line.startswith('#'))
app_version=version_values['versionName'];app_version_code=int(version_values['versionCode'])
site=json.loads((version_file.parents[1]/'web/site.json').read_text())
catalog_url=os.environ.get('ROOM_PUBLIC_THEME_API_URL') or site['origin']+'/api/public/themes'
if options.release and not options.local_signing and not catalog_url:parser.error('ROOM_PUBLIC_THEME_API_URL is required for distribution.')
if catalog_url:
 from urllib.parse import urlsplit
 import ipaddress
 parsed=urlsplit(catalog_url)
 if parsed.username or parsed.password or parsed.query or parsed.fragment or not parsed.hostname:parser.error('Use a plain public theme API URL.')
 if options.release and not options.local_signing:
  try: ipaddress.ip_address(parsed.hostname);numeric=True
  except ValueError:numeric=False
  if parsed.path!='/api/public/themes' or numeric or '.' not in parsed.hostname or parsed.hostname.endswith(('.local','.localhost')):parser.error('Distribution builds require your public HTTPS /api/public/themes URL.')
 if parsed.scheme!='https':
  try: local_api=ipaddress.ip_address(parsed.hostname).is_private and not ipaddress.ip_address(parsed.hostname).is_loopback
  except ValueError:local_api=False
  if not (options.local_signing and parsed.scheme=='http' and local_api):parser.error('Use HTTPS, or a private HTTP address with explicit local signing.')
root=Path.cwd(); artifact_dir=(options.output_dir or root/'artifacts').resolve(); artifact_dir.mkdir(parents=True,exist_ok=True)
sdk=sdk_root(); tools=build_tools(); platform=sdk/f"platforms/android-{CONFIG['compileSdk']}/android.jar"; cache=Path.home()/'.gradle/caches/modules-2/files-2.1'; out=artifact_dir/'manual-android'; out.mkdir(parents=True,exist_ok=True)
# Keep generated output clean when changing Java namespaces.
for folder in ['classes','dex','generated']:
 shutil.rmtree(out/folder, ignore_errors=True)
ns={'m':'http://maven.apache.org/POM/4.0.0'}
selected={};queue=[('androidx.recyclerview','recyclerview','1.3.2'),('androidx.dynamicanimation','dynamicanimation','1.0.0')]
def version(s): return tuple(int(x) if x.isdigit() else x for x in __import__('re').findall(r'\d+|[a-zA-Z]+',s))
while queue:
 g,a,v=queue.pop(0); key=(g,a); folder=cache/g/a
 if not folder.exists(): raise RuntimeError('Missing cached dependency '+':'.join((g,a,v)))
 available=list(folder.iterdir()); target=folder/v.strip('[]')
 if not target.exists(): target=max(available,key=lambda p:version(p.name))
 if key in selected and version(selected[key].name)>=version(target.name): continue
 selected[key]=target
 poms=list(target.glob('*/*.pom'))
 if not poms: continue
 tree=E.parse(poms[0]).getroot()
 for dep in tree.findall('m:dependencies/m:dependency',ns):
  def val(k): return dep.findtext('m:'+k,default='',namespaces=ns)
  if val('scope') in ('test','provided') or val('optional')=='true':continue
  if val('groupId') and val('version'):queue.append((val('groupId'),val('artifactId'),val('version')))
print('Resolved dependencies:',','.join(g+':'+a+':'+p.name for (g,a),p in selected.items()),flush=True)
def run(args): print(Path(str(args[0])).name, ' '.join(map(str,args[1:4])),flush=True); subprocess.run(list(map(str,args)),check=True)
libs=[];res=[];packages=[]
for (g,a),p in selected.items():
 aars=list(p.glob('*/*.aar'));jars=list(p.glob('*/*.jar'))
 if aars:
  dest=out/'dependencies'/a;dest.mkdir(parents=True,exist_ok=True)
  with zipfile.ZipFile(aars[0]) as z:z.extractall(dest)
  libs.extend(dest.glob('classes.jar'));libs.extend((dest/'libs').glob('*.jar'))
  manifest=dest/'AndroidManifest.xml'
  if manifest.exists():
   package=E.parse(manifest).getroot().get('package')
   if package:packages.append(package)
  if (dest/'res').exists() and any((dest/'res').rglob('*.*')):
   zipped=out/(a+'-res.zip');run([tools/'aapt2','compile','--dir',dest/'res','-o',zipped]);res.append(zipped)
 elif jars:libs.append(jars[0])
for item in json.loads((root/'launcher/app/libs/checksums.json').read_text()):
 dependency=root/'launcher/app/libs'/item['file']
 if hashlib.sha256(dependency.read_bytes()).hexdigest()!=item['sha256']:raise RuntimeError('Dependency checksum mismatch: '+str(dependency))
 libs.append(dependency)
manifest=E.parse(root/'launcher/app/src/main/AndroidManifest.xml'); mr=manifest.getroot();mr.set('package','com.room.tv')
android='{http://schemas.android.com/apk/res/android}';tools_ns='{http://schemas.android.com/tools}'
for el in mr.iter():
 for attr,value in list(el.attrib.items()):
  if attr.startswith(tools_ns):del el.attrib[attr];continue
  value=value.replace('${applicationId}','com.room.tv')
  if attr==android+'name' and value.startswith('.'):value='com.room.tv'+value
  el.set(attr,value)
app=mr.find('application');app.set(android+'debuggable','false' if options.release else 'true');app.set(android+'hardwareAccelerated','true');app.set(android+'usesCleartextTraffic','true' if not options.release or options.local_signing and catalog_url.startswith('http://') else 'false')
mr.insert(0,E.Element('uses-sdk',{android+'minSdkVersion':CONFIG['minSdk'],android+'targetSdkVersion':CONFIG['targetSdk']}))
assert list(mr).index(mr.find('uses-sdk')) < list(mr).index(app), 'SDK declaration must precede application parsing'
assert app.get(android+'hardwareAccelerated')=='true'
E.register_namespace('android','http://schemas.android.com/apk/res/android');manifest_path=out/'AndroidManifest.xml';manifest.write(manifest_path,encoding='utf-8',xml_declaration=True)
appres=out/'app-res.zip';run([tools/'aapt2','compile','--dir',root/'launcher/app/src/main/res','-o',appres])
gen=out/'generated';gen.mkdir(exist_ok=True);resource_apk=out/'resources.apk'
args=[tools/'aapt2','link','-o',resource_apk,'--manifest',manifest_path,'-I',platform,'--java',gen,'--custom-package','com.room.tv','--extra-packages',':'.join(packages),'--auto-add-overlay','--version-code',str(app_version_code),'--version-name',app_version,'--proguard',out/'resource-keep.pro']
for r in res:args+=['-R',r]
args+=['-R',appres];run(args)
build=gen/'com/room/tv/BuildConfig.java';build.parent.mkdir(parents=True,exist_ok=True)
build.write_text('package com.room.tv; public final class BuildConfig { public static final boolean DEBUG='+str(not options.release).lower()+'; public static final String APPLICATION_ID="com.room.tv"; public static final String VERSION_NAME="'+app_version+'"; public static final int VERSION_CODE='+str(app_version_code)+'; public static final String PUBLIC_THEME_API_URL='+json.dumps(catalog_url)+'; public static final boolean ALLOW_LOCAL_THEME_API='+str(options.local_signing or not options.release).lower()+'; }')
classes=out/'classes';classes.mkdir(exist_ok=True)
sources=list((root/'launcher/app/src/main/java').rglob('*.java'))+list(gen.rglob('*.java'))
cp=os.pathsep.join(map(str,[platform,*libs]))
argfile=out/'javac.args';argfile.write_text('\n'.join('"'+str(p)+'"' for p in sources))
run(['javac','-encoding','UTF-8','-source','17','-target','17','-classpath',cp,'-d',classes,'@'+str(argfile)])
jar=out/'app.jar';run(['jar','cf',jar,'-C',classes,'.'])
dex=out/'dex';dex.mkdir(exist_ok=True)
if options.release:
 keep=out/'release-keep.pro'
 keep.write_text("""-dontobfuscate
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep public class * extends android.app.Activity { public <init>(); }
-keep public class * extends android.app.Service { public <init>(); }
-keep public class * extends android.content.BroadcastReceiver { public <init>(); }
-keep public class * extends android.content.ContentProvider { public <init>(); }
-keepclassmembers class * extends android.view.View { public <init>(android.content.Context, android.util.AttributeSet); }
-keepclassmembers class **$R$* { public static <fields>; }
-keep class org.slf4j.nop.** { *; }
-keep enum javax.jmdns.** { *; }
-dontwarn org.jetbrains.annotations.**
-dontwarn org.intellij.lang.annotations.**
""")
 args=['java','-Xmx2g','-cp',tools/'lib/d8.jar','com.android.tools.r8.R8','--release','--min-api',CONFIG['minSdk'],'--lib',platform,'--pg-conf',keep,'--pg-conf',out/'resource-keep.pro','--output',dex]
 for rules in (out/'dependencies').glob('*/proguard.txt'):args+=['--pg-conf',rules]
 args+=[jar,*libs];run(args)
else:run([tools/'d8','--min-api',CONFIG['minSdk'],'--lib',platform,'--output',dex,jar,*libs])
unsigned=out/'unsigned.apk';shutil.copy2(resource_apk,unsigned)
with zipfile.ZipFile(unsigned,'a',compression=zipfile.ZIP_DEFLATED) as z:
 for p in dex.glob('*.dex'):z.write(p,p.name)
 for p in (root/'launcher/app/src/main/assets').rglob('*'):
  if p.is_file():z.write(p,'assets/'+str(p.relative_to(root/'launcher/app/src/main/assets')))
aligned=out/'aligned.apk';run([tools/'zipalign','-f','4',unsigned,aligned])
apk=artifact_dir/'room.apk'
if options.release and not options.local_signing:
 signing=['--ks',os.environ['ROOM_SIGNING_KEYSTORE'],'--ks-pass','env:ROOM_SIGNING_STORE_PASSWORD','--key-pass','env:ROOM_SIGNING_KEY_PASSWORD','--ks-key-alias',os.environ['ROOM_SIGNING_ALIAS']]
else:signing=['--ks',Path.home()/'.android/debug.keystore','--ks-pass','pass:android','--key-pass','pass:android','--ks-key-alias','androiddebugkey']
run([tools/'apksigner','sign',*signing,'--out',apk,aligned]);run([tools/'apksigner','verify','--verbose',apk]);run(['python3',root/'scripts/check-apk.py',apk]);run([tools/'aapt','dump','badging',apk])
shutil.copy2(apk,artifact_dir/'room-preview.apk')
if options.release and options.local_signing:shutil.copy2(apk,artifact_dir/'room-local-release.apk')
metadata=dict(applicationId='com.room.tv',version=app_version,versionCode=app_version_code,channel='release' if options.release and not options.local_signing else 'local-release' if options.release else 'debug',signing='distribution' if options.release and not options.local_signing else 'development',minAndroid=8,size=apk.stat().st_size,sha256=hashlib.sha256(apk.read_bytes()).hexdigest(),playStoreUrl=None)
(artifact_dir/'release.json').write_text(json.dumps(metadata,indent=2)+'\n')
print('APK:',apk,apk.stat().st_size,metadata['channel'],flush=True)
