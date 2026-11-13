#!/usr/bin/env python3
"""Build and verify a signed Play bundle with the SDK and Google's bundletool.

Uses locally cached AndroidX dependencies. Does not run Gradle lint, upload files,
install an app, or modify the development APK at artifacts/room.apk.
"""
from pathlib import Path
import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile
from android_build_config import CONFIG, sdk_root

root = Path(__file__).resolve().parents[1]
artifacts = root/'artifacts'
work = artifacts/'play-build'
work.mkdir(parents=True, exist_ok=True)
signing = ['ROOM_SIGNING_KEYSTORE', 'ROOM_SIGNING_ALIAS', 'ROOM_SIGNING_STORE_PASSWORD', 'ROOM_SIGNING_KEY_PASSWORD']
env = dict(os.environ)
if not any(env.get(name) for name in signing):
    env.update(json.loads((artifacts/'signing/room-upload-credentials.json').read_text()))
for name in signing:
    if not env.get(name):
        raise SystemExit(name+' must be configured.')
if not Path(env['ROOM_SIGNING_KEYSTORE']).is_file():
    raise SystemExit('The upload keystore does not exist.')
sdk = sdk_root()
env['ANDROID_HOME'] = str(sdk)
jdk = Path(env.get('JAVA_HOME', '/Library/Java/JavaVirtualMachines/zulu-17.jdk/Contents/Home'))
env['JAVA_HOME'] = str(jdk)
node = Path.home()/'.nvm/versions/node/v24.9.0/bin'
env['PATH'] = os.pathsep.join([str(jdk/'bin'), str(node), env.get('PATH','')])
tool = artifacts/'tools/bundletool-all-1.18.3.jar'
expected = 'a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29'
if not tool.is_file() or hashlib.sha256(tool.read_bytes()).hexdigest() != expected:
    raise SystemExit('Download the verified Google bundletool 1.18.3 release into artifacts/tools first.')

def run(args, capture=False):
    args = [str(value) for value in args]
    print('Running '+Path(args[0]).name+' '+args[1], flush=True)
    return subprocess.run(args, cwd=root, env=env, check=True, text=True, capture_output=capture)

def bundle(*args, capture=False):
    return run([jdk/'bin/java', '-jar', tool, *args], capture)

# Use Google's Maven AAPT2, as required by the bundletool build documentation.
aapt_version=CONFIG['aapt2Version']
maven=artifacts/'tools'/f'aapt2-{aapt_version}-osx.jar'
if not maven.is_file():
    cache=Path.home()/'.gradle/caches/modules-2/files-2.1/com.android.tools.build/aapt2'/aapt_version
    maven=next(cache.glob(f'*/aapt2-{aapt_version}-osx.jar'))
if hashlib.sha256(maven.read_bytes()).hexdigest()!=CONFIG['aapt2Sha256']:
    raise SystemExit('Maven AAPT2 checksum differs.')
aapt = artifacts/'tools'/f'aapt2-{aapt_version}'
with zipfile.ZipFile(maven) as archive:
    aapt.write_bytes(archive.read('aapt2'))
aapt.chmod(0o755)

run(['npm', '--prefix', root/'web', 'run', 'build:tv'])
run([sys.executable, root/'scripts/build-android-local.py', '--release', '--output-dir', work])
compiled = work/'manual-android'
proto = compiled/'resources-proto.apk'
run([aapt, 'convert', '--output-format', 'proto', '-o', proto, compiled/'resources.apk'])
module = work/'base.zip'
with zipfile.ZipFile(proto) as source, zipfile.ZipFile(module, 'w', zipfile.ZIP_DEFLATED) as output:
    for entry in source.infolist():
        if entry.is_dir():
            continue
        name = 'manifest/AndroidManifest.xml' if entry.filename == 'AndroidManifest.xml' else entry.filename
        output.writestr(name, source.read(entry))
    for dex in sorted((compiled/'dex').glob('*.dex')):
        output.write(dex, 'dex/'+dex.name)
    assets = root/'launcher/app/src/main/assets'
    for path in sorted(assets.rglob('*')):
        if path.is_file():
            output.write(path, 'assets/'+path.relative_to(assets).as_posix())

