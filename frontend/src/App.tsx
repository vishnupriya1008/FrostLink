import {useEffect, useState} from 'react'
import demo from './demo.json'

type Settings = {delay:number,second:number,budget:number,transfer:number}
type Route = {totalFareRupees:number,arrivalTime:string,totalTransfers:number,totalJourneyMinutes:number,
 services:{serviceId:string,transportMode:string,source:string,destination:string,departureTime:string,arrivalTime:string}[]}
type Plan = {action:'CONTINUE'|'MONITOR'|'RECOVER'|'NO_ROUTE'|'AT_DESTINATION',
 journey:{affectedLegIds:string[],firstDisruptionStation:string|null,connections:{
 transferStation:string,analysis:null|{effectiveMarginMinutes:number,connectionStatus:string,actualArrival:string,earliestReadyTime:string,departureTime:string}}[]},
 recovery:null|{alternatives:Route[],recommendation:string,potentialSavingsRupees:number}}
const initial:Settings = {delay:90,second:0,budget:1000,transfer:20}
const presets: [string,Partial<Settings>][] = [
 ['On time',{delay:0}],['Tight transfer',{delay:35}],['Delhi fog',{}],
 ['Haridwar delay',{delay:0,second:60}],['Low budget',{budget:300}]
]
const money = (x:number) => '₹'+x.toLocaleString('en-IN')
const clock = (s:string) => s.slice(11,16)
const stamp = (s:string) => clock(s)+' · '+s.slice(8,10)+' Dec'
const actions = {CONTINUE:'Continue as planned',MONITOR:'Watch your transfer',RECOVER:'Choose a replacement',NO_ROUTE:'No route fits these limits',AT_DESTINATION:'Already at destination'}

export function payload(s:Settings){
 return {...demo,budgetRupees:s.budget,journey:{minimumTransferMinutes:s.transfer,
   legs:demo.journey.legs.map((leg,i)=>({...leg,delayMinutes:[s.delay,s.second,0,0][i]}))}}
}

export function Results({plan}:{plan:Plan}){
 const [sort,setSort]=useState('Arrival')
 const missed=plan.journey.connections.find(c=>c.analysis?.connectionStatus==='MISSED')
 const tight=plan.journey.connections.find(c=>c.analysis?.connectionStatus==='AT_RISK')
 const options=plan.recovery?.alternatives??[]
 const routes=[...options]
 if(sort==='Fare') routes.sort((a,b)=>a.totalFareRupees-b.totalFareRupees)
 if(sort==='Transfers') routes.sort((a,b)=>a.totalTransfers-b.totalTransfers)
 const fast=options[0]
 const cheap=options.reduce<Route|undefined>((a,b)=>!a||b.totalFareRupees<a.totalFareRupees?b:a,undefined)
 const extra=cheap&&fast?cheap.totalJourneyMinutes-fast.totalJourneyMinutes:0
 return <>
 <article>
 <small>{plan.action.replace('_',' ')} / BOOKED JOURNEY</small>
 <h2>{actions[plan.action]}</h2>
 {missed?.analysis && <p>At {missed.transferStation}, you arrive at {stamp(missed.analysis.actualArrival)} and are ready at {clock(missed.analysis.earliestReadyTime)}. The {clock(missed.analysis.departureTime)} service is missed by <b>{-missed.analysis.effectiveMarginMinutes} min</b>.</p>}
 {!missed && tight?.analysis && <p>You have {tight.analysis.effectiveMarginMinutes} min to spare at {tight.transferStation} after transfer.</p>}
 <div className="track">{plan.journey.connections.map(c=><section key={c.transferStation}>
 <b>{c.transferStation}</b>
 <div className={c.analysis?.connectionStatus??'blocked'}>{c.analysis?c.analysis.connectionStatus.replace('_',' ')+' · '+c.analysis.effectiveMarginMinutes+' min':'UNREACHABLE'}</div>
 </section>)}</div>
 {plan.journey.affectedLegIds.length>0 && <p>Booked legs affected: {plan.journey.affectedLegIds.join(', ')}</p>}
 </article>
 {plan.action==='NO_ROUTE' && <article>{plan.recovery?.recommendation}</article>}
 {options.length>0 && cheap && <article>
 <small>RECOVERY FROM {plan.journey.firstDisruptionStation?.toUpperCase()}</small>
 <h2>{options.length} {options.length===1?'route':'routes'} to Mussoorie</h2>
 <div className="compare">
 <section>Earliest arrival<strong>{stamp(fast.arrivalTime)}</strong>{money(fast.totalFareRupees)} extra</section>
 <section>Lowest fare<strong>{money(cheap.totalFareRupees)}</strong>Arrives {stamp(cheap.arrivalTime)}</section>
 </div>
 {fast.totalFareRupees>cheap.totalFareRupees && <p>Save <b>{money(fast.totalFareRupees-cheap.totalFareRupees)}</b> by arriving {Math.floor(extra/60)} h {extra%60} min later.</p>}
 <div className="sort">Sort by {['Arrival','Fare','Transfers'].map(x=><button key={x} aria-pressed={sort===x} onClick={()=>setSort(x)}>{x}</button>)}</div>
 {routes.map(r=><details key={r.services.map(s=>s.serviceId).join('-')}>
 <summary><b>{r.totalTransfers?'Via '+r.services.slice(0,-1).map(s=>s.destination).join(', '):'Direct'}</b> · {stamp(r.arrivalTime)} <b className="fare">{money(r.totalFareRupees)}</b></summary>
 {r.services.map(s=><p key={s.serviceId}><b>{s.serviceId}</b> · {s.transportMode}<br/>{s.source} {stamp(s.departureTime)} → {s.destination} {stamp(s.arrivalTime)}</p>)}
 </details>)}
 </article>}
 </>
}

