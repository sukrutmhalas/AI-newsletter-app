// Takes the README's screenshots: the app's own pages in a browser at the size of a Pixel 6a, in dark mode, with the sample content.
//   NODE_PATH=$(npm root -g) node tools/screenshots.cjs [output folder]
// Needs Playwright with Chromium, and Python 3. With --serve it only starts a local preview and prints the address.
const{chromium}=require('playwright'),fs=require('fs'),os=require('os'),path=require('path'),http=require('http'),{execFileSync}=require('child_process');
const root=path.join(__dirname,'..'),args=process.argv.slice(2),serve=args.includes('--serve'),out=path.resolve(args.find(a=>!a.startsWith('--'))||path.join(root,'docs/screenshots')),www=fs.mkdtempSync(path.join(os.tmpdir(),'next-word-'));
execFileSync('python3',[path.join(root,'tools/build.py'),www]);
const docs=fs.readFileSync(path.join(www,'content.json'),'utf8');
const type={'.html':'text/html; charset=utf-8','.js':'text/javascript','.json':'application/json','.woff2':'font/woff2'};
const srv=http.createServer((q,r)=>{const name=path.basename(new URL(q.url,'http://x').pathname),f=path.join(www,name);if(!fs.existsSync(f)||!fs.statSync(f).isFile()){r.writeHead(404);return r.end()}
let b=fs.readFileSync(f);if(serve&&name==='shim.js')b=`localStorage["me-docs"]=JSON.stringify({...JSON.parse(localStorage["me-docs"]||"{}"),...${docs}});\n`+b;
r.writeHead(200,{'content-type':type[path.extname(f)]||'application/octet-stream'});r.end(b)});
(async()=>{await new Promise(r=>srv.listen(serve?8080:0,'127.0.0.1',r));const url=`http://127.0.0.1:${srv.address().port}/news.html#`;
if(serve)return console.log('Open '+url+'path and press Ctrl+C to stop.');
fs.mkdirSync(out,{recursive:true});const b=await chromium.launch();
const shot=async(name,tab,act,extra={})=>{const c=await b.newContext({viewport:{width:412,height:870},deviceScaleFactor:2,hasTouch:true,isMobile:true,colorScheme:'dark'}),p=await c.newPage();
p.on('pageerror',e=>{console.error(name,e.message);process.exitCode=1});p.on('console',m=>{if(m.type()==='error'){console.error(name,m.text());process.exitCode=1}});
await p.addInitScript(d=>{localStorage['me-docs']||=d},JSON.stringify({...JSON.parse(docs),...extra}));await p.goto(url+tab);await p.waitForTimeout(2500);if(act)await act(p);await p.waitForTimeout(700);await p.screenshot({path:path.join(out,name+'.png')});await c.close()};
const frame=(p,s)=>p.frames().filter(f=>f!==p.mainFrame()&&!f.isDetached()&&f.url().includes(s)).at(-1);
const month=async p=>{await frame(p,'market').getByRole('button',{name:'Chip designer'}).tap();await frame(p,'market').locator('.per button').nth(2).tap();await p.evaluate(()=>scrollTo(0,0))};
// A round that is already open, so the picture always shows the same question: why use process mining first?
const round={at:0,done:false,list:[['process-mining','3'],...['rpa','rag','evals','mcp','ai-agent','llm','inference','hallucination','human-in-the-loop'].map(c=>[c,'1'])].map(([c,q])=>({c,q,order:[1,0,2],pick:-1}))};
const quiz=async p=>{const f=frame(p,'map');await f.locator('#mode').tap();await f.getByRole('button',{name:'To find where time is lost'}).tap()};
await Promise.all([shot('path','path'),shot('today','today'),shot('map','map-view'),shot('models','models'),shot('shares','market',month),
shot('quiz','map-view',quiz,{'round/current':round})]);
await b.close();srv.close();fs.rmSync(www,{recursive:true})})();
