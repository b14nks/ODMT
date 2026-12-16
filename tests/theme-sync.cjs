const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const url=(...parts)=>require('node:url').pathToFileURL(require('node:path').resolve(...parts)).href
;(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true})
 try{
  const errors=[]
  const page=async()=>{
   const p=await browser.newPage({viewport:{width:320,height:640},colorScheme:'light'})
   p.on('pageerror',e=>errors.push(String(e)))
   p.setDefaultTimeout(4000)
   return p
  }
  const p=await page()
  await p.addInitScript(()=>window.Phone={
   read:()=>null,theme:()=>localStorage.mode||'device',krnlTheme:()=>localStorage.shared||'',
   setTheme:s=>{localStorage.mode=s;if(s!=='krnl')localStorage.removeItem('shared')}
  })
  await p.goto(url('index.html'))
  const theme=async name=>assert.equal(await p.getAttribute('body','data-theme'),name)
  const receive=name=>p.evaluate(n=>{localStorage.shared=n;refreshKrnlTheme()},name)
  await p.click('#themeOpen')
  await p.click('#krnlTheme')
  await theme('Paper')
  assert.ok(await p.isVisible('#krnlNote'))
  await receive('unknown')
  await theme('Paper')
  await p.click('#appearance [data-close]')
  await p.evaluate(()=>document.querySelector('#dest').value='Client visit')
  if(process.argv[2]){
   const k=await page()
   await k.addInitScript(()=>{
    window.sent=[]
    window.Phone={battery:()=>72,acceptsOdmtTheme:()=>true,shareOdmtTheme:t=>sent.push(t)}
   })
   await k.clock.setFixedTime(new Date('2026-12-15T22:00:00'));await k.goto(url(process.argv[2],'assets/index.html'))
   await k.evaluate(()=>odmtSettings())
   const toggle=()=>k.click('[data-action="odmtSharing"]')
   assert.deepEqual(await k.evaluate(()=>sent),[])
   await toggle()
   assert.deepEqual(await k.evaluate(()=>sent),['Paper'])
   await k.evaluate(()=>{state.theme='Frutiger Aero';save();render()})
   assert.deepEqual(await k.evaluate(()=>sent),['Paper','Frutiger Aero'])
   await receive(await k.evaluate(()=>sent.at(-1)))
   await k.reload()
   assert.deepEqual(await k.evaluate(()=>sent),['Frutiger Aero'])
   const click=a=>k.locator('[data-action="'+a+'"]:visible').last().click()
   await click('settings');await click('appearance')
   await click('design:mode');await click('option:mode:schedule')
   await click('design:night');await click('colors');await click('theme:17')
   await click('design:preview')
   assert.deepEqual(await k.evaluate(()=>sent),['Frutiger Aero'])
   await click('back');await click('cancelLook');await k.click('#discardDraft [data-discard]')
   await k.evaluate(()=>{odmtSettings();resumeHome()})
   await toggle()
   await k.evaluate(()=>{state.theme='Amber';render()})
   assert.deepEqual(await k.evaluate(()=>sent),['Frutiger Aero','Frutiger Aero'])
  }else await receive('Frutiger Aero')
  await theme('Frutiger Aero')
  assert.equal(await p.inputValue('#dest'),'Client visit')
  await p.reload()
  await theme('Frutiger Aero')
  await p.click('#themeOpen')
  await p.click('#choices [data-theme="Nothing"]')
  await receive('Amber')
  await theme('Nothing')
  await p.click('#themeOpen')
  await p.click('#deviceTheme')
  await receive('Amber')
  await theme('Paper')
  assert.deepEqual(errors,[])
  console.log('KRNL following, fallback, live changes, trip preservation, restart and opt-out passed')
 }finally{await browser.close()}
})()