export default function App(){
 const [s,set]=useState(initial)
 const [retry,again]=useState(0)
 const [result,put]=useState<{key:string,plan?:Plan,error?:string}>()
 const key=JSON.stringify([s,retry])
 useEffect(()=>{
   const controller=new AbortController()
   const timer=setTimeout(async()=>{
     try{
       const res=await fetch('/api/v1/journeys/plan',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload(s)),signal:controller.signal})
       if(!res.ok)throw new Error('HTTP '+res.status)
       const plan:Plan=await res.json()
       if(!plan.journey?.connections || !actions[plan.action]) throw new Error('Unexpected response')
       if(!controller.signal.aborted)put({key,plan})
     }catch(e){
       if(!controller.signal.aborted)put({key,error:String(e)})
     }
   },250)
   return ()=>{clearTimeout(timer);controller.abort()}
 },[s,key])
 function slider(field:keyof Settings,label:string,max:number,step=1){
   return <label>{label}<b>{field==='budget'?money(s[field]):s[field]+' min'}</b>
    <input type="range" min="0" max={max} step={step} value={s[field]} onChange={e=>set({...s,[field]:Number(e.target.value)})}/></label>
 }
 return <main>
 <header><b>❄ FrostLink</b><span>Simulated timetable · IST</span></header>
 <div className="hero"><small>WINTER JOURNEY / 18–19 DEC 2026</small>
 <h1>Chennai → Mussoorie</h1>
 <div>Via Delhi, Haridwar and Dehradun</div></div>
 <nav>{presets.map(([title,patch])=>{
   const next={...initial,...patch}
   return <button key={title} aria-pressed={JSON.stringify(next)===JSON.stringify(s)} onClick={()=>set(next)}>{title}</button>
 })}</nav>
 <div className="layout">
 <aside><small>WHAT IF?</small><h2>Trip settings</h2>
 {slider('delay','Train to Delhi',180)}
 {slider('second','Train to Haridwar',120)}
 {slider('transfer','Transfer time',60)}
 {slider('budget','Extra budget',2000,50)}
 <p>Each train delay shifts both its departure and arrival. Allow up to four replacement legs.</p>
 <button onClick={()=>set(initial)}>Reset to Delhi fog</button></aside>
 <div aria-live="polite">{result?.key!==key?<article>Checking the timetable…</article>:result.plan?<Results plan={result.plan}/>:<article>Could not reach the planner ({result.error}). Check Spring Boot on port 8080. <button onClick={()=>again(retry+1)}>Retry</button></article>}</div>
 </div><footer>Demo only · Fictional services and fares · No live weather, ticket availability or bookings</footer></main>
}
