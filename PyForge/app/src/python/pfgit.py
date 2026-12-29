"""Minimal `git clone` for PyForge: downloads a repository snapshot (no history).

Supports public repositories on GitHub, GitLab and Codeberg.
"""
import io
import os
import sys
import urllib.parse
import urllib.request
import zipfile


def archive_url(url, branch=None):
    parsed = urllib.parse.urlparse(url)
    path = parsed.path.strip("/")
    if path.endswith(".git"):
        path = path[:-4]
    parts = path.split("/")
    if parsed.scheme != "https" or len(parts) < 2:
        raise ValueError("use an https://host/owner/repo URL")
    ref = urllib.parse.quote(branch or "HEAD", safe="/")
    name = parts[-1]
    if parsed.netloc == "github.com":
        return f"https://codeload.github.com/{path}/zip/{ref}", name
    if parsed.netloc == "gitlab.com":
        return f"https://gitlab.com/{path}/-/archive/{ref}/{name}-snapshot.zip", name
    if parsed.netloc == "codeberg.org":
        return f"https://codeberg.org/{path}/archive/{branch or 'main'}.zip", name
    raise ValueError("supported hosts: github.com, gitlab.com, codeberg.org")


def extract(data, target):
    """Unpack the archive, dropping its top folder and refusing path traversal."""
    root = os.path.realpath(target)
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        for info in archive.infolist():
            rel = info.filename.split("/", 1)[-1]
            if not rel or info.is_dir():
                continue
            dest = os.path.realpath(os.path.join(root, rel))
            if not dest.startswith(root + os.sep):
                raise ValueError("unsafe path in archive: " + info.filename)
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            with archive.open(info) as src, open(dest, "wb") as out:
                out.write(src.read())


def main(argv):
    args = list(argv)
    branch = None
    if "-b" in args:
        i = args.index("-b")
        branch = args[i + 1]
        del args[i:i + 2]
    if len(args) < 2 or args[0] != "clone":
        print("PyForge git supports: git clone [-b branch] <url> [dir]")
        return 2
    url, name = archive_url(args[1], branch)
    target = args[2] if len(args) > 2 else name
    if os.path.exists(target) and os.listdir(target):
        print(f"fatal: '{target}' already exists and is not empty")
        return 1
    print(f"Downloading {url}")
    with urllib.request.urlopen(url, timeout=60) as response:
        data = response.read()
    os.makedirs(target, exist_ok=True)
    extract(data, target)
    print(f"Done: snapshot saved to {target} (no git history)")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main(sys.argv[1:]))
    except (OSError, ValueError, IndexError, zipfile.BadZipFile) as error:
        print("fatal:", error)
        sys.exit(1)
