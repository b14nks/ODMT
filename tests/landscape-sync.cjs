const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const url=(...parts)=>require('node:url').pathToFileURL(require('node:path').resolve(...parts)).href
;(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true})
 try{
  const errors=[]
  const page=async()=>{
   const p=await browser.newPage({viewport:{width:320,height:690},isMobile:true,hasTouch:true})
   p.on('pageerror',e=>errors.push(String(e)))
   p.setDefaultTimeout(4500)
   return p
  }
  const p=await page()
  await p.addInitScript(()=>window.Phone={
   read:()=>null,theme:()=>localStorage.theme||'Paper',setTheme:t=>localStorage.theme=t,
   krnlLandscape:()=>localStorage.scene||'',followLandscape:on=>localStorage.scene=on?'waiting':''
  })
  await p.goto(url('index.html'))
  await p.click('#themeOpen');await p.click('#followScene')
  assert.ok(await p.isVisible('#sceneNote'))
  await p.click('#appearance [data-close]')
  await p.evaluate(()=>document.querySelector('#dest').value='Client visit')
  const receive=id=>p.evaluate(id=>{localStorage.scene=id;refreshKrnlTheme()},id)
  if(process.argv[2]){
   const k=await page()
   await k.addInitScript(()=>{
    window.sent=[]
    window.Phone={battery:()=>80,acceptsOdmtLandscape:()=>true,shareOdmtLandscape:(...args)=>sent.push(args)}
   })
   await k.goto(url(process.argv[2],'assets/index.html'))
   const click=a=>k.locator('[data-action="'+a+'"]:visible').last().click()
   await k.evaluate(()=>odmtSettings())
   assert.deepEqual(await k.evaluate(()=>sent),[])
   await click('odmtLandscape');await click('close')
   await click('settings');await click('appearance');await click('art');await click('scene:CITY')
   await click('design:preview');await click('back')
   assert.deepEqual(await k.evaluate(()=>sent),[['MOUNTAINS']])
   await click('applyLook')
   await receive(await k.evaluate(()=>sent.at(-1)[0]))
   assert.equal(await p.getAttribute('body','data-landscape'),'CITY')
   await click('art');await click('scene:NONE');await click('applyLook')
   await k.evaluate(()=>{resumeHome();render()})
   assert.deepEqual(await k.evaluate(()=>sent),[['MOUNTAINS'],['CITY'],['NONE'],['NONE']])
   await k.reload()
   assert.deepEqual(await k.evaluate(()=>sent),[['NONE']])
   await k.evaluate(()=>odmtSettings());await click('odmtLandscape')
   await k.evaluate(()=>{state.scene='FOREST';render();resumeHome()})
   assert.equal(await k.evaluate(()=>sent.length),1)
  }
  await receive('INVALID')
  assert.equal(await p.isVisible('#aeroSky'),false)
  assert.equal(await p.evaluate(()=>{
   let count=0
   for(const theme of ['Classic',...themeNames]){
    chooseTheme(theme)
    for(const hour of [10,22]){
     const images=new Set()
     for(const id of Object.keys(scenes)){
      localStorage.scene=id
      paintAero(new Date(2026,11,16,hour))
      const c=document.querySelector('#aeroSky')
      if(!!c.offsetWidth!==(id!=='NONE')||document.querySelector('.scene').getBoundingClientRect().width)throw Error(theme+id)
      if(id!=='NONE')images.add(c.toDataURL())
      if(document.documentElement.scrollWidth>innerWidth)throw Error('overflow '+theme)
      count++
     }
     if(images.size!==9)throw Error(theme+' '+images.size)
    }
   }
   return count
  }),420)
  assert.equal(await p.inputValue('#dest'),'Client visit')
  await receive('CITY')
  await p.reload()
  assert.equal(await p.getAttribute('body','data-landscape'),'CITY')
  await p.click('#themeOpen');await p.click('#choices [data-theme="Frutiger Aero"]')
  assert.equal(await p.getAttribute('#aeroSky','width'),'240')
  await p.click('#themeOpen');await p.click('#followScene')
  assert.equal(await p.getAttribute('#aeroSky','width'),'1440')
  assert.equal(await p.getAttribute('body','data-landscape'),null)
  assert.deepEqual(errors,[])
  console.log('ODMT landscape sync, 420 scene/theme/time combinations, draft, persistence and opt-out passed')
 }finally{await browser.close()}
})()
