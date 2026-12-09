import os, re, sys, json, glob, shutil, zipfile, hashlib

REPO = r'E:\001MyWorkSpace\MC\tandem-compat'
MC_ROOT = r'E:\001MyWorkSpace\MC'

# Some targets are compiled against a specific library build even though a newer
# version still satisfies the declared range. gtceu 7.0.2 embeds ldlib 1.0.35.a
# and calls com/lowdragmc/lowdraglib/gui/editor/ui/UIEditor; ldlib 1.0.41 moved
# that class to com/lowdragmc/lowdraglib/editor/ui/UIEditor, so the newer jar
# crashes GTCEu at construction time.
VERSION_PINS = {
    'ldlib': '1.0.35.a',
    # Keep the A-batch-verified Sophisticated trio together; the newer vendor
    # builds in the same range have not been validated with the adapters.
    'sophisticatedbackpacks': '3.25.63',
    'sophisticatedstorage': '1.5.91',
    'sophisticatedcore': '1.5.46',
}

# Target mods that match an adapter range but cannot be loaded together with the
# main pack. Their adapters stay in the pack and simply remain inert.
TARGET_EXCLUDES = {
    'mekmm': 'toml pins mekanism to [10.7.17]; main pack ships 10.7.19 (separate test pack)',
    'modernfoundry': 'Hilt 1.13 crashes on NeoForge 21.1.265 during command registration',
    'croptopia': 'requires epherolib, which is not bundled',
    'occultism': 'requires modonomicon and smartbrainlib, which are not bundled',
    'gtceu': 'GTCEu 7.0.1/7.0.2 dedicated-server crash (upstream issue #4155, ClientLevel dist cleaner); LDLib UIEditor fix verified separately',
    'oritech': '0.19.7 hits Feature order cycle on a new world; 1.2.14 fixes it but is outside the adapter range [0.19,0.20) -> separate test pack',
}

# Optional dependencies that still have to be installed for the dependent mod to
# work on a dedicated server (create_central_kitchen scans a hearthandharvest
# gametest class unconditionally). modId -> accepted range.
EXTRA_TARGETS = {
    'hearthandharvest': '[1.3.3,)',
    # create_central_kitchen's gametest holders reference these optional
    # integrations unconditionally; the server crashes during GameTest scan if
    # the classes are absent (crash-2026-12-09_01.41.08 / _01.44.15).
    'culturaldelights': '[0.17.8,)',
    'rusticdelight': '[1.7.0,)',
    'festive_delight': '[2.0.0,)',
}
VENDOR = os.path.join(MC_ROOT, 'vendor', 'mods')
PACK = os.path.join(MC_ROOT, 'testpack-1211')
MODS_OUT = os.path.join(PACK, 'mods')
BUILD_JARS = os.path.join(REPO, 'build-javac', 'jars')


def props(path):
    d = {}
    for line in open(path, encoding='utf-8'):
        line = line.strip()
        if not line or line.startswith('#') or '=' not in line:
            continue
        k, v = line.split('=', 1)
        d[k.strip()] = v.strip()
    return d


ROOT = props(os.path.join(REPO, 'gradle.properties'))


def modules():
    for name in sorted(os.listdir(os.path.join(REPO, 'modules'))):
        if name == '_template':
            continue
        md = os.path.join(REPO, 'modules', name, 'neoforge', '1.21.1')
        if not os.path.isdir(md):
            continue
        yield name, md, props(os.path.join(md, 'gradle.properties'))


def substitute(text, vals):
    def sub(mo):
        k = mo.group(1)
        if k not in vals:
            raise SystemExit('UNRESOLVED PLACEHOLDER ${%s}' % k)
        return str(vals[k])
    return re.sub(r'\$\{([A-Za-z0-9_]+)\}', sub, text)


