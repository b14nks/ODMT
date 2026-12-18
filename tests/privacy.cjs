const assert=require('node:assert/strict')
const {chromium}=require('playwright-core')
const {pbkdf2Sync,createDecipheriv}=require('node:crypto')
const {pathToFileURL}=require('node:url')
const trip={id:'demo',date:'2026-12-16',client:'Example studio',origin:'Office',dest:'Example site',purpose:'Consultation',round:false,mode:'manual',distance:'11.25',start:'',finish:''}
const secret='A test passphrase 🔑'
;(async()=>{
 const browser=await chromium.launch({channel:'chrome'})
 try{
  const p=await browser.newPage({viewport:{width:320,height:580},isMobile:true,hasTouch:true})
  const errors=[]
  p.on('pageerror',e=>errors.push(String(e)))
  p.setDefaultTimeout(6000)
  await p.addInitScript(()=>{
   window.Phone={
    theme:()=>'Frutiger Aero',read:()=>localStorage.log||null,
    write:v=>{localStorage.log=v;return true},save:(name,v)=>window.backupFile={name,v},
    privateRecents:()=>localStorage.hide==='true',recentsOnly:()=>!localStorage.legacy,
    setPrivateRecents:v=>{localStorage.hide=v;return true}
   }
  })
  await p.goto(pathToFileURL(process.cwd()+'/index.html').href)
  const tap=s=>p.click('#'+s)
  const back=()=>p.evaluate(()=>dismissMenu())
  const log=()=>p.evaluate(()=>JSON.parse(Phone.read()||'[]'))
  const upload=(text,name='sample.odmt')=>p.setInputFiles('#file',{name,mimeType:'application/octet-stream',buffer:Buffer.from(text)})
  const enter=async(pass,repeat)=>{
   await p.fill('#pass',pass)
   if(repeat!=null)await p.fill('#repeatPass',repeat)
   await tap('unlock')
  }
  const hidden=()=>p.waitForSelector('#vault',{state:'hidden'})
  const fail=()=>p.waitForFunction(()=>!$('unlock').disabled&&!$('vaultStatus').hidden)
  await tap('settingsOpen');await tap('backup')
  assert.equal(await p.getAttribute('#privateRecents','aria-checked'),'false')
  await tap('privateRecents')
  await p.evaluate(()=>localStorage.legacy='1')
  await p.reload();await tap('settingsOpen');await tap('backup')
  assert.equal(await p.getAttribute('#privateRecents','aria-checked'),'true')
  assert.match(await p.innerText('#privacyNote'),/blocks screenshots/)
  await tap('privateRecents')
  await upload(JSON.stringify([trip]),'legacy.json')
  await tap('messageOK');await tap('settingsOpen');await tap('backup')
  assert.deepEqual(await log(),[trip])
  await tap('save')
  await enter('short','short');await fail()
  await enter(secret,'different');await fail()
  await enter(secret,secret);await hidden()
  const file=await p.evaluate(()=>backupFile)
  assert.match(file.name,/\.odmt$/)
  assert.match(file.v,/^ODMT1:/)
  assert(!file.v.includes(trip.client))
  assert.equal(await p.inputValue('#pass'),'')
  assert(!await p.evaluate(x=>JSON.stringify(localStorage).includes(x),secret))
  // Decode outside Web Crypto to verify the portable v1 file format.
  const b=Buffer.from(file.v.slice(6),'base64')
  const key=pbkdf2Sync(secret,b.subarray(0,16),600000,32,'sha256')
  const cipher=createDecipheriv('aes-256-gcm',key,b.subarray(16,28))
  cipher.setAAD(Buffer.concat([Buffer.from('ODMT1:'),b.subarray(0,28)]))
  cipher.setAuthTag(b.subarray(-16))
  assert.deepEqual(JSON.parse(Buffer.concat([cipher.update(b.subarray(28,-16)),cipher.final()])),[trip])
  await tap('save');await enter(secret,secret);await hidden()
  assert.notEqual(await p.evaluate(()=>backupFile.v),file.v)
  await p.evaluate(()=>localStorage.removeItem('log'))
  await p.reload();await tap('settingsOpen');await tap('backup')
  await upload(file.v);await enter('wrong password');await fail()
  assert.deepEqual(await log(),[])
  await back();await hidden()
  b[30]^=1
  await upload('ODMT1:'+b.toString('base64'));await enter(secret);await fail()
  assert.deepEqual(await log(),[])
  await back();await hidden()
  await upload(file.v);await enter(secret);await tap('messageCancel')
  assert.deepEqual(await log(),[])
  await upload(file.v);await enter(secret);await tap('messageOK');await p.waitForSelector('#back',{state:'hidden'})
  assert.deepEqual(await log(),[trip])
  await tap('settingsOpen');await tap('backup');await upload(file.v);await enter(secret)
  await p.waitForSelector('#messageBox[open]')
  assert.match(await p.innerText('#messageText'),/No new trips/)
  await tap('messageOK')
  await tap('save')
  for(const [width,height] of [[320,580],[568,320]]){
   await p.setViewportSize({width,height})
   await p.evaluate(()=>{
    for(const name of ['Classic',...themeNames]){
     chooseTheme(name)
     for(const d of [$('back'),$('vault')])if(d.scrollWidth>d.clientWidth+1)throw Error(name+' overflow '+d.id)
    }
   })
  }
  await back();await hidden()
  assert.deepEqual(errors,[])
  console.log('Backup encryption, independent decryption, password checks, tampering, legacy merge, privacy switch and 21 themes passed')
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
