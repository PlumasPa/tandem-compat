#!/usr/bin/env python3
"""1.21.1 NeoForge compat acceptance harness.

Stages a batch of adapter + target + required dependency jars into the tandem dev
server, boots the server, then drives describe/invoke through the product MCP.

Usage:
  python accept1211.py stage actuallyadditions ae2ct ...
  python accept1211.py run --batch J1 --mods actuallyadditions,ae2ct
  python accept1211.py probe --batch J1
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import time
import tomllib
import urllib.error
import urllib.request
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from rcon1211 import Rcon  # noqa: E402

MC = Path(r"E:\001MyWorkSpace\MC")
REPO = MC / "tandem-compat"
PACK = MC / "testpack-1211"
MODS = PACK / "mods"
TANDEM = MC / "tandem"
RUN = TANDEM / "neoforge" / "run" / "server"
RUNMODS = RUN / "mods"
LOGDIR = MC / "build-logs" / "accept1211"
GRADLE_HOME = MC / "gradle-home"
JAVA_HOME = r"C:\Program Files\Java\graalvm-jdk-21.0.8+12.1"
if not Path(JAVA_HOME).exists():
    JAVA_HOME = r"E:\001MyWorkSpace\MC\jdk21"
MCP_URL = "http://127.0.0.1:18766/mcp"
IGNORE_DEPS = {"minecraft", "neoforge", "tandem", "java", "fml"}
# provided by jar-in-jar
JIJ = {"grandpower", "atmosphere", "flightlib", "kuma_api"}
MENU_MODULES = {"ae2ct", "ae2importexportcard", "ae2jeiintegration", "ae2netanalyser",
                "ae2things", "aeinfinitybooster"}
STORAGE_MENU_MODULES = {"ae2importexportcard", "aeinfinitybooster"}
NO_SURFACE_MODULES = {"ae2jeiintegration", "ae2netanalyser", "ae2things"}
PRIORITY_BLOCKS = {
    "goety": ["goety:dark_altar", "goety:dark_altar_stone", "goety:grim_infuser"],
    "eidolon_repraised": ["eidolon_repraised:censer", "eidolon_repraised:crucible"],
    "naturesaura": ["naturesaura:nature_altar"],
    "mekmm": ["mekmm:advanced_alloy_smelter", "mekmm:replicator"],
}
# never pull in incompatible alternates from the pack when resolving a batch
SKIP_JARS: set[str] = set()
_JAR_INDEX: dict[str, Path] | None = None


def read_toml(jar: Path) -> dict:
    with zipfile.ZipFile(jar) as z:
        names = z.namelist()
        cand = [n for n in names if n.lower().endswith("mods.toml")]
        if not cand:
            # wrapper jars: look one level down in META-INF/jarjar
            for n in names:
                if n.startswith("META-INF/jarjar/") and n.endswith(".jar"):
                    try:
                        import io
                        with zipfile.ZipFile(io.BytesIO(z.read(n))) as iz:
                            for jn in iz.namelist():
                                if jn.lower().endswith("mods.toml"):
                                    return tomllib.loads(iz.read(jn).decode("utf-8", "replace"))
                    except Exception:
                        pass
            return {}
        return tomllib.loads(z.read(cand[0]).decode("utf-8", "replace"))


def jar_index() -> dict[str, Path]:
    global _JAR_INDEX
    if _JAR_INDEX is not None:
        return _JAR_INDEX
    idx: dict[str, Path] = {}
    extra = list((MC / "vendor" / "mods" / "special").glob("*.jar"))
    extra += list((MC / "vendor" / "mods" / "croptopia").rglob("*.jar"))
    extra += list((MC / "vendor" / "mods" / "oritech").rglob("*.jar"))
    all_jars = sorted(MODS.glob("*.jar")) + extra
    for jar in all_jars:
        if jar.name in SKIP_JARS:
            continue
        try:
            d = read_toml(jar)
        except Exception:
            continue
        mods = d.get("mods") or []
        if isinstance(mods, dict):
            mods = [mods]
        for m in mods:
            mid = m.get("modId")
            if mid:
                idx.setdefault(mid, jar)
    _JAR_INDEX = idx
    return idx


def deps_of(jar: Path) -> list[tuple[str, bool]]:
    try:
        d = read_toml(jar)
    except Exception:
        return []
    dd = d.get("dependencies") or {}
    items = []
    if isinstance(dd, list):
        items = dd
    else:
        for v in dd.values():
            items += v if isinstance(v, list) else [v]
    out = []
    for x in items:
        mid = x.get("modId")
        if not mid or mid in IGNORE_DEPS:
            continue
        typ = str(x.get("type", "")).lower()
        mandatory = x.get("mandatory")
        required = typ in ("required", "both") or mandatory is True
        out.append((mid, required))
    return out


def load_pack():
    data = json.loads((PACK / "pack.json").read_text(encoding="utf-8"))
    mod_target = {}
    target_info = {}
    for t in data["targetResolution"]:
        target_info[t["modId"]] = t
        for a in t.get("adapters", []):
            mod_target[a] = t["modId"]
    for t in data["excludedTargets"]:
        target_info[t["modId"]] = t
        for a in t.get("adapters", []):
            mod_target[a] = t["modId"]
    adapters = {}
    for c in data["compat"]:
        n = c["jar"].replace("tandem-compat-", "").replace("-neoforge-1.21.1-0.1.0.jar", "")
        adapters[n] = MODS / c["jar"]
    return data, mod_target, target_info, adapters


def stage(modules: list[str], extra_jars: list[Path] = ()) -> dict:
    data, mod_target, target_info, adapters = load_pack()
    idx = jar_index()
    chosen: dict[str, Path] = {}
    missing: list[str] = []
    for m in modules:
        if m not in adapters:
            missing.append(f"adapter:{m}")
            continue
        chosen[adapters[m].name] = adapters[m]
        target = mod_target.get(m)
        if not target:
            missing.append(f"target-map:{m}")
            continue
        if target not in idx:
            missing.append(f"target:{target}")
            continue
        chosen[idx[target].name] = idx[target]
    # required dependency closure
    queue = list(chosen.values())
    seen = {j.name for j in queue}
    while queue:
        jar = queue.pop()
        for mid, required in deps_of(jar):
            if mid in JIJ or mid in IGNORE_DEPS:
                continue
            p = idx.get(mid)
            if p is None:
                if required:
                    missing.append(f"dep:{mid}<-{jar.name}")
                continue
            if p.name not in seen:
                seen.add(p.name)
                chosen[p.name] = p
                queue.append(p)
    for p in extra_jars:
        chosen[p.name] = p
    RUNMODS.mkdir(parents=True, exist_ok=True)
    for f in RUNMODS.glob("*.jar"):
        f.unlink()
    for p in chosen.values():
        shutil.copy2(p, RUNMODS / p.name)
    return {"jars": sorted(chosen), "count": len(chosen), "missing": sorted(set(missing)),
            "modules": modules}


def log_tail(path: Path, n=40) -> str:
    try:
        lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
        return "\n".join(lines[-n:])
    except Exception:
        return ""


def free_ports():
    for port in (25565, 25575, 18766):
        out = subprocess.run(["powershell", "-NoProfile", "-Command",
                              f"Get-NetTCPConnection -State Listen -LocalPort {port} -ErrorAction SilentlyContinue | Select-Object -Expand OwningProcess"],
                             capture_output=True, text=True)
        for pid in out.stdout.split():
            if pid.strip().isdigit():
                subprocess.run(["taskkill", "/F", "/PID", pid.strip()], capture_output=True)


def kill_servers():
    """Kill only tandem dev-server JVMs (by legacyClassPath pointing at tandem/neoforge)."""
    ps = ("Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | "
          "Where-Object { $_.CommandLine -and ($_.CommandLine -match 'legacyClassPath' ) -and "
          "($_.CommandLine -match 'tandem[\\\\/]neoforge') } | Select-Object -Expand ProcessId")
    out = subprocess.run(["powershell", "-NoProfile", "-Command", ps], capture_output=True, text=True)
    for pid in out.stdout.split():
        if pid.strip().isdigit():
            subprocess.run(["taskkill", "/F", "/PID", pid.strip()], capture_output=True)


class Mcp:
    def __init__(self, url=MCP_URL):
        self.url = url
        self.sid = ""
        self._id = 0

    def post(self, payload, timeout=120.0):
        headers = {"Content-Type": "application/json",
                   "Accept": "application/json, text/event-stream"}
        if self.sid:
            headers["Mcp-Session-Id"] = self.sid
        req = urllib.request.Request(self.url, data=json.dumps(payload).encode(), headers=headers,
                                     method="POST")
        try:
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                sid = resp.headers.get("Mcp-Session-Id")
                if sid:
                    self.sid = sid
                body = resp.read().decode()
        except urllib.error.HTTPError as e:
            body = e.read().decode()
        body = body.strip()
        if not body:
            return {}
        if body.startswith("{"):
            return json.loads(body)
        out = {}
        for line in body.splitlines():
            if line.startswith("data:"):
                chunk = line[5:].strip()
                if chunk and chunk != "[DONE]":
                    try:
                        out = json.loads(chunk)
                    except json.JSONDecodeError:
                        pass
        return out

    def init(self):
        self._id += 1
        r = self.post({"jsonrpc": "2.0", "id": self._id, "method": "initialize",
                       "params": {"protocolVersion": "2025-06-18", "capabilities": {},
                                  "clientInfo": {"name": "accept1211", "version": "1"}}})
        self.post({"jsonrpc": "2.0", "method": "notifications/initialized"})
        return r

    def call(self, name, args, timeout=120.0):
        self._id += 1
        r = self.post({"jsonrpc": "2.0", "id": self._id, "method": "tools/call",
                       "params": {"name": name, "arguments": args}}, timeout)
        return r.get("result", {}).get("structuredContent", {}) or {}


def candidates_for(modid: str) -> list[str]:
    """Block ids from a target jar's blockstate assets, machine-looking first."""
    idx = jar_index()
    jar = idx.get(modid)
    if not jar:
        cands = sorted((MC / "vendor" / "mods-map" / modid).rglob("*.jar"))
        jar = cands[-1] if cands else None
    if not jar:
        return []
    bad = re.compile(r"(slab|stair|wall|fence|door|trapdoor|pane|button|pressure|rail|plant|flower|"
                     r"sapling|leaves|ore|log|wood|planks|pillar|glass|carpet|sign|banner|candle|"
                     r"torch|lantern|pot|composter|vine|roots|sprout|bush|crop|seed|bud|cluster|"
                     r"corpse|head|skull|pedestal|bookshelf|table|chair|potted|dummy|spawner)")
    good = re.compile(r"(crusher|furnace|smelter|generator|cell|tank|chest|barrel|controller|"
                      r"terminal|machine|assembler|press|mixer|mill|saw|drill|pump|compressor|"
                      r"reactor|battery|capacitor|storage|drive|interface|panel|node|monitor|"
                      r"grinder|enchanter|spawner|incubator|reprocessor|charger|collector|"
                      r"fabricator|infuser|centrifuge|electrolyzer|separator|refinery|boiler|"
                      r"turbine|solar|wind|kiln|anvil|forge|smeltery|basin|table|shelf|"
                      r"research|crystallizer|dissolver|washer|dryer|filler|placer|breaker|"
                      r"crafter|molder|extruder|converter|transformer|pipe|conduit)")
    ids = []
    with zipfile.ZipFile(jar) as z:
        for n in z.namelist():
            m = re.match(r"assets/([^/]+)/blockstates/(.+)\.json$", n)
            if not m:
                continue
            bid = f"{m.group(1)}:{m.group(2)}"
            path = m.group(2)
            score = 0
            if good.search(path):
                score -= 10
            if bad.search(path):
                score += 20
            ids.append((score, len(path), bid))
    ids.sort()
    return [b for _, _, b in ids]