def repack(name, md, p):
    cls = os.path.join(REPO, 'build-javac', 'out', name)
    if not os.path.isdir(cls):
        raise SystemExit('no classes for ' + name)
    ver = p.get('compat_adapter_version', '0.1.0')
    mod = p.get('compat_mod', name)
    loader = p.get('compat_loader', 'neoforge')
    mcv = p.get('compat_mc_version', '1.21.1')
    outname = f"tandem-compat-{mod}-{loader}-{mcv}-{ver}.jar"
    outpath = os.path.join(MODS_OUT, outname)
    vals = dict(ROOT)
    vals.update(p)
    vals.update({'version': ver, 'neo_version': ROOT.get('neo_version', '21.1.215')})

    entries = {}
    # module classes only: com/tandem/** ; drop net/neoforged/** stubs
    for f in glob.glob(os.path.join(cls, '**', '*.class'), recursive=True):
        rel = os.path.relpath(f, cls).replace('\\', '/')
        if rel.startswith('net/neoforged/'):
            continue
        if not rel.startswith('com/tandem/'):
            continue
        entries[rel] = open(f, 'rb').read()
    # resources
    res = os.path.join(md, 'src', 'main', 'resources')
    if os.path.isdir(res):
        for f in glob.glob(os.path.join(res, '**', '*'), recursive=True):
            if os.path.isdir(f):
                continue
            rel = os.path.relpath(f, res).replace('\\', '/')
            data = open(f, 'rb').read()
            if rel == 'META-INF/neoforge.mods.toml':
                data = substitute(data.decode('utf-8'), vals).encode('utf-8')
            entries[rel] = data
    if 'META-INF/neoforge.mods.toml' not in entries:
        raise SystemExit('missing toml after repack: ' + name)
    with zipfile.ZipFile(outpath, 'w', zipfile.ZIP_DEFLATED) as z:
        for rel in sorted(entries):
            z.writestr(rel, entries[rel])
    return outname, len(entries)


def manifest_version(z):
    try:
        txt = z.read('META-INF/MANIFEST.MF').decode('utf-8', 'replace')
    except Exception:
        return None
    m = re.search(r'^Implementation-Version:\s*(.+)$', txt, re.M)
    return m.group(1).strip() if m else None


def read_toml(jar):
    try:
        z = zipfile.ZipFile(jar)
    except Exception:
        return None
    try:
        names = z.namelist()
        cand = [n for n in names if n.lower().endswith('neoforge.mods.toml') or n.lower().endswith('mods.toml')]
        if cand:
            text = z.read(cand[0]).decode('utf-8', 'replace')
            mfver = manifest_version(z)
        else:
            # Wrapper jar (e.g. mezz_config standalone): the real mod lives in
            # META-INF/jarjar/metadata.json. Read the single embedded mod jar.
            import io, json as _json
            try:
                meta = _json.loads(z.read('META-INF/jarjar/metadata.json').decode('utf-8'))
                inner = [j['path'] for j in meta.get('jars', []) if j.get('path', '').endswith('.jar')]
            except Exception:
                inner = []
            if not inner:
                return None
            text = None
            mfver = None
            for ipath in inner:
                try:
                    with zipfile.ZipFile(io.BytesIO(z.read(ipath))) as iz:
                        inames = iz.namelist()
                        icand = [n for n in inames if n.lower().endswith('neoforge.mods.toml') or n.lower().endswith('mods.toml')]
                        if not icand:
                            continue
                        text = iz.read(icand[0]).decode('utf-8', 'replace')
                        mfver = manifest_version(iz)
                        break
                except Exception:
                    continue
            if text is None:
                return None
    except Exception:
        return None
    finally:
        z.close()
    # parse with tomllib
    try:
        import tomllib
        data = tomllib.loads(text)
    except Exception:
        data = {}
    mods = data.get('mods') or []
    if isinstance(mods, dict):
        mods = [mods]
    out = []
    for md in mods:
        if not isinstance(md, dict):
            continue
        mv = str(md.get('version', ''))
        if '${file.jarVersion}' in mv and mfver:
            mv = mv.replace('${file.jarVersion}', mfver)
        out.append({'modId': md.get('modId'), 'version': mv,
                    'displayName': md.get('displayName', '')})
    deps = []
    dd = data.get('dependencies') or {}
    if isinstance(dd, list):
        for d in dd:
            if isinstance(d, dict):
                deps.append({'owner': None, 'modId': d.get('modId'), 'type': d.get('type', 'required'),
                             'mandatory': d.get('mandatory'), 'versionRange': d.get('versionRange', '')})
    else:
        for owner, lst in dd.items():
            if isinstance(lst, dict):
                lst = [lst]
            for d in lst:
                if not isinstance(d, dict):
                    continue
                deps.append({'owner': owner, 'modId': d.get('modId'), 'type': d.get('type', ''),
                             'mandatory': d.get('mandatory'), 'versionRange': d.get('versionRange', '')})
    return {'mods': out, 'deps': deps, 'text': text}


