import os, re, json, glob, zipfile, hashlib, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pack1211 as P

MC_ROOT = r'E:\001MyWorkSpace\MC'
REPO = os.path.join(MC_ROOT, 'tandem-compat')
PACK = os.path.join(MC_ROOT, 'testpack-1211')
MODS = os.path.join(PACK, 'mods')
REPORT = json.load(open(os.path.join(REPO, 'build-javac', 'pack1211-report.json'), encoding='utf-8'))


def sha256(path):
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        for b in iter(lambda: f.read(1 << 20), b''):
            h.update(b)
    return h.hexdigest()


def read_mods_toml(jar):
    z = zipfile.ZipFile(jar)
    names = z.namelist()
    cand = [n for n in names if n.lower().endswith('mods.toml')]
    if not cand:
        return None, names, ''
    text = z.read(cand[0]).decode('utf-8', 'replace')
    mfver = None
    try:
        mf = z.read('META-INF/MANIFEST.MF').decode('utf-8', 'replace')
        m = re.search(r'^Implementation-Version:\s*(.+)$', mf, re.M)
        mfver = m.group(1).strip() if m else None
    except Exception:
        pass
    z.close()
    try:
        import tomllib
        data = tomllib.loads(text)
    except Exception:
        data = {}
    ms = data.get('mods') or []
    if isinstance(ms, dict):
        ms = [ms]
    for m in ms:
        v = str(m.get('version', ''))
        if mfver and '${file.jarVersion}' in v:
            m['version'] = v.replace('${file.jarVersion}', mfver)
    return ms, names, text


compat = []
targets = []
errors = []
modids = {}
for jar in sorted(glob.glob(os.path.join(MODS, '*.jar'))):
    base = os.path.basename(jar)
    try:
        ms, names, text = read_mods_toml(jar)
    except Exception as e:
        errors.append({'jar': base, 'error': str(e)})
        continue
    if not ms:
        # Wrapper / fat jars (mezz_config standalone, kotlinforforge -all) keep
        # their mods.toml inside META-INF/jarjar; reuse the pack reader.
        wrapped = P.read_toml(jar)
        if wrapped and wrapped['mods']:
            ms = wrapped['mods']
            text = wrapped['text']
    if not ms:
        errors.append({'jar': base, 'error': 'no neoforge.mods.toml'})
        continue
    if 'tandem-compat-' in base:
        if 'META-INF/neoforge.mods.toml' not in names:
            errors.append({'jar': base, 'error': 'compat missing META-INF/neoforge.mods.toml'})
        if any(n.startswith('net/neoforged/') for n in names):
            errors.append({'jar': base, 'error': 'compat contains net/neoforged stub classes'})
        if '${' in text:
            errors.append({'jar': base, 'error': 'compat toml still has ${...} placeholder'})
    mid = ms[0].get('modId')
    ver = str(ms[0].get('version', ''))
    modids.setdefault(mid, []).append(base)
    entry = {'modId': mid, 'version': ver, 'jar': base, 'sha256': sha256(jar), 'size': os.path.getsize(jar)}
    if 'tandem-compat-' in base:
        entry['type'] = 'compat-adapter'
        compat.append(entry)
    else:
        entry['type'] = 'target-or-dependency'
        targets.append(entry)

dups = {k: v for k, v in modids.items() if len(v) > 1}

pack = {
    'name': 'tandem-1211-devpack',
    'minecraft': '1.21.1',
    'loader': 'neoforge',
    'neoForge': '21.1.265',
    'generatedBy': 'tandem-compat build-javac/pack1211.py + assemble.py',
    'note': 'Tandem core jar is intentionally NOT bundled yet; wait for the core split to finish.',
    'counts': {'compat': len(compat), 'targetsAndDeps': len(targets), 'total': len(compat) + len(targets)},
    'compat': compat,
    'targetsAndDependencies': targets,
    'duplicateModIds': dups,
    'targetResolution': REPORT['targets'],
    'missingTargets': [t for t in REPORT['targets'] if t['status'] == 'not-found'],
    'rangeMismatch': [t for t in REPORT['targets'] if t['status'] == 'out-of-range'],
    'missingDependencies': [d for d in REPORT['deps_missing'] if d['modId'] not in ('tandem', 'grandpower', 'atmosphere', 'flightlib')],
    'providedByJarInJar': {
        'grandpower': 'Modern-Industrialization-2.5.14.jar!GrandPower-3.0.0.jar',
        'atmosphere': 'sliceanddice-4.3.4-neoforge.jar!atmosphere-1.21.1-neoforge-1.0.18.jar',
        'flightlib': 'create_jetpack-forge-5.2.1.jar!flightlib-1.21.1-neoforge-4.0.36.jar',
    },
    'excludedTargets': [t for t in REPORT['targets'] if t['status'] == 'excluded'],
    'neoforgeGateConflicts': [],
    'pendingCore': 'tandem (intentionally not bundled; waiting for core split)',
}