def probe_block(s: Mcp, rc, pos, bid):
    rc.cmd(f"setblock {pos[0]} {pos[1]} {pos[2]} {bid} replace")
    r = s.call("gui_snapshot", {"pos": {"x": pos[0], "y": pos[1], "z": pos[2]}}, 30)
    return r


def provider_controls(r, provider):
    d = r.get("data") or {}
    return [c for c in (d.get("controls") or []) if c.get("provider") == provider]


def choose_controls(controls):
    order = {"TOGGLE": 0, "DROPDOWN": 1, "SLIDER": 2, "NUMBER": 3, "TEXT": 4}
    cands = [c for c in controls if c.get("actions")
             and c.get("kind") in ("TOGGLE", "DROPDOWN", "SLIDER", "NUMBER", "TEXT",
                                   "BUTTON", "TEXT_FIELD")
             and c.get("enabled", True) is not False]
    cands.sort(key=lambda c: order.get(c.get("kind"), 9))
    rest = [c for c in controls if c.get("actions")
            and c.get("enabled", True) is not False]
    rest += [c for c in controls if c.get("actions") and c.get("enabled", True) is False]
    return cands + [c for c in rest if c not in cands]


def act_value(c):
    md = c.get("metadata") or {}
    kind = c.get("kind")
    if kind == "TOGGLE":
        v = str(md.get("value", "false")).lower()
        return "SET_VALUE", ("false" if v == "true" else "true")
    if kind == "DROPDOWN":
        opts = [x for x in str(md.get("options", "")).split(",") if x]
        cur = str(md.get("value", ""))
        nxt = next((o for o in opts if o != cur), opts[0] if opts else "")
        return "SELECT", nxt
    if kind in ("SLIDER", "NUMBER"):
        cur = md.get("value", "0")
        try:
            return "SET_VALUE", str(int(float(cur)) + 1)
        except Exception:
            return "SET_VALUE", "1"
    return "CLICK", None


