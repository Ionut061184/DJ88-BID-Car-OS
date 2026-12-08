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

# Preserve the original Diamond artwork as separate layers.
diamond=json.JSONDecoder().raw_decode(source.split("const d1924Assets=",1)[1])[0]
if len(diamond)!=38: raise SystemExit("Unexpected Diamond catalog")
metadata={}
hashes={}
for key, model in diamond.items():
    if not re.fullmatch(r"[a-z0-9_]+",key): raise SystemExit("Invalid asset name")
    metadata[key]={k:v for k,v in model.items() if k not in ("rim","glass")}
    for layer in ("glass","rim"):
        prefix, encoded=model[layer].split(",",1)
        if prefix!="data:image/png;base64": raise SystemExit("Unexpected Diamond format")
        raw=base64.b64decode(encoded,validate=True)
        if not raw.startswith(b"\x89PNG\r\n\x1a\n"): raise SystemExit("Invalid PNG")
        filename=f"diamond/{key}_{layer}.png"
        target=dest/filename
        target.parent.mkdir(exist_ok=True)
        target.write_bytes(raw)
        hashes[filename]=hashlib.sha256(raw).hexdigest()
(dest/"diamond.json").write_text(json.dumps(metadata,ensure_ascii=False),encoding="utf-8")
(dest/"diamond-sha256.json").write_text(json.dumps(hashes),encoding="utf-8")
print("38 Diamond models, 76 original PNG layers extracted and hashed.")

# Extract source images with their original encodings and preserve the original keys.
assets={}
asset_hashes={}
for collection in ("previews","wallpapers","CLP11"):
    match=re.search(r"\b"+collection+r"\s*=\s*(\{)",source)
    obj=json.JSONDecoder().raw_decode(source[match.start(1):])[0]
    if collection=="CLP11": obj=obj["assets"]
    for key, uri in obj.items():
        prefix,payload=uri.split(",",1)
        ext={"data:image/webp;base64":"webp","data:image/jpeg;base64":"jpg","data:image/svg+xml;base64":"svg"}[prefix]
        assert re.fullmatch(r"[a-zA-Z0-9_.:-]+",key)
        filename=f"original/{collection}/{key.replace(':','_')}.{ext}"
        raw=base64.b64decode(payload,validate=True)
        target=dest/filename
        target.parent.mkdir(parents=True,exist_ok=True)
        target.write_bytes(raw)
        assets[collection+"/"+key]=filename
        asset_hashes[filename]=hashlib.sha256(raw).hexdigest()
assert len(assets)==104
(dest/"original-assets.json").write_text(json.dumps(assets,ensure_ascii=False),encoding="utf-8")
(dest/"original-sha256.json").write_text(json.dumps(asset_hashes),encoding="utf-8")
print("104 original preview, wallpaper and CLP assets preserved.")

# Preserve every CLP9 icon and original layout reference, plus CLP12 speed frames.
clp9=json.JSONDecoder().raw_decode(source.split("const CLP9=",1)[1])[0]
frames,end=json.JSONDecoder().raw_decode(source.split("CLP12={frames:",1)[1])
gauge=json.JSONDecoder().raw_decode(source.split("CLP12={frames:",1)[1][end:].split("gauge:",1)[1])[0]
assert len(clp9["icons"])==170 and len(clp9["layouts"])==166 and len(frames)==42
import cairosvg
instrument_index={}
instrument_hashes={}
for category,items in (("icons",clp9["icons"]),("frames",frames)):
    for key,uri in items.items():
        assert re.fullmatch(r"[a-zA-Z0-9_.-]+",key)
        prefix,payload=uri.split(",",1)
        ext={"data:image/webp;base64":"webp","data:image/svg+xml;base64":"svg"}[prefix]
        raw=base64.b64decode(payload,validate=True)
        name=f"instruments/{category}/{key}.{ext}"
        target=dest/name
        target.parent.mkdir(parents=True,exist_ok=True)
        target.write_bytes(raw)
        instrument_hashes[name]=hashlib.sha256(raw).hexdigest()
        if ext=="svg":
            # Derived raster, original SVG remains byte-identical.
            name=f"instruments/{category}/{key}.png"
            try:
                cairosvg.svg2png(bytestring=raw,write_to=str(dest/name),output_width=512,output_height=512)
            except Exception:
                # Not silently substitute a different image.
                continue
        instrument_index[category+"/"+key]=name
(dest/"instrument-index.json").write_text(json.dumps(instrument_index),encoding="utf-8")
(dest/"instrument-hashes.json").write_text(json.dumps(instrument_hashes),encoding="utf-8")
(dest/"instrument-layouts.json").write_text(json.dumps(clp9["layouts"]),encoding="utf-8")
(dest/"instrument-gauge.json").write_text(json.dumps(gauge),encoding="utf-8")
print("170 original icons, 166 layouts and 42 speed frames preserved.")

# Preserve the 19 V11 favorite icon samples byte-for-byte.
fav=json.JSONDecoder().raw_decode(source.split("favIcons=",1)[1])[0]
assert len(fav)==19
fav_hashes={}
for i,uri in enumerate(fav):
    prefix,payload=uri.split(",",1)
    assert prefix=="data:image/webp;base64"
    raw=base64.b64decode(payload,validate=True)
    name=f"favorite-icons/{i}.webp"
    target=dest/name
    target.parent.mkdir(exist_ok=True)
    target.write_bytes(raw)
    fav_hashes[name]=hashlib.sha256(raw).hexdigest()
(dest/"favorite-icons-sha256.json").write_text(json.dumps(fav_hashes),encoding="utf-8")
print("19 original V11 favorite icons extracted.")
