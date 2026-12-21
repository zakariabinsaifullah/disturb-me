"""Checks the store listing fields against Play's length limits (run: python3 docs/play/check_listing.py)."""
import re, sys, pathlib

text = pathlib.Path(__file__).with_name("store-listing.md").read_text(encoding="utf-8")
limits = {"name": 30, "short": 80, "full": 4000}
ok = True
for lang in re.split(r"\n## ", text)[1:3]:
    title = lang.splitlines()[0]
    parts = re.split(r"\*\*[^*]+\*\* \([^)]*\)\n\n", lang)[1:]
    for key, part in zip(["name", "short", "full"], parts):
        value = part.split("\n\n## ")[0].strip() if key == "full" else part.strip().split("\n\n")[0]
        n = len(value)
        status = "ok" if n <= limits[key] else "TOO LONG"
        ok &= n <= limits[key]
        print(f"{title[:10]:<10} {key:<6} {n:>5} / {limits[key]}  {status}")
sys.exit(0 if ok else 1)
