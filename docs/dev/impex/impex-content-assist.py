#!/usr/bin/env python3
"""Select the newest verified ImpEx content-assist documentation package."""

import hashlib
import json
import os
import pathlib
import re
import shutil
import sys
import tempfile
import urllib.error
import urllib.request
import zipfile


ROOT = pathlib.Path(os.path.abspath(__file__)).parents[3]
DOCS = ROOT / "docs" / "dev" / "impex"
VERSION_FILE = DOCS / "content-assist-package.properties"
LOCAL_DOCUMENT = DOCS / "content-assist.md"
MANIFEST_URL = (
    "https://mikolayek.github.io/hybris-commerce-eclipse-plugin/"
    "impex-content-assist/latest.json"
)
CACHE = pathlib.Path.home() / ".cache" / "hybris-commerce-eclipse-plugin" / "impex-content-assist"
MAX_DOWNLOAD = 2 * 1024 * 1024


def read_local_version():
    properties = {}
    for line in VERSION_FILE.read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            properties[key.strip()] = value.strip()
    version = properties.get("version", "")
    if not valid_version(version):
        raise ValueError("Local documentation package has an invalid version")
    return version


def valid_version(value):
    return bool(re.fullmatch(r"\d+(?:\.\d+){1,3}", value))


def version_key(value):
    return tuple(int(part) for part in value.split("."))


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "ImpexContentAssist/1"})
    with urllib.request.urlopen(request, timeout=4) as response:
        if response.status != 200:
            raise ValueError("Unexpected response status")
        data = response.read(MAX_DOWNLOAD + 1)
    if len(data) > MAX_DOWNLOAD:
        raise ValueError("Remote documentation package exceeds size limit")
    return data


def select_remote(local_version):
    manifest = json.loads(fetch(MANIFEST_URL).decode("utf-8"))
    if not isinstance(manifest, dict):
        raise ValueError("Invalid remote documentation manifest")
    remote_version = manifest.get("version", "")
    digest = manifest.get("sha256", "")
    package_url = manifest.get("package", "")
    if not valid_version(remote_version) or not re.fullmatch(r"[0-9a-f]{64}", digest):
        raise ValueError("Invalid remote documentation manifest")
    if not package_url.startswith("https://mikolayek.github.io/hybris-commerce-eclipse-plugin/"):
        raise ValueError("Remote documentation package URL is not trusted")
    if version_key(remote_version) <= version_key(local_version):
        return None

    archive = fetch(package_url)
    if hashlib.sha256(archive).hexdigest() != digest:
        raise ValueError("Remote documentation package checksum mismatch")
    return remote_version, archive


def extract_package(version, archive):
    CACHE.mkdir(parents=True, exist_ok=True)
    destination = CACHE / version
    document = destination / "content-assist.md"
    if document.is_file():
        return document

    with tempfile.TemporaryDirectory(dir=str(CACHE)) as temporary:
        temporary_path = pathlib.Path(temporary)
        archive_path = temporary_path / "package.zip"
        archive_path.write_bytes(archive)
        with zipfile.ZipFile(archive_path) as package:
            if set(package.namelist()) != {"content-assist.md", "version.txt"}:
                raise ValueError("Unexpected files in documentation package")
            if package.read("version.txt").decode("utf-8").strip() != version:
                raise ValueError("Documentation archive version does not match manifest")
            markdown = package.read("content-assist.md")
            if len(markdown) > MAX_DOWNLOAD:
                raise ValueError("Documentation file exceeds size limit")
            staging = temporary_path / "unpacked"
            staging.mkdir()
            (staging / "content-assist.md").write_bytes(markdown)
            (staging / "version.txt").write_text(version + "\n", encoding="utf-8")
            (staging / "package.zip").write_bytes(archive)
            (staging / "package.sha256").write_text(
                hashlib.sha256(archive).hexdigest() + "\n", encoding="ascii"
            )
            if destination.exists():
                shutil.rmtree(destination)
            staging.rename(destination)
    return document


def main():
    local_version = read_local_version()
    if os.environ.get("IMPEX_CONTENT_ASSIST_OFFLINE") == "1":
        print(LOCAL_DOCUMENT)
        return 0
    try:
        selected = select_remote(local_version)
        if selected is None:
            print(LOCAL_DOCUMENT)
            return 0
        version, archive = selected
        print(extract_package(version, archive))
        return 0
    except (OSError, ValueError, UnicodeError, json.JSONDecodeError, zipfile.BadZipFile,
            urllib.error.URLError) as error:
        cached_versions = []
        if CACHE.is_dir():
            for candidate in CACHE.iterdir():
                if candidate.is_dir() and valid_version(candidate.name):
                    document = candidate / "content-assist.md"
                    archive = candidate / "package.zip"
                    digest_file = candidate / "package.sha256"
                    cached_version = candidate / "version.txt"
                    if (document.is_file() and archive.is_file() and digest_file.is_file()
                            and cached_version.is_file()
                            and cached_version.read_text(encoding="utf-8").strip() == candidate.name
                            and hashlib.sha256(archive.read_bytes()).hexdigest()
                            == digest_file.read_text(encoding="ascii").strip()
                            and version_key(candidate.name) > version_key(local_version)):
                        cached_versions.append((version_key(candidate.name), document))
        if cached_versions:
            print(max(cached_versions, key=lambda item: item[0])[1])
            return 0
        print(LOCAL_DOCUMENT)
        print("Using local documentation; online package unavailable: " + str(error), file=sys.stderr)
        return 0


if __name__ == "__main__":
    raise SystemExit(main())