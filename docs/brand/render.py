"""Renders the release art in this folder to PNG (and JPG where noted) with headless Microsoft Edge.

    python docs/brand/render.py            # everything
    python docs/brand/render.py cover      # only pieces whose name starts with "cover"

Output goes to docs/brand/export/.
"""
import pathlib
import shutil
import subprocess
import sys
import tempfile

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE / "export"
EDGE_CANDIDATES = [
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
    shutil.which("msedge") or "",
    shutil.which("google-chrome") or "",
]

# name, page (with query), width, height, scales, also export JPG
PIECES = [
    ("cover", "cover.html", 1280, 640, [1, 2], False),
    ("cover-2.3", "cover-2.3.html", 1280, 640, [1, 2], False),
    *[(f"card-{i}", f"card.html?card={i}", 1080, 1350, [1], True) for i in range(1, 7)],
    ("changelog", "changelog.html", 1080, 3056, [1], True),
]


def edge() -> str:
    for path in EDGE_CANDIDATES:
        if path and pathlib.Path(path).exists():
            return path
    sys.exit("Microsoft Edge (or Chrome) not found")


def render(name, page, width, height, scale, browser):
    url = (HERE / page.split("?")[0]).as_uri() + ("?" + page.split("?")[1] if "?" in page else "")
    suffix = "" if scale == 1 else f"@{scale}x"
    target = OUT / f"{name}{suffix}.png"
    with tempfile.TemporaryDirectory() as profile:
        subprocess.run([
            browser, "--headless=new", "--disable-gpu", "--hide-scrollbars",
            f"--user-data-dir={profile}", "--allow-file-access-from-files",
            f"--window-size={width},{height}", f"--force-device-scale-factor={scale}",
            "--virtual-time-budget=8000", "--run-all-compositor-stages-before-draw",
            f"--screenshot={target}", url,
        ], check=True, capture_output=True)
    return target


def main():
    only = sys.argv[1] if len(sys.argv) > 1 else ""
    OUT.mkdir(exist_ok=True)
    browser = edge()
    sips = shutil.which("sips")
    for name, page, width, height, scales, jpg in PIECES:
        if not name.startswith(only):
            continue
        for scale in scales:
            png = render(name, page, width, height, scale, browser)
            line = f"{png.name}: {width * scale}x{height * scale}, {png.stat().st_size // 1024} KB"
            if jpg and sips:
                jpeg = png.with_suffix(".jpg")
                subprocess.run(
                    [sips, "-s", "format", "jpeg", "-s", "formatOptions", "90", str(png), "--out", str(jpeg)],
                    check=True,
                    capture_output=True,
                )
                line += f"; {jpeg.name}: {jpeg.stat().st_size // 1024} KB"
            print(line)


if __name__ == "__main__":
    main()
