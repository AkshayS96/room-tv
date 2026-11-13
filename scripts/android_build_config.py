"""Shared SDK settings for the SDK builder and packaged-artifact checks."""
from pathlib import Path
import os

ROOT = Path(__file__).resolve().parents[1]
CONFIG = dict(line.split('=', 1) for line in (ROOT/'launcher/android.properties').read_text().splitlines() if line and not line.startswith('#'))

def sdk_root():
    configured = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    if configured:
        return Path(configured)
    local = ROOT/'artifacts/android-sdk'
    if (local/f"platforms/android-{CONFIG['compileSdk']}/android.jar").is_file():
        return local
    return Path.home()/'Library/Android/sdk'

def build_tools():
    return sdk_root()/'build-tools'/CONFIG['buildTools']
