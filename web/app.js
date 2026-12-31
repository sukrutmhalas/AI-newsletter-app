// Cards on the home tab: about the demo or the GitHub keys, and the morning alert. window.Alerts = the native side (MainActivity.Bell).
{const A=window.Alerts,$=s=>document.querySelector(s),mk=(t,c,x)=>{const e=document.createElement(t);if(c)e.className=c;if(x)e.textContent=x;return e};
const btn=(c,t,f)=>{const b=mk("button",c,t);b.type="button";b.onclick=f;return b},row=(...k)=>{const r=mk("div","row");r.append(...k);return r};
const al=mk("section","card"),gh=mk("section","card"),home=$("#home");home.append(gh,al);
let test=false,busy=false,trying=false;
const state=()=>{const s=A?JSON.parse(A.state()):{demo:true,allowed:true,next:"Monday",checked:"not yet",...window.__state};return s};
const step=(repo,may)=>["Tap “Make a key on GitHub” and sign in.","Under Repository access, choose “Only select repositories”, then "+repo+".","Under Permissions, check that Contents says “"+may+"”.","Tap “Generate token” at the bottom and copy the key.","Come back here and paste it."];
const TEXT=s=>({
 progress:{none:["Add a key for your progress","It can only reach "+s.progressRepo+", your private repository for ticks and quiz answers."],lost:["Your progress key no longer works","It has expired or was removed. Your progress is still on this phone. Make a new key in the same way."],steps:step(s.progressRepo,"Read and write")},
 news:{none:["Add a key for new editions","It can only read "+s.newsRepo+". It can’t change anything."],lost:["Your newsletter key no longer works","It has expired or was removed. Make a new key in the same way."],steps:step(s.newsRepo,"Read-only")}});
// what to ask for: a missing newsletter key first, because editions need it
const ask=s=>["none","lost"].includes(s.news)?"news":s.progress!=="ok"?"progress":"";
// each key form is built once, so typing in it is never interrupted
let shown="";const forms={};
const form=(k,s)=>forms[k]||=(()=>{const input=mk("input","key"),note=mk("p","soft"),head=mk("h2"),why=mk("p"),l=mk("ol","steps3");
input.type="password";input.autocomplete="off";input.placeholder="Paste the key here";input.setAttribute("aria-label","GitHub key");note.setAttribute("role","status");
for(const t of TEXT(s)[k].steps)l.append(mk("li","",t));
const go=btn("go","Connect",()=>{if(trying||!input.value.trim())return;trying=true;note.textContent="Trying the key…";A?.link(k,input.value)});
return{input,note,head,why,all:[head,why,l,row(btn("plain","Make a key on GitHub",()=>A?.make(k))),input,row(go),note]}})();
window.__connected=wrong=>{trying=false;const f=forms[shown];if(f){f.note.textContent=wrong;if(!wrong)f.input.value=""}__alerts()};
window.__alerts=()=>{const s=state(),k=s.demo?"":ask(s);
if(s.demo){if(home.firstChild!==gh)home.prepend(gh);gh.replaceChildren(mk("h2","","This is the demo"),mk("p","soft","The news, companies, model scores and share prices are invented. The concepts, the quiz and the best practices are real. Your progress stays on this phone."))}
else if(!k){shown="";gh.replaceChildren(mk("h2","","New editions"),mk("p","soft","Connected to your GitHub repository. Last check: "+s.checked+"."),row(btn("plain",busy?"Checking…":"Check now",()=>{if(busy)return;busy=true;__alerts();A?.check()})));if(gh.nextSibling!==al||gh===home.firstChild)home.append(gh,al)}
else{const f=form(k,s),t=TEXT(s)[k][s[k]]||TEXT(s)[k].none;f.head.textContent=t[0];f.why.textContent=t[1];if(shown!==k||!gh.contains(f.input)){shown=k;gh.replaceChildren(...f.all)}if(home.firstChild!==gh)home.prepend(gh)}
al.replaceChildren(mk("h2","","Morning alert"),mk("p","",s.demo?"The full app sends one on weekday mornings, once the new edition is ready. Try it here."+(s.allowed?"":" Allow alerts first."):s.allowed?"On. The next one comes on "+s.next+", as soon as the edition is ready after 7:30 German time.":"Off. Allow alerts to hear when the weekday edition is ready."),row(s.allowed?btn("plain",test?"Test set. Lock your phone now":"Send a test in 1 minute",()=>{A?.test();test=true;__alerts()}):btn("go","Allow alerts",()=>A?.allow())))};
window.__synced=()=>{busy=false;__reload();__alerts()};__alerts();
window.__go=h=>{location.hash=h}}
