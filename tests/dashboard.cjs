const assert=require('node:assert/strict')
const {chromium}=require('playwright-core')
;(async()=>{
 const browser=await chromium.launch({channel:'chrome'})
 try{
  const p=await browser.newPage({viewport:{width:320,height:650},isMobile:true,hasTouch:true})
  p.setDefaultTimeout(4000)
  const errors=[]
  p.on('pageerror',e=>errors.push(e.message))
  await p.addInitScript(()=>{
   const list=['2026-01-01','2026-02-01'].map((date,id)=>({id:String(id),date,client:'Demo',origin:'Office',dest:'Site',purpose:'Meeting',mode:'total',round:false,distance:'10',start:'',finish:''}))
   window.Phone={theme:()=>'EVA-UI',read:()=>JSON.stringify(list),tripPreferences:()=>localStorage.prefs||'{}',savePreferences:v=>{localStorage.prefs=v;return true}}
  })
  await p.goto(require('node:url').pathToFileURL(process.cwd()+'/index.html').href)
  const tap=id=>p.tap('#'+id)
  await tap('settingsOpen');await p.tap('[data-page="tripOptions"]')
  await tap('units');await p.tap('#menuItems button:last-child')
  await p.fill('#defaultOrigin','Main office');await p.tap('#preferences .primary')
  await p.reload();await tap('add')
  assert.equal(await p.inputValue('#origin'),'Main office')
  await p.evaluate(()=>{dismissMenu();show('')})
  assert.equal(await p.textContent('#unitLabel'),'km')
  assert.equal(await p.textContent('#miles'),'32.19')
  assert.equal(await p.locator('#log details').count(),2)
  await p.locator('#log summary').first().tap()
  assert.equal(await p.locator('#log .entry:visible').count(),1)
  await p.locator('#log .entry:visible').tap()
  assert.equal(await p.inputValue('#origin'),'Office')
  assert.equal(await p.inputValue('#distance'),'10')
  await p.evaluate(()=>{dismissMenu();gpsState('active','2026-01-01',1000,'GPS ready • Tracking',3723,0,6)})
  assert.equal(await p.textContent('#tripMiles'),'1.00 km')
  assert.equal(await p.textContent('#elapsed'),'01:02:03')
  assert.equal(await p.textContent('#accuracy'),'GPS ± 6 m')
  await p.evaluate(()=>gpsState('active','2026-01-01',1000,'Weak GPS',3750,27,6))
  assert.equal(await p.textContent('#accuracy'),'Last fix 27s ago')
  await p.evaluate(()=>gpsState('review','2026-01-01',1000,'Ready to log'))
  assert.equal(await p.inputValue('#distance'),'0.62')
  await p.evaluate(()=>{dismissMenu();gpsState('idle','',0,'')})
  const issues=await p.evaluate(()=>{
   const failed=[]
   for(const name of ['Classic',...themeNames]){
    chooseTheme(name)
    for(const b of document.querySelectorAll('#settingsOpen,#themeOpen,#prev,#next,#track,#add,#log .entry,#log .repeat')){
     if(b.offsetWidth&&(b.offsetHeight<48||b.offsetWidth<48))failed.push([name,b.id,b.offsetWidth,b.offsetHeight])
    }
    for(const id of ['settings','gpsOptions','tripOptions','connections','about']){
     const d=$(id);d.showModal()
     if(d.scrollWidth>d.clientWidth+1)failed.push([name,id])
     d.close()
    }
   }
   return failed
  })
  assert.deepEqual(issues,[])
  assert.deepEqual(errors,[])
  console.log('Preferences, conversions, history grouping, GPS states, 48px controls and settings widths passed')
 }finally{await browser.close()}
})()