version = dict(line.split('=',1) for line in (root/'launcher/version.properties').read_text().splitlines() if line and not line.startswith('#'))
unsigned = work/'unsigned.aab'
unsigned.unlink(missing_ok=True)
bundle('build-bundle', '--modules='+str(module), '--output='+str(unsigned))
result = artifacts/f"room-{version['versionName']}-play.aab"
run([jdk/'bin/jarsigner', '-keystore', env['ROOM_SIGNING_KEYSTORE'], '-storepass:env', 'ROOM_SIGNING_STORE_PASSWORD',
     '-keypass:env', 'ROOM_SIGNING_KEY_PASSWORD', '-sigalg', 'SHA256withRSA', '-digestalg', 'SHA-256',
     '-signedjar', result, unsigned, env['ROOM_SIGNING_ALIAS']])
verified = run([jdk/'bin/jarsigner', '-J-Duser.language=en', '-verify', result], capture=True)
if 'jar verified.' not in verified.stdout or 'jar is unsigned' in verified.stdout:
    raise SystemExit('The AAB signature could not be verified.')
(work/'signature-check.txt').write_text(verified.stdout+verified.stderr)
validation = bundle('validate', '--bundle='+str(result), capture=True)
(work/'bundle-validation.txt').write_text(validation.stdout+validation.stderr)
manifest = bundle('dump', 'manifest', '--bundle='+str(result), '--module=base', capture=True).stdout
(work/'bundle-manifest.xml').write_text(manifest)
document = ET.fromstring(manifest)
android = '{http://schemas.android.com/apk/res/android}'
app = document.find('application')
uses_sdk = document.find('uses-sdk')
if document.get('package') != 'com.room.tv' or document.get(android+'versionCode') != version['versionCode'] or document.get(android+'versionName') != version['versionName']:
    raise SystemExit('Bundle identity/version differs from the release configuration.')
if app.get(android+'debuggable','false') != 'false' or uses_sdk.get(android+'minSdkVersion') != CONFIG['minSdk'] or uses_sdk.get(android+'targetSdkVersion') != CONFIG['targetSdk']:
    raise SystemExit('Bundle debug flag or SDK versions differ from the release configuration.')

# Re-create a Play-generated APK and apply the same packaged manifest/DEX checks.
apks = work/'verification.apks'
apks.unlink(missing_ok=True)
with tempfile.TemporaryDirectory(prefix='bundle-passwords-', dir=work) as directory:
    passwords = Path(directory)
    for filename, key in [('store','ROOM_SIGNING_STORE_PASSWORD'), ('key','ROOM_SIGNING_KEY_PASSWORD')]:
        path = passwords/filename
        descriptor = os.open(path, os.O_WRONLY|os.O_CREAT|os.O_EXCL, 0o600)
        with os.fdopen(descriptor,'w') as output:
            output.write(env[key])
    bundle('build-apks', '--bundle='+str(result), '--output='+str(apks), '--mode=universal', '--aapt2='+str(aapt),
           '--ks='+env['ROOM_SIGNING_KEYSTORE'], '--ks-key-alias='+env['ROOM_SIGNING_ALIAS'],
           '--ks-pass=file:'+str(passwords/'store'), '--key-pass=file:'+str(passwords/'key'))
with zipfile.ZipFile(apks) as archive:
    apk = work/'universal.apk'
    apk.write_bytes(archive.read('universal.apk'))
run([sys.executable, root/'scripts/check-apk.py', apk])
run([sdk/'build-tools'/CONFIG['buildTools']/'apksigner', 'verify', '--verbose', apk])
standard = root/'launcher/app/build/outputs/bundle/release/app-release.aab'
standard.parent.mkdir(parents=True,exist_ok=True)
shutil.copyfile(result,standard)
metadata = dict(applicationId='com.room.tv', version=version['versionName'], versionCode=int(version['versionCode']),
                filename=result.name, sha256=hashlib.sha256(result.read_bytes()).hexdigest(), size=result.stat().st_size,
                signing='upload-key', buildMethod='Android SDK + bundletool 1.18.3', gradleLintRun=False,
                minSdk=int(CONFIG['minSdk']),targetSdk=int(CONFIG['targetSdk']),compileSdk=int(CONFIG['compileSdk']))
certificate=subprocess.check_output([str(jdk/'bin/keytool'),'-exportcert','-keystore',env['ROOM_SIGNING_KEYSTORE'],
                                    '-alias',env['ROOM_SIGNING_ALIAS'],'-storepass:env','ROOM_SIGNING_STORE_PASSWORD'],env=env,stderr=subprocess.DEVNULL)
metadata['uploadCertificateSha256']=hashlib.sha256(certificate).hexdigest()
(artifacts/'play-release.json').write_text(json.dumps(metadata,indent=2)+'\n')
print('PASS signed AAB, bundletool validation, bundle identity and generated APK checks',flush=True)
print('Upload file: '+str(result),flush=True)
print('SHA256: '+metadata['sha256'],flush=True)
