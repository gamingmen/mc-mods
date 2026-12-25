"""Starts a real Fabric server with the built jars and checks that they work.

Usage: smoke_test.py JAR_DIR WORK_DIR     (WORK_DIR must be empty or missing)
Running it accepts the Minecraft EULA for the test server.
"""
import hashlib
import json
import re
import shutil
import socket
import subprocess
import sys
import threading
import time
import urllib.request
import zipfile
from pathlib import Path

LAUNCHER = "https://meta.fabricmc.net/v2/versions/loader/26.3/0.20.1/2.0.1/server/jar"
LIBRARIES = {  # name: (url, sha512)
    "fabric-api.jar": (
        "https://cdn.modrinth.com/data/P7dR8mSH/versions/uim1dISX/fabric-api-0.170.0%2B26.3.jar",
        "a6788f663f7ab3744611952a1515d61373beb09d8db2f2646003c0260773da8300f6081eb8b67d485a2a7472b42093b85fb8fade63c4cd0284e24c755c49e854"),
    "cloth-config.jar": (
        "https://cdn.modrinth.com/data/9s6osm5g/versions/vlfDgGDj/cloth-config-fabric-26.3.172.jar",
        "cc6b872837c1c9080a506293cc14dfc9144fa6bc1d0c28ad4cd8ecc88449e71353f30276f7b76078cf06f29cb4b63027c0062955f2ecefc80302f694aad421fc"),
}

# Structures that must be findable in the world.
LOCATE = """
betterstrongholds:stronghold bettermineshafts:mineshaft_oak betteroceanmonuments:ocean_monument
betterdungeons:zombie_dungeon betterdungeons:skeleton_dungeon betterdungeons:spider_dungeon
betterdungeons:small_dungeon battle_towers:overworld joshie:blossom_blade
minecraft:village_plains minecraft:pillager_outpost minecraft:swamp_hut
""".split()
# (command, text the server must answer with)
CHECKS = [("forceload add -48 -48 96 96", "to be force loaded")]
CHECKS += [(f"locate structure {s}", f"The nearest {s} is at") for s in LOCATE]
CHECKS += [
    ("execute in minecraft:the_nether run locate structure battle_towers:nether", "The nearest battle_towers:nether is at"),
    ("place structure betterdungeons:zombie_dungeon 0 80 0", 'Generated structure "betterdungeons:zombie_dungeon"'),
    ("place structure battle_towers:overworld 32 80 0", 'Generated structure "battle_towers:overworld"'),
    ("place structure joshie:blossom_blade 64 80 0", 'Generated structure "joshie:blossom_blade"'),
    ("place structure betterstrongholds:stronghold 32 0 32", 'Generated structure "betterstrongholds:stronghold"'),
    ("place feature yungsbridges:bridge/stone/15_1 0 100 0", 'Placed "yungsbridges:bridge/stone/15_1"'),
    # The enchantments are only there when the item modifiers were read correctly.
    ("execute as @e[type=armor_stand,tag=BlessedBlade] if items entity @s weapon.mainhand *[enchantments] run say sword ok", "sword ok"),
    ("loot spawn 0 250 0 loot spellbound_weapons:item/blazeblade", "Dropped 1 [Blazeblade]"),
    ("loot spawn 0 250 0 loot battle_towers:treasure", "Dropped"),
    ("reload", "Reloading!"),
    ("say reload finished", "reload finished"),
]
PROBLEM = re.compile(r"/(ERROR|FATAL)\]|Couldn't parse|Couldn't load|Failed to (load|parse)|Mixin apply .*failed|unreferenced|Unbound values")
# Only logged because /place builds everything in one go.
HARMLESS = re.compile(r"Trying to mark a block for post ?processing")


def download(url, dest, sha512=None):
    for attempt in range(4):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "mc-mods-ci"})
            with urllib.request.urlopen(req, timeout=60) as r:
                data = r.read()
            break
        except OSError as e:
            if attempt == 3:
                sys.exit(f"Could not download {url}: {e}")
            time.sleep(5 * 2 ** attempt)
    if sha512 and hashlib.sha512(data).hexdigest() != sha512:
        sys.exit(f"Wrong checksum for {url}")
    dest.write_bytes(data)


def main():
    jars = sorted(Path(sys.argv[1]).glob("*.jar"))
    work = Path(sys.argv[2])
    if not jars:
        sys.exit("No jars to test")
    if work.exists() and any(work.iterdir()):
        sys.exit(f"{work} is not empty")
    (work / "mods").mkdir(parents=True)
    ids = set()
    for jar in jars:
        shutil.copy(jar, work / "mods")
        ids.add(json.loads(zipfile.ZipFile(jar).read("fabric.mod.json").decode())["id"])
    for name, (url, sha) in LIBRARIES.items():
        download(url, work / "mods" / name, sha)
    download(LAUNCHER, work / "launcher.jar")
    (work / "eula.txt").write_text("eula=true\n")
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        port = s.getsockname()[1]
    (work / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={port}\npause-when-empty-seconds=0\nonline-mode=false\nlevel-seed=12345\n"
        "view-distance=4\nsimulation-distance=4\nsync-chunk-writes=false\nmax-tick-time=-1\n")

    server = subprocess.Popen(["java", "-Xmx3G", "-jar", "launcher.jar", "nogui"], cwd=work, text=True, bufsize=1,
                              encoding="utf-8", errors="replace", stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    log = []

    def read():
        with open(work / "server.log", "w", encoding="utf-8") as f:
            for line in server.stdout:
                log.append(line.rstrip("\n"))
                f.write(line)
                f.flush()

    reader = threading.Thread(target=read, daemon=True)
    reader.start()

    def wait_for(text, start, timeout):
        end = time.monotonic() + timeout
        while True:
            alive = server.poll() is None
            if any(text in line for line in log[start:]):
                return True
            if not alive or time.monotonic() > end:
                return False
            time.sleep(0.2)

    failures = []
    try:
        if not wait_for("Done (", 0, 600):
            failures.append("the server did not start")
        else:
            missing = sorted(i for i in ids if not any(re.match(rf"\s*- {re.escape(i)} ", line) for line in log))
            if missing:
                failures.append(f"mods not loaded: {', '.join(missing)}")
            for command, expected in CHECKS:
                start = len(log)
                server.stdin.write(command + "\n")
                server.stdin.flush()
                ok = wait_for(expected, start, 180)
                print("ok  " if ok else "FAIL", command, flush=True)
                if not ok:
                    failures.append(f"{command!r} did not answer {expected!r}; got: {log[start:][-3:]}")
                    if server.poll() is not None:
                        failures.append("the server crashed")
                        break
                if command.startswith("forceload") or command == "reload":
                    time.sleep(10)  # let the chunks generate, or the reload finish and log its errors
            if server.poll() is None:
                server.stdin.write("stop\n")
                server.stdin.flush()
                server.wait(120)
    except (BrokenPipeError, subprocess.TimeoutExpired) as e:
        failures.append(f"the server stopped responding: {e!r}")
    finally:
        if server.poll() is None:
            server.kill()
        reader.join(10)

    problems = [line for line in log if PROBLEM.search(line) and not HARMLESS.search(line)]
    if problems:
        failures.append(f"{len(problems)} error lines in the server log")
        print("\n".join(problems[:40]))
    if failures:
        print("\nLast log lines:\n" + "\n".join(log[-25:]))
        sys.exit("\nSmoke test FAILED:\n- " + "\n- ".join(failures))
    print(f"\nSmoke test passed with {len(jars)} mods.")


main()
