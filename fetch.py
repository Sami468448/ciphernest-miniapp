"""Fetch paintings from Wikimedia Commons on a GitHub runner (the chat workspace is rate-limited by Commons).
jobs/<set>.json = [[key, query_or_'File:Exact title', min_long_side], ...]  ->  <set>/<key>.jpg + <set>/SOURCES.json"""
import requests, json, os, re, sys, time, glob, io
from PIL import Image
Image.MAX_IMAGE_PIXELS = None
API = "https://commons.wikimedia.org/w/api.php"
H = {"User-Agent": "NoorPaintingFilms/1.0 (personal educational art videos; GitHub Actions)"}
CAP = 12000                                  # longest side kept
def info(params):
    p = dict(action="query", format="json", prop="imageinfo", iiprop="url|size|mime|extmetadata", iiurlwidth=CAP)
    p.update(params)
    for k in range(5):
        r = requests.get(API, params=p, headers=H, timeout=60)
        if r.status_code == 200: break
        time.sleep(20 * (k + 1))
    pages = r.json().get("query", {}).get("pages", {})
    out = []
    for pg in sorted(pages.values(), key=lambda x: x.get("index", 99)):
        if "imageinfo" not in pg: continue
        ii = pg["imageinfo"][0]
        if ii["mime"] not in ("image/jpeg", "image/png", "image/tiff"): continue
        md = ii.get("extmetadata", {})
        g = lambda k: re.sub("<[^>]+>", "", md.get(k, {}).get("value", ""))[:200]
        out.append(dict(title=pg["title"], w=ii["width"], h=ii["height"], mime=ii["mime"], orig=ii["url"],
                        thumb=ii.get("thumburl", ""), page=ii.get("descriptionurl", ""), lic=g("LicenseShortName"),
                        artist=g("Artist")[:100], date=g("DateTimeOriginal")[:60], desc=g("ImageDescription")[:200]))
    return out
def get(url):
    for k in range(6):
        r = requests.get(url, headers=H, timeout=300)
        if r.status_code == 200: return r.content
        print("  http", r.status_code, "retry", flush=True); time.sleep(30 * (k + 1))
    return None
for jf in sorted(glob.glob("jobs/*.json")):
    st = os.path.splitext(os.path.basename(jf))[0]; os.makedirs(st, exist_ok=True)
    srcp = os.path.join(st, "SOURCES.json"); src = json.load(open(srcp)) if os.path.exists(srcp) else {}
    for key, q, minw in json.load(open(jf)):
        fn = os.path.join(st, key + ".jpg")
        if os.path.exists(fn) and key in src and src[key].get("query") == q: continue
        res = info(dict(titles=q)) if q.startswith("File:") else info(dict(generator="search", gsrsearch=q, gsrnamespace=6, gsrlimit=10))
        if not res: print("NONE", key, q, flush=True); continue
        cand = [c for c in res if max(c["w"], c["h"]) >= minw] or sorted(res, key=lambda c: -max(c["w"], c["h"]))
        c = cand[0]
        big = max(c["w"], c["h"]) > CAP or c["mime"] == "image/tiff"
        b = get(c["thumb"] if big and c["thumb"] else c["orig"])
        if b is None: print("FAIL", key, flush=True); continue
        im = Image.open(io.BytesIO(b)).convert("RGB")
        im.save(fn, quality=93)
        c.update(query=q, saved=list(im.size), alternatives=[(x["title"], x["w"], x["h"]) for x in res[:6]])
        src[key] = c; json.dump(src, open(srcp, "w"), ensure_ascii=False, indent=1)
        print(f"OK {key:32} {im.size} | {c['title'][:80]} | {c['lic']}", flush=True)
        time.sleep(2)
