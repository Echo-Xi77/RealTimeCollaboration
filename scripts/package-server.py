"""Package the tested Maven JAR and Vite production output."""
import argparse
import hashlib
from pathlib import Path
import re
import zipfile

root = Path(__file__).resolve().parents[1]
target = root / 'target'
web = root / 'frontend/dist'
jar, = target.glob('real-time-collaboration-*.jar')
parser = argparse.ArgumentParser()
parser.add_argument('--windows', action='store_true')
windows = parser.parse_args().windows
archive = target / ('rtc-windows.zip' if windows else 'rtc-server.zip')
stage = archive.with_suffix('.zip.tmp')
manifest = {}


def include(bundle, path, content):
    bundle.writestr(path, content)
    manifest[path] = hashlib.sha256(content).hexdigest()


if not (web / 'index.html').is_file():
    raise RuntimeError('Build the frontend before packaging.')
seed = (root / 'sql/data.sql').read_text(encoding='utf-8')
seed, count = re.subn(r'\$2a\$\d{2}\$[./A-Za-z0-9]{53}', 'RTC_ADMIN_HASH', seed)
if count != 1:
    raise RuntimeError('Check the administrator seed before packaging.')
with zipfile.ZipFile(stage, 'w', zipfile.ZIP_DEFLATED) as bundle:
    with zipfile.ZipFile(jar) as app:
        bcrypt, = [name for name in app.namelist() if name.startswith('BOOT-INF/lib/jbcrypt-')]
        include(bundle, 'jbcrypt.jar', app.read(bcrypt))
    include(bundle, 'rtc.jar', jar.read_bytes())
    include(bundle, 'sql/upgrade-focus.sql', (root / 'sql/upgrade-focus.sql').read_bytes())
    include(bundle, 'sql/upgrade-chat.sql', (root / 'sql/upgrade-chat.sql').read_bytes())
    include(bundle, 'sql/schema.sql', (root / 'sql/schema.sql').read_bytes())
    include(bundle, 'sql/data.sql.template', seed.encode('utf-8'))
    include(bundle, 'Setup.java', (root / 'deploy/Setup.java').read_bytes())
    if windows:
        config = root / 'deploy/windows'
        files = ['README.md', 'Caddyfile.template', 'Initialize.ps1', 'Start.ps1', 'Autostart.ps1', 'Diagnose.ps1']
        caddy = (target / 'caddy.exe').read_bytes()
        if hashlib.sha256(caddy).hexdigest() != '3fcc13e4f81ed07a21a46906f1ff33abb79a2ae540bf4567403891637b4ea819':
            raise RuntimeError('Expected the tested Caddy v2.11.9 Windows x64 binary')
        include(bundle, 'caddy.exe', caddy)
        include(bundle, 'Caddy-LICENSE.txt', (target / 'Caddy-LICENSE.txt').read_bytes())
    else:
        config = root / 'deploy'
        files = ['rtc.service', 'nginx.conf.template', 'README.md',
                 'install-ubuntu.sh', 'rtc-kafka.service', 'kafka.properties']
    for name in files:
        include(bundle, name, (config / name).read_text(encoding='utf-8').encode('utf-8'))
    for asset in sorted(web.rglob('*')):
        if asset.is_file() and asset.suffix in {'.html', '.css', '.js', '.woff2', '.webp', '.png', '.svg', '.ico'}:
            include(bundle, 'web/' + asset.relative_to(web).as_posix(), asset.read_bytes())
    bundle.writestr('SHA256SUMS', ''.join(f'{digest}  {name}\n' for name, digest in manifest.items()))

with zipfile.ZipFile(stage) as bundle:
    if bundle.testzip() is not None:
        raise RuntimeError('Corrupt release archive')
stage.replace(archive)
print(archive, hashlib.sha256(archive.read_bytes()).hexdigest())