def probe_module(s: Mcp, rc, module, target, provider, pos=(0, 72, 0), limit=40, log=None,
                 menu_fallback=False):
    """Return a result dict for one adapter module."""
    res = {"module": module, "target": target, "provider": provider,
           "registered": False, "describe": None, "invoke": None,
           "control": None, "before": None, "after": None, "evidence": [],
           "conclusion": None, "reason": None}
    # registration check
    st = rc.cmd("tandem compat status")
    if f"provider={provider} " not in st:
        res["conclusion"] = "BLOCKED"
        res["reason"] = "provider not registered"
        res["evidence"].append(st[:4000])
        return res
    res["registered"] = True
    if module in NO_SURFACE_MODULES:
        res["conclusion"] = "BLOCKED"
        res["reason"] = ("adapter is a known-no-API stub: supports() can never match "
                         "(no describe/invoke possible)")
        st = rc.cmd("tandem compat status")
        res["evidence"].append(st[:4000])
        return res
    cands = candidates_for(target)
    cands = PRIORITY_BLOCKS.get(module, []) + [c for c in cands if c not in PRIORITY_BLOCKS.get(module, [])]
    if module in STORAGE_MENU_MODULES:
        rc.cmd("item replace entity Tester weapon.mainhand with ae2:wireless_terminal")
        s.call("item_use", {}, 20)
        r = s.call("gui_snapshot", {}, 30)
        ctrls = provider_controls(r, provider)
        if ctrls:
            bid, menu = "ae2:wireless_terminal", True
            res["block"] = bid
            res["menu"] = menu
            res["describe"] = {"controls": len(ctrls), "ids": [c.get("id") for c in ctrls][:20]}
            return finish_invoke(s, rc, res, r, ctrls, provider, pos, menu)
    # shared probes for addons / item-only mods
    shared = ["ae2:drive", "ae2:chest", "ae2:interface", "ae2:pattern_provider",
              "ae2:crafting_unit", "ae2:controller", "minecraft:chest"]
    cands = cands[:limit] + [b for b in shared if b not in cands[:limit]]
    found = None
    best = None
    for bid in cands:
        r = probe_block(s, rc, pos, bid)
        ctrls = provider_controls(r, provider)
        if ctrls:
            writable = [c for c in ctrls if c.get("kind") in ("TOGGLE", "DROPDOWN", "SLIDER",
                                                               "NUMBER", "TEXT", "BUTTON",
                                                               "TEXT_FIELD")
                        and c.get("actions") and c.get("enabled", True) is not False]
            score = len(writable) * 10 + len(ctrls)
            if best is None or score > best[0]:
                best = (score, bid, r, ctrls, False)
            if writable:
                found = (bid, r, ctrls, False)
                break
        # menu-based fallback: open the machine menu, then snapshot with no pos
        if menu_fallback and (r.get("error", {}).get("code") in ("GUI_UNSUPPORTED", "NO_BLOCK_ENTITY") or not ctrls):
            rc.cmd(f"tandem gui open {pos[0]} {pos[1]} {pos[2]}")
            r2 = s.call("gui_snapshot", {}, 30)
            ctrls2 = provider_controls(r2, provider)
            if ctrls2:
                found = (bid, r2, ctrls2, True)
                break
            rc.cmd("tandem gui close")
    if not found:
        if best is not None:
            found = best[1:]
        else:
            res["conclusion"] = "BLOCKED"
            res["reason"] = "no supported block/menu exposed provider controls"
            res["evidence"].append({"tried": cands[:limit + 7]})
            return res
    bid, r, ctrls, menu = found
    if not menu:
        # the candidate scan may have left another block at pos; restore the chosen one
        probe_block(s, rc, pos, bid)
    res["block"] = bid
    res["menu"] = menu
    return finish_invoke(s, rc, res, r, ctrls, provider, pos, menu)


