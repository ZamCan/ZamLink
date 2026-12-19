// Deterministic Android bridge double for screen rotation and sensor input tests.
const { chromium }=require('playwright');
const assert=require('node:assert/strict');
const {pathToFileURL}=require('node:url');
const {resolve}=require('node:path');
(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM,headless:true});
 try{
  const p=await browser.newPage({viewport:{width:360,height:740},hasTouch:true});
  const errors=[];
  p.on('pageerror',e=>errors.push(e.message));
  await p.addInitScript(()=>{
    const state={os:'android',name:'Android',local:'keyboard',phase:'idle',version:0,epoch:0,peer:'',note:'',pending:'',message:'',ip:'',devices:[],quality:1};
    window.testState=state;window.events=[];
    window.ZamNative={call(op,arg){
      if(op==='state')return JSON.stringify(state);
      if(op==='input')window.events.push(arg);
      if(op==='motion')return 'ok';
      if(op==='btList')return 'permission';
      return '';
    }};
  });
  await p.goto(pathToFileURL(resolve('ui/index.html')).href);
  const click=k=>p.locator('[data-a="'+k+'"]:visible').first().click({timeout:4500});
  await p.locator('.hero').waitFor();
  await p.locator('.brand:visible img').first().evaluate(el=>el.decode());
  await p.screenshot({path:'build/android-layout.png'});
  await click('nav:bt');await p.locator('[data-a=btPair]').waitFor();
  await p.evaluate(()=>Object.assign(window.testState,{phase:'live',version:1,epoch:1,control:true,peer:'Laptop',mode:'desktop',kind:'windows'}));
  await p.locator('.tile').first().waitFor();
  await click('nav:game');await p.setViewportSize({width:740,height:360});
  await click('motion');
  await p.evaluate(()=>{window.tilt(2,13);window.tilt(2.5,14);});
  assert.equal(await p.evaluate(()=>events.some(s=>s.startsWith('down '))),false);
  await p.evaluate(()=>{window.tilt(-35,14);window.tilt(42,13);});
  let seq=await p.evaluate(()=>events.filter(s=>s.startsWith('down ')||s.startsWith('up ')));
  assert.deepEqual(seq,['down A','up A','down D']);
  await p.screenshot({path:'build/tilt.png'});
  await p.waitForTimeout(900);
  assert.equal(await p.evaluate(()=>events.at(-1)),'reset');
  await click('zero');
  await p.evaluate(()=>{window.tilt(27,12);window.tilt(28,15);});
  assert.equal(await p.evaluate(()=>events.at(-1)),'reset');
  await p.locator('summary').click();
  await p.locator('[data-toggle=throttle]').check();
  await p.evaluate(()=>{window.tilt(0,0);window.tilt(0,-40);window.tilt(0,42);});
  assert(await p.evaluate(()=>events.includes('down W')&&events.includes('up W')&&events.includes('down S')));
  await p.locator('summary').click();await p.evaluate(()=>window.scrollTo(0,0));
  await click('profile:Flight');await click('motion');
  await p.evaluate(()=>{window.tilt(0,0);window.tilt(30,-35);});
  assert(await p.evaluate(()=>events.includes('down UP')&&events.includes('down RIGHT')));
  await click('profile:Classic');await p.evaluate(()=>{events.length=0;});
  await p.locator('button[data-hold="UP"]').first().tap();
  assert(await p.evaluate(()=>events.includes('down UP')&&events.includes('up UP')));
  assert.deepEqual(errors,[]);
  console.log('Motion UI passed: calibration, dead zone, left/right, stale sensor, flight and virtual pad');
 }finally{await browser.close();}
})().catch(err=>{console.error(err);process.exitCode=1;});
