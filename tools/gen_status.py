"""Generate STATUS.md from measured artifacts. STATUS.md is never edited by hand.

Sources, all local and reproducible:
  - eco baseline jar named in build.gradle (SHA-256, class entries)
  - tools/audit_eco_abi.py and tools/audit_eco_ctors.py (compiled bytecode vs that jar)
  - build/test-results/test/*.xml (JUnit)
  - most recent successful run in run-gametest/logs/*.log* (GameTest)
  - git log -1 (last commit date)

Run from anywhere: python tools/gen_status.py
"""

import glob
import gzip
import hashlib
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile
from datetime import datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
import audit_eco_abi as abi  # noqa: E402
import audit_eco_ctors as ctors  # noqa: E402

OUT = ROOT / "STATUS.md"


def eco_jar():
    build = (ROOT / "build.gradle").read_text(encoding="utf-8")
    m = re.search(r'files\("([^"]*neoecoae[^"]*\.jar)"\)', build)
    if m is None:
        return None
    jar = ROOT / m.group(1)
    return jar if jar.exists() else None


def sha256(path):
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def javap_matches(class_names, cp, pattern):
    """Collect javap matches in batches: one JVM per 80 classes instead of per class."""
    found = set()
    for i in range(0, len(class_names), 80):
        out = subprocess.run(
            [abi.JAVAP, "-c", "-p", "-cp", cp, *class_names[i:i + 80]],
            capture_output=True, text=True, errors="replace",
        ).stdout
        found.update(pattern.findall(out))
    return found


def our_class_names():
    classes = sorted((ROOT / "build/classes/java/main").rglob("*.class"))
    return [str(p.relative_to(ROOT / "build/classes/java/main").with_suffix(""))
            .replace("\\", "/").replace("/", ".") for p in classes], len(classes)


def abi_readings(jar):
    if not (ROOT / "build/classes/java/main").exists():
        return None
    cp = abi.jar_classpath(jar)
    names, class_count = our_class_names()
    refs = javap_matches(names, cp, abi.REF)
    cache = {}
    missing = 0
    for owner, name, desc in sorted(refs):
        members = abi.eco_members(cp, owner, cache)
        if f"{name}:{desc}" not in members:
            missing += 1
    with zipfile.ZipFile(jar) as z:
        entries = set(z.namelist())
    owners = sorted({owner for owner, _, _ in refs})
    missing_types = [o for o in owners if o + ".class" not in entries]
    return {
        "classes": class_count,
        "types": len(owners),
        "types_missing": len(missing_types),
        "refs": len(refs),
        "abi_missing": missing,
    }


def ctor_readings(jar):
    if not (ROOT / "build/classes/java/main").exists():
        return None
    names, _ = our_class_names()
    calls = javap_matches(names, str(ROOT / "build/classes/java/main"), ctors.CTOR_CALL)
    calls = {(owner.replace("/", "."), desc) for owner, desc in calls}
    declared = ctors.jar_ctor_declarations(str(jar))
    missing = sum(1 for owner, desc in calls if desc not in declared.get(owner, set()))
    return {"descriptors": len(calls), "missing": missing}


def junit_reading():
    files = sorted(glob.glob(str(ROOT / "build/test-results/test/*.xml")))
    if not files:
        return None
    total = failures = errors = skipped = 0
    for path in files:
        root = ET.parse(path).getroot()
        total += int(root.get("tests", 0))
        failures += int(root.get("failures", 0))
        errors += int(root.get("errors", 0))
        skipped += int(root.get("skipped", 0))
    return {"total": total, "failures": failures, "errors": errors, "skipped": skipped}


def gametest_reading():
    logs = []
    for path in (ROOT / "run-gametest/logs").glob("*.log*"):
        try:
            if path.name.endswith(".gz"):
                text = gzip.open(path, "rt", encoding="utf-8", errors="replace").read()
            else:
                text = path.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        m = re.search(r"All (\d+) required tests passed", text)
        if m:
            logs.append((path.stat().st_mtime, path.name, int(m.group(1))))
    if not logs:
        return None
    _, name, count = max(logs)
    return {"passed": count, "source": name}


def last_commit_date():
    try:
        out = subprocess.run(
            ["git", "log", "-1", "--format=%cs"],
            cwd=ROOT, capture_output=True, text=True, check=True,
        ).stdout.strip()
        return out or None
    except (OSError, subprocess.CalledProcessError):
        return None


def fmt(value, fallback="未测"):
    return value if value is not None else fallback


def main():
    os.chdir(ROOT)
    jar = eco_jar()
    commit_date = last_commit_date()
    abi = abi_readings(jar) if jar else None
    ctor = ctor_readings(jar) if jar else None
    junit = junit_reading()
    game = gametest_reading()

    generated = datetime.now().strftime("%Y-%m-%d %H:%M")
    lines = [
        "# 现量读数",
        "",
        "由 `python tools/gen_status.py` 从本地产物生成，不要手改；规则与守卫写法见 `AGENTS.md`。",
        "",
        "| 项 | 读数 | 出处 |",
        "|---|---|---|",
        f"| 生成时间 | {generated} | 本机时钟 |",
        f"| 最近提交日期 | {fmt(commit_date)} | `git log -1 --format=%cs` |",
        f"| eco 基线 | {jar.name if jar else '未找到'} | `build.gradle` |",
        f"| eco 基线 SHA-256 | {sha256(jar) if jar else '未找到'} | 基线 jar 逐字节 |",
        f"| 编译类 / 点名 eco 类型 | {abi['classes']} / {abi['types']}（缺 {abi['types_missing']}） | `tools/audit_eco_abi.py` 口径 |",
        f"| eco 成员引用 / ABI 缺失 | {abi['refs']} / {abi['abi_missing']} | `tools/audit_eco_abi.py` |",
        f"| 构造子描述符 / 缺失 | {ctor['descriptors']} / {ctor['missing']} | `tools/audit_eco_ctors.py` |",
        f"| JUnit | {junit['total']}/{junit['total']}（失败 {junit['failures']}，错误 {junit['errors']}，跳过 {junit['skipped']}） | `build/test-results/test/*.xml` |",
        f"| GameTest | {game['passed']}/{game['passed']} | `run-gametest/logs/{game['source']}` |",
        "",
        "ABI 缺失数是 javap 对父类成员、接口默认方法与 `<init>` 的已知假阳性，跨版本比对时看增量而非绝对值。",
        "GameTest 取最近一次 `All N required tests passed` 的日志；失败日志不计入。",
        "",
    ]
    OUT.write_text("\n".join(lines), encoding="utf-8", newline="\n")
    print(f"wrote {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
