'use strict';
const $=q=>document.querySelector(q), $$=q=>Array.from(document.querySelectorAll(q));
const native=window.ZamNative, store=window.localStorage;
const token=native?'':location.hash.slice(1)||sessionStorage.getItem('zl');
if(!native&&token){sessionStorage.setItem('zl',token);history.replaceState(null,'','/');}
const esc=x=>String(x==null?'':x).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const paths={
 home:'M3 10 12 3l9 7v10H3z M9 20v-7h6v7',
 scan:'M9 3H5a2 2 0 0 0-2 2v4m12-6h4a2 2 0 0 1 2 2v4M3 15v4a2 2 0 0 0 2 2h4m6 0h4a2 2 0 0 0 2-2v-4M3 12h18',
 pad:'M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M3 15h18m-9 0v6M9 9h.1m3 0h.1m3 0h.1',
 keys:'M4 5h16q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V7q0-2 2-2z M6 9h.1m3.9 0h.1m3.9 0h.1m3.9 0h.1M6 12h.1m3.9 0h.1m3.9 0h.1m3.9 0h.1M9 15h6',
 game:'M7 6h10c3 0 4 5 5 10q0 5-4 2l-3-3H9l-3 3q-4 3-4-2C3 11 4 6 7 6z M6 11h4M8 9v4m7-1h.1m2.9-2h.1',
 screen:'M4 4h16q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V6q0-2 2-2z M8 21h8m-4-3v3 M7 13l5-5m-4 0h4v4',
 files:'M3 7a2 2 0 0 1 2-2h5l2 2h7a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z M8 14h8m-3-3 3 3-3 3',
 media:'M10 6v11M10 6l10-3v12M10 10l10-3M10 17a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0M20 15a3 3 0 1 1-6 0 3 3 0 0 1 6 0',
 settings:'M4 6h5m4 0h7M4 18h9m4 0h3M4 12h2m4 0h10M9 4v4h4V4zM6 10v4h4v-4zM13 16v4h4v-4z',
 more:'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',
 phone:'M8 2h8q2 0 2 2v16q0 2-2 2H8q-2 0-2-2V4q0-2 2-2zM11 18h2',
 end:'M6 6l12 12M6 18 18 6',
 go:'M5 12h14m-6-6 6 6-6 6',
 north:'M5 19 19 5M6 5h13v13',
 swap:'M4 8h16l-5-5M20 16H4l5 5',
 receive:'M12 3v12l-5-5m5 5 5-5M4 14v5q0 2 2 2h12q2 0 2-2v-5',
 lock:'M12 2l9 4v6q-2 8-9 10Q5 20 3 12V6zM8 12l3 3 5-6',
 wifi:'M2 7c6-5 14-5 20 0M5 11q7-6 14 0M8.5 15q3.5-3 7 0M12 19h.1',
 bt:'M6 6l12 12-6 4V2l6 4L6 18',
 refresh:'M20 5v6h-6M4 19v-6h6M20 11A8 8 0 0 0 5 8m-1 5a8 8 0 0 0 15 3',
 air:'M3 8a14 14 0 0 1 18 0M6 12q6-5 12 0M9 16q3-2 6 0M12 20h.1',
 sun:'M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1'
};
function icon(name,cls=''){return `<svg class="icon ${cls}" aria-hidden="true" viewBox="0 0 24 24"><path d="${paths[name]||paths.home}"/></svg>`;}
const btn=(a,t,cls='',i='')=>`<button type="button" data-a="${esc(a)}" class="${cls}">${i?icon(i):''}${t}</button>`;
const hint=t=>`<div class="row hint">${icon('lock')}<small>${t}</small></div>`;
const art=`<svg viewBox="0 0 440 308" class="art" aria-hidden="true">
<defs>
<radialGradient id="b"><stop stop-color="#6ad7d3" stop-opacity=".23"/><stop offset="1" stop-color="#418dff" stop-opacity="0"/></radialGradient>
<linearGradient id="monitor" x1="0" y1="1" x2="1" y2="0"><stop stop-color="#324d89"/><stop offset=".6" stop-color="#21375c"/><stop offset="1" stop-color="#28807e"/></linearGradient>
<linearGradient id="glass" x1="0" y1="0" x2=".9" y2="1"><stop stop-color="#6ca2ff"/><stop offset="1" stop-color="#a6ffd2"/></linearGradient>
</defs>
<circle cx="226" cy="148" r="202" fill="url(#b)"/>
<g stroke="#84d6ee" fill="none" stroke-opacity=".19"><circle cx="226" cy="150" r="114"/><circle cx="226" cy="150" r="145"/><circle cx="226" cy="150" r="181"/><circle cx="226" cy="150" r="206" stroke-dasharray="3 9"/></g>
<g fill="#a5f4ca"><circle cx="123" cy="48" r="4"/><circle cx="364" cy="194" r="4"/><circle cx="93" cy="199" r="2"/></g>
<g transform="translate(128,80) skewY(-8)"><rect x="5" y="5" width="190" height="132" rx="14" fill="#0b192f"/>
<rect width="190" height="132" rx="14" fill="#101e31" stroke="url(#glass)" stroke-width="2.6"/>
<rect x="8" y="9" width="174" height="113" rx="7" fill="url(#monitor)"/>
<path d="M2 133h190l37 26q5 4-4 6H37L-4 137q-2-3 6-4" fill="#314865" stroke="#80abe2" stroke-width="1.6"/>
<path d="M22 137h160l19 12H42Z" fill="#162940"/><path d="M94 152h41l8 5h-40" fill="#6485ad"/>
<g transform="translate(95,68)" fill="none" stroke="#b6fadb" stroke-width="4.5" stroke-linecap="round"><path d="M-27-5Q0-31 27-5M-17 5Q0-11 17 5M-7 15Q0 8 7 15M0 24h.1"/></g></g>
<g transform="translate(74 120) rotate(9)"><rect x="4" y="4" width="78" height="140" rx="16" fill="#0a1727"/><rect width="78" height="140" rx="16" fill="#132738" stroke="#aceecf" stroke-width="2.6"/>
<rect x="6" y="7" width="66" height="126" rx="12" fill="url(#glass)"/><rect x="28" y="10" width="22" height="5" rx="3" fill="#122234"/>
<path d="M16 52h45L36 79H23l15-16H16zM62 90H17L42 63h13L40 79h22z" fill="#173349"/><path d="M30 126h18" stroke="#142738" stroke-width="3" stroke-linecap="round"/></g></svg>`;
const tools=[
 ['pad','Touchpad','Move, scroll and drag'],['keys','Keyboard','Type and use shortcuts'],['game','Game Studio','Steer, fly and play'],
 ['screen','Screen','View a live display'],['files','Exchange','Share files and text'],['media','Remote','Media and slides']
];
const labels=Object.fromEntries([...tools,['home','Connect'],['more','More'],['settings','Settings'],['scan','Find devices'],['bt','Bluetooth']]);
const profiles=['Racing','Classic','Flight','Action','Custom'];
const live=()=>s&&s.phase==='live';
const sending=()=>live()&&s.control&&!s.pending;
const asMobile=()=>s.os==='android';
let s=null,page='home',signature='',toastId,timer,lastSerial=-1,frame=-1,bt='',padAir=false,profile='Racing',activeMotion=false;
let chain=Promise.resolve(),failures=0;
async function api(op,arg=''){
 if(native)return native.call(op,String(arg));
 const r=await fetch('/api/'+op,{method:'POST',headers:{'X-ZamLink':token},body:String(arg),cache:'no-store'});
 if(!r.ok)throw Error('Local session expired');
 return r.text();
}
function call(op,arg=''){
 const snapshot=s;
 chain=chain.then(()=>{
  if(op==='input'&&(!sending()||snapshot.version!==s.version||snapshot.epoch!==s.epoch))return '';
  return api(op,arg);
 }).catch(()=>{toast('Connection interrupted.');return '';});return chain;
}
function toast(msg){clearTimeout(toastId);$('#toast').textContent=msg;toastId=setTimeout(()=>{$('#toast').textContent='';},3600);}
function nav(key,text){return btn('nav:'+key,text||labels[key],page===key?'active':'',key);}
function tabs(arr,value,name){return `<div class="tabs">${arr.map(x=>btn(name+':'+x,x,x===value?'active':'')).join('')}</div>`;}
const brand=`<div class="brand"><img src="mark.svg" width="40" alt="">ZamLink</div>`;
function heading(title,right=''){return `<div class="pageTitle"><h1>${title}</h1>${right||(!live()&&['game','pad','keys','media'].includes(page)?btn('nav:home','Practice · Connect','chip','wifi'):'')}</div>`;}
function tiles(){
 return `<div class="tiles">${tools.map(([k,title,desc],i)=>`<button class="tile" data-a="nav:${k}"><span class="symbol s${i}">${icon(k)}</span>${icon('north')}<strong>${title}</strong><small>${desc}</small></button>`).join('')}</div>`;
}
function shell(){
 let navs=tools.map(x=>nav(x[0])).join('');
 let connected=live(),name=esc(s.name);
 let status=connected?`<div class="status"><span class="mint"><i class="dot"></i>${s.control?'Controller':'Receiver'}</span>${btn('end','End','danger','end')}</div>`:
 `<div class="status muted"><span><i class="dot mint"></i>Local only</span>${btn('theme','<span hidden>Theme</span>','plain','sun').replace('<button ','<button aria-label="Switch theme" ')}</div>`;
 let mobile=['home','pad','keys','game','more'].map((k,i)=>nav(k,['Connect','Pad','Keys','Games','More'][i])).join('');
 return `<aside class="rail">${brand}${nav('home')}${!connected?nav('scan'):''}<div class="eyebrow">Controls</div>${navs}
 <div class="bottom">${nav('settings')}<div class="corp">ZAMCAN NEXUS</div></div></aside>
 <div class="workspace"><header>${brand}<div class="desktop row">${icon(asMobile()?'phone':'screen')}${name}${connected?' &nbsp; / &nbsp; '+esc(s.peer):''}</div>${status}</header><main>${content()}</main></div><nav class="mobile">${mobile}</nav>`;
}
function home(){
 if(live()){
  const who=esc(s.peer);
  return `<section class="card stack"><div class="spread"><div class="row"><div class="symbol">${icon(s.hid?'bt':s.kind==='android'?'phone':'screen')}</div><div><small>${s.hid?'Bluetooth HID':'Local network · TLS'}</small><h2>${who}</h2></div></div><i class="dot mint"></i></div>
  <p>${s.control?'You control '+who+'.':who+' has control of this device.'} ${s.control?(s.mode==='keyboard'?'Text goes to the active ZamLink keyboard.':s.mode==='view'?'Input unavailable on this device.':''):permission(s.local)}</p>
  <div class="row wrap">${!s.control?btn('switch','Request control','primary','swap'):btn('nav:'+(s.mode==='desktop'?'pad':s.mode==='keyboard'?'keys':'screen'),'Open controls','primary','go')}
  ${s.sharing?btn('hide','Stop sharing','danger','screen'):''}${btn('end','Disconnect','ghost')}</div>
  ${!s.control&&asMobile()?keyboardHelp():''}</section>
  <h2>Controls</h2>${tiles()}`;
 }
 return `<section class="hero">${art}<div class="stack"><div class="eyebrow">Wireless control</div>
 <h1>Connect a device</h1><p>Use the same Wi-Fi or hotspot. Choose which device takes control.</p>
 <div class="row wrap">${btn('nav:scan','Find devices','primary','scan')}${btn('host','Receive','ghost','receive')}</div></div></section>
 <div class="spread headline"><h2>Controls</h2>${asMobile()?btn('nav:bt','Bluetooth','plain blue','bt'):btn('nav:settings','Settings','plain','settings')}</div>
 ${tiles()}${s.info?hint(esc(s.info)):''}`;
}
function permission(mode){
 return mode==='desktop'?'The other device can use the keyboard and mouse across your desktop.':mode==='keyboard'?'The other device can type when you select the ZamLink keyboard.':'Input is unavailable. You can still exchange files and text.';
}
function keyboardHelp(){return `<div class="stack gap"><small>Enable ZamLink in Android’s keyboard settings. Switch to it from the app where you want to type. Switch back to stop receiving.</small><div class="row wrap">${btn('keyboardSettings','Keyboard settings','ghost') }${btn('keyboardPick','Choose keyboard','ghost')}</div></div>`;}
function scan(){
 return `${heading('Find devices',asMobile()?btn('nav:bt','Bluetooth','ghost','bt'):'')}<div class="split">
 <section class="card stack discovery-deck"><div class="spread"><h3>Nearby</h3>${btn('scan',s.scanning?'Looking…':'Refresh','plain blue','refresh')}</div>
 ${s.devices.map(([a,n])=>`<button class="device" data-a="join:${esc(a)}">${icon('screen')}<span>${esc(n)}<small>${esc(a)}</small></span>${icon('go')}</button>`).join('')||`<div class="stack center gap"><div class="radar">${icon('wifi','big')}</div><p>${s.scanning?'Searching this network…':'No receivers found'}</p><small>Open ZamLink and choose Receive on the other device.</small></div>`}</section>
 <section class="card stack"><h3>Connect by address</h3><small>Enter the address on the receiving screen. Both devices must be on the same local network.</small><input id="address" aria-label="Receiver address" placeholder="192.168.1.24" autocomplete="off" autocapitalize="none" spellcheck="false">${btn('connect','Connect','primary','go')}
 ${hint('Compare the code on both screens before approving.')}</section></div>
 <div class="row wrap">${btn('nav:home','Back','ghost') }${btn('host','Receive instead','plain','receive')}</div>`;
}
function bluetooth(){
 let devices=[];try{devices=JSON.parse(bt);}catch{}
 const messages={permission:'Allow Nearby devices to list paired hosts.',disabled:'Turn on Bluetooth to continue.',missing:'This device has no Bluetooth adapter.'};
 return `${heading('Bluetooth')}<div class="card stack">
 <div class="spread"><h3>Paired devices</h3>${btn('btList','Refresh','plain','refresh')}</div>
 ${devices.map(([a,n])=>btn('bt:'+a,`<span>${esc(n)}<small>${esc(a)}</small></span>${icon('go')}`,'device','bt')).join('')||
 `<p>${messages[bt]||'Pair your phone with a computer or tablet first, then refresh.'}</p>`}
 <div class="row wrap">${bt==='missing'?'':btn('btPair',bt==='permission'?'Allow Bluetooth':bt==='disabled'?'Turn on Bluetooth':'Make phone discoverable','primary','bt') }${btn('nav:home','Back','ghost')}</div>
 ${hint('Keyboard and mouse only. The host must accept Bluetooth HID. Keep ZamLink on screen. Use Wi-Fi for sharing or changing roles.')}</div>`;
}
function pairing(){
 const isHost=s.phase==='hosting',verify=s.phase==='verify',wait=s.phase==='waiting',ready=!s.host||s.confirmed;
 let title=isHost?(s.port?'Ready to receive':'Starting receiver…'):verify?'Compare codes':wait?'Waiting for approval':'Connecting…';
 let desc=isHost?'Choose Find devices on the other device. You can also enter this address there.':verify?'Confirm only if both devices show exactly the same code.':wait?'Confirm the matching code on the receiver.':'Keep both devices nearby.';
 return `<section class="card stack pair"><div class="radar">${icon(isHost?'wifi':s.hid?'bt':'lock','big')}</div>
 <div class="stack gap"><small>${esc(s.peer||s.name)}</small><h1>${title}</h1><p>${desc}</p></div>
 ${isHost?`<div class="paircode">${s.port?(esc(s.ip)||'No LAN address'):'Starting…'}</div>`:''}
 ${(verify||wait)?`<div class="paircode">${esc(s.code)}</div>`:''}
 ${verify&&s.host?`<small>${permission(s.local)} Only allow a trusted person. Screen sharing requires a separate approval.</small>`:''}
 ${verify?(ready?btn('accept',s.host?'Allow connection':'Codes match','primary','lock'):'<p>Waiting for the controller to confirm…</p>'):''}
 <div class="spread">${btn('end','Cancel','ghost')}<small>Expires in <span id="seconds">${s.seconds}</span>s</small></div></section>`;
}
function gate(){
 if(!live()||page==='home'||page==='files'||page==='settings'||page==='more')return '';
 if(!s.control)return `${heading(labels[page])}<div class="card stack"><h2>You’re receiving</h2><p>Request control from ${esc(s.peer)} to use this tool.</p>
 <div class="row wrap">${btn('switch','Request control','primary','swap') }${s.sharing?btn('hide','Stop sharing','danger'):''}${btn('nav:home','Session','ghost')}</div></div>`;
 if(!['screen','files'].includes(page)&&s.mode!=='desktop' && !(page==='keys'&&s.mode==='keyboard'))
 return `${heading(labels[page])}<div class="card stack"><h2>Unavailable on this receiver</h2><p>${s.mode==='keyboard'?'Android can receive text through the ZamLink keyboard. To use a pointer, pair an Android controller with a compatible Bluetooth HID host.':'This receiver has no desktop input adapter.'}</p>${btn('nav:home','Session','ghost')}</div>`;
 return '';
}
function prompt(){
 if(!s.pending){$('#overlay').innerHTML='';return;}
 const offer=s.pending==='offer',view=s.pending==='viewOffer',sent=!offer&&!view;
 $('#overlay').innerHTML=`<section role="dialog" aria-modal="true" class="card stack"><div class="symbol">${icon(offer?'swap':'screen')}</div>
 <h2>${offer?'Switch control?':view?'Share your screen?':'Waiting for approval'}</h2>
 <p>${sent?'Waiting for '+esc(s.peer)+' to decide.':offer?esc(s.peer)+' wants to take control. '+permission(s.local):esc(s.peer)+' wants to see your screen. Close private content first.'}</p>
 <small>Input paused · <span id="seconds">${s.seconds}</span>s remaining</small>
 ${sent?btn('end','Disconnect','danger'):`<div class="row wrap">${btn('deny','Decline','ghost grow') }${btn('allow',offer?'Allow & switch':'Share screen','primary grow')}</div>`}</section>`;
}
function slider(key,label,min,max,initial){
 const n=Number(store.getItem(key)||initial);
 return `<label class="knob"><span>${label}</span><input data-range="${key}" type="range" min="${min}" max="${max}" value="${n}"><output>${n}</output></label>`;
}
function settings(){
 return `${heading('Settings')}<div class="split"><div class="card stack">
 <h3>Preferences</h3><div class="spread"><span>Appearance</span>${btn('theme',({light:'Titanium',amoled:'AMOLED',dark:'Sapphire'})[store.theme]||'Sapphire','ghost','sun')}</div>
 ${slider('speed','Pointer',25,300,100)}
 ${asMobile()?`<label class="spread">Haptics<input type="checkbox" data-toggle="vibrate" ${store.vibrate==='no'?'':'checked'}></label>`:''}
 <label>Screen quality</label>${tabs(['Low','Balanced','High'],['Low','Balanced','High'][s.quality],'quality')}
 <small>Lower quality reduces wireless traffic. Changes apply to the screen you receive.</small>
 </div><div class="card stack"><h3>${esc(s.name)}</h3><small>Local address · ${esc(s.ip)||'Unavailable'}</small>
 ${asMobile()?keyboardHelp():''}
 ${hint('No cloud account. Pairing expires in two minutes. Each connection requires fresh approval. Only send control to devices you trust.')}
 <small>ZamLink · 0.1.0 beta 1<br>ZamCan Nexus</small>${btn('quit','Quit ZamLink','danger')}</div></div>`;
}
function exchange(){
 if(!live()||s.hid)return needWifi('Exchange');
 return `${heading('Exchange')}<div class="split"><div class="card stack exchange-deck"><div class="symbol s4">${icon('keys')}</div><h3>Share text</h3>
 <textarea id="draft" maxlength="12000" placeholder="Paste text or a link here" aria-label="Outgoing text"></textarea>
 ${btn('note','Send text','primary','go')}
 <div id="incoming">${incoming()}</div></div>
 <div class="card stack exchange-deck"><div class="symbol s2">${icon('files')}</div><h3>Send a file</h3>
 <small>One file at a time, up to 8 MiB. Keep both apps open until the recipient saves the file.</small>
 <label class="pick">${icon('files')} Choose file<input id="pick" type="file"></label><div id="chosen"></div>
 <div id="delivery">${delivery()}</div>
 ${hint('Files stay in memory until saved. Only open files from a trusted person.')}</div></div>`;
}
function incoming(){return s.note?`<div class="stack gap"><small>Received from ${esc(s.peer)}</small><div class="received">${esc(s.note)}</div>${btn('copy','Copy text','ghost')}</div>`:'<small>Received text will appear here.</small>';}
function delivery(){return `<div class="stack gap">${s.fileWaiting?'<small>Waiting for the receiver to clear the file.</small>':''}${s.file?`<h3>${esc(s.file)}</h3><small>${s.fileSize.toLocaleString()} bytes</small><div class="row wrap">${btn('save','Save a copy','primary','receive') }${btn('discard','Clear','ghost')}</div>`:''}</div>`;}
function needWifi(title){return `${heading(title)}<section class="card stack center"><div class="symbol">${icon('wifi')}</div><h2>Connect over Wi-Fi</h2><p>This tool needs a local ZamLink session.</p>${btn('nav:home','Connections','primary','go')}</section>`;}
function displayScreen(){
 if(!live()||s.hid)return needWifi('Screen');
 return `${heading('Screen',s.viewing?btn('hide','Stop viewing','danger','end'):'')}
 ${s.viewing?`<img class="track" id="screen" alt="Waiting for the first shared frame"><small>${s.mode==='desktop'?'Tap the image to click. Use Touchpad to drag or scroll.':'View only. The other person can stop sharing at any time.'}</small>`:
 `<section class="card stack center screen-deck"><div class="symbol">${icon('screen')}</div><h2>View ${esc(s.peer)}</h2>
 <p>The receiver must approve before a frame is sent.</p>${btn('view','Request screen','primary','screen')}</section>`}
 ${tabs(['Low','Balanced','High'],['Low','Balanced','High'][s.quality],'quality')}`;
}
const tap=(k,t)=>btn('tap:'+k,t||k);
const hold=(k,t,cls='')=>`<button class="${cls}" data-hold="${k}">${t||k}</button>`;
function touchpad(){
 return `${heading('Touchpad',native?btn('air',padAir?'Stop air mouse':'Air mouse',padAir?'primary':'ghost','air'):'')}
 <div class="pad precision-pad" id="pad" aria-label="Pointer surface"><div class="stack center gap">${icon(padAir?'air':'pad')}
 <strong>${padAir?'Tilt to move':'Slide to move'}</strong><small>Tap to click · Two fingers to scroll</small></div><div class="pin"></div></div>
 <div class="row mouse-deck">${hold('mouse1','Left','grow') }${hold('mouse2','Middle','grow') }${hold('mouse3','Right','grow')}</div>
 <div class="row wrap">${btn('scroll:-3','Scroll ↑','ghost grow') }${btn('scroll:3','Scroll ↓','ghost grow') }${padAir?btn('zero','Recenter','ghost grow'):''}</div>
 ${slider('speed','Pointer',25,300,100)}`;
}
function keyboard(){
 const meta=s.kind==='mac'?'META':'CTRL';
 return `${heading('Keyboard')}<section class="card stack keyboard-deck">
 <textarea id="type" rows="2" maxlength="512" placeholder="Type on your device, then send" aria-label="Text to type"></textarea>
 <div class="spread"><small>${s.mode==='keyboard'?'Select ZamLink as the receiving keyboard first.':'US keyboard layout · Use Exchange for multilingual text.'}</small>${btn('type','Type','primary','go')}</div>
 <div class="keys">${tap('SPACE','Space')}${tap('BACKSPACE','⌫') }${tap('ENTER','Enter ↵')}</div>
 <div class="keys">${['LEFT','UP','DOWN','RIGHT'].map((k,i)=>tap(k,'←↑↓→'[i])).join('')}</div></section>
 ${s.mode==='keyboard'?'':`<div class="card stack keyboard-deck"><h3>Shortcuts</h3><div class="keys">${['Copy','Paste','Cut','Undo','Select all','Save'].map((t,i)=>tap(meta+'+'+'CVXZAS'[i],t)).join('')}</div>
 <div class="keys">${['ESC','TAB','HOME','END','DELETE','PGUP','PGDN'].map(k=>tap(k)).join('')}</div>
 <div class="keys">${Array.from({length:12},(_,i)=>tap('F'+(i+1))).join('')}</div>
 <div class="row"><input id="chord" placeholder="CTRL+SHIFT+S" aria-label="Shortcut" maxlength="42">${btn('shortcut','Send','ghost')}</div></div>`}`;
}
function media(){
 return `${heading('Remote')}<div class="split"><section class="card stack"><h2>Playback</h2>
 <small>Focus a media player that accepts keyboard shortcuts.</small>
 <div class="keys">${tap('LEFT','− Seek') }${tap('SPACE','Play / pause') }${tap('RIGHT','Seek +')}</div>
 <div class="keys">${tap('DOWN','Quieter') }${tap('M','Mute') }${tap('UP','Louder') }${tap('F','Full screen')}</div></section>
 <section class="card stack"><h2>Presentation</h2><div class="keys">${tap('F5','Start') }${tap('ESC','End') }${tap('B','Blank')}</div>
 <div class="keys">${tap('PGUP','← Previous') }${tap('PGDN','Next →')}</div><div class="spread"><h2 id="elapsed" class="mono">00:00</h2>${btn('timer','Start timer','ghost')}</div></section></div>
 <small>These controls send keys to the focused app. Shortcuts vary by player.</small>`;
}
const wheel=`<svg viewBox="0 0 220 220" class="wheel" id="wheel" role="img" aria-label="Steering angle">
 <defs><linearGradient id="rim" x1="0" y1="0" x2=".7" y2="1"><stop stop-color="#86a6c9"/><stop offset=".42" stop-color="#334961"/><stop offset="1" stop-color="#64839c"/></linearGradient></defs>
 <circle cx="110" cy="110" r="100" stroke="#6085a8" fill="#0c1422" stroke-opacity=".4"/>
 <circle cx="110" cy="110" r="94" stroke="#88b5cf" stroke-width="5" stroke-dasharray="2 8.19" fill="none"/>
 <path d="M30 61a94 94 0 0 1 160 0" fill="none" stroke="#a8f4d3" stroke-width="5" stroke-dasharray="2 8.19"/>
 <g id="spin"><circle cx="110" cy="110" r="77" stroke="url(#rim)" stroke-width="13" fill="#162336"/>
 <path d="M35 95 79 96Q110 88 141 96L185 95V109L134 128L118 184H102L86 128L35 109Z" fill="url(#rim)"/>
 <circle cx="110" cy="110" r="32" stroke="#6984a6" stroke-width="2" fill="#101e30"/>
 <path d="M97 98H124L107 116H123V123H96L113 105H97Z" fill="#a5f4ca"/>
 <path d="M110 26v14" stroke="#a5f4ca" stroke-width="8"/></g></svg>`;
