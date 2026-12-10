#!/usr/bin/env python3
"""Build a versioned ImpEx content-assist archive and Pages manifest."""

import hashlib
import json
import os
import pathlib
import zipfile


ROOT = pathlib.Path(os.path.abspath(__file__)).parents[3]
DOCS = ROOT / "docs" / "dev" / "impex"
PACKAGE_DIRECTORY = ROOT / "impex-content-assist"


def properties(path):
    result = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            result[key.strip()] = value.strip()
    return result


def main():
    package = properties(DOCS / "content-assist-package.properties")
    version = package["version"]
    document = DOCS / package["document"]
    PACKAGE_DIRECTORY.mkdir(parents=True, exist_ok=True)
    archive = PACKAGE_DIRECTORY / (version + ".zip")
    with zipfile.ZipFile(archive, "w", compression=zipfile.ZIP_DEFLATED) as output:
        output.write(document, "content-assist.md")
        output.writestr("version.txt", version + "\n")

    digest = hashlib.sha256(archive.read_bytes()).hexdigest()
    manifest = {
        "version": version,
        "package": "https://mikolayek.github.io/hybris-commerce-eclipse-plugin/"
        "impex-content-assist/" + archive.name,
        "sha256": digest,
    }
    (PACKAGE_DIRECTORY / "latest.json").write_text(
        json.dumps(manifest, indent=2) + "\n", encoding="utf-8"
    )
    print(archive)


if __name__ == "__main__":
    main()