"""Build a locally signed APK from the uni-app H5 output on Windows."""
import json
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import tempfile
import zipfile

android = Path(__file__).resolve().parent
mobile = android.parent
repo = mobile.parent
target = repo / 'target'
sdk = target / 'android-sdk'
tools = sdk / 'android-15'
platform = sdk / 'android-35/android.jar'
if not platform.exists() and os.getenv('ANDROID_HOME'):
    sdk = Path(os.environ['ANDROID_HOME'])
    tools = sdk / 'build-tools/35.0.0'
    platform = sdk / 'platforms/android-35/android.jar'
web = mobile / 'dist/build/h5'
output = target / 'RTC-Android.apk'
manifest = json.loads((mobile / 'src/manifest.json').read_text(encoding='utf-8'))
signing = repo.parent / 'RTC-Android-signing'
key = signing / 'rtc.p12'
password = signing / 'password.txt'


def run(*args, env=None):
    subprocess.run([str(arg) for arg in args], check=True, env=env)


if not (web / 'index.html').is_file() or not platform.is_file():
    raise RuntimeError('Build H5 and install Android platform 35 + build-tools 35 first.')
target.mkdir(exist_ok=True)
if not signing.exists():
    signing.mkdir()
    password.write_text(secrets.token_hex(32), encoding='ascii')
if not password.exists():
    raise RuntimeError('Restore the signing password before updating the APK.')
env = dict(os.environ, RTC_KEY_PASSWORD=password.read_text(encoding='ascii').strip())
if not key.exists():
    if output.exists():
        raise RuntimeError('Restore the original keystore before updating the APK.')
    run('keytool', '-genkeypair', '-alias', 'rtc', '-keystore', key, '-storetype', 'PKCS12',
        '-storepass:env', 'RTC_KEY_PASSWORD', '-keyalg', 'RSA', '-keysize', '3072',
        '-validity', '10000', '-dname', 'CN=RTC Android, O=RTC', env=env)

with tempfile.TemporaryDirectory(dir=target) as tmp:
    work = Path(tmp)
    shutil.copytree(web, work / 'assets/www')
    classes = work / 'classes'
    classes.mkdir()
    boot = os.pathsep.join([str(platform), str(tools / 'core-lambda-stubs.jar')])
    run('javac', '-encoding', 'UTF-8', '-source', '8', '-target', '8', '-bootclasspath', boot,
        '-d', classes, android / 'MainActivity.java')
    run('java', '-cp', tools / 'lib/d8.jar', 'com.android.tools.r8.D8', '--lib', platform,
        '--min-api', '26', '--output', work, *classes.rglob('*.class'))
    run(tools / 'aapt2.exe', 'compile', '--dir', android / 'res', '-o', work / 'res.zip')
    apk = work / 'raw.apk'
    run(tools / 'aapt2.exe', 'link', '-I', platform, '--manifest', android / 'AndroidManifest.xml',
        '-A', work / 'assets', '--version-code', manifest['versionCode'], '--version-name',
        manifest['versionName'], '-o', apk, work / 'res.zip')
    with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as bundle:
        bundle.write(work / 'classes.dex', 'classes.dex')
    run(tools / 'zipalign.exe', '-p', '4', apk, work / 'aligned.apk')
    signer = tools / 'lib/apksigner.jar'
    signed = work / 'release.apk'
    run('java', '-jar', signer, 'sign', '--ks', key, '--ks-pass', 'env:RTC_KEY_PASSWORD',
        '--out', signed, work / 'aligned.apk', env=env)
    run('java', '-jar', signer, 'verify', '--verbose', '--print-certs', signed)
    run(tools / 'zipalign.exe', '-c', '4', signed)
    with zipfile.ZipFile(signed) as bundle:
        for file in web.rglob('*'):
            if file.is_file() and bundle.read('assets/www/' + file.relative_to(web).as_posix()) != file.read_bytes():
                raise RuntimeError('Asset mismatch: ' + file.name)
    signed.replace(output)
print(output)
