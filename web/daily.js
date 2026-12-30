// One new concept a day, once the first ones are done. decide() is the rule. tools/add-concept.mjs uses it for a connected app,
// where new concepts arrive from the repository. The demo has no connection, so below it brings out prepared ones from daily.json.
(root=>{
const LIMIT=5;
// starters = ids of the first concepts, done = Set of finished ids, added = {id: "YYYY-MM-DD"} of the daily ones so far
const decide=({starters,done,added,today})=>starters.some(id=>!done.has(id))?"WAIT":Object.values(added).includes(today)?"DONE":Object.keys(added).filter(id=>!done.has(id)).length>=LIMIT?"HOLD":"ADD";
if(typeof module==="object"){module.exports={decide,LIMIT};return}
const A=root.Alerts;if(A&&!JSON.parse(A.state()).demo)return;

const S=root.__S,KEY="given/daily",home=document.querySelector("#home"),box=document.createElement("section");box.className="card";
let list=[],starters=[],shown="";
const mk=(t,c,x)=>{const e=document.createElement(t);if(c)e.className=c;if(x)e.textContent=x;return e};
const btn=(t,f)=>{const b=mk("button","plain",t);b.type="button";b.onclick=f;return b};
// days = mornings skipped with the button, ticked = concepts the shortcut marked as done, so they can be opened again
const mine=()=>({days:0,ticked:[],added:{},...S.docs[KEY]});
const date=n=>{const d=new Date;d.setDate(d.getDate()+n);return[d.getFullYear(),d.getMonth()+1,d.getDate()].map(x=>String(x).padStart(2,"0")).join("-")};
const isDone=id=>S.docs["done/"+id]?.done===true;
const save=async(p,v)=>(await claude.use("db")).doc(p).set(v);
const out=()=>{const a=mine().added;return list.filter(x=>a[x.id])};
// The concepts that are out join the others for the map, the quiz and the path
const show=()=>{for(const x of list){delete S.docs["concepts/"+x.id];delete S.docs["questions/"+x.id]}
  for(const x of out()){S.docs["concepts/"+x.id]={...x.concept,added:mine().added[x.id]};S.docs["questions/"+x.id]=x.questions}};
root.__dailyShow=show;
root.__daily=()=>{const s=out();return s.length?[{name:"New since you finished",about:"One new concept a day.",daily:true,steps:s.map(x=>({id:x.id,...x.concept}))}]:[]};
const state=()=>{const m=mine(),today=date(m.days);
  // The first one comes the morning after the last starter was ticked
  if(!m.days&&!Object.keys(m.added).length&&starters.some(id=>S.docs["done/"+id]?.at===today)&&starters.every(isDone))return"TOMORROW";
  return decide({starters,done:new Set([...starters,...list.map(x=>x.id)].filter(isDone)),added:m.added,today})};
const step=async()=>{const next=list.find(x=>!mine().added[x.id]);
  if(state()==="ADD"&&next){const m=mine();m.added={...m.added,[next.id]:date(m.days)};await save(KEY,m)}paint()};
const morning=async()=>{const m=mine();m.days++;await save(KEY,m);await step()};
const ahead=async()=>{const open=starters.filter(id=>!isDone(id)),m=mine();m.ticked=open;m.days++;
  for(const id of open)await save("done/"+id,{done:true,how:"knew",at:date(0)});await save(KEY,m);await step()};
const back=async()=>{const m=mine();for(const id of[...m.ticked,...Object.keys(m.added).filter(isDone)])await save("done/"+id,{done:false,how:"read",at:date(0)});
  await save(KEY,{days:0,ticked:[],added:{}});paint()};
const paint=()=>{const st=state(),n=out().length,m=mine(),row=mk("div","row"),last=n===list.length;
  const key=[st,n,m.days,m.ticked.length].join();if(key===shown)return;shown=key;show();dispatchEvent(new Event("plan"));for(const f of S.subs)f();
  if(st==="WAIT"&&!n)row.append(btn("Skip ahead and see it",ahead));else if(!last)row.append(btn("Skip to the next morning",morning));
  if(m.ticked.length)row.append(btn("Back to where I was",back));
  box.replaceChildren(mk("h2","","One new concept a day"),mk("p","",
    last?"That was the last of the "+list.length+" in this demo. In the full app, a new one arrives every day.":
    st==="HOLD"?LIMIT+" new concepts are waiting, so no more come until you’ve read one.":
    n?n+" of the "+list.length+" in this demo "+(n>1?"are":"is")+" here. The next one comes tomorrow.":
    st==="TOMORROW"?"You’ve finished the first "+starters.length+". Your first new concept comes tomorrow.":
    "It starts the morning after you finish the first "+starters.length+". This demo has "+list.length+" prepared."),row)};
(async()=>{try{
  const[a,b]=await Promise.all(["daily.json","path-plan.json"].map(async f=>(await fetch(f)).json()));
  starters=b.stages.filter(g=>!g.daily).flatMap(g=>g.steps.map(x=>x.id));list=a.filter(x=>!S.docs["concepts/"+x.id]);
  home.insertBefore(box,home.lastElementChild);await step();
  S.subs.add(()=>{if(state()==="ADD"&&!out().some(x=>mine().added[x.id]===date(mine().days))&&out().length<list.length)step();else paint()});
  document.addEventListener("visibilitychange",()=>{if(!document.hidden)step()});
}catch(e){console.error(e)}})();
})(globalThis);