const allKeys='W A S D Q E R T F G H J K L Z X C V B N M Y U I O P LEFT RIGHT UP DOWN SPACE SHIFT CTRL ENTER 1 2 3 4'.split(' ');
function maps(){
 const fallback=profile==='Classic'?['UP','LEFT','DOWN','RIGHT','Z','X','C','ENTER']:profile==='Flight'?['UP','LEFT','DOWN','RIGHT','W','S','Q','E']:['W','A','S','D','SPACE','SHIFT','Q','E'];
 return fallback.map((v,i)=>{const k=store.getItem(profile+i);return allKeys.includes(k)?k:v;});
}
function studioInstrument(p){
 const common='viewBox="0 0 160 120" class="studio-instrument" aria-hidden="true"';
 if(p==='Flight')return `<svg ${common}><circle cx="80" cy="60" r="47" fill="#101d31" stroke="#83b9ff" stroke-width="2"/><path d="M38 60h84M80 18v14m0 56v14M52 45h16m24 0h16M52 75h16m24 0h16" stroke="#83b9ff" fill="none"/><path d="M46 60h23l11 8 11-8h23" stroke="#f5d49b" stroke-width="3" fill="none"/></svg>`;
 if(p==='Action')return `<svg ${common}><circle cx="80" cy="60" r="43" fill="#17263b" stroke="#b4a4ff"/><circle cx="80" cy="60" r="22" fill="none" stroke="#b4a4ff" stroke-dasharray="3 5"/><path d="M80 9v30m0 42v30M29 60h30m42 0h30" stroke="#d4caff" stroke-width="2"/><circle cx="80" cy="60" r="3" fill="#d4caff"/></svg>`;
 return `<svg ${common}><rect x="29" y="24" width="102" height="72" rx="26" fill="#1e3047" stroke="#8ddcff" stroke-width="2"/><path d="M49 60h26M62 47v26" stroke="#8ddcff" stroke-width="8" stroke-linecap="round"/><g fill="#b4a4ff"><circle cx="108" cy="48" r="5"/><circle cx="119" cy="60" r="5"/><circle cx="108" cy="72" r="5"/><circle cx="97" cy="60" r="5"/></g></svg>`;
}
function game(){
 const m=maps(),racing=profile==='Racing',analog=['Racing','Flight','Action'].includes(profile);
 const buttons=`<div class="dpad"><span></span>${hold(m[0],'↑')}<span></span>${hold(m[1],'←') }${hold(m[2],'↓') }${hold(m[3],'→')}</div>`;
 const readout=`<div class="readout stack center gap"><div class="eyebrow">${racing?'Steering':profile==='Action'?'Aim':'Input'}</div>
 ${racing?wheel:studioInstrument(profile)}<div class="mono" id="angle">${racing?'0°':'Ready'}</div></div>`;
 return `${heading('Game Studio')}${tabs(profiles,profile,'profile')}
 <section class="stage ${racing?'':'gamepad'} studio-${profile.toLowerCase()}">
 ${racing?hold(m[2],'BRAKE<small>'+m[2]+'</small>','pedal brake'):buttons}
 ${readout}
 ${racing?hold(m[0],'GAS<small>'+m[0]+'</small>','pedal go'):
 `<div class="dpad"><span></span>${hold(m[4])}<span></span>${hold(m[5])}${hold(m[6])}${hold(m[7])}</div>`}
 </section>
 <div class="row">${racing?hold(m[1],'←','grow')+hold(m[4],'Handbrake','grow')+hold(m[3],'→','grow'):''}
 ${analog&&native?btn('motion',activeMotion?'Stop tilt':'Tilt','ghost grow','air'):''}
 ${activeMotion?btn('zero','Recenter','ghost grow'):''}
 ${btn('nav:home','Exit','ghost','end')}</div>
 <small>${s.control?'Focus the game on '+esc(s.peer)+'. ':'Practice locally. '}${racing?'Drag the wheel or hold the arrows. ':''}${native&&analog?'Hold the phone upright and tap Tilt to set neutral. ':''}Mapped keyboard input.</small>
 <details class="card"><summary>Calibration &amp; key mapping</summary><div class="stack gap">
 ${slider('sensitivity','Tilt gain',30,240,100)}${slider('dead','Dead zone',2,25,8)}${slider('filter','Smoothing',0,85,36)}
 ${racing&&native?`<label class="spread">Tilt forward for gas and back to brake<input type="checkbox" data-toggle="throttle" ${store.throttle==='yes'?'checked':''}></label>`:''}
 <label class="spread">Invert tilt<input type="checkbox" data-toggle="invert" ${store.invert==='yes'?'checked':''}></label>
 <div class="split">${m.map((v,i)=>`<label>${(racing?['Accelerate','Left','Brake','Right','Handbrake']:['Up','Left','Down','Right','Top','West','Middle','East'])[i]||''}<select data-map="${i}">${allKeys.map(k=>`<option ${k===v?'selected':''}>${k}</option>`).join('')}</select></label>`).slice(0,racing?5:8).join('')}</div>
 ${btn('resetMap','Restore profile','ghost')}</div></details>`;
}
function content(){
 if(!live()&&s.phase!=='idle')return pairing();
 const blocked=gate();if(blocked)return blocked;
 switch(page){
  case 'scan':return live()?home():scan();
  case 'bt':return bluetooth();
  case 'pad':return touchpad();
  case 'keys':return keyboard();
  case 'screen':return displayScreen();
  case 'files':return exchange();
  case 'media':return media();
  case 'game':return game();
  case 'settings':return settings();
  case 'more':return heading('All tools')+tiles()+btn('nav:settings','Settings','ghost','settings')+(native&&!live()?btn('nav:bt','Bluetooth','ghost','bt'):'');
  default:return home();
 }
}
let held=new Map(),contacts=new Map(),pointers=new Map(),point=[0,0],dragging=false,t0=0,stopwatch=0;
let center=null,angle=0,pitch=0,lastMotion=0,deltaX=0,deltaY=0,moveTimer=0,motionRunning=false;
function send(value){
 if(sending())call('input',value);
 else if(!live()&&value!=='hold'&&value!=='reset'&&!value.startsWith('up ')&&!value.startsWith('move ')&&page!=='game')
   toast(value.startsWith('type ')?'Practice · '+(value.length-5)+' characters':'Practice · '+value);
}
function press(id,key){
 if(held.get(id)===key)return;
 release(id);if(!key)return;
 if(![...held.values()].includes(key))send(key.startsWith('mouse')?'mouse '+key.slice(5)+' down':'down '+key);
 held.set(id,key);highlight();
}
function release(id){
 let key=held.get(id);if(!key)return;
 held.delete(id);
 if(![...held.values()].includes(key))send(key.startsWith('mouse')?'mouse '+key.slice(5)+' up':'up '+key);
 highlight();
}
function highlight(){
 const keys=[...new Set(held.values())];
 $$('[data-hold]').forEach(b=>b.classList.toggle('pressed',keys.includes(b.dataset.hold)));
 if($('#angle')&&!$('#spin'))$('#angle').textContent=keys.join(' + ')||'Ready';
}
function neutral(){
 if(sending())call('input','reset');
 held.clear();contacts.clear();pointers.clear();dragging=false;
 clearTimeout(moveTimer);moveTimer=0;deltaX=deltaY=0;
 center=null;angle=pitch=0;highlight();
 if($('#spin')){$('#spin').setAttribute('transform','');$('#angle').textContent='0°';}
}
function haptic(){if(native&&store.vibrate!=='no')native.call('haptic','');}
function move(x,y){
 deltaX+=x;deltaY+=y;
 if(!moveTimer)moveTimer=setTimeout(()=>{
  const limit=n=>Math.max(-120,Math.min(120,Math.round(n*(Number(store.speed)||100)/100)));
  let dx=limit(deltaX),dy=limit(deltaY);
  if(dx||dy)send('move '+dx+' '+dy);
  if($('.pin')){
   const el=$('.pin'),r=$('#pad').getBoundingClientRect();
   point=[Math.max(0,Math.min(r.width-18,point[0]+dx)),Math.max(0,Math.min(r.height-18,point[1]+dy))];
   el.style.left=point[0]+'px';el.style.top=point[1]+'px';
  }
  deltaX=deltaY=moveTimer=0;
 },16);
}
function steer(deg,y=0){
 const m=maps(),dz=Number(store.dead)||8;
 const axis=(id,x,left,right)=>press(id,Math.abs(x)>dz?x<0?left:right:null);
 if(profile==='Action')move(Math.abs(deg)>dz?deg/3:0,Math.abs(y)>dz?-y/3:0);
 else{
  axis('turn',deg,m[1],m[3]);
  if(profile==='Flight'||(profile==='Racing'&&store.throttle==='yes'&&!dragging))axis('pitch',y,m[0],m[2]);
  else release('pitch');
 }
 if($('#spin')){
  $('#spin').setAttribute('transform','rotate('+Math.max(-95,Math.min(95,deg*2))+' 110 110)');
  $('#angle').textContent=Math.round(deg)+'°';
 }
}
window.tilt=(x,y)=>{
 if(!motionRunning||document.hidden||!Number.isFinite(x+y))return;
 lastMotion=Date.now();if(!center)center=[x,y];
 const gain=(Number(store.sensitivity)||100)/100;
 const f=1-Number(store.getItem('filter')||36)/100;
 angle+=(gain*(x-center[0])*(store.invert==='yes'?-1:1)-angle)*f;
 pitch+=(gain*(y-center[1])-pitch)*f;
 if(page==='game'&&activeMotion&&!dragging)steer(angle,pitch);
 if(page==='pad'&&padAir)move(Math.abs(angle)>4?angle*.35:0,Math.abs(pitch)>4?-pitch*.35:0);
};
setInterval(()=>{
 if(held.size&&sending())send('hold');
 if(motionRunning&&center&&Date.now()-lastMotion>500)neutral();
},220);
function motion(enabled){
 motionRunning=!!(enabled && native && !document.hidden && !s.pending);
 if(native){
  if(native.call('motion',motionRunning?'1':'0')==='no' && motionRunning){
   toast('No motion sensor. Use touch.');motionRunning=activeMotion=padAir=false;
  }
 }
 center=null;angle=pitch=0;
}
function contact(e){
 const p=contacts.get(e.pointerId);if(!p)return;
 const x=e.clientX,y=e.clientY;
 if(contacts.size>1){p.scroll+=y-p.y;if(Math.abs(p.scroll)>13){send('scroll '+(p.scroll>0?1:-1));p.scroll=0;}}
 else move(x-p.x,y-p.y);
 p.distance+=Math.abs(x-p.x)+Math.abs(y-p.y);p.x=x;p.y=y;
}
function turn(e){const r=$('#wheel').getBoundingClientRect();steer(90*((e.clientX-r.left)/r.width-.5));}
document.addEventListener('pointerdown',e=>{
 const target=e.target.closest('[data-hold],#pad,#wheel,#screen');if(!target||s.pending)return;
 e.preventDefault();target.setPointerCapture(e.pointerId);
 if(target.dataset.hold){haptic();pointers.set(e.pointerId,target);press(e.pointerId,target.dataset.hold);}
 if(target.id==='pad'){
   const r=target.getBoundingClientRect();point=[e.clientX-r.left,e.clientY-r.top];move(0,0);
   contacts.set(e.pointerId,{x:e.clientX,y:e.clientY,t:Date.now(),distance:0,scroll:0});
   if(contacts.size>1)contacts.forEach(p=>p.distance=999);
 }
 if(target.id==='wheel'){dragging=e.pointerId;turn(e);}
 if(target.id==='screen'&&s.mode==='desktop'&&target.naturalWidth){
  const r=target.getBoundingClientRect(),scale=Math.min(r.width/target.naturalWidth,r.height/target.naturalHeight);
  const x=.5+(e.clientX-r.left-r.width/2)/(scale*target.naturalWidth), y=.5+(e.clientY-r.top-r.height/2)/(scale*target.naturalHeight);
  if(x>=0&&y>=0&&x<=1&&y<=1){send('at '+Math.round(x*10000)+' '+Math.round(y*10000));send('mouse 1 click');}
 }
});
document.addEventListener('pointermove',e=>{contact(e);if(dragging===e.pointerId&&$('#wheel'))turn(e);});
for(const event of ['pointerup','pointercancel','lostpointercapture'])document.addEventListener(event,e=>{
 const p=contacts.get(e.pointerId);
 if(p&&event==='pointerup'&&Date.now()-p.t<300&&p.distance<8){haptic();send('mouse 1 click');}
 contacts.delete(e.pointerId);pointers.delete(e.pointerId);release(e.pointerId);
 if(dragging===e.pointerId){dragging=false;steer(0);}
});
document.addEventListener('contextmenu',e=>{if(e.target.closest('[data-hold],#pad,#wheel,#screen'))e.preventDefault();});
document.addEventListener('keydown',e=>{
 if(e.key==='Escape' && live()){e.preventDefault();call('end');return;}
 if(e.target.id==='address'&&e.key==='Enter')act('connect');
 if(e.target.dataset.hold&&[' ','Enter'].includes(e.key)&&!e.repeat)press('hardware',e.target.dataset.hold);
});
document.addEventListener('keyup',()=>release('hardware'));
document.addEventListener('visibilitychange',()=>{neutral();motion((padAir||activeMotion)&&!document.hidden);if(!document.hidden&&page==='bt')reloadBt();});
window.addEventListener('blur',neutral);
window.addEventListener('resize',()=>{neutral();});
function render(){
 if(!s)return;
 const addressFocus=document.activeElement&&document.activeElement.id==='address';
 const caret=addressFocus?document.activeElement.selectionStart:0;
 neutral();clearInterval(stopwatch);stopwatch=0;
 document.documentElement.classList.toggle('light',store.theme==='light');
 document.documentElement.classList.toggle('amoled',store.theme==='amoled');
 document.body.classList.toggle('play',page==='game'&&!gate()&&(s.phase==='idle'||live())&&!s.pending);
 $('#app').innerHTML=shell();prompt();
 document.querySelector('.workspace').inert=!!s.pending;
 document.querySelector('.rail').inert=!!s.pending;
 document.querySelector('.mobile').inert=!!s.pending;
 if($('#address')){
  $('#address').value=addressDraft||store.address||'';
  if(addressFocus){$('#address').focus();$('#address').setSelectionRange(caret,caret);}
 }
 if($('#draft'))$('#draft').value=draft;
 if($('#type'))$('#type').value=typing;
 frame=-1;
 motion((page==='pad'&&padAir&&$('#pad'))||(page==='game'&&activeMotion&&$('.stage')));
}
function go(key){
 if(!live()&&s.phase!=='idle'){toast('Finish or cancel pairing first.');return;}
 page=key;padAir=activeMotion=false;
 if(page==='game')profile=store.profile||'Racing';
 if(page==='scan')call('scan');if(page==='bt')reloadBt();
 render();window.scrollTo(0,0);
}
async function reloadBt(){bt=await call('btList');if(page==='bt')render();}
window.backHome=()=>{if(page!=='home'&&(s.phase==='idle'||live()))go('home');else if(s.phase!=='idle')call('end');else call('quit');};
let draft='',typing='',chosen=null,addressDraft='';
async function act(action){
 const pos=action.indexOf(':'),op=pos<0?action:action.slice(0,pos),arg=pos<0?'':action.slice(pos+1);
 switch(op){
  case 'nav':go(arg);break;
  case 'theme':store.theme=store.theme==='light'?'amoled':store.theme==='amoled'?'dark':'light';render();break;
  case 'accept':await call('accept',s.code);break;
  case 'btList':await reloadBt();break;
  case 'btPair':await call(op);setTimeout(reloadBt,1400);break;
  case 'connect':{
   const address=$('#address').value.trim();
   if(!/^\d{1,3}(\.\d{1,3}){3}(:\d{4,5})?$/.test(address)){toast('Enter a local IPv4 address.');break;}
   store.address=address;await call('join',address);break;
  }
  case 'air':case 'motion':{
   if(native&&native.call('motion','0')==='no'){toast('No motion sensor. Use touch.');break;}
   if(op==='air')padAir=!padAir;else activeMotion=!activeMotion;render();break;
  }
  case 'zero':neutral();toast('Centered. Hold still.');break;
  case 'profile':profile=store.profile=arg;activeMotion=false;render();break;
  case 'quality':await call('quality',String(['Low','Balanced','High'].indexOf(arg)));break;
  case 'resetMap':maps().forEach((_,i)=>store.removeItem(profile+i));render();break;
  case 'scroll':send('scroll '+arg);break;
  case 'tap':haptic();send('tap '+arg);break;
  case 'shortcut':{
   const key=$('#chord').value.trim().toUpperCase();
   if(!/^(?:(?:CTRL|META|ALT|SHIFT)\+){0,3}(?:[A-Z0-9]|F(?:[1-9]|1[012])|ENTER|ESC|TAB|SPACE|LEFT|RIGHT|UP|DOWN)$/.test(key)){toast('Use a key or a shortcut such as CTRL+S.');break;}
   send('tap '+key);break;
  }
  case 'type':
   if(!typing)break;
   if(s.mode!=='keyboard'&&/[^\t\n\x20-\x7e]/.test(typing)){toast('Send multilingual text through Exchange.');break;}
   send('type '+typing);typing=$('#type').value='';break;
  case 'timer':
   if(stopwatch){clearInterval(stopwatch);stopwatch=0;$('[data-a=timer]').textContent='Restart';break;}
   t0=Date.now();$('[data-a=timer]').textContent='Stop';
   stopwatch=setInterval(()=>{const d=Math.floor((Date.now()-t0)/1000);$('#elapsed').textContent=[Math.floor(d/60),d%60].map(x=>('0'+x).slice(-2)).join(':');},300);break;
  case 'note':if(draft){await call('note',draft);draft=$('#draft').value='';}break;
  case 'copy':toast(await call('copy')==='ok'?'Copied to clipboard.':'Select the received text to copy.');break;
  case 'save':
   if(native){await call('save');break;}
   {const file=s.file,bytes=await call('getFile');if(!s.file||s.file!==file)break;
    const a=document.createElement('a'),blob=new Blob([Uint8Array.from(atob(bytes),c=>c.charCodeAt(0))],{type:'application/octet-stream'});
    a.href=URL.createObjectURL(blob);a.download=file;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000);}break;
  case 'sendFile':{
    if(!chosen||s.fileWaiting){toast('Wait for the receiver to clear the previous file.');break;}
    const file=chosen,session=s.version,reader=new FileReader();
    reader.onload=()=>{if(live()&&s.version===session)call('sendFile',file.name.slice(0,120)+'\n'+reader.result.split(',')[1]);};
    reader.onerror=()=>toast('Could not read this file.');
    reader.readAsDataURL(file);chosen=null;$('#chosen').textContent='';$('#pick').value='';break;
  }
  case 'quit':await call('quit');if(!native){$('#app').textContent='ZamLink closed. You can close this tab.';clearTimeout(timer);}return;
  default:await call(op,arg);
 }
}
document.addEventListener('click',e=>{
 let b=e.target.closest('button[data-a]');if(!b||b.disabled||b.closest('[inert]'))return;
 if(s.pending&&!b.closest('#overlay'))return;
 act(b.dataset.a).catch(()=>toast('Unable to complete that action.'));
});
document.addEventListener('input',e=>{
 const el=e.target;
 if(el.id==='address')addressDraft=el.value;if(el.id==='type')typing=el.value;if(el.id==='draft')draft=el.value;
 if(el.dataset.range){store.setItem(el.dataset.range,el.value);el.nextElementSibling.value=el.value;}
 if(el.dataset.toggle){neutral();store.setItem(el.dataset.toggle,el.checked?'yes':'no');}
 if(el.dataset.map){neutral();store.setItem(profile+el.dataset.map,el.value);render();const details=$('details');if(details)details.open=true;}
});
document.addEventListener('change',e=>{
 if(e.target.id!=='pick')return;
 chosen=e.target.files[0];if(!chosen)return;
 if(chosen.size>8388608){toast('The file exceeds 8 MiB.');chosen=null;e.target.value='';return;}
 $('#chosen').innerHTML=btn('sendFile','Send '+esc(chosen.name.slice(0,45)),'primary wide','go');
});
async function poll(){
 try{
  let prev=s;
  const next=JSON.parse(await api('state'));
  failures=0;s=next;
  if(!prev||prev.version!==s.version||prev.epoch!==s.epoch||prev.phase!==s.phase){
    page='home';activeMotion=padAir=false;typing=draft='';chosen=null;
    window.scrollTo(0,0);
  }
  const signatureNow=JSON.stringify([s.version,s.epoch,s.phase,s.confirmed,s.port,s.ip,s.pending,s.control,s.sharing,s.viewing,s.quality,page==='scan'?s.devices:0,page==='scan'?s.scanning:0]);
  if(signatureNow!==signature){signature=signatureNow;render();}
  if($('#seconds'))$('#seconds').textContent=s.seconds;
  if(prev&&s.note!==prev.note&&$('#incoming'))$('#incoming').innerHTML=incoming();
  if(prev&&(s.file!==prev.file||s.fileWaiting!==prev.fileWaiting)&&$('#delivery'))$('#delivery').innerHTML=delivery();
  if(lastSerial!==s.serial&&s.message)toast(s.message);lastSerial=s.serial;
  if($('#screen')&&s.frame!==frame){
   const expected=s.frame,data=await api('frame');
   if(data&&$('#screen')){$('#screen').src='data:image/jpeg;base64,'+data;frame=expected;}
  }
 }catch(e){
  if(++failures===3){
   $('#app').innerHTML='<main class="card stack pair"><h2>Local session unavailable</h2><p>Open ZamLink from the app to reconnect.</p></main>';
   $('#overlay').textContent='';signature='';
  }
 }
 timer=setTimeout(poll,$('#screen')?68:s&&s.phase!=='idle'?220:page==='scan'?400:900);
}
poll();
