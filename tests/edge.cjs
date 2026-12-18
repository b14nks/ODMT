const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const fs=require('fs')
;(async()=>{
 fs.mkdirSync('build',{recursive:true})
 const browser=await chromium.launch({channel:'chrome'})
 try{
 const p=await browser.newPage({viewport:{width:390,height:844},deviceScaleFactor:2,isMobile:true,hasTouch:true})
 p.setDefaultTimeout(3200)
 const errors=[]
 p.on('pageerror',e=>{console.log(e.message);errors.push(String(e))})
 await p.clock.setFixedTime(new Date('2026-12-16T10:24:00'))
 await p.addInitScript(()=>{
 const trips=[['16','Harbor Studio','Design review','18.4'],['14','Greenway','Site visit','22.6'],['12','Lakeside','Client meeting','32.5'],['10','North Pier','Project review','24.8'],['08','Hillcrest','Consultation','50.3']]
 let log=JSON.stringify(trips.map(([day,dest,purpose,distance])=>({id:day,date:'2026-12-'+day,client:'',origin:'Office',dest,purpose,round:true,mode:'total',distance,start:'',finish:''})))
 window.Phone={theme:()=>'Frutiger Aero',setTheme:()=>{},icons:(a,b)=>window.bars=[a,b],read:()=>log,write:v=>{log=v;return true},begin:()=>gpsState('active','2026-12-16',20664,'GPS ready • Tracking'),end:()=>gpsState('review','2026-12-16',20664,'Ready to log'),clearDraft:()=>gpsState('idle','',0,'')}
 })
 await p.goto(require('url').pathToFileURL(process.cwd()+'/index.html').href)
 const tap=s=>p.tap(s)
 const back=()=>p.evaluate(()=>dismissMenu())
 const layout=async(w,h,l,t,r,b)=>{
 await p.setViewportSize({width:w,height:h})
 await p.evaluate(args=>setSafeArea(...args.map(n=>n*devicePixelRatio)),[l,t,r,b])
 }
 await layout(390,844,0,36,0,26)
 await p.evaluate(()=>gpsState('idle','',0,''))
 const capture=async name=>{
 await p.waitForTimeout(220)
 await p.screenshot({path:'build/edge-'+name+'.png'})
 }
 await capture('home')
 await tap('#pickPeriod');await capture('period')
 await tap('#menuItems [aria-pressed=true]')
 await tap('#add')
 await tap('#pickDate');await capture('date')
 await tap('[aria-label="2026-12-12"]')
 assert.equal(await p.inputValue('#date'),'2026-12-12')
 await tap('#pickMode');await capture('mode')
 await tap('#menuItems button:last-child')
 assert.equal(await p.inputValue('#mode'),'odo')
 await back()
 await tap('#settingsOpen');await tap('#backup');await capture('backup');await back()
 await tap('#themeOpen');await capture('theme');await back()
 await tap('#track');await capture('tracking')
 await tap('#track')
 await back()
 await tap('#discard');await capture('confirm');await tap('#messageCancel')
 await tap('#track')
 assert(await p.isDisabled('#pickMode'))
 await back()
 await tap('#discard');await tap('#messageOK')
 await tap('#add')
 await tap('#form .primary')
 assert(await p.isVisible('#messageBox'))
 await back();await back()
 await tap('#add')
 await p.fill('#origin','North office')
 await p.fill('#dest','City')
 await p.fill('#purpose','Site assessment')
 await tap('#pickMode')
 await tap('#menuItems button:last-child')
 await p.fill('#start','400.15')
 await p.fill('#finish','415.75')
 await tap('#form .primary')
 assert.equal(await p.textContent('#miles'),'164.2')
 const saved=await p.evaluate(()=>Phone.read())
 await tap('#log .grid button[title="Edit trip"]')
 await tap('#remove');await back();await p.waitForTimeout(80)
 assert(await p.isVisible('#editor'))
 await tap('#remove');await tap('#messageOK');await p.waitForSelector('#editor',{state:'hidden'})
 assert.equal(await p.textContent('#miles'),'148.6')
 await tap('#settingsOpen');await tap('#backup')
 await p.setInputFiles('#file',{name:'sample.json',mimeType:'application/json',buffer:Buffer.from(saved)})
 await tap('#messageOK');await p.waitForSelector('#back',{state:'hidden'})
 assert.equal(await p.textContent('#miles'),'164.2')
 const names=await p.locator('#choices button').allTextContents()
 for(const [width,height,left,top,right,bottom] of [[320,640,0,39,0,24],[780,360,42,25,0,22]]){
 await layout(width,height,left,top,right,bottom)
 for(const name of names){
 const result=await p.evaluate(name=>{
 chooseTheme(name,false)
 const issues=[]
 const safe=el=>{
 const box=el.getBoundingClientRect(),v=$('viewport').getBoundingClientRect()
 if(box.top<v.top-1||box.left<v.left-1||box.bottom>v.bottom+1||box.right>v.right+1||el.scrollWidth>el.clientWidth+1)issues.push([el.id,box.top,box.height,el.scrollWidth,el.clientWidth])
 }
 safe($('themeOpen'));safe($('settingsOpen'));safe($('viewport'))
 for(const id of ['pickPeriod','themeOpen','settingsOpen','add']){
 $(id).click()
 const d=document.querySelector('dialog[open]')
 safe(d)
 if(id==='add')for(const m of ['pickDate','pickMode']){
 $(m).click()
 safe($('picker'));safe($('menuItems'));dismissMenu()
 }
 dismissMenu()
 }
 return [issues,bars]
 },name)
 if(result[0].length)console.log(width,name,result[0])
 assert.deepEqual(result[0],[])
 if(name==='Classic')assert.deepEqual(result[1],[false,true])
 if(name==='Frutiger Aero')assert.deepEqual(result[1],[true,true])
 if(name==='EVA-UI')assert.deepEqual(result[1],[false,false])
 }
 }
 assert.deepEqual(errors,[])
 console.log(names.length+' presets, simulated portrait/landscape insets, nested controls, validation and GPS confirmations passed')
 }finally{await browser.close()}
})()
