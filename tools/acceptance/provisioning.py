"""The mods' jars and the servers they run on: built or downloaded, installed, configured."""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import tomllib
import urllib.error
import urllib.request
from pathlib import Path

from server_process import WORK, Net, say

REPO = Path(__file__).resolve().parents[2]
MODS = {"krios_core": REPO / "mods" / "core", "krios_industry": REPO / "mods" / "industry",
        "krios_storage": REPO / "mods" / "storage"}
# The prefix of a mod's release tags (ADR-009): core/v0.1.0, industry/v0.1.0.
RELEASE_TAGS = {"krios_core": "core", "krios_industry": "industry"}
# The mods taken from their published release instead of the build (--released-industry): when a core
# goes out without a new Industry, players run it with the Industry jar compiled against the old core.
RELEASED: set[str] = set()

# Written into a server.properties that lacks them; the values already in an
# existing file are used as they are.
RCON_PORT, RCON_PASSWORD, GAME_PORT = 25575, "krios", 25599


def read_properties(path: Path) -> dict[str, str]:
    props: dict[str, str] = {}
    if path.is_file():
        for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                key, value = line.split("=", 1)
                props[key.strip()] = value.strip()
    return props


def write_ascii(path: Path, text: str) -> None:
    # Run-dir files must be ASCII without a BOM, or the server misreads the first key.
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(text.encode("ascii"))


def ensure_server_files(run_dir: Path) -> Net:
    """eula.txt, and the RCON keys of server.properties when they are missing;
    nothing else in the run dir is touched, and values already there win."""
    eula = run_dir / "eula.txt"
    if "eula=true" not in (eula.read_text(errors="replace") if eula.is_file() else ""):
        write_ascii(eula, "eula=true\n")
    path = run_dir / "server.properties"
    props = read_properties(path)
    if not path.is_file():
        fresh = {"enable-rcon": "true", "rcon.password": RCON_PASSWORD, "rcon.port": str(RCON_PORT),
                 "server-port": str(GAME_PORT), "online-mode": "false", "level-name": "world",
                 "spawn-protection": "0"}
        write_ascii(path, "".join(f"{k}={v}\n" for k, v in fresh.items()))
    else:
        missing = {}
        if props.get("enable-rcon") != "true":
            missing["enable-rcon"] = "true"
        if not props.get("rcon.password"):
            missing["rcon.password"] = RCON_PASSWORD
        if not props.get("rcon.port"):
            missing["rcon.port"] = str(RCON_PORT)
        if missing:
            lines = [line for line in path.read_text(encoding="utf-8", errors="replace").splitlines()
                     if line.split("=", 1)[0].strip() not in missing]
            lines += [f"{k}={v}" for k, v in missing.items()]
            write_ascii(path, "\n".join(lines).encode("ascii", "replace").decode("ascii") + "\n")
    props = read_properties(path)
    return Net(int(props.get("rcon.port", RCON_PORT)), props.get("rcon.password", RCON_PASSWORD),
               int(props.get("server-port") or 25565), props.get("level-name") or "world")


def fresh_world(run_dir: Path, level: str) -> None:
    world = run_dir / level
    if world.is_dir():
        shutil.rmtree(world)


def download(url: str, dest: Path) -> Path:
    if dest.is_file() and dest.stat().st_size > 0:
        return dest
    dest.parent.mkdir(parents=True, exist_ok=True)
    say(f"  downloading {dest.name}")
    part = dest.with_suffix(dest.suffix + ".part")
    request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (acceptance-tests)"})
    with urllib.request.urlopen(request, timeout=120) as response, open(part, "wb") as out:
        shutil.copyfileobj(response, out)
    part.replace(dest)
    return dest


def gradle_property(mod_dir: Path, key: str) -> str:
    value = read_properties(mod_dir / "gradle.properties").get(key)
    if not value:
        raise SystemExit(f"{mod_dir / 'gradle.properties'} has no '{key}'")
    return value


def load_versions() -> dict:
    with open(Path(__file__).resolve().parent / "versions.toml", "rb") as f:
        return tomllib.load(f)


def mod_jar(mod: str, loader: str) -> Path:
    mod_dir = MODS[mod]
    if mod in RELEASED:
        return release_jar(load_versions(), mod, loader, gradle_property(mod_dir, "version"))
    name = f"{mod}-{loader}-{gradle_property(mod_dir, 'minecraft_version')}-{gradle_property(mod_dir, 'version')}.jar"
    jar = mod_dir / loader / "build" / "libs" / name
    if not jar.is_file():
        raise SystemExit(f"missing {jar.relative_to(REPO)}: build the mods first, or pass --build")
    return jar


def third_parties(v: dict, loader: str, viewers: bool) -> list[Path]:
    mc = v["minecraft"]
    d = WORK / "downloads"
    jars: list[Path] = []
    if loader == "fabric":
        api = v["fabric"]["api"]
        jars.append(download(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar",
                             d / f"fabric-api-{api}.jar"))
    if viewers:
        w = v["viewers"]
        blame = "https://maven.blamejared.com"
        jars.append(download(f"{blame}/mezz/jei/jei-{mc}-{loader}/{w['jei']}/jei-{mc}-{loader}-{w['jei']}.jar",
                             d / f"jei-{mc}-{loader}-{w['jei']}.jar"))
        jars.append(download(
            f"https://maven.terraformersmc.com/dev/emi/emi-{loader}/{w['emi']}/emi-{loader}-{w['emi']}.jar",
            d / f"emi-{loader}-{w['emi']}.jar"))
        for artifact, version in (("mezz_config", w["mezz_config"]), ("mezz_config_gui", w["mezz_config_gui"])):
            name = f"{artifact}-{mc}-{loader}-{version}.jar"
            jars.append(download(f"{blame}/net/mezzdev/config/{artifact}-{mc}-{loader}/{version}/{name}", d / name))
    return jars


