"""Create the signed Gitakosha feed from an already signed Android release APK."""

import argparse
import base64
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
from urllib.parse import urlsplit


ROOT = Path(__file__).resolve().parents[1]
APP_ID = "org.gitakosha.android"


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("repo_url")
    args = parser.parse_args()

    url = urlsplit(args.repo_url)
    if url.scheme != "https" or not url.hostname or not url.path.endswith("/repo"):
        parser.error("repo_url must be a public HTTPS URL ending in /repo")
    if url.username or url.password or url.query or url.fragment:
        parser.error("repo_url must contain only a host and path")
    for name in ("ANDROID_HOME", "FDROID_REPO_KEYSTORE_BASE64", "FDROID_REPO_PASSWORD"):
        if not os.environ.get(name):
            parser.error(f"Set {name} before building the F-Droid repository")
    with tempfile.TemporaryDirectory(prefix="gitakosha-fdroid-") as directory:
        workspace = Path(directory)
        repo = workspace / "repo"
        repo.mkdir()
        shutil.copy2(args.apk, repo / args.apk.name)
        shutil.copy2(ROOT / "apps/web/public/icon-192-any.png", workspace / "icon.png")
        metadata = workspace / "metadata"
        metadata.mkdir()
        shutil.copy2(ROOT / "distribution/fdroid" / f"{APP_ID}.yml", metadata)

        key = workspace / "repo.p12"
        encoded_key = os.environ.pop("FDROID_REPO_KEYSTORE_BASE64").strip()
        key.write_bytes(base64.b64decode(encoded_key, validate=True))
        config = {
            "sdk_path": os.environ["ANDROID_HOME"],
            "repo_url": args.repo_url,
            "repo_name": "Gitakosha",
            "repo_description": "Official Gitakosha Android releases",
            "repo_icon": "icon.png",
            "archive_older": 0,
            "keystore": str(key),
            "repo_keyalias": "fdroid",
            "keystorepass": {"env": "FDROID_REPO_PASSWORD"},
            "keypass": {"env": "FDROID_REPO_PASSWORD"},
        }
        config_path = workspace / "config.yml"
        config_path.write_text(json.dumps(config), encoding="utf-8")
        config_path.chmod(0o600)
        fdroid = Path(sys.executable).with_name("fdroid")
        subprocess.run([fdroid, "update"], cwd=workspace, check=True)

        index = json.loads((repo / "index-v2.json").read_text(encoding="utf-8"))
        versions = index.get("packages", {}).get(APP_ID, {}).get("versions", {})
        if not any(version["file"]["name"] == f"/{args.apk.name}" for version in versions.values()):
            raise SystemExit("F-Droid did not index the supplied Gitakosha APK")
        subprocess.run(["jarsigner", "-verify", repo / "entry.jar"], check=True)
        shutil.copytree(repo, args.output)
    print(f"F-Droid repository: {args.repo_url}")


if __name__ == "__main__":
    main()