def cmpver(a, b):
    """loose version compare: split on non-alnum separators into numeric/str tokens"""
    def tok(s):
        return [int(x) if x.isdigit() else x for x in re.split(r'[.\-+_ ]', s) if x != '']
    ta, tb = tok(a), tok(b)
    for x, y in zip(ta, tb):
        if isinstance(x, int) and isinstance(y, int):
            if x != y:
                return -1 if x < y else 1
        else:
            sx, sy = str(x), str(y)
            if sx != sy:
                return -1 if sx < sy else 1
    if len(ta) != len(tb):
        return -1 if len(ta) < len(tb) else 1
    return 0


def version_variants(v):
    out = [v]
    # strip a leading Minecraft-version prefix such as 1.21.1- or 1.21-
    m = re.match(r'^\d+(?:\.\d+)+[-+](.+)$', v)
    if m:
        out.append(m.group(1))
    return out


def in_range(version, rng):
    if not rng:
        return True
    rng = rng.strip()
    if rng == '*' or rng.lower() == 'any':
        return True
    return any(_in_range_one(v, rng) for v in version_variants(version))


def _in_range_one(version, rng):
    if not rng:
        return True
    rng = rng.strip()
    m = re.match(r'^([\[\(])(.+?)([\]\)])$', rng)
    if m:
        lo_inc = m.group(1) == '['
        hi_inc = m.group(3) == ']'
        body = m.group(2)
        if ',' in body:
            lo, hi = [x.strip() for x in body.split(',', 1)]
        else:
            lo = hi = body.strip()
        if lo:
            c = cmpver(version, lo)
            if c < 0 or (c == 0 and not lo_inc):
                return False
        if hi:
            c = cmpver(version, hi)
            if c > 0 or (c == 0 and not hi_inc):
                return False
        return True
    m2 = re.match(r'^\(,([^\]\)]+)[\]\)]$', rng)
    if m2:
        return cmpver(version, m2.group(1).strip()) < 0
    return version == rng


# --- adapter gate semantics -------------------------------------------------
# Mirrors modules/<mod>/.../SimpleVersionRange.java. Some upstream mods publish a
# Minecraft-prefixed version ("1.21-3.6.27"); the adapter strips every hyphen/plus
# separated suffix before comparing against the clean semver range declared in the
# module's gradle.properties.

MC_PREFIX = re.compile(r'^\d+\.\d+(?:\.\d+)?[-+](?=\d)')
PREFIXED_ENDPOINT = re.compile(r'[\[(][^,)\]]*\d+\.\d+-\d')


def plain_target_version(version):
    """1.21-3.6.27 -> 3.6.27; 1.21.1-13.13.0 -> 13.13.0; 1.1.0-beta -> 1.1.0-beta."""
    return MC_PREFIX.sub('', version or '', count=1)


def gate_candidates(version):
    out = []
    parts = [p for p in re.split(r'[-+]', version or '')]
    for i in range(1, len(parts)):
        if parts[i]:
            out.append(parts[i])
        joined = '-'.join(x for x in parts[i:] if x)
        if joined:
            out.append(joined)
    return out


def gate_contains(version, rng):
    """Same result as the runtime SimpleVersionRange.contains(range, version)."""
    rng = (rng or '').strip()
    if not rng or rng == '*' or rng.lower() == 'any':
        return True
    if len(rng) < 2 or rng[0] not in '[(' or rng[-1] not in '])':
        return True
    return any(_in_range_one(v, rng) for v in [version] + gate_candidates(version))


def bundled_target_version(md, mid, report_targets):
    libs = os.path.join(md, 'libs')
    if os.path.isdir(libs):
        for jar in sorted(glob.glob(os.path.join(libs, '*.jar'))):
            for m in jar_mods(jar):
                if m.get('modId') == mid and m.get('version'):
                    return m['version']
    t = report_targets.get(mid)
    return (t or {}).get('version')


def read_prop(p, key):
    return p.get(key)


def constant_range(md):
    """Reads TARGET_VERSION_RANGE from the module's CompatMod.java (docs pattern)."""
    src = os.path.join(md, 'src', 'main', 'java')
    for path in glob.glob(os.path.join(src, '**', 'CompatMod.java'), recursive=True):
        m = re.search(r'TARGET_VERSION_RANGE\s*=\s*"([^"]*)"', open(path, encoding='utf-8').read())
        if m:
            return m.group(1)
    return None


