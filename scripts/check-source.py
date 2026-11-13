#!/usr/bin/env python3
"""Check publishable source without printing any matched credentials."""
from pathlib import Path
import hashlib
import json
import re
import subprocess
import sys

root = Path(__file__).resolve().parents[1]
is_repo = subprocess.run(['git', 'rev-parse', '--show-toplevel'], cwd=root, capture_output=True)
command = ['git', 'ls-files', '--cached', '--others', '--exclude-standard', '-z'] if is_repo.returncode == 0 else ['rg', '--files', '--hidden', '--no-require-git', '-0']
files = subprocess.check_output(command, cwd=root).decode().split('\0')
patterns = [
    rb'-----BEGIN (?:RSA |EC |OPENSSH |ENCRYPTED )?PRIVATE KEY-----',
    rb'\bgh[pousr]_[A-Za-z0-9]{30,}\b',
    rb'\bgithub_pat_[A-Za-z0-9_]{40,}\b',
    rb'\bsk_(?:live|test)_[A-Za-z0-9]{20,}\b',
    rb'\bAKIA[0-9A-Z]{16}\b',
    rb'postgres(?:ql)?://[^\s:/]+:[^\s@]+@',
]
problems = []
total = 0
for name in sorted(set(files)):
    if not name:
        continue
    path = root / name
    if not path.is_file():
        continue
    total += 1
    if path.name.startswith('.env') and path.name != '.env.example' or path.suffix.lower() in {'.jks', '.keystore', '.p12', '.pfx', '.pem', '.key', '.apk', '.aab', '.sqlite', '.db'}:
        problems.append(f'{name}: private or generated file included')
    if path.stat().st_size > 50 * 1024 * 1024:
        problems.append(f'{name}: file exceeds 50 MB')
    if path.suffix.lower() not in {'.jar', '.png', '.jpg', '.jpeg', '.webp', '.ico', '.ttf'}:
        if any(re.search(pattern, path.read_bytes()) for pattern in patterns):
            problems.append(f'{name}: possible credential; inspect locally')

for entry in json.loads((root / 'launcher/app/libs/checksums.json').read_text()):
    jar = root / 'launcher/app/libs' / entry['file']
    if hashlib.sha256(jar.read_bytes()).hexdigest() != entry['sha256']:
        problems.append(f'{jar.relative_to(root)}: dependency checksum differs')
if problems:
    print('\n'.join(problems), file=sys.stderr)
    sys.exit(1)
print(f'PASS: {total} source files checked; no matching credentials, private signing files or oversized files; pinned JAR checksums match.')
