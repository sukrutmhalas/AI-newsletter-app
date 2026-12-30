#!/usr/bin/env node
// For your own connected app: one new concept a day, once the first ones are done. An agent or a person writes it, this checks and adds it.
//   node tools/add-concept.mjs status <phone-progress.json>   says whether to add one today, from the progress the app saved
//   node tools/add-concept.mjs add <file.json>                checks {id, concept:{..}, questions:{items:[3]}} and adds it to content/
// Then run tools/publish.mjs. NW_CONTENT and NW_DAY are for tests.
import{readFileSync,writeFileSync}from"node:fs";import{join,dirname}from"node:path";import{fileURLToPath}from"node:url";import{createRequire}from"node:module";
const root=join(dirname(fileURLToPath(import.meta.url)),".."),{decide}=createRequire(import.meta.url)(join(root,"web/daily.js"));
const dir=process.env.NW_CONTENT||join(root,"content"),read=f=>JSON.parse(readFileSync(f,"utf8")),save=(n,v)=>writeFileSync(join(dir,n),JSON.stringify(v,null,1)+"\n");
const die=m=>{console.error("Nothing changed. "+m);process.exit(1)},today=process.env.NW_DAY||new Intl.DateTimeFormat("en-CA",{timeZone:"Europe/Berlin"}).format(new Date());
const concepts=read(join(dir,"concepts.json")),questions=read(join(dir,"questions.json")),plan=read(join(dir,"path-plan.json"));
const starters=plan.stages.filter(s=>!s.daily).flatMap(s=>s.steps.map(x=>x.id)),stage=plan.stages.find(s=>s.daily),added=Object.fromEntries((stage?.steps||[]).map(x=>[x.id,concepts[x.id].added]));
const[cmd,arg]=process.argv.slice(2);if(!["status","add"].includes(cmd)||!arg)die("Use: status <phone-progress.json> | add <file.json>");
if(cmd==="status"){
  const marks=read(arg).marks;if(!marks)die("This is not a progress file.");
  const done=new Set(Object.entries(marks).filter(([k,v])=>k.startsWith("done/")&&v.done===true||k.startsWith("progress/")&&v.read===true).map(([k])=>k.split("/")[1]));
  console.log({WAIT:"WAIT: the first concepts are not finished. Add nothing.",DONE:"DONE: today's concept is already there.",HOLD:"HOLD: enough new concepts are unread. Add nothing.",ADD:"ADD: add one new concept today."}[decide({starters,done,added,today})]);
}else{
  const{id,concept:c,questions:q}=read(arg),text=v=>typeof v==="string"&&v.trim().length>0,norm=s=>s.toLowerCase().replace(/[^a-z0-9]/g,"");
  if(!/^[a-z0-9-]{2,40}$/.test(id||""))die("The id must be short: lowercase letters, digits and dashes.");
  if(concepts[id])die(id+" exists already.");
  for(const k of["name","group","plain","why"])if(!text(c?.[k]))die("Missing: "+k);
  const names=new Map(Object.entries(concepts).flatMap(([i,v])=>[v.name,...(v.aliases||[])].map(n=>[norm(n),i])));
  for(const n of[c.name,...(c.aliases||[])])if(names.has(norm(n)))die(`"${n}" is already covered by ${names.get(norm(n))}.`);
  if(!c.links?.length||c.links.some(l=>!concepts[l.to]||!text(l.how)))die("It needs at least one link, each to an existing concept with a sentence in how.");
  if(!text(c.source?.title)||!/^https:\/\//.test(c.source?.url||""))die("It needs a source with a title and an https link.");
  const it=q?.items;if(it?.length!==3||it.map(x=>x.kind).sort().join()!=="difference,meaning,work")die("It needs three questions: meaning, difference and work.");
  it.forEach((x,i)=>{if(x.id!==String(i+1)||!text(x.q)||!text(x.right)||!text(x.why)||x.wrong?.length!==2||x.wrong.some(w=>!text(w.text)||!text(w.note)))die(`Question ${i+1} is incomplete.`)});
  if(it.every(x=>x.wrong.every(w=>w.text.length<x.right.length)))die("The right answer is the longest in all three questions. Even them out.");
  if(Object.values(added).includes(today))die("Today's concept is already there.");
  concepts[id]={...c,added:today};questions[id]=q;const s=stage||plan.stages[plan.stages.push({name:"New since you finished",about:"One new concept a day.",daily:true,steps:[]})-1];
  s.steps.push({id,name:c.name,plain:c.plain,why:c.why,source:c.source});
  save("concepts.json",concepts);save("questions.json",questions);save("path-plan.json",plan);console.log(`Added ${id} for ${today}. Now run tools/publish.mjs.`);
}