def toml_uses_star(md):
    path = os.path.join(md, 'src', 'main', 'resources', 'META-INF', 'neoforge.mods.toml')
    if not os.path.isfile(path):
        return False
    text = open(path, encoding='utf-8').read()
    for b in re.findall(r'\[\[dependencies[^\]]*\]\](.*?)(?=\n\[\[|\Z)', text, re.S):
        mid = re.search(r'modId\s*=\s*"([^"]*)"', b)
        rng = re.search(r'versionRange\s*=\s*"([^"]*)"', b)
        if mid and rng and mid.group(1) == '${compat_target_mod_id}' and rng.group(1).strip() == '*':
            return True
    return False


def validate_modules(mods, report_targets):
    """Static contract: clean range in gradle.properties + target version accepted."""
    problems = []
    for name, md, p in mods:
        mid = p.get('compat_target_mod_id')
        rng = p.get('compat_target_mod_range', '')
        ver = p.get('compat_target_mod_version')

        if rng and rng != '*' and not (len(rng) >= 2 and rng[0] in '[(' and rng[-1] in '])'):
            problems.append((name, 'compat_target_mod_range is not a Maven interval', rng))
        if PREFIXED_ENDPOINT.search(rng or ''):
            problems.append((name, 'compat_target_mod_range has a Minecraft-prefixed endpoint', rng))
        if ver is not None:
            if re.match(r'^\d+\.\d+(?:\.\d+)?[-+]\d', ver):
                problems.append((name, 'compat_target_mod_version carries a Minecraft prefix', ver))
            elif not gate_contains(ver, rng):
                problems.append((name, 'compat_target_mod_version outside compat_target_mod_range',
                                 '%s not in %s' % (ver, rng)))
        # The toml may declare "*" (FML cannot evaluate MC-prefixed versions), but
        # then the adapter must enforce the precise line through a runtime constant.
        if toml_uses_star(md):
            c = constant_range(md)
            if c is None:
                problems.append((name, 'toml declares "*" but CompatMod has no TARGET_VERSION_RANGE', rng))
            elif c != rng:
                problems.append((name, 'TARGET_VERSION_RANGE differs from gradle.properties',
                                 '%s != %s' % (c, rng)))
        tv = bundled_target_version(md, mid, report_targets)
        if tv and not gate_contains(tv, rng):
            problems.append((name, 'bundled target version rejected by the adapter gate',
                             '%s not in %s' % (tv, rng)))
    return problems


def verify_jar(path, p, md):
    """Re-read a packed adapter and assert its metadata matches gradle.properties."""
    problems = []
    t = read_toml(path)
    if not t:
        return [(os.path.basename(path), 'no META-INF/neoforge.mods.toml')]
    if '${' in t['text']:
        problems.append((os.path.basename(path), 'unresolved placeholder in toml'))
    mid = p.get('compat_target_mod_id')
    dep = [d for d in t['deps'] if d.get('modId') == mid]
    if not dep:
        problems.append((os.path.basename(path), 'target dependency missing', mid))
    else:
        got = dep[0].get('versionRange')
        want = p.get('compat_target_mod_range')
        if got == '*':
            c = constant_range(md)
            if c != want:
                problems.append((os.path.basename(path), 'toml range "*" but no matching runtime constant',
                                 '%s != %s' % (c, want)))
        elif got != want:
            problems.append((os.path.basename(path), 'target versionRange mismatch',
                             '%s != %s' % (got, want)))
        if PREFIXED_ENDPOINT.search(got or ''):
            problems.append((os.path.basename(path), 'target versionRange is MC-prefixed', got))
    if not t['mods'] or t['mods'][0].get('modId') != p.get('compat_mod_id'):
        problems.append((os.path.basename(path), 'adapter modId mismatch'))
    return problems


def _is_required_dep(d):
    # NeoForge: a missing type defaults to required; legacy tomls use mandatory = true.
    if d.get('mandatory') is True:
        return True
    return (d.get('type') or 'required').lower() in ('required', 'both')


def jar_mods(jar):
    t = read_toml(jar)
    if not t:
        return []
    return t['mods']


def sha256(path):
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        for b in iter(lambda: f.read(1 << 20), b''):
            h.update(b)
    return h.hexdigest()


