/* BID Infinity: main launcher only. No writes to vehicle, no editor dependency. */
(function(root){
  "use strict";
  const PARTS=["door_fl","door_fr","door_rl","door_rr","hood","tailgate"];
  const LABELS=["Față stânga","Față dreapta","Spate stânga","Spate dreapta","Capotă","Hayon"];
  const asset = p => typeof p==="string" && /^vehicle_layers\/[a-zA-Z0-9_-]+\.(png|webp)$/.test(p);
  function validate(pack){
    if(!pack||pack.width!==1280||pack.height!==720||!asset(pack.background)||!asset(pack.base)||!Array.isArray(pack.parts)||pack.parts.length!==6)return false;
    const seen=new Set();
    for(const p of pack.parts){
      if(!p||!PARTS.includes(p.id)||seen.has(p.id)||!asset(p.open)||!asset(p.closed)||!asset(p.unknown))return false;
      seen.add(p.id);
    }
    return true;
  }
  function select(state,id){const value=state&&state[id];return value==="open"||value==="closed"?value:"unknown";}
  if(typeof module!=="undefined"&&module.exports){module.exports={validate,select,PARTS};return;}
  if(!root.document)return;
  async function load(){
    const stage=document.getElementById("stage");
    if(!stage||!root.BID||typeof BID.vehicleVisualPack!=="function")return;
    let pack;try{pack=JSON.parse(BID.vehicleVisualPack());}catch(_){return;}
    if(!validate(pack))return;
    // Do not change the original launcher until ALL assets are loaded and geometrically aligned.
    const files=[pack.background,pack.base,...pack.parts.flatMap(p=>[p.open,p.closed,p.unknown])];
    try{await Promise.all(files.map(src=>new Promise((resolve,reject)=>{
      const image=new Image();image.onload=()=>image.naturalWidth===1280&&image.naturalHeight===720?resolve():reject(new Error("dimensions"));image.onerror=reject;image.src=src;
    })));}catch(_){return;}
    const holder=document.createElement("div");
    holder.id="bidVehicleVisual";holder.style.cssText="position:absolute;inset:0;pointer-events:none;z-index:1";
    function sprite(src){const img=document.createElement("img");img.alt="";img.src=src;img.style.cssText="position:absolute;inset:0;width:100%;height:100%;pointer-events:none";holder.appendChild(img);return img;}
    sprite(pack.base);
    const layers=pack.parts.map(p=>({p,img:sprite(p.unknown)}));
    const status=document.createElement("div");
    status.style.cssText="position:absolute;left:260px;right:260px;bottom:108px;text-align:center;color:#fff;font:15px Arial;text-shadow:0 1px 5px #000;pointer-events:none";
    holder.appendChild(status);
    stage.style.backgroundImage='url("'+pack.background+'")';
    stage.insertBefore(holder,stage.firstChild);
    function refresh(){
      let state={};try{state=JSON.parse(BID.vehicleVisualSnapshot());}catch(_){}
      const missing=[];
      for(const {p,img} of layers){const mode=select(state,p.id);if(img.getAttribute("src")!==p[mode])img.src=p[mode];if(mode==="unknown")missing.push(LABELS[PARTS.indexOf(p.id)]);}
      status.textContent=missing.length?"CANBUS · stare neconfirmată: "+missing.join(", "):"";
    }
    refresh();setInterval(()=>{if(!document.hidden)refresh();},250);
  }
  if(document.readyState==="loading")document.addEventListener("DOMContentLoaded",load,{once:true});else load();
})(typeof window==="undefined"?globalThis:window);
