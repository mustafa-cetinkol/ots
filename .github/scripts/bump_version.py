#!/usr/bin/env python3
"""main dalına yapılan her push'ta sürüm numarasını otomatik ilerletir.

En son kararlı GitHub Release sürümüyle kaynak koddaki sürüm aynıysa (ya da
kaynaktaki sürüm daha eskiyse) yama numarası 1 artırılır ve `versionCode`
1 artırılır. Sürüm bilgileri `composeApp/build.gradle.kts` ve `AppConstants.kt`
dosyalarında güncellenir. Kaynak koddaki sürüm zaten en son sürümden ileriyse
(elle yükseltilmişse) dokunulmaz.

Çıktı, GitHub Actions `GITHUB_OUTPUT` biçimindedir:
  bumped=true|false
  version_name=X.Y.Z
  version_code=N
  previous_version_name=A.B.C
  previous_version_code=M
"""

from __future__ import annotations

import argparse
import pathlib
import re
import sys

GRADLE_REL = "composeApp/build.gradle.kts"
CONSTANTS_REL = "composeApp/src/commonMain/kotlin/com/example/proje/AppConstants.kt"

VERSION_RE = re.compile(r"^[vV]?(\d+(?:\.\d+)*)")


def parse_version(text: str) -> list[int] | None:
    match = VERSION_RE.match((text or "").strip())
    if not match:
        return None
    return [int(part) for part in match.group(1).split(".")]


def compare_versions(a: list[int], b: list[int]) -> int:
    size = max(len(a), len(b))
    pa = a + [0] * (size - len(a))
    pb = b + [0] * (size - len(b))
    if pa > pb:
        return 1
    if pa < pb:
        return -1
    return 0


def bump_patch(version: list[int]) -> list[int]:
    parts = list(version)
    while len(parts) < 3:
        parts.append(0)
    parts[-1] += 1
    return parts


def format_version(parts: list[int]) -> str:
    return ".".join(str(part) for part in parts)


def extract(pattern: str, text: str, label: str, source: str) -> str:
    match = re.search(pattern, text, flags=re.MULTILINE)
    if not match:
        raise SystemExit(f"Hata: {source} içinde {label} bulunamadı.")
    return match.group(1)


def replace_once(pattern: str, replacement: str, text: str, label: str, source: str) -> str:
    new_text, count = re.subn(pattern, replacement, text, count=1, flags=re.MULTILINE)
    if count != 1:
        raise SystemExit(f"Hata: {source} içinde {label} güncellenemedi.")
    return new_text


def main() -> None:
    parser = argparse.ArgumentParser(description="Sürüm numarasını en son kararlı sürümle karşılaştırıp gerekirse ilerletir.")
    parser.add_argument("--root", default=".", help="Depo kök dizini")
    parser.add_argument("--latest-tag", default="", help="En son kararlı GitHub Release etiketi (örn. v1.0.2)")
    args = parser.parse_args()

    root = pathlib.Path(args.root).resolve()
    gradle_path = root / GRADLE_REL
    constants_path = root / CONSTANTS_REL
    gradle = gradle_path.read_text(encoding="utf-8")
    constants = constants_path.read_text(encoding="utf-8")

    current_name = extract(r'^\s*versionName\s*=\s*"([^"]+)"', gradle, "versionName", GRADLE_REL)
    current_code = int(extract(r"^\s*versionCode\s*=\s*(\d+)", gradle, "versionCode", GRADLE_REL))
    current_parts = parse_version(current_name)
    if current_parts is None:
        raise SystemExit(f"Hata: geçersiz versionName: {current_name!r}")
    latest_parts = parse_version(args.latest_tag)

    bumped = False
    new_name = current_name
    new_code = current_code

    if latest_parts is not None and compare_versions(current_parts, latest_parts) <= 0:
        new_name = format_version(bump_patch(latest_parts))
        new_code = current_code + 1
        gradle = replace_once(
            r"^(\s*versionCode\s*=\s*)\d+",
            rf"\g<1>{new_code}",
            gradle,
            "versionCode",
            GRADLE_REL,
        )
        gradle = replace_once(
            r'^(\s*versionName\s*=\s*)"[^"]*"',
            rf'\g<1>"{new_name}"',
            gradle,
            "versionName",
            GRADLE_REL,
        )
        gradle = replace_once(
            r'^(\s*packageVersion\s*=\s*)"[^"]*"',
            rf'\g<1>"{new_name}"',
            gradle,
            "packageVersion",
            GRADLE_REL,
        )
        constants = replace_once(
            r'(const val kAppVersionName\s*=\s*)"[^"]*"',
            rf'\g<1>"{new_name}"',
            constants,
            "kAppVersionName",
            CONSTANTS_REL,
        )
        constants = replace_once(
            r"(const val kAppVersionCode\s*=\s*)\d+",
            rf"\g<1>{new_code}",
            constants,
            "kAppVersionCode",
            CONSTANTS_REL,
        )
        gradle_path.write_text(gradle, encoding="utf-8")
        constants_path.write_text(constants, encoding="utf-8")
        bumped = True

    print(
        f"Sürüm karşılaştırması: kaynak={current_name} ({current_code}), "
        f"en son kararlı sürüm={args.latest_tag or 'yok'} -> "
        f"{new_name} ({new_code}), bumped={str(bumped).lower()}",
        file=sys.stderr,
        flush=True,
    )
    print(f"bumped={'true' if bumped else 'false'}")
    print(f"version_name={new_name}")
    print(f"version_code={new_code}")
    print(f"previous_version_name={current_name}")
    print(f"previous_version_code={current_code}")


if __name__ == "__main__":
    main()
