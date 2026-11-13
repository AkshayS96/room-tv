#!/usr/bin/env python3
"""Verify and stage a signed APK for public hosting. Does not upload anything."""
from pathlib import Path
import argparse
import hashlib
import ipaddress
import json
import os
import re
import shutil
import subprocess
from urllib.parse import urlsplit
from android_build_config import build_tools

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('apk', type=Path)
parser.add_argument('--asset-base', required=True, help='Public HTTPS R2/CDN base, e.g. https://downloads.example.com/releases')
args = parser.parse_args()
base = urlsplit(args.asset_base)
host = base.hostname or ''
try:
    ipaddress.ip_address(host)
    numeric = True
except ValueError:
    numeric = False
if base.scheme != 'https' or not host or '.' not in host or host.endswith('.local') or host == 'localhost' or numeric or base.username or base.password or base.query or base.fragment:
    parser.error('Use a public HTTPS asset base without credentials or query parameters.')
root = Path(__file__).resolve().parents[1]
sdk = Path(os.environ.get('ANDROID_HOME', str(Path.home() / 'Library/Android/sdk')))
tools = build_tools()
apk = args.apk.resolve()
subprocess.run(['python3', str(root/'scripts/check-apk.py'), str(apk)], check=True)
signature = subprocess.check_output([str(tools/'apksigner'), 'verify', '--verbose', '--print-certs', str(apk)], text=True)
if 'Android Debug' in signature or 'androiddebugkey' in signature.lower():
    parser.error('Development-signed APKs cannot be staged as public releases.')
badging = subprocess.check_output([str(tools/'aapt'), 'dump', 'badging', str(apk)], text=True)
version = dict(line.split('=', 1) for line in (root/'launcher/version.properties').read_text().splitlines() if line and not line.startswith('#'))
expected = f"package: name='com.room.tv' versionCode='{version['versionCode']}' versionName='{version['versionName']}'"
if expected not in badging or 'application-debuggable' in badging or "sdkVersion:'26'" not in badging:
    parser.error('APK identity, version, minimum SDK or debuggable flag is incorrect.')
certificate = re.search(r'Signer #1 certificate SHA-256 digest: ([a-fA-F0-9]{64})', signature)
if not certificate:
    parser.error('Could not read the APK signing certificate.')
folder = f"{version['versionName']}-{version['versionCode']}"
filename = f"room-{version['versionName']}.apk"
target = root/'artifacts/public-release'/folder
if target.exists():
    parser.error(f'{target} already exists. Inspect it before creating another release with this version.')
target.mkdir(parents=True)
shutil.copyfile(apk, target/filename)
data = dict(applicationId='com.room.tv', version=version['versionName'], versionCode=int(version['versionCode']),
    channel='release', signing='distribution', minAndroid=8, size=apk.stat().st_size,
    sha256=hashlib.sha256(apk.read_bytes()).hexdigest(), certificateSha256=certificate[1].lower(),
    apkUrl=args.asset_base.rstrip('/')+'/'+folder+'/'+filename, playStoreUrl=None)
(target/'release.json').write_text(json.dumps(data, indent=2)+'\n')
(target/'SHA256SUMS').write_text(data['sha256']+'  '+filename+'\n')
print(f'Verified release prepared in {target}. Nothing uploaded.')
print('After uploading the folder, set ROOM_RELEASE_MANIFEST_URL to '+args.asset_base.rstrip('/')+'/'+folder+'/release.json')
