#!/usr/bin/env python3
"""Extract the approved V11 artwork and source inventory without altering bytes."""
import base64, hashlib, json, re
from pathlib import Path
src=Path("reference/DJ88-EditTheme-Adaptive-V11-NativeAppPanel.html")
data=src.read_bytes()
expected="a592b92caa0ffa2e47de2cb6e73ddfe875ac5945586343ed6153b8bb7ab900f9"
if hashlib.sha256(data).hexdigest()!=expected: raise SystemExit("V11 reference differs")
m=re.search(rb"const official='data:image/webp;base64,([^']+)'",data)
if not m: raise SystemExit("V11 official artwork not found")
art=base64.b64decode(m.group(1),validate=True)
if hashlib.sha256(art).hexdigest()!="12585022ea5ae74141b6fbbaae51d450916df0425e746dc2904bd624d758b275": raise SystemExit("Artwork mismatch")
source=data.decode("utf-8")
catalog=json.JSONDecoder().raw_decode(source.split("const catalog=",1)[1])[0]
if len(catalog)!=10 or sum(map(len,catalog.values()))!=66: raise SystemExit("Unexpected source catalog")
dest=Path("app/src/main/assets/v11_native")
dest.mkdir(parents=True,exist_ok=True)
(dest/"facade.webp").write_bytes(art)
(dest/"catalog.json").write_text(json.dumps(catalog,ensure_ascii=False),encoding="utf-8")
print("Verified exact V11 facade and 66 base catalog entries; no HTML editor in these assets.")
