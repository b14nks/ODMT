const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const {pathToFileURL}=require('node:url')
const {resolve}=require('node:path')

;(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true})
 try{
  const page=await browser.newPage({viewport:{width:390,height:844}})
  const errors=[]
  page.on('pageerror',e=>errors.push(String(e)))
  page.on('request',r=>{if(/^https?:/.test(r.url()))errors.push(r.url())})
  await page.goto(pathToFileURL(resolve('index.html')).href)
  const select=async name=>{
   await page.click('#themeOpen')
   await page.click('#choices [data-theme="'+name+'"]')
  }
  for(const motion of ['reduce','no-preference']){
   await page.emulateMedia({reducedMotion:motion})
   for(const hour of [10,21]){
    await page.clock.setFixedTime(new Date(2026,11,16,hour,24))
    await select('Frutiger Aero')
    assert.equal(await page.getAttribute('#aeroSky','data-sky'),hour===10?'sun':'moon')
    await page.waitForTimeout(320)
    const checks=await page.evaluate(()=>{
     const c=document.querySelector('#aeroSky'),ctx=c.getContext('2d')
     const snapshot=()=>c.toDataURL()
     const start=snapshot()
     const original=ctx.fillRect
     let blocks=0
     ctx.fillRect=function(x,y,w,h){
      // Exclude full sky, subpixel moon scanlines and lake highlights.
      if(y<33&&w<240&&h>=1)blocks++
      original.call(this,x,y,w,h)
     }
     try{
      ctx.fillStyle='magenta'
      ctx.fillRect(0,0,240,60)
      paintAero()
      const clean=start===snapshot()
      const d=new Date(),minutes=d.getHours()*60+d.getMinutes()
      const turns=(+d-Date.UTC(2000,0,6,18,14))/(29.530588853*86400000)
      const frame=i=>drawAero(ctx,c.dataset.sky==='moon',((minutes+360)%720)/720,turns-Math.floor(turns),i)
      for(let i=0;i<=14;i++)frame(i)
      const middle=snapshot()
      frame(14)
      const repeat=middle===snapshot()
      for(let i=15;i<30;i++)frame(i)
      const settled=start===snapshot()
      frame(14)
      paintAero()
      return {blocks,clean,repeat,settled,moved:middle!==start,offline:start===snapshot()}
     }finally{ctx.fillRect=original}
    })
    assert.deepEqual(checks,{blocks:0,clean:true,repeat:true,settled:true,moved:true,offline:true})
   }
  }
  for(const name of ['Classic','EVA-UI','Paper']){
   await select(name)
   assert.equal(await page.isVisible('#aeroSky'),false)
   assert.equal(await page.isVisible('.scene'),true)
  }
  assert.deepEqual(errors,[])
  console.log('Offline Aero day/night, both motion preferences, cloud layers, drift and clean redraws passed')
 }finally{await browser.close()}
})()