def main():
    only = None
    validate_only = False
    for arg in sys.argv[1:]:
        if arg.startswith('--only='):
            only = [x.strip() for x in arg.split('=', 1)[1].split(',') if x.strip()]
        elif arg == '--validate-only':
            validate_only = True
        elif arg in ('-h', '--help'):
            print('usage: pack1211.py [--validate-only] [--only=mod1,mod2,...]')
            return 0

    all_mods = list(modules())
    report_targets = {}
    rp = os.path.join(REPO, 'build-javac', 'pack1211-report.json')
    if os.path.isfile(rp):
        try:
            report_targets = {t['modId']: t for t in json.load(open(rp, encoding='utf-8'))['targets']}
        except Exception:
            report_targets = {}

    problems = validate_modules(all_mods, report_targets)
    for name, what, detail in problems:
        print('RANGE-PROBLEM', name, '|', what, '|', detail)
    print('VALIDATION', 'FAIL' if problems else 'OK', '(%d modules)' % len(all_mods))
    if validate_only:
        return 1 if problems else 0

    if only:
        selected = [m for m in all_mods if m[0] in only]
        unknown = sorted(set(only) - {m[0] for m in selected})
        for name in unknown:
            print('UNKNOWN MODULE', name)
        if unknown:
            return 2
        os.makedirs(MODS_OUT, exist_ok=True)
        for name, md, p in selected:
            outname, n = repack(name, md, p)
            outpath = os.path.join(MODS_OUT, outname)
            jar_problems = verify_jar(outpath, p, md)
            for jp in jar_problems:
                print('PACK-PROBLEM', *jp)
            problems.extend(jar_problems)
            print('REPACKED', name, outname, n, 'entries')
        print('VALIDATION', 'FAIL' if problems else 'OK')
        return 1 if problems else 0

    os.makedirs(MODS_OUT, exist_ok=True)

    for old in glob.glob(os.path.join(MODS_OUT, '*.jar')):
        os.remove(old)
    # 1. repack compat jars
    repacked = []
    for name, md, p in modules():
        outname, n = repack(name, md, p)
        for jp in verify_jar(os.path.join(MODS_OUT, outname), p, md):
            print('PACK-PROBLEM', *jp)
            problems.append(jp)
        repacked.append((name, outname, n))
    print('REPACKED', len(repacked))

    # 2. index candidate target jars: module libs + vendor
    candidates = {}  # modId -> list of dict(path, version, source)
    search_roots = []
    for name, md, p in modules():
        lb = os.path.join(md, 'libs')
        if os.path.isdir(lb):
            search_roots.append(('module:' + name, lb))
    search_roots.append(('vendor', VENDOR))
    for src, root in search_roots:
        for jar in glob.glob(os.path.join(root, '**', '*.jar'), recursive=True):
            if '-sources' in os.path.basename(jar):
                continue
            for m in jar_mods(jar):
                mid = m['modId']
                if not mid:
                    continue
                candidates.setdefault(mid, []).append({'path': jar, 'version': m['version'], 'source': src})

    report = {'repacked': [], 'targets': [], 'provided': {}, 'missing': [], 'range_mismatch': [], 'deps_missing': []}
    chosen = {}  # modId -> candidate

    def pick(mid, rng):
        lst = candidates.get(mid, [])
        if not lst:
            return None, 'not-found'
        good = [c for c in lst if in_range(c['version'], rng)]
        if not good:
            return None, 'out-of-range'
        pin = VERSION_PINS.get(mid)
        if pin:
            pinned = [c for c in good if c['version'] == pin]
            if pinned:
                return pinned[0], 'ok-pinned'
            return None, 'pin-not-found'
        best = good[0]
        for c in good[1:]:
            d = cmpver(c['version'], best['version'])
            if d > 0 or (d == 0 and c['source'] == 'vendor' and best['source'] != 'vendor'):
                best = c
        return best, 'ok'

    # actual target mods of the 87 adapters
    target_specs = {}
    for name, md, p in modules():
        mid = p.get('compat_target_mod_id')
        rng = p.get('compat_target_mod_range')
        target_specs.setdefault(mid, []).append((name, rng))

    for mid, specs in sorted(target_specs.items()):
        # use first range (all adapters for same mod should share)
        rng = specs[0][1]
        if mid in TARGET_EXCLUDES:
            report['targets'].append({'modId': mid, 'range': rng, 'adapters': [s[0] for s in specs],
                                      'status': 'excluded', 'reason': TARGET_EXCLUDES[mid]})
            print('TARGET', mid, 'excluded:', TARGET_EXCLUDES[mid])
            continue
        cand, status = pick(mid, rng)
        rec = {'modId': mid, 'range': rng, 'adapters': [s[0] for s in specs], 'status': status}
        if cand:
            rec.update({'version': cand['version'], 'jar': os.path.basename(cand['path']), 'path': cand['path'], 'source': cand['source']})
            chosen[mid] = cand
        else:
            allv = sorted({c['version'] for c in candidates.get(mid, [])})
            rec['available'] = allv
            report['missing'].append(rec)
        report['targets'].append(rec)
        print('TARGET', mid, status, rec.get('version', ''), 'range=', rng)

    # 3. resolve dependencies (required deps of chosen target jars)
    for mid, rng in EXTRA_TARGETS.items():
        cand, status = pick(mid, rng)
        if cand:
            chosen[mid] = cand
            report['targets'].append({'modId': mid, 'range': rng, 'adapters': [], 'status': 'extra',
                                      'version': cand['version'], 'jar': os.path.basename(cand['path']),
                                      'path': cand['path'], 'source': cand['source']})
            print('EXTRA', mid, cand['version'])
        else:
            print('EXTRA-MISSING', mid, status)

    dep_queue = list(chosen.values())
    while dep_queue:
        c = dep_queue.pop()
        t = read_toml(c['path'])
        if not t:
            continue
        for d in t['deps']:
            if not _is_required_dep(d):
                continue
            dm = d['modId']
            if dm in chosen or dm in ('neoforge', 'minecraft', 'forge', 'javafml', 'java', 'fml'):
                continue
            cand, status = pick(dm, d['versionRange'])
            if cand:
                chosen[dm] = cand
                dep_queue.append(cand)
                print('DEP', dm, cand['version'], 'from', os.path.basename(c['path']))
            else:
                report['deps_missing'].append({'modId': dm, 'requiredBy': os.path.basename(c['path']), 'range': d['versionRange'], 'available': sorted({x['version'] for x in candidates.get(dm, [])})})
                print('DEPMISSING', dm, 'needed by', os.path.basename(c['path']))

    # 4. copy target + deps into mods/
    for mid, c in sorted(chosen.items()):
        dest = os.path.join(MODS_OUT, os.path.basename(c['path']))
        if os.path.abspath(dest) != os.path.abspath(c['path']):
            shutil.copyfile(c['path'], dest)
        report['provided'][mid] = {'version': c['version'], 'jar': os.path.basename(c['path']), 'source': c['source']}

    # 5. static validation
    entries = []
    modids = {}
    parsed = {}
    for jar in sorted(glob.glob(os.path.join(MODS_OUT, '*.jar'))):
        t = read_toml(jar)
        if not t or not t['mods']:
            entries.append({'jar': os.path.basename(jar), 'error': 'no neoforge.mods.toml'})
            report.setdefault('badjars', []).append(os.path.basename(jar))
            continue
        parsed[os.path.basename(jar)] = t
        for m in t['mods']:
            modids.setdefault(m['modId'], []).append(os.path.basename(jar))
            entries.append({'jar': os.path.basename(jar), 'modId': m['modId'], 'version': m['version']})

    # second pass: dependency presence against the full modId set
    seen_missing = {(d.get('modId'), d.get('requiredBy')) for d in report['deps_missing']}
    for jarname, t in parsed.items():
        for d in t['deps']:
            if not _is_required_dep(d):
                continue
            dm = d['modId']
            if dm in ('neoforge', 'minecraft', 'forge', 'javafml', 'java', 'fml'):
                continue
            if dm not in modids:
                key = (dm, jarname)
                if key not in seen_missing:
                    seen_missing.add(key)
                    report['deps_missing'].append({'modId': dm, 'requiredBy': jarname, 'range': d['versionRange'], 'phase': 'post-copy'})

    dup = {k: v for k, v in modids.items() if len(v) > 1}
    report['duplicate_modids'] = dup
    report['mods_count'] = len(glob.glob(os.path.join(MODS_OUT, '*.jar')))
    report['entries'] = entries
    report['repacked'] = [{'module': a, 'jar': b, 'entries': n} for a, b, n in repacked]

    with open(os.path.join(REPO, 'build-javac', 'pack1211-report.json'), 'w', encoding='utf-8') as f:
        json.dump(report, f, indent=1, ensure_ascii=False)
    print('MODS_COUNT', report['mods_count'])
    print('DUPLICATES', dup)
    print('VALIDATION', 'FAIL' if problems else 'OK')
    return 1 if problems else 0


if __name__ == '__main__':
    sys.exit(main())