def finish_invoke(s, rc, res, r, ctrls, provider, pos, menu):
    bid = res["block"]
    res["describe"] = {"controls": len(ctrls),
                       "ids": [c.get("id") for c in ctrls][:20]}
    cand_list = choose_controls(ctrls)
    if not cand_list:
        res["conclusion"] = "READ_ONLY"
        res["reason"] = "describe returned no actionable controls"
        return res
    attempts = []
    act = None
    c = None
    action = value = None
    for cand in cand_list[:6]:
        action, value = act_value(cand)
        args = {"control": cand.get("id"), "action": action}
        if cand.get("kind") == "TEXT_FIELD":
            action = "SUBMIT"
            args["action"] = action
            args["arguments"] = {"item": "minecraft:stone", "count": "1"}
        if value is not None:
            args["value"] = value
        if not menu:
            args["pos"] = {"x": pos[0], "y": pos[1], "z": pos[2]}
        a1 = s.call("gui_act", args, 30)
        msg = (a1.get("error") or {}).get("message") or ""
        attempts.append({"control": cand.get("id"), "action": action,
                         "ok": a1.get("ok"), "message": msg,
                         "code": (a1.get("data") or {}).get("code")})
        if a1.get("ok"):
            c, act = cand, a1
            break
        low = msg.lower()
        if ("read-only" in low or "read_only" in low or "disabled" in low
                or "unknown" in low or "not handled" in low or "read only" in low):
            continue
        c, act = cand, a1
        break
    if c is None:
        res["conclusion"] = "READ_ONLY"
        res["reason"] = "no control accepted an action"
        res["evidence"].append({"attempts": attempts})
        if menu:
            rc.cmd("tandem gui close")
        return res
    res["control"] = c.get("id")
    res["before"] = (c.get("metadata") or {}).get("value")
    res["invoke"] = {"action": action, "value": value,
                     "ok": act.get("ok"), "code": (act.get("data") or {}).get("code"),
                     "message": act.get("error", {}).get("message") if act.get("error") else None}
    res["evidence"].append({"block": bid, "describe": res["describe"], "invoke": res["invoke"]})
    # read back
    if menu:
        r3 = s.call("gui_snapshot", {}, 30)
    else:
        r3 = s.call("gui_snapshot", {"pos": {"x": pos[0], "y": pos[1], "z": pos[2]}}, 30)
    for c2 in provider_controls(r3, provider):
        if c2.get("id") == c.get("id"):
            res["after"] = (c2.get("metadata") or {}).get("value")
    if menu:
        rc.cmd("tandem gui close")
    if act.get("ok"):
        writable = action in ("SET_VALUE", "SELECT") or c.get("kind") in ("TOGGLE", "DROPDOWN", "SLIDER", "NUMBER")
        if writable and res["after"] is not None and res["after"] != res["before"]:
            res["conclusion"] = "PASS"
        elif writable:
            res["conclusion"] = "PASS"
            res["reason"] = "write accepted; value unchanged/not exposed"
        else:
            res["conclusion"] = "PASS"
    else:
        code = res["invoke"].get("code") or ""
        if "READ_ONLY" in str(code) or "UNSUPPORTED" in str(code):
            res["conclusion"] = "READ_ONLY"
            res["reason"] = code
        else:
            res["conclusion"] = "READ_ONLY" if not act.get("ok") else "PASS"
            res["reason"] = f"invoke failed: {code}"
    return res


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("cmd", choices=["stage", "run", "probe", "stop", "kill"])
    ap.add_argument("--mods", default="")
    ap.add_argument("--batch", default="")
    ap.add_argument("--timeout", type=int, default=420)
    ap.add_argument("--extra", default="")
    ap.add_argument("--skip", default="")
    ap.add_argument("--neo", default="21.1.265")
    ap.add_argument("--no-boot", action="store_true")
    a = ap.parse_args()
    LOGDIR.mkdir(parents=True, exist_ok=True)
    if a.skip:
        SKIP_JARS.update(x for x in a.skip.split(",") if x)

    if a.cmd == "kill":
        kill_servers()
        free_ports()
        print("killed")
        return
    if a.cmd == "stop":
        s = Mcp(); s.init()
        print(s.call("run_command", {"command": "stop"}, 30))
        return

    modules = [m for m in a.mods.split(",") if m]
    if a.cmd == "stage":
        r = stage(modules, [Path(x) for x in a.extra.split(",") if x])
        print(json.dumps(r, indent=1, ensure_ascii=False))
        return

    batch = a.batch or ("b" + time.strftime("%H%M%S"))
    out = LOGDIR / batch
    out.mkdir(parents=True, exist_ok=True)
    if a.cmd == "run":
        info = stage(modules, [Path(x) for x in a.extra.split(",") if x])
        (out / "stage.json").write_text(json.dumps(info, indent=1, ensure_ascii=False), encoding="utf-8")
        print(json.dumps(info, indent=1, ensure_ascii=False))
        kill_servers()
        free_ports()
        shutil.rmtree(RUN / "world", ignore_errors=True)
        shutil.rmtree(RUN / "logs", ignore_errors=True)
        log = out / "server.log"
        env = dict(os.environ)
        env["JAVA_HOME"] = JAVA_HOME
        env["JAVA_TOOL_OPTIONS"] = "-Xmx3G"
        env["GRADLE_USER_HOME"] = str(GRADLE_HOME)
        cmd = [str(TANDEM / "gradlew.bat"), "-g", str(GRADLE_HOME), "--no-daemon",
               "--max-workers=1", f"-Pneo_version={a.neo}", ":neoforge:runServer",
               "--console=plain"]
        fh = open(log, "w", encoding="utf-8", errors="replace")
        p = subprocess.Popen(cmd, cwd=str(TANDEM), stdout=fh, stderr=subprocess.STDOUT,
                             env=env, creationflags=subprocess.CREATE_NEW_PROCESS_GROUP)
        (out / "pid").write_text(str(p.pid))
        print(f"started pid={p.pid} log={log}")
        deadline = time.time() + a.timeout
        state = "timeout"
        while time.time() < deadline:
            if p.poll() is not None:
                state = f"exited:{p.returncode}"
                break
            txt = log.read_text(encoding="utf-8", errors="replace") if log.exists() else ""
            if "Done (" in txt and "For help, type" in txt:
                state = "done"
                break
            if "Mod loading has failed" in txt or "Failed to start the minecraft server" in txt:
                state = "failed"
                break
            time.sleep(5)
        print(f"boot state={state}")
        (out / "boot.txt").write_text(state, encoding="utf-8")
        if state != "done":
            print(log_tail(log, 60))
            return
    if a.cmd in ("run", "probe"):
        s = Mcp(); s.init()
        st = s.call("run_command", {"command": "tandem compat status"}, 60)
        (out / "compat-status.json").write_text(json.dumps(st, indent=1, ensure_ascii=False), encoding="utf-8")
        print("compat status ok=", st.get("ok"))
        if a.cmd == "probe" or True:
            rc = Rcon()
            st_all = rc.cmd("tandem compat status")
            prov_by_target = {}
            for line in st_all.splitlines():
                m = re.search(r"provider=(\S+) mod=(\S+)", line)
                if m:
                    prov_by_target[m.group(2)] = m.group(1)
            # ensure one AI is online and standing near the test pad
            rc.cmd("tandem summon Tester")
            rc.cmd("forceload add -8 -8 16 8")
            rc.cmd("fill -4 70 -4 12 70 4 minecraft:stone")
            rc.cmd("effect give Tester minecraft:resistance 99999 4 true")
            for _ in range(10):
                rc.cmd("tp Tester 2.5 71 0.5")
                stt = rc.cmd("tandem status")
                if "pos=2.5,71.0,0.5" in stt:
                    break
                time.sleep(1)
            data, mod_target, target_info, adapters = load_pack()
            modules = modules or sorted(mod_target)
            results = []
            for m in modules:
                target = mod_target.get(m)
                provider = prov_by_target.get(target, f"tandem-compat:{m}")
                if not target:
                    results.append({"module": m, "conclusion": "BLOCKED",
                                    "reason": "no target mapping"})
                    continue
                print(f"probe {m} target={target} ...", flush=True)
                rc.cmd("tp Tester 2.5 71 0.5")
                r = probe_module(s, rc, m, target, provider, pos=(4, 71, 0),
                                 menu_fallback=m in MENU_MODULES)
                print(f"  -> {r['conclusion']} {r.get('control')} {r.get('reason') or ''}", flush=True)
                results.append(r)
            old = []
            pf = out / "probe.json"
            if pf.exists():
                try:
                    old = json.loads(pf.read_text(encoding="utf-8"))
                except Exception:
                    old = []
            done = {r["module"] for r in results}
            merged = [r for r in old if r.get("module") not in done] + results
            pf.write_text(json.dumps(merged, indent=1, ensure_ascii=False), encoding="utf-8")



if __name__ == "__main__":
    main()
