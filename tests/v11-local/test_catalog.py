#!/usr/bin/env python3
"""Check exact base catalog counts from the pinned V11 source; no Android SDK."""
from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[2]
source=root/"reference/DJ88-EditTheme-Adaptive-V11-NativeAppPanel.html"
data=source.read_bytes()
assert hashlib.sha256(data).hexdigest()=="a592b92caa0ffa2e47de2cb6e73ddfe875ac5945586343ed6153b8bb7ab900f9"
catalog=json.JSONDecoder().raw_decode(data.decode().split("const catalog=",1)[1])[0]
items=[x for arr in catalog.values() for x in arr]
assert len(catalog)==10
assert len(items)==66 and len({x["id"] for x in items})==66
assert [sum(x["counts"][t] for x in items) for t in range(3)]==[72,74,74]
assert [sum(max(1,x["counts"][t]) for x in items) for t in range(3)]==[75,77,77]
assert [x["id"] for x in items if x["counts"]==[0,0,0]]==["n_navigation","n_navi_help","n_radar_help"]
print("PASS: original hash, 10 categories, 66 IDs, 220 declared variants, 229 base cards across themes")
