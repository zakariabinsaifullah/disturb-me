"""Builds website/public/*.html from website/src/*.html: shared header, footer and icons.

Placeholders: {{head:Title EN|Title BN|description|path}}, {{header:page}}, {{footer}}, {{icon:name}}.
Run: python3 website/build.py
"""
import hashlib
import pathlib
import re

ROOT = pathlib.Path(__file__).parent
SITE = "https://disturbme.devzakaria.com"

ICONS = {
    "check": '<path d="M20 6 9 17l-5-5"/>',
    "moon": '<path d="M12 3a6.5 6.5 0 0 0 9 9 9 9 0 1 1-9-9Z"/>',
    "sun": '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>',
    "bell": '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.9 1.9 0 0 0 3.4 0"/>',
    "mosque": '<path d="M12 3c-3 2-5 4-5 7h10c0-3-2-5-5-7Z"/><path d="M5 21V12h14v9M3 21h18M10 21v-4a2 2 0 0 1 4 0v4"/>',
    "hourglass": '<path d="M6 2h12M6 22h12M7 2c0 5 5 6 5 10s-5 5-5 10M17 2c0 5-5 6-5 10s5 5 5 10"/>',
    "shield": '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z"/><path d="m9 12 2 2 4-4"/>',
    "chart": '<path d="M3 3v18h18"/><path d="m7 15 4-4 3 3 5-6"/>',
    "book": '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20V3H6.5A2.5 2.5 0 0 0 4 5.5v14Z"/><path d="M8 7h8M8 11h6"/>',
    "phone": '<path d="M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1.9.4 1.8.7 2.7a2 2 0 0 1-.5 2.1L8 9.8a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.4c.9.3 1.8.6 2.7.7a2 2 0 0 1 1.7 2Z"/>',
    "msg": '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2Z"/>',
    "unlock": '<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 7.6-1.7"/>',
    "lock": '<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
    "wifi-off": '<path d="M2 2l20 20M8.5 16.5a5 5 0 0 1 7 0M5 13a10 10 0 0 1 5.2-2.8M19 13a10 10 0 0 0-2.2-1.6M2 8.8a15 15 0 0 1 4.2-2.6M22 8.8A15 15 0 0 0 10.7 5M12 20h.01"/>',
    "globe": '<circle cx="12" cy="12" r="10"/><path d="M2 12h20M12 2a15 15 0 0 1 0 20M12 2a15 15 0 0 0 0 20"/>',
    "battery": '<rect x="2" y="7" width="16" height="10" rx="2"/><path d="M22 11v2M6 11v2M10 11v2"/>',
    "menu": '<path d="M4 6h16M4 12h16M4 18h16"/>',
    "arrow-left": '<path d="M19 12H5M12 19l-7-7 7-7"/>',
    "arrow-right": '<path d="M5 12h14M12 5l7 7-7 7"/>',
    "play": '<path d="M5 3.5v17a1 1 0 0 0 1.5.9l14-8.5a1 1 0 0 0 0-1.8l-14-8.5A1 1 0 0 0 5 3.5Z"/>',
    "mail": '<rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 6-10 7L2 6"/>',
    "github": '<path d="M9 19c-5 1.5-5-2.5-7-3m14 6v-3.9a3.4 3.4 0 0 0-.9-2.6c3.1-.4 6.4-1.5 6.4-6.9A5.4 5.4 0 0 0 20 4.8 5 5 0 0 0 19.9 1S18.7.6 16 2.5a13.4 13.4 0 0 0-7 0C6.3.6 5.1 1 5.1 1A5 5 0 0 0 5 4.8a5.4 5.4 0 0 0-1.5 3.8c0 5.4 3.3 6.5 6.4 6.9a3.4 3.4 0 0 0-.9 2.6V22"/>',
    "calendar": '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>',
    "language": '<path d="m5 8 6 6M4 14l6-6 2-3M2 5h12M7 2h1M22 22l-5-10-5 10M14 18h6"/>',
}


def icon(name: str) -> str:
    return (
        '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" '
        f'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">{ICONS[name]}</svg>'
    )


def v(asset: str) -> str:
    """Asset URL with a content hash, so browsers fetch the new file after each change."""
    digest = hashlib.sha256((ROOT / "public" / asset.lstrip("/")).read_bytes()).hexdigest()[:10]
    return f"{asset}?v={digest}"


def head(title_en: str, title_bn: str, description: str, path: str) -> str:
    url = SITE + path
    return f"""<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title_en}</title>
<meta name="description" content="{description}">
<meta name="theme-color" content="#f7f5f0">
<link rel="canonical" href="{url}">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="/apple-touch-icon.png">
<link rel="manifest" href="/site.webmanifest">
<meta property="og:type" content="website">
<meta property="og:site_name" content="Disturb Me">
<meta property="og:title" content="{title_en}">
<meta property="og:description" content="{description}">
<meta property="og:url" content="{url}">
<meta property="og:image" content="{SITE}/assets/img/og-image.png">
<meta name="twitter:card" content="summary_large_image">
<link rel="preload" href="/assets/fonts/plus-jakarta-sans.woff2" as="font" type="font/woff2" crossorigin>
<link rel="stylesheet" href="{v('/assets/styles.css')}">
<script src="{v('/assets/boot.js')}"></script>
<script src="{v('/assets/app.js')}" defer></script>"""


