import TimetableStatus from './TimetableStatus'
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

export function payload(s:Settings){
 return {...demo,budgetRupees:s.budget,journey:{minimumTransferMinutes:s.transfer,
   legs:demo.journey.legs.map((leg,i)=>({...leg,delayMinutes:[s.delay,s.second,0,0][i]}))}}
}

import {Landscape} from './Landscape'
const date=(s:string)=>s.slice(8,10)+' Dec'
const stamp=(s:string)=>clock(s)+' · '+date(s)
const duration=(n:number)=>[Math.floor(n/60)?Math.floor(n/60)+' h':'',n%60?n%60+' min':''].filter(Boolean).join(' ')||'0 min'
const via=(r:Route)=>r.totalTransfers?'Via '+r.services.slice(0,-1).map(t=>t.destination).join(', '):'Direct'
const paths={
 clock:'M12 7v5l3 2 M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 wallet:'M20 9V6H5a2 2 0 0 1 0-4h12v4M3 4v15a2 2 0 0 0 2 2h15v-6M21 9h-6a3 3 0 1 0 0 6h6zM15 12h.1',
 tune:'M3 7h4m4 0h10M3 17h10m4 0h4M7 5h4v4H7zM13 15h4v4h-4z',
 reset:'M3 4v6h6M3 10a9 9 0 1 1 2 8',
 train:'M5 15V6q0-4 7-4t7 4v9q0 3-3 3H8q-3 0-3-3ZM5 10h14M12 3v7M8 14h.2m7.6 0h.2M9 18l-3 4m9-4 3 4',
 down:'m6 9 6 6 6-6',info:'M12 11v5m0-9v.2M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 arrow:'M3 12h18m-7-7 7 7-7 7', check:'m5 12 4 4L20 5',
 alert:'M12 9v4m0 4v.1M10 4 2 18q-1 2 2 2h16q3 0 2-2L14 4q-2-3-4 0Z'
}
function Icon({name}:{name:keyof typeof paths}){
 return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.9" strokeLinecap="round" strokeLinejoin="round"><path d={paths[name]}/></svg>
}