# --- NeoForge version gate scan -------------------------------------------------
def _toks(s):
    return [int(x) if x.isdigit() else x for x in re.split(r'[.\-+_ ]', s) if x != '']


def _cmp(a, b):
    ta, tb = _toks(a), _toks(b)
    for x, y in zip(ta, tb):
        if isinstance(x, int) and isinstance(y, int):
            if x != y:
                return -1 if x < y else 1
        else:
            sx, sy = str(x), str(y)
            if sx != sy:
                return -1 if sx < sy else 1
    return 0 if len(ta) == len(tb) else (-1 if len(ta) < len(tb) else 1)


def _lower(rng):
    m = re.match(r'^([\[\(])(.+?)([,\]\)])$', (rng or '').strip())
    if not m:
        return None
    body = m.group(2)
    lo = body.split(',')[0].strip() if ',' in body else body.strip()
    return lo or None


for jar in glob.glob(os.path.join(MODS, '*.jar')):
    z = zipfile.ZipFile(jar)
    cand = [n for n in z.namelist() if n.lower().endswith('mods.toml')]
    if not cand:
        z.close()
        continue
    try:
        import tomllib
        d = tomllib.loads(z.read(cand[0]).decode('utf-8', 'replace'))
    except Exception:
        z.close()
        continue
    z.close()
    ms = d.get('mods') or []
    if isinstance(ms, dict):
        ms = [ms]
    mid = ms[0].get('modId') if ms else '?'
    dd = d.get('dependencies') or {}
    items = []
    if isinstance(dd, list):
        items = dd
    else:
        for lst in dd.values():
            items += lst if isinstance(lst, list) else [lst]
    for x in items:
        if x.get('modId') == 'neoforge' and (x.get('type') or '').lower() in ('required', 'both'):
            lb = _lower(x.get('versionRange', ''))
            if lb and re.match(r'^[\d.]+$', lb) and _cmp(lb, '21.1.265') > 0:
                pack['neoforgeGateConflicts'].append({'jar': os.path.basename(jar), 'modId': mid, 'needsNeoForge': lb, 'range': x.get('versionRange')})

with open(os.path.join(PACK, 'pack.json'), 'w', encoding='utf-8') as f:
    json.dump(pack, f, indent=2, ensure_ascii=False)

print('total jars', len(compat) + len(targets), 'compat', len(compat), 'others', len(targets))
print('dups', dups)
print('errors', json.dumps(errors, indent=1))
print('missing targets', [m['modId'] for m in pack['missingTargets']])
print('range mismatch', [m['modId'] for m in pack['rangeMismatch']])
print('missing deps', sorted({d['modId'] for d in pack['missingDependencies']}))

