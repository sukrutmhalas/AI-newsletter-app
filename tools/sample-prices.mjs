#!/usr/bin/env node
// Writes web/market-data.js: a year of invented closing prices for invented companies.
//   node tools/sample-prices.mjs [last day, YYYY-MM-DD]
// The numbers come from a seeded random walk, so the same day always gives the same file. No real price is used anywhere.
// Quiet days stay under 1.9%. Every bigger move is an entry in EVENTS and has its reason, which is what the page numbers and explains.
import{writeFileSync}from"node:fs";
const last=process.argv[2]||"2026-12-29";
if(!/^\d{4}-\d\d-\d\d$/.test(last)||new Date(last+"T00:00Z").getUTCDay()%6===0){console.error("Give a weekday as YYYY-MM-DD.");process.exit(1)}
// id, name, group (0 builds AI, 1 supplies chips), what it does, first price, drift per day in %, trading days it has been listed, the bigger picture
const COMPANIES=[
["CLOUD","Cloud company",0,"Rents out computing",150,.05,0,"Its cloud business grows because customers run AI there. The open question is whether that pays for the new data centres."],
["SEARCH","Search company",0,"Search and adverts",210,-.03,0,"Investors wonder if chatbots will take searches away from it."],
["SOCIAL","Social company",0,"Social apps and an assistant",330,.02,0,"Its assistant is popular, but spending on AI grows faster than sales."],
["LAB","AI lab",0,"Makes language models",60,.3,27,"It only started trading recently. New shares often move a lot, because investors have little history to go on."],
["CHIPS","Chip designer",1,"The leading AI chips",180,-.04,0,"Sales are strong, but a few large customers make up most of them. One buyer’s doubts move the price."],
["FACTORY","Chip factory",1,"Makes chips for others",120,.06,0,"It makes chips for almost everyone, so it depends less on who wins."],
["MEMORY","Memory maker",1,"Memory for AI chips",75,.22,0,"AI needs a lot of fast memory and there is too little of it, so prices rose."],
["MACHINES","Machine builder",1,"Machines that make chips",640,.04,0,"Orders arrive years ahead, so today’s price is a bet on demand much later."]];
// weekdays before the last day, who (an id, or CHIP+ CHIP- ALL+ ALL- for a shared move), change in %, reason
const EVENTS=[
[243,"MEMORY",9.1,"It said its memory for next year is already sold out."],[228,"SEARCH",-5.2,"Advert sales grew less than expected."],
[214,"ALL+",3.1,"Several large companies raised their AI spending plans on the same day."],[197,"CHIPS",7.4,"A large customer doubled its order."],
[183,"SOCIAL",-6.8,"It raised its spending plan, and investors asked when that will pay off."],[171,"MACHINES",5.5,"It received its largest order so far."],
[158,"CHIP-",-4.6,"A new export rule limited where the most advanced chips can be sold."],[141,"CLOUD",6.2,"Cloud sales grew faster than expected."],
[126,"MEMORY",-7.3,"A rival opened a new factory, which may end the shortage sooner."],[112,"SEARCH",4.4,"It showed a faster assistant inside its search page."],
[96,"ALL-",-3.4,"Interest rates went up, which weighs on most shares."],[88,"SOCIAL",8.2,"Its assistant reached far more people than expected."],
[74,"FACTORY",5.1,"It raised its sales forecast for the year."],[61,"CHIPS",-9.3,"A report said that two large customers are designing chips of their own."],
[52,"CHIP-",-5.7,"A data centre project was stopped for lack of money. Investors feared lower demand."],[44,"CHIPS",6.1,"Results were better than feared."],
[33,"CHIP+",4.2,"The export rule was eased for some countries."],[27,"SEARCH",-4.1,"No clear reason was reported."],[21,"LAB",11.5,"It released a new model that did well in independent tests."],
[18,"CHIPS",-4.8,"Delivery of its newest chip was delayed by one quarter."],[16,"CLOUD",3.6,"It signed a long contract with the AI lab."],[13,"MEMORY",6.4,"It raised its prices for the coming quarter."],
[11,"ALL-",-2.9,"A survey found that many AI projects at companies are still tests."],[9,"LAB",-6.2,"It said it will need more money next year than planned."],
[7,"CHIP+",3.8,"The chip factory reported record orders, which lifted the whole group."],[5,"SOCIAL",-3.3,"A worldwide outage lasted several hours."],
[4,"CHIPS",5.2,"The delayed chip passed its last test."],[3,"LAB",4.7,"It won a contract with a large insurer."],[2,"SEARCH",3.1,"A bank raised its view of the company."],[1,"MACHINES",-2.8,"A customer moved an order to the following year."]];
let seed=20270101;const rnd=()=>{seed=seed+0x6D2B79F5|0;let t=Math.imul(seed^seed>>>15,1|seed);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};
const from=new Date(last+"T00:00Z");from.setUTCFullYear(from.getUTCFullYear()-1);from.setUTCDate(from.getUTCDate()-3);
const days=[];for(let t=+from;t<=Date.parse(last);t+=864e5)if(new Date(t).getUTCDay()%6)days.push(new Date(t).toISOString().slice(0,10));
const N=days.length,prices={};
for(const[id,,group,,first,drift,listed]of COMPANIES){const n=listed||N,own=new Map;
 for(const[back,who,move]of EVENTS)if(who===id||who.startsWith("ALL")||/^CHIP[+-]$/.test(who)&&group)own.set(back,who===id?move:move*(.8+rnd()*.4));
 let p=first;prices[id]=Array.from({length:n},(_,i)=>{const back=n-1-i,noise=Math.max(-1.7,Math.min(1.7,(rnd()+rnd()+rnd()-1.5)*1.5));if(i)p*=1+(own.get(back)??drift+noise)/100;return p.toFixed(2)}).join(" ")}
// The full app adds prices on the morning after they closed
const next=new Date(last+"T00:00Z");do next.setUTCDate(next.getUTCDate()+1);while(next.getUTCDay()%6===0);
const data={updated:next.toISOString().slice(0,10),days:days.join(" "),prices,companies:COMPANIES.map(([id,name,group,what,,,,why])=>({id,name,group,what,why})),
 reasons:EVENTS.map(([back,who,,text])=>({who,day:days[N-1-back],text}))};
writeFileSync(new URL("../web/market-data.js",import.meta.url),"// Invented companies and prices, written by tools/sample-prices.mjs. Reasons can also carry a source: {who,day,text,url,source}.\nwindow.MARKET="+JSON.stringify(data,null,1)+";\n");
console.log(`${N} days up to ${last}, ${COMPANIES.length} companies.`);