def header(page: str) -> str:
    def link(href: str, key: str, en: str, bn: str) -> str:
        current = ' aria-current="page"' if key == page else ""
        return f'<a href="{href}"{current}><span lang="en">{en}</span><span lang="bn">{bn}</span></a>'

    return f"""<a class="skip" href="#main"><span lang="en">Skip to content</span><span lang="bn">মূল অংশে যান</span></a>
<header class="site-header">
  <div class="container">
    <a class="brand" href="/" aria-label="Disturb Me home"><img src="/assets/img/logo.svg" alt="" width="34" height="34">Disturb Me</a>
    <nav class="nav" id="nav" aria-label="Main">
      {link("/#features", "features", "Features", "ফিচার")}
      {link("/#demo", "demo", "Try it", "চেষ্টা করুন")}
      {link("/docs/", "docs", "Guide", "গাইড")}
      {link("/privacy/", "privacy", "Privacy", "গোপনীয়তা")}
    </nav>
    <div class="tools">
      <button class="chip-btn" type="button" data-action="lang"><span lang="en">বাংলা</span><span lang="bn">English</span></button>
      <button class="chip-btn" type="button" data-action="theme" aria-label="Switch theme">{icon("moon")}</button>
      <button class="chip-btn menu-btn" type="button" data-action="menu" aria-controls="nav" aria-expanded="false" aria-label="Menu">{icon("menu")}</button>
    </div>
  </div>
</header>"""


FOOTER = f"""<footer class="site-footer">
  <div class="container">
    <div>
      <a class="brand" href="/"><img src="/assets/img/logo.svg" alt="" width="34" height="34">Disturb Me</a>
      <p lang="en">Reminders you can't ignore, for the things that matter: Salah on time, less scrolling, more focus.</p>
      <p lang="bn">যে রিমাইন্ডার এড়ানো কঠিন, গুরুত্বপূর্ণ কাজের জন্য: সময়মতো নামাজ, কম স্ক্রলিং, বেশি মনোযোগ।</p>
    </div>
    <div>
      <h4><span lang="en">App</span><span lang="bn">অ্যাপ</span></h4>
      <ul>
        <li><a href="/#features"><span lang="en">Features</span><span lang="bn">ফিচার</span></a></li>
        <li><a href="/#demo"><span lang="en">Try the Cover screen</span><span lang="bn">কভার স্ক্রিন চেষ্টা করুন</span></a></li>
        <li><a href="/#faq"><span lang="en">Questions</span><span lang="bn">প্রশ্নোত্তর</span></a></li>
      </ul>
    </div>
    <div>
      <h4><span lang="en">Help</span><span lang="bn">সহায়তা</span></h4>
      <ul>
        <li><a href="/docs/"><span lang="en">User guide</span><span lang="bn">ব্যবহারের গাইড</span></a></li>
        <li><a href="/privacy/"><span lang="en">Privacy policy</span><span lang="bn">গোপনীয়তা নীতি</span></a></li>
        <li><a href="mailto:zbinsaifullah@gmail.com"><span lang="en">Email us</span><span lang="bn">ইমেইল করুন</span></a></li>
        <li><a href="https://github.com/zakariabinsaifullah/disturb-me" rel="noopener">GitHub</a></li>
      </ul>
    </div>
    <div class="copy">
      <span>© <span data-year>2026</span> Disturb Me</span>
      <span lang="en">Developed by <a class="credit" href="https://devzakaria.com" rel="noopener">Zakaria</a></span><span lang="bn">ডেভেলপ করেছেন <a class="credit" href="https://devzakaria.com" rel="noopener">Zakaria</a></span>
    </div>
  </div>
</footer>"""


def build() -> None:
    for src in sorted((ROOT / "src").glob("*.html")):
        text = src.read_text(encoding="utf-8")
        text = re.sub(r"\{\{head:([^|]*)\|([^|]*)\|([^|]*)\|([^}]*)\}\}", lambda m: head(*m.groups()), text)
        text = re.sub(r"\{\{header:(\w*)\}\}", lambda m: header(m.group(1)), text)
        text = text.replace("{{footer}}", FOOTER)
        text = re.sub(r"\{\{icon:([\w-]+)\}\}", lambda m: icon(m.group(1)), text)
        leftover = re.findall(r"\{\{[^}]*\}\}", text)
        if leftover:
            raise SystemExit(f"{src.name}: unknown placeholders {leftover}")
        name = src.stem
        out = ROOT / "public" / ("index.html" if name == "index" else "404.html" if name == "404" else f"{name}/index.html")
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(text, encoding="utf-8")
        print("built", out.relative_to(ROOT))


if __name__ == "__main__":
    build()
