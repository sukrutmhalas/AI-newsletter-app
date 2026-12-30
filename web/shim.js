// The pages began as Claude artifacts, which get a small database and an embed function from their host.
// This file offers the same calls inside the app, with the data kept on the phone.
// Native = {all(), put(path,json)}: content and marks stored by the app. Without it (desktop test) localStorage is used.
(()=>{
const N=window.Native||(()=>{const k="me-docs";return{all:()=>localStorage[k]||"{}",put:(p,j)=>{const d=JSON.parse(localStorage[k]||"{}");d[p]=JSON.parse(j);localStorage[k]=JSON.stringify(d)}}})();
const top_=window.top===window;
const S=top_?{docs:JSON.parse(N.all()),subs:new Set}:window.top.__S;
if(top_){window.__S=S;window.__reload=()=>{S.docs=JSON.parse(N.all());window.__dailyShow?.();for(const f of S.subs)f();dispatchEvent(new Event("plan"))}}
const copy=v=>JSON.parse(JSON.stringify(v)),meta={fromCache:false};
const snap=(id,v)=>({id,exists:v!==undefined,data:()=>v===undefined?undefined:copy(v),metadata:meta});
const query=(c,o)=>({limit:n=>query(c,{...o,n}),orderBy:(f,d)=>query(c,{...o,f,d}),
  read(){let l=Object.keys(S.docs).filter(p=>p.startsWith(c+"/")).map(p=>snap(p.slice(c.length+1),S.docs[p]));
    if(o.f)l.sort((a,b)=>{const x=a.data()[o.f],y=b.data()[o.f];return(x<y?-1:x>y?1:0)*(o.d==="desc"?-1:1)});
    if(o.n)l=l.slice(0,o.n);return{docs:l,empty:!l.length,size:l.length,metadata:meta}},
  async get(){return this.read()},
  onSnapshot(cb){let was;const f=()=>{const s=this.read(),k=JSON.stringify(s.docs.map(d=>[d.id,d.data()]));if(k!==was){was=k;cb(s)}};S.subs.add(f);queueMicrotask(f);return()=>S.subs.delete(f)}});
const doc=p=>({async get(){return snap(p.split("/").pop(),S.docs[p])},async set(v){S.docs[p]=copy(v);N.put(p,JSON.stringify(v));queueMicrotask(()=>{for(const f of S.subs)f()})}});
const db={collection:c=>query(c,{}),doc};
const embed=top_?{render(box,call){
  const[name,h=""]=call.input.slug.split("#"),f=document.createElement("iframe");
  f.title=box.title;f.src=name+".html"+(h?"#"+h:"");f.__input=call.input.input;f.style.cssText="display:block;width:100%;border:0;height:100%";
  if(name!=="map"){f.style.height="70vh";f.onload=()=>{const d=f.contentDocument,fit=()=>{const x=Math.ceil(d.body.getBoundingClientRect().height);if(x>50)f.style.height=x+"px"};new f.contentWindow.ResizeObserver(fit).observe(d.body);fit()}}
  box.replaceChildren(f);
  return{async update(c){const h=c.input.slug.split("#")[1];f.__input=c.input.input;const w=f.contentWindow;w.__onInput?.(f.__input);if(h&&w.location.hash.slice(1)!==h)w.location.hash=h}}}}
 :{onInput(cb){window.__onInput=cb},async input(){return window.frameElement?.__input}};
window.claude={use:async n=>n==="db"?db:n==="embed"?embed:null};
})();