# README
missing_targets = ', '.join(m['modId'] for m in pack['missingTargets']) or '(none)'
range_bad = ', '.join(f"{m['modId']} {m['range']}" for m in pack['rangeMismatch']) or '(none)'
missing_deps = ', '.join(sorted({d['modId'] for d in pack['missingDependencies']})) or '(none)'
gate = ', '.join(f"{g['modId']} (>={g['needsNeoForge']})" for g in pack['neoforgeGateConflicts']) or '(none)'
readme = f"""# tandem-1211-devpack

Self-assembled **Minecraft 1.21.1 / NeoForge 21.1.265** development pack for
validating the Tandem server-side compat adapters.

## Status / important

* **Tandem core jar is NOT included yet.** It is intentionally left out until the
  in-progress core split in the `tandem` repository is finished. Drop the new
  `tandem-*-neoforge-1.21.1.jar` into `mods/` before launching.
* This pack is for **server-side** validation only. It is not a curated,
  playable modpack and it does not include client mods, configs or quests.
* {len(compat)} adapter jars (`tandem-compat-*`, built from `tandem-compat/modules/`)
  plus {len(targets)} target/dependency jars.

## Layout

```
testpack-1211/
  mods/                 # every jar the dev server needs (minus tandem core)
  pack.json             # modId / version / file / SHA-256 manifest
  README.md
  start-server.ps1      # syncs mods/ into tandem's dev run dir, then runServer
```

## How to launch

Prerequisites: the sibling `tandem` repo checked out at
`E:\\001MyWorkSpace\\MC\\tandem`, with NeoForge 1.21.1 Gradle tasks available.

```powershell
# 1. put the freshly built tandem core jar into mods/
Copy-Item E:\\001MyWorkSpace\\MC\\tandem\\neoforge\\build\\libs\\tandem-*.jar .\\mods\\

# 2. start (clears run/server/mods, copies this pack, then gradlew :neoforge:runServer)
.\\start-server.ps1
```

The script uses `-Xmx1536m` for the Gradle JVM. If the game JVM still runs out
of memory with the full set, split the compat jars into 3-4 batches (see
`docs/PACK-1211.md` in the compat repo).

## What the adapters are

Every `tandem-compat-<mod>-neoforge-1.21.1-0.1.0.jar` is a Tandem compat
adapter compiled by the javac fallback pipeline. It contains only
`com/tandem/**` classes and a fully expanded `META-INF/neoforge.mods.toml`.
The target mod's TOML dependency is `optional`, so an adapter still loads (but
stays inert) when its target is missing.

## Known gaps (static check, {pack['counts']['total']} jars)

* Missing target mod jars (adapter will stay inert): {missing_targets}
* Target mod outside the adapter's `compat_target_mod_range` (jar not bundled):
  {range_bad}
* Missing required mod dependencies (server may refuse to start):
  {missing_deps}
* **NeoForge gate conflicts**: the dev server target is NeoForge **21.1.265**,
  but these jars require a newer build, so FML will reject them:
  {gate}

These are documented in `tandem-compat/docs/PACK-1211.md`.
"""
with open(os.path.join(PACK, 'README.md'), 'w', encoding='utf-8') as f:
    f.write(readme)

# start-server.ps1
ps1 = r"""#requires -Version 5
# tandem-1211 dev pack launcher.
# Syncs this pack's mods/ into tandem's dev server run dir, then runs runServer.
$ErrorActionPreference = 'Stop'

$PackDir   = Split-Path -Parent $MyInvocation.MyCommand.Path
$PackMods  = Join-Path $PackDir 'mods'
$Tandem    = 'E:\001MyWorkSpace\MC\tandem'
$RunMods   = Join-Path $Tandem 'neoforge\run\server\mods'

if (-not (Test-Path $PackMods)) { throw "mods/ not found: $PackMods" }
if (-not (Test-Path (Join-Path $Tandem 'gradlew.bat'))) { throw "tandem repo not found: $Tandem" }
if (-not (Get-ChildItem $PackMods -Filter 'tandem-*.jar' -ErrorAction SilentlyContinue)) {
    Write-Warning "No tandem core jar in mods/. Waiting for the core split; copy tandem-*.jar here first."
}

New-Item -ItemType Directory -Force -Path $RunMods | Out-Null
Get-ChildItem $RunMods -File -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item (Join-Path $PackMods '*.jar') $RunMods -Force
Write-Host ("Synced {0} jars to {1}" -f (Get-ChildItem $RunMods -Filter *.jar).Count, $RunMods)

Push-Location $Tandem
try {
    & .\gradlew.bat :neoforge:runServer -Dorg.gradle.jvmargs=-Xmx1536m --console=plain
} finally {
    Pop-Location
}
"""
with open(os.path.join(PACK, 'start-server.ps1'), 'w', encoding='utf-8') as f:
    f.write(ps1)
print('wrote pack.json README.md start-server.ps1')