export function Results({plan}:{plan:Plan}){
 const [sort,setSort]=useState('Arrival')
 const [selected,pick]=useState('')
 const j=plan.journey
 const missed=j.connections.find(c=>c.analysis?.connectionStatus==='MISSED')
 const tight=j.connections.find(c=>c.analysis?.connectionStatus==='AT_RISK')
 const a=missed?.analysis
 const routes=[...(plan.recovery?.alternatives??[])]
 const id=(r:Route)=>r.services.map(s=>s.serviceId).join('/')
 const fastest=routes[0]
 const cheapest=routes.reduce<Route|undefined>((b,r)=>!b||r.totalFareRupees<b.totalFareRupees?r:b,undefined)
 const place=j.firstDisruptionStation
 const good=plan.action==='CONTINUE'||plan.action==='AT_DESTINATION'
 const title=plan.action==='AT_DESTINATION'?'Already at your destination':missed?'Missed connection in '+place:tight?'Tight connection in '+tight.transferStation:'All connections are reachable'
 const gap=cheapest&&fastest?cheapest.totalJourneyMinutes-fastest.totalJourneyMinutes:0
 if(sort==='Fare')routes.sort((a,b)=>a.totalFareRupees-b.totalFareRupees)
 if(sort==='Transfers')routes.sort((a,b)=>a.totalTransfers-b.totalTransfers)
 const focus=routes.find(r=>id(r)===selected)
 function inspect(r:Route){pick(id(r)===selected?'':id(r))}
 return <>
 <article className="analysis">
 <div className={'notice '+(good?'green':missed?'red':'amber')} role="status">
 <Icon name={good?'check':'alert'}/><div><h2>{title}</h2>
 {a?<p>Arrive at {clock(a.actualArrival)} · Ready at {clock(a.earliestReadyTime)} · {Math.abs(a.effectiveMarginMinutes)} min too late for the {clock(a.departureTime)} departure.</p>:
 <p>{tight?.analysis?'Only '+tight.analysis.effectiveMarginMinutes+' min to spare after changing services.':'No replacement is needed for this itinerary.'}</p>}</div>
 {missed&&<b className="tag">{j.affectedLegIds.length} {j.affectedLegIds.length===1?'leg':'legs'} affected</b>}</div>
 <div className="track">
 {['Chennai',...j.connections.map(c=>c.transferStation),'Mussoorie'].map((city,i)=>{
 const c=j.connections[i-1]
 const m=c?.analysis?.effectiveMarginMinutes
 const type=c?c.analysis?.connectionStatus||'blocked':i===0?'start':missed?'blocked':'start'
 return <div key={city} className={'stop '+type}><i/>{city}<span>{c?(m===undefined?'Unreachable':m<0?'Missed':m+' min spare'):i===0?'Origin':missed?'Affected':'Destination'}</span></div>
 })}</div></article>
 {cheapest&&fastest&&<article className="choices">
 <div className="row"><h2>{routes.length} {routes.length===1?'route':'routes'} from {place}</h2>
 <label className="sort">Sort by <select value={sort} onChange={e=>setSort(e.target.value)}>{['Arrival','Fare','Transfers'].map(v=><option key={v}>{v}</option>)}</select></label></div>
 <div className="picks">
 {([['Earliest arrival',fastest],['Lowest fare',cheapest]] as const).filter((_,i)=>!i||fastest!==cheapest).map(([label,r],i)=>
 <button key={label} className={'pick p'+i} aria-expanded={focus===r} onClick={()=>inspect(r)}>
 <b><Icon name={i?'wallet':'clock'}/>{fastest===cheapest?'Earliest & cheapest':label}</b>
 <strong>{i?money(r.totalFareRupees):clock(r.arrivalTime)} <em>{i?'extra':date(r.arrivalTime)}</em></strong>
 {via(r)} · {i?'Arrive '+stamp(r.arrivalTime):money(r.totalFareRupees)+' extra'} <Icon name="down"/></button>)}
 </div>
 {gap>0&&<p className="trade">Save <b>{money(fastest.totalFareRupees-cheapest.totalFareRupees)}</b> if you can arrive <b>{duration(gap)} later</b>.</p>}
 {focus&&<section className="detail"><div className="row"><b>{via(focus)} · {duration(focus.totalJourneyMinutes)} including wait</b><button onClick={()=>pick('')}>Close</button></div>
 {focus.services.map(t=><div key={t.serviceId}><b>{t.serviceId}</b> · {t.transportMode} · {t.source} {stamp(t.departureTime)} → {t.destination} {stamp(t.arrivalTime)}</div>)}</section>}
 <div className="route labels"><span>Route</span><span>Arrival</span><span>Changes</span><span>Extra fare</span></div>
 {routes.map(r=><button key={id(r)} className="route" aria-expanded={focus===r} onClick={()=>inspect(r)}><b>{via(r)}</b><span>{clock(r.arrivalTime)} <em>{date(r.arrivalTime)}</em></span><span>{r.totalTransfers}</span><b>{money(r.totalFareRupees)}</b><Icon name="down"/></button>)}
 </article>}
 {plan.action==='NO_ROUTE'&&<article><h2>No replacement fits these limits</h2><p>{plan.recovery?.recommendation}</p></article>}
 {good||tight&&!missed?<article><h2>Booked itinerary</h2><p>Original schedule · Local time</p>{demo.journey.legs.map(l=><div className="leg" key={l.legId}><b>{l.source} → {l.destination}</b><span>{stamp(l.scheduledDeparture)} – {stamp(l.scheduledArrival)}</span></div>)}</article>:null}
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
       if(!plan.journey?.connections || !['CONTINUE','MONITOR','RECOVER','NO_ROUTE','AT_DESTINATION'].includes(plan.action)) throw new Error('Unexpected response')
       if(!controller.signal.aborted)put({key,plan})
     }catch(e){
       if(!controller.signal.aborted)put({key,error:String(e)})
     }
   },250)
   return ()=>{clearTimeout(timer);controller.abort()}
 },[s,key])
 function slider(field:keyof Settings,label:string,max:number,step=1){
   const value=field==='budget'?money(s[field]):s[field]+' min'
   return <label className="slider">{label}<b>{value}</b>
    <input type="range" min="0" max={max} step={step} value={s[field]} aria-label={label} aria-valuetext={value}
    style={{background:'linear-gradient(to right,#185de0 '+s[field]/max*100+'%,#dfe7f1 0)'}}
    onChange={e=>set({...s,[field]:Number(e.target.value)})}/></label>
 }
 return <>
 <header><div className="wrap row"><div className="brand"><Icon name="train"/>FrostLink</div>
 <div className="links"><span>Simulated timetable · IST</span><button onClick={()=>document.querySelector('dialog')?.showModal()}><Icon name="info"/>How it works</button></div></div></header>
 <dialog aria-label="How it works"><form method="dialog"><div className="row"><h2>How FrostLink works</h2><button>Close</button></div></form>
 <p>Choose a scenario or change a slider. Each train’s departure and arrival shift together. The planner adds transfer time once at each stop.</p>
 <p>15 minutes or more to spare is considered safe in this demo. With 0–14 minutes, monitor the connection. A negative margin triggers a search from the first missed transfer.</p>
 <p>We compare journeys of up to four legs by arrival, fare and transfers. A route drops out if another is at least as good on all three and better on one. Equivalent results appear once.</p>
 <p>All services and fares are fictional. No live weather, seat availability or bookings.</p></dialog>
 <main className="wrap">
 <div className="hero"><Landscape/><div><small>WINTER JOURNEY SIMULATOR</small><h1>Chennai <Icon name="arrow"/> Mussoorie</h1>
 <span>18–19 Dec 2026 &nbsp; · &nbsp; 4 booked legs &nbsp; · &nbsp; Train + bus</span></div></div>
 <TimetableStatus />
 <nav aria-label="Scenarios">
 <b>Scenarios</b>{presets.map(([title,patch])=>{
 const next={...initial,...patch}
 return <button key={title} aria-pressed={JSON.stringify(next)===JSON.stringify(s)} onClick={()=>set(next)}>{title}</button>
 })}</nav>
 <div className="layout">
 <aside><article><div className="row"><h2><Icon name="tune"/> Trip settings</h2><button className="link" onClick={()=>set(initial)}><Icon name="reset"/>Reset</button></div>
 {slider('delay','Delhi train delay',180)}
 {slider('second','Haridwar train delay',120)}
 {slider('transfer','Transfer time',60)}
 {slider('budget','Extra budget',2000,50)}
 <p>Delays shift both departure and arrival. Search up to 4 replacement legs.</p></article>
 <article className="edge"><small>TRY A ONE-MINUTE CHANGE</small><h2>Will you make it?</h2>
 <p>With a 20 min transfer in Delhi, 40 min of delay leaves no spare time. Try one minute more.</p>
 <div>{[40,41].map(n=><button key={n} aria-pressed={s.delay===n&&s.second===0&&s.transfer===20} onClick={()=>set({...s,delay:n,second:0,transfer:20})}>{n} min</button>)}</div></article></aside>
 <div className="answers" aria-busy={result?.key!==key}>{result?.key!==key?<article role="status">Checking connections…</article>:result.plan?<Results plan={result.plan}/>:<article role="alert">Planner unavailable ({result.error}). Check Spring Boot on port 8080. <button onClick={()=>again(retry+1)}>Retry</button></article>}</div>
 </div><footer>FrostLink · Simulated schedules and fares for demonstration only. No live data or bookings.</footer></main></>
}
