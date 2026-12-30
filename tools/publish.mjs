#!/usr/bin/env node
// Prepares the repository that the connected build reads. It writes files only: look at them, then commit and push yourself.
//   node tools/publish.mjs <folder of your newsletter repository>
// manifest.json lists every file with its SHA-256. The app compares that list with what it has and fetches only what changed.
import{createHash}from"node:crypto";import{execFileSync}from"node:child_process";
import{readFileSync,writeFileSync,existsSync,mkdirSync,mkdtempSync,rmSync}from"node:fs";
import{fileURLToPath}from"node:url";import{dirname,join,resolve}from"node:path";import{tmpdir}from"node:os";
const root=join(dirname(fileURLToPath(import.meta.url)),".."),target=process.argv[2]&&resolve(process.argv[2]);
if(!target||!existsSync(target)){console.error("Use: publish.mjs <folder of your newsletter repository>");process.exit(1)}
const built=mkdtempSync(join(tmpdir(),"next-word-"));execFileSync("python3",[join(root,"tools/build.py"),built]);
const PAGES=["news.html","map.html","models.html","market.html","market-data.js","path-plan.json","shim.js","app.js","daily.js"],files={};
const put=(path,bytes)=>{
  if(/github_pat_\w{20}|gh[pousr]_\w{30}|-----BEGIN [A-Z ]*PRIVATE KEY/.test(bytes.toString("latin1"))){console.error("Stopped: "+path+" holds a key.");process.exit(1)}
  mkdirSync(dirname(join(target,path)),{recursive:true});writeFileSync(join(target,path),bytes);files[path]=createHash("sha256").update(bytes).digest("hex")};
for(const p of PAGES)put("pages/"+p,readFileSync(join(built,p)));
for(const[path,doc]of Object.entries(JSON.parse(readFileSync(join(built,"content.json"),"utf8"))))put(path+".json",Buffer.from(JSON.stringify(doc,null,1)));
writeFileSync(join(target,"manifest.json"),JSON.stringify({files},null,1));rmSync(built,{recursive:true});
console.log(`${Object.keys(files).length} files ready in ${target}.`);
