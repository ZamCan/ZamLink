// Launch two real HTTP shells with independent sessions. Pass CHROMIUM for a system browser.
const {chromium}=require('playwright'),cp=require('node:child_process'),assert=require('node:assert/strict');
const task=cp.spawn('java',['-cp','build/tests','org.zamcan.zamlink.Endpoints'],{stdio:['pipe','pipe','inherit']});
async function main(){
 let urls='';
 for await(const chunk of task.stdout){urls+=chunk;if(urls.trim().split('\n').length===2)break;}
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM,headless:true,args:['--disable-dev-shm-usage']});
 const errors=[];
 try{
  const pages=[];
  for(const [i,url] of urls.trim().split('\n').entries()){
   let p=await browser.newPage({viewport:i?{width:390,height:844}:{width:1366,height:850},hasTouch:!!i});
   pages.push(p);p.setDefaultTimeout(12500);
   p.on('pageerror',e=>errors.push(e.message));p.on('console',m=>{if(m.type()==='error')console.log('error',m.text().slice(0,180));});
   await p.goto(url.trim());await p.locator('.hero').waitFor();
   await p.locator('.brand:visible img').first().evaluate(el=>el.decode());await p.screenshot({path:'build/home'+i+'.png'});
  }
  const [a,b]=pages;
  const action=(p,x)=>p.locator('[data-a="'+x+'"]:visible').first().click();
  const fits=async p=>assert(await p.evaluate(()=>document.body.scrollWidth<=innerWidth+1));
  for(const name of ['pad','keys','game','screen','files','media','settings']){
   await action(b,'nav:home');if(name==='settings')await action(b,'nav:more');
   await action(b,'nav:'+name);await fits(b);
   if(name==='game'){
    await b.screenshot({path:'build/game.png'});
    await b.setViewportSize({width:780,height:360});await fits(b);
    await b.screenshot({path:'build/drive.png'});
    for(const key of ['Flight','Classic','Action','Custom','Racing'])await action(b,'profile:'+key);
    await b.setViewportSize({width:390,height:844});
   }
  }
  await action(b,'nav:home');await action(a,'host');await action(b,'nav:scan');
  await a.waitForFunction(()=>document.querySelector('.paircode')&&!document.querySelector('.paircode').textContent.includes('Starting'));
  await b.fill('#address' ,'127.0.0.1');await action(b,'connect');
  await b.locator('[data-a=accept]').waitFor();
  assert.equal(await b.locator('.paircode').textContent(),await a.locator('.paircode').textContent());
  await action(b,'accept');await action(a,'accept');
  await a.locator('[data-a=switch]').waitFor();await b.locator('.tile').first().waitFor();
  await action(b,'nav:screen');await action(b,'view');await action(a,'allow');
  await b.waitForFunction(()=>document.querySelector('#screen')?.naturalWidth>0);
  await action(b,'hide');await b.locator('[data-a=view]').waitFor();
  await action(b,'nav:home');await action(b,'nav:files');await action(a,'nav:files');
  await b.fill('#draft','Karibu <ZamLink>');await action(b,'note');
  assert.equal(await a.locator('.received').innerText(),'Karibu <ZamLink>');
  await a.setInputFiles('#pick',{name:'demo.txt',mimeType:'text/plain',buffer:Buffer.from('proof')});
  await action(a,'sendFile');await b.locator('[data-a=save]').waitFor();
  await action(b,'discard');await action(a,'nav:home');await action(a,'switch');await action(b,'allow');
  await b.locator('[data-a=switch]').waitFor();
  await action(b,'end');await a.locator('.hero').waitFor();
  assert.deepEqual(errors,[]);console.log('UI passed: navigation, responsive sizes, pair, screen, text, file, reverse, end');
 }catch(e){for(const p of browser.contexts().flatMap(c=>c.pages()))console.log((await p.locator('body').innerText()).slice(-600));throw e;}finally{console.log('Page errors',errors);await browser.close();}
}
main().catch(e=>{console.error(e);process.exitCode=1;}).finally(()=>task.stdin.end());
