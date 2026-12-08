const assert=require("node:assert/strict");
const {validate,select,PARTS}=require("../../app/src/main/assets/bid_vehicle_layers.js");
const pack={width:1280,height:720,background:"vehicle_layers/infinity.png",base:"vehicle_layers/body.png",parts:PARTS.map(id=>({id,open:"vehicle_layers/"+id+"_open.png",closed:"vehicle_layers/"+id+"_closed.png",unknown:"vehicle_layers/"+id+"_unknown.png"}))};
assert.equal(validate(pack),true);
assert.equal(validate(null),false);
assert.equal(validate({...pack,width:1920}),false);
assert.equal(validate({...pack,parts:pack.parts.slice(0,5)}),false);
assert.equal(validate({...pack,parts:[...pack.parts.slice(0,5),pack.parts[0]]}),false);
assert.equal(validate({...pack,background:"https://example.com/image.png"}),false);
let n=6;
for(let mask=0;mask<64;mask++){const state=Object.fromEntries(PARTS.map((id,i)=>[id,(mask>>i)&1?"open":"closed"]));for(let i=0;i<6;i++){assert.equal(select(state,PARTS[i]),(mask>>i)&1?"open":"closed");n++;}}
for(const id of PARTS){assert.equal(select({},id),"unknown");assert.equal(select({[id]:true},id),"unknown");n+=2;}
console.log("TOTAL "+n+" PASS (main launcher state selection and pack validation)");
