const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
;(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true})
 try{
  const p=await browser.newPage({viewport:{width:320,height:650},colorScheme:'dark'})
  const errors=[]
  p.on('pageerror',e=>errors.push(String(e)))
  p.setDefaultTimeout(4000)
  await p.goto(require('node:url').pathToFileURL(process.cwd()+'/index.html').href)
  const theme=name=>p.waitForFunction(n=>document.body.dataset.theme===n,name)
  await theme('Monochrome')
  await p.evaluate(()=>document.querySelector('#dest').value='Test trip')
  await p.emulateMedia({colorScheme:'light'});await theme('Paper')
  assert.equal(await p.inputValue('#dest'),'Test trip')
  await p.click('#themeOpen');await p.click('#choices [data-theme="Nothing"]')
  await p.emulateMedia({colorScheme:'dark'});await p.reload();await theme('Nothing')
  await p.click('#themeOpen');await p.click('#deviceTheme')
  await p.reload();await theme('Monochrome')
  await p.emulateMedia({colorScheme:'light'});await theme('Paper')
  assert.equal(await p.getAttribute('#deviceTheme','aria-pressed'),'true')
  // Native UI mode takes priority over the WebView media query.
  await p.addInitScript(()=>window.Phone={
   read:()=>null,darkMode:()=>localStorage.dark==='yes',
   theme:()=>localStorage.getItem('mode'),krnlTheme:()=>localStorage.shared||'',
   setTheme:v=>localStorage.mode=v
  })
  await p.emulateMedia({colorScheme:'dark'})
  await p.reload();await theme('Paper')
  const mode=async dark=>p.evaluate(d=>{localStorage.dark=d?'yes':'no';refreshDeviceTheme()},dark)
  await mode(true);await theme('Monochrome')
  assert.equal(await p.evaluate(()=>Phone.theme()),null)
  for(const stored of ['', 'unknown','device','krnl','Classic','EVA-UI','Paper','Monochrome']){
   await p.evaluate(v=>localStorage.mode=v,stored)
   await p.reload()
   for(const dark of [false,true]){
    await mode(dark)
    const expected=['','unknown','device','krnl'].includes(stored)?(dark?'Monochrome':'Paper'):stored
    assert.equal(await p.evaluate(()=>document.body.dataset.theme||'Classic'),expected)
    assert.equal(await p.evaluate(()=>Phone.theme()),stored)
   }
  }
  await p.evaluate(()=>{localStorage.mode='krnl';localStorage.shared='Sakura'})
  await p.reload();await theme('Sakura')
  await mode(false);await theme('Sakura')
  await p.click('#themeOpen');await p.click('#deviceTheme')
  await p.reload();await theme('Paper')
  await mode(true);await theme('Monochrome')
  assert.equal(await p.evaluate(()=>Phone.theme()),'device')
  const fs=require('node:fs')
  for(const [dir,preset] of [['values','Paper'],['values-night','Monochrome']]){
   const xml=fs.readFileSync('res/'+dir+'/widget.xml','utf8')
   const colors=await p.evaluate(name=>{
    chooseTheme(name)
    const css=getComputedStyle(document.body)
    return ['bg','fg','accent','secondary'].map(k=>[k,css.getPropertyValue('--'+k).trim()])
   },preset)
   for(const [key,value] of colors)assert.ok(xml.includes('name="widget_'+key+'">'+value+'</color>'))
  }
  assert.deepEqual(errors,[])
  console.log('ODMT device defaults, trip fields, manual override, restart and system reset passed')
 }finally{await browser.close()}
})()