def java_major(java: str) -> tuple[int, str]:
    try:
        out = subprocess.run([java, "-version"], check=False, capture_output=True, text=True)
    except OSError as e:
        return 0, str(e)
    text = (out.stderr + out.stdout).strip()
    m = re.search(r'version "(\d+)', text)
    return (int(m.group(1)) if m else 0), text.splitlines()[0] if text else "no output"


def find_java(explicit: str | None) -> str:
    if explicit:
        candidates = [explicit]
    elif os.environ.get("JAVA_HOME"):
        candidates = [str(Path(os.environ["JAVA_HOME"]) / "bin" / ("java.exe" if os.name == "nt" else "java"))]
    else:
        candidates = [shutil.which("java") or "java"]
    java = candidates[0]
    if Path(java).is_dir():
        java = str(Path(java) / "bin" / ("java.exe" if os.name == "nt" else "java"))
    major, found = java_major(java)
    if major < 21:
        raise SystemExit(f"the production servers need Java 21 or newer; {java} is: {found}. Pass --java <path>.")
    say(f"Java for the production servers: {java} ({found})")
    return java


def provision(target: str, loader: str, mod_jars: list[Path], viewers: bool, v: dict,
              java: str) -> tuple[Path, list[str]]:
    """Installs or refreshes one production server; returns its dir and its command."""
    server_dir = WORK / target
    (server_dir / "mods").mkdir(parents=True, exist_ok=True)
    d = WORK / "downloads"
    if loader == "neoforge":
        version = v["neoforge"]["version"]
        marker = server_dir / "installed-neoforge.txt"
        args_file = f"libraries/net/neoforged/neoforge/{version}/{'win_args.txt' if os.name == 'nt' else 'unix_args.txt'}"
        if (marker.read_text().strip() if marker.is_file() else "") != version or not (server_dir / args_file).is_file():
            installer = download(
                f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{version}/neoforge-{version}-installer.jar",
                d / f"neoforge-{version}-installer.jar")
            say(f"  installing NeoForge {version} into {server_dir.relative_to(REPO)}")
            with open(server_dir / "install.log", "wb") as log:
                done = subprocess.run([java, "-jar", str(installer), "--install-server", "."], check=False, cwd=server_dir,
                                      stdout=log, stderr=subprocess.STDOUT)
            if done.returncode != 0:
                raise SystemExit(f"the NeoForge installer failed, see {server_dir / 'install.log'}")
            marker.write_text(version + "\n")
        command = [java, "-Xmx3G", f"@{args_file}", "nogui"]
    else:
        f = v["fabric"]
        launcher = download(
            f"https://meta.fabricmc.net/v2/versions/loader/{v['minecraft']}/{f['loader']}/{f['installer']}/server/jar",
            d / f"fabric-server-launch-{v['minecraft']}-{f['loader']}-{f['installer']}.jar")
        shutil.copyfile(launcher, server_dir / "fabric-server-launch.jar")
        command = [java, "-Xmx3G", "-jar", "fabric-server-launch.jar", "nogui"]
    for old in (server_dir / "mods").glob("*.jar"):
        old.unlink()
    for jar in mod_jars + third_parties(v, loader, viewers):
        shutil.copyfile(jar, server_dir / "mods" / jar.name)
    return server_dir, command


def release_jar(v: dict, mod: str, loader: str, version: str) -> Path:
    name = f"{mod}-{loader}-{v['minecraft']}-{version}.jar"
    url = f"{v['upgrade']['releases']}/{RELEASE_TAGS[mod]}/v{version}/{name}"
    try:
        return download(url, WORK / "downloads" / "releases" / name)
    except urllib.error.HTTPError as e:
        raise SystemExit(f"no published jar of {mod} {version} ({e}): {url}") from e


def gradle(mod_dir: Path, *args: str) -> list[str]:
    if os.name == "nt":
        # The full path: cmd does not always look in the current directory.
        return ["cmd", "/c", str(mod_dir / "gradlew.bat"), *args]
    return [str(mod_dir / "gradlew"), *args]


def build_mods() -> None:
    for mod, mod_dir in MODS.items():
        log = WORK / "logs" / f"build-{mod}.log"
        log.parent.mkdir(parents=True, exist_ok=True)
        say(f"Building {mod_dir.relative_to(REPO)} ...")
        with open(log, "wb") as out:
            done = subprocess.run(gradle(mod_dir, "build", "--no-daemon", "-q"), check=False, cwd=mod_dir,
                                  stdout=out, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL)
        if done.returncode != 0:
            tail = log.read_text(encoding="utf-8", errors="replace").strip().splitlines()[-15:]
            raise SystemExit(f"gradlew build failed in {mod_dir} (see {log}):\n" + "\n".join(tail))
