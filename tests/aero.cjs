const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const fs=require('fs')
;(async()=>{
 fs.mkdirSync("build",{recursive:true})
 const browser=await chromium.launch({channel:'chrome',headless:true})
 try{
 const p=await browser.newPage({viewport:{width:390,height:844},deviceScaleFactor:2})
 p.setDefaultTimeout(3000)
 const errors=[]
 p.on('pageerror',e=>errors.push(String(e)))
 await p.clock.setFixedTime(new Date('2026-12-16T10:24:00'))
 await p.addInitScript(()=>{
 const trips=[['16','Harbor Studio','Design review','18.4'],['14','Greenway','Site visit','22.6'],['12','Lakeside','Client meeting','32.5'],['10','North Pier','Project review','24.8'],['08','Hillcrest','Consultation','50.3']]
 window.Phone={theme:()=>localStorage.getItem('sample'),setTheme:v=>localStorage.setItem('sample',v),
 read:()=>JSON.stringify(trips.map(([day,dest,purpose,distance])=>({id:day,date:'2026-12-'+day,client:'',origin:'Office',dest,purpose,round:true,mode:'total',distance,start:'',finish:''}))),
 begin:()=>gpsState('active','2026-12-16',20664,'GPS ready • Tracking'),end:()=>gpsState('review','2026-12-16',20664,'Ready to log')}
 })
 await p.goto(require('url').pathToFileURL(process.cwd()+'/index.html').href)
 await p.click('#themeOpen')
 await p.click('#choices [data-theme="Frutiger Aero"]')
 await p.reload()
 assert.equal(await p.locator('body').getAttribute('data-theme'),'Frutiger Aero')
 const check=async label=>{
 const widths=await p.evaluate(()=>[document.documentElement,...document.querySelectorAll('dialog[open],dialog[open] form')].map(x=>[x.tagName,x.scrollWidth,x.clientWidth]))
 for(const [el,w,c] of widths)assert(w<=c+1,JSON.stringify([label,el,w,c]))
 }
 const shoot=async name=>{await p.waitForTimeout(240);await p.screenshot({path:'build/Aero-'+name+'.png'})}
 await p.evaluate(()=>gpsState('idle','',0,''))
 assert.equal(await p.textContent('#miles'),'148.6')
 await shoot('Home')
 await p.click('#track')
 await p.evaluate(()=>paintAero(new Date('2026-12-16T21:14:00')))
 assert.equal(await p.textContent('#track'),'Stop trip')
 assert.equal(await p.getAttribute('#aeroSky','data-sky'),'moon')
 await shoot('Night')
 await p.click('#track')
 assert.equal(await p.inputValue('#distance'),'12.84')
 await p.fill('#origin','Office')
 await p.fill('#dest','Harbor Studio')
 await p.fill('#purpose','Design review')
 await p.evaluate(()=>paintAero())
 await p.evaluate(()=>document.activeElement.blur())
 await shoot('Review')
 await p.keyboard.press('Escape')
 await p.click('#themeOpen')
 await shoot('Themes')
 const ratios=await p.evaluate(()=>{
 const lum=rgb=>rgb.match(/\d+/g).slice(0,3).map(n=>n/255).map(n=>n<=.04045?n/12.92:((n+.055)/1.055)**2.4).reduce((s,x,i)=>s+x*[.2126,.7152,.0722][i],0)
 const ratio=(a,b)=> (Math.max(a,b)+.05)/(Math.min(a,b)+.05)
 const scores=Array.from(document.querySelectorAll('#choices button'),b=>{
 const style=getComputedStyle(b)
 return ratio(lum(style.color),lum(b.getAttribute('aria-pressed')==='true'?'134 213 20':style.backgroundColor))
 })
 scores.push(ratio(lum('21 67 8'),lum('134 213 20')),ratio(lum('101 32 13'),lum('255 144 92')),ratio(lum('48 88 115'),lum('203 241 255')))
 return scores
 })
 console.log('Minimum tested contrast',Math.min(...ratios).toFixed(2))
 assert(Math.min(...ratios)>=4.5)
 await p.keyboard.press('Escape')
 await p.click('#settingsOpen');await p.click('#backup')
 await shoot('Backup')
 await p.keyboard.press('Escape')
 for(const width of [320,360,390,412,768,1024]){
 await p.setViewportSize({width,height:740})
 await p.evaluate(()=>gpsState('idle','',0,''))
 await check('idle')
 for(const id of ['themeOpen','add','settingsOpen']){
 await p.click('#'+id);await check(id);if(id==='settingsOpen'){await p.click('#backup');await check('backup')}await p.keyboard.press('Escape')
 }
 await p.click('#track');await check('active')
 await p.click('#track');await check('review')
 await p.keyboard.press('Escape')
 }
 assert.deepEqual(errors,[])
 console.log('Aero, persistence, monthly total, start/end, draft, day/night and six widths passed')
 }finally{await browser.close()}
})()
