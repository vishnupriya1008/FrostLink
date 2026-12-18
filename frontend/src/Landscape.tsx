// Decorative railway panorama. No geographic or timetable data is encoded here.
export function Landscape(){
 return <svg className="view" viewBox="0 0 780 160" aria-hidden="true" preserveAspectRatio="xMaxYMax meet">
 <defs>
 <linearGradient id="rock" x2=".2" y2="1"><stop stopColor="#5584af"/><stop offset="1" stopColor="#c4e5f5"/></linearGradient>
 <linearGradient id="mist"><stop stopColor="#e9f5ff"/><stop offset=".4" stopColor="#e9f5ff" stopOpacity="0"/></linearGradient>
 <g id="pine"><path d="M0 0l-5 12h2l-5 9h4l-7 10h9v5h4v-5h9L4 21h4l-5-9h2Z"/></g>
 <g id="coach"><rect width="72" height="17" rx="3" fill="#f8fcff"/><path d="M0 12h72v4H0z" fill="#2882eb"/>
 <path d="M3 3h66v7H3z" fill="#123461"/>
 {[10,21,32,43,54].map(x=><rect key={x} x={x} y="3" width="1.8" height="7" fill="#f5fcff"/>)}</g>
 </defs>
 <circle cx="568" cy="47" r="31" fill="#fff3ce"/>
 <path fill="#a4cae4" d="M0 133L110 70 160 89 242 37 293 72 324 62 376 98 485 48 579 82 650 26 730 87 780 52V160H0Z"/>
 <path fill="#f9fdff" d="M187 72l55-35 51 35-38-18 2 8-17-12-22 18 7-12zM600 65l50-39 54 41-36-18 5 9-24-17-29 23 9-15z"/>
 <path fill="url(#rock)" d="M92 148L243 76 308 103 418 12 459 50 478 43 570 113 679 70 780 99V160H92Z"/>
 <path fill="#f6fcff" d="M313 99L418 12 459 50 478 43 542 92 485 65 469 69 447 50 454 72 424 43 404 68 408 44 369 78 376 62Z"/>
 <path fill="#356590" opacity=".6" d="M418 12l-10 32-39 34 7-16-63 37-53 33 119-39 25-25 4-24zM425 45l35 56-16-42 10 13z"/>
 <path fill="#6396b4" d="M0 112Q117 71 235 107T512 111Q640 71 780 63V160H0Z"/>
 {Array.from({length:46},(_,i)=><use key={i} href="#pine" fill="#41769a" transform={'translate('+(80+i*16)+' '+(94+Math.sin(i*.29)*12-(i>29?(i-29)*2:0))+') scale('+(0.4+(i%5)*.13)+')'}/>)}
 <path fill="#284867" d="M157 117H780v10H157z"/>
 {[224,304,384,464,544,624,704].map(x=><path key={x} fill="#284867" d={'M'+x+' 125h80v35h-7q-4-28-33-28t-33 28h-7Z'}/>)}
 <g transform="translate(236 100)">
 {[0,74,148,222].map(x=><use key={x} href="#coach" x={x}/>)}
 <path fill="white" d="M296 0h44q13 0 35 12l2 4h-81Z"/>
 <path fill="#123461" d="M299 3h41l12 7h-53zM346 2q11 1 24 9h-13Z"/>
 <path fill="#2882eb" d="M296 12h76l4 4h-80Z"/></g>
 <path fill="#214667" d="M0 111l120-4 235 53H0ZM570 160l210-72v72Z"/>
 {[55,94,107,162,200,229,619,660,682,702,738,768].map((x,i)=><use key={x} href="#pine" fill="#163855" transform={'translate('+x+' '+(x>700?42+i%3*18:95+i%4*10)+') scale('+(x>700?3:1.6)+')'}/>)}
 <rect width="780" height="160" fill="url(#mist)"/>
 </svg>
}
