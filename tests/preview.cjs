const {chromium}=require('playwright-core')
const fs=require('fs')
;(async()=>{
const browser=await chromium.launch({executablePath:['C:/Program Files/Google/Chrome/Application/chrome.exe','C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'].find(p=>fs.existsSync(p)),headless:true})
try{
const p=await browser.newPage({viewport:{width:375,height:812}})
p.on('pageerror',e=>console.log(e.message))
await p.addInitScript(()=>window.Phone={read:()=>null,theme:()=>localStorage.getItem('test'),setTheme:t=>localStorage.setItem('test',t)})
await p.goto(require('url').pathToFileURL(process.cwd()+'/index.html').href)
await p.evaluate(()=>gpsState("idle","",0,""))
const count=await p.locator('#choices button').count()
for(let i=0;i<count;i++){
 await p.click('#themeOpen',{timeout:2000})
 await p.locator('#choices button').nth(i).click({timeout:2000})
 const status=await p.evaluate(()=>[document.body.dataset.theme||'Classic',document.body.scrollWidth,document.querySelector('[aria-pressed=true]').textContent])
 if(status[1]>375||status[0]!==status[2])throw Error(status)
 if(i===2){await p.waitForTimeout(300);await p.screenshot({path:'ODMT-screen.png'})}
}
await p.reload()
console.log(count+' themes, persisted '+await p.locator('[aria-pressed=true]').textContent())
await p.setViewportSize({width:900,height:376})
const svg=fs.readFileSync('ODMT.svg','utf8')
await p.setContent('<style>body{margin:0;display:flex;align-items:center;justify-content:space-evenly;height:100vh;background:#e8e8e2;font:600 16px monospace;letter-spacing:2px;color:#303739}div{text-align:center}svg{width:232px;display:block;margin-bottom:22px}.round svg{border-radius:50%}.mono path{fill:#d3ffd9}.mono rect{fill:#12392f}</style><div>'+svg+'ODMT</div><div class="round">'+svg+'ANDROID</div><div class="round mono">'+svg+'THEMED</div>')
await p.screenshot({path:'ODMT-icon.png'})
}finally{await browser.close()}
})()
