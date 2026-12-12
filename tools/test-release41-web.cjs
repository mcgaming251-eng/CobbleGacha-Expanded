const {chromium}=require('C:/Users/mcgam/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright');
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const base=process.env.TEST_BASE||'http://127.0.0.1:18786',token='release41-local-only-test-token-1234567890';
const out=path.resolve(process.env.TEST_OUT||'output/release41-web');fs.mkdirSync(out,{recursive:true});
async function api(route,data,status=200){const r=await fetch(base+'/api/'+route,{method:'POST',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(data)}),body=await r.json();assert.equal(r.status,status,JSON.stringify(body));return body;}
(async()=>{
 const anon=await fetch(base+'/api/events',{method:'POST',headers:{'Content-Type':'application/json'},body:'{"action":"EVENT_LIST"}'});assert.equal(anon.status,401);
 const prior=await api('events',{action:'EVENT_LIST'});const old=prior.events.find(e=>e.id==='web_qa_41');if(old)await api('events',{action:'EVENT_DELETE',id:old.id,expected:old.revision,reason:'Remove previous local QA draft'});
 const original=await api('control',{action:'GET',category:'auto-shop'});
 const draft={id:'web_qa_41',name:'Winter Festival',categories:['shop'],startsAt:0,durationMs:60000,expected:''};
 let view=await api('events',{action:'EVENT_CAPTURE',draft,reason:'Local release QA capture'}),event=view.events.find(e=>e.id===draft.id);assert.ok(event);
 let changed=structuredClone(original.data);changed.bannerPokemonPrice+=37;
 await api('control',{action:'SAVE',category:'auto-shop',data:changed,expected:original.revision,reason:'Local QA baseline change'});
 view=await api('events',{action:'EVENT_START',id:event.id,expected:event.revision,reason:'Local QA start'});assert.equal(view.active,event.id);
 assert.equal((await api('control',{action:'GET',category:'auto-shop'})).data.bannerPokemonPrice,original.data.bannerPokemonPrice);
 let current=await api('control',{action:'GET',category:'auto-shop'});changed=structuredClone(current.data);changed.bannerPokemonPrice+=44;
 await api('control',{action:'SAVE',category:'auto-shop',data:changed,expected:current.revision,reason:'Local QA newer edit'});
 view=await api('events',{action:'EVENT_FINISH',id:event.id,expected:view.runtimeRevision,reason:'Local QA preserve conflict'});assert.equal(view.phase,'RECOVERY');
 view=await api('events',{action:'EVENT_FINISH',id:event.id,expected:view.runtimeRevision,keepNewer:true,reason:'Local QA keep newer edit'});assert.equal(view.active,'');
 current=await api('control',{action:'GET',category:'auto-shop'});assert.equal(current.data.bannerPokemonPrice,original.data.bannerPokemonPrice+44);
 await api('control',{action:'SAVE',category:'auto-shop',data:original.data,expected:current.revision,reason:'Restore local QA baseline'});
 const options=await api('simulator',{action:'SIM_OPEN'});assert.ok(options.banners.length);
 const test=await api('simulator',{action:'SIM_RUN',id:options.banners[0],count:100000,batch:10,seed:'9223372036854775807',counters:[0,0,0]});assert.equal(test.seed,'9223372036854775807');assert.ok(test.completed===100000||(test.completed===0&&test.warnings.length>0),JSON.stringify(test));
 const browser=await chromium.launch({executablePath:'C:/Program Files/Google/Chrome/Application/chrome.exe',headless:true});
 try{for(const [width,height] of [[1440,1000],[390,844]]){
  const page=await browser.newPage({viewport:{width,height}}),errors=[];page.on('pageerror',e=>errors.push(e.message));
  await page.goto(base);await page.locator('#login-mode').click();await page.locator('#token').fill(token);await page.locator('#login button[type=submit]').click();await page.locator('#dashboard').waitFor({state:'visible'});
  for(const section of ['events','simulator']){
   if(width<600){await page.locator('#mobile-navigation').selectOption(section);}else await page.locator(`a[data-section="${section}"]`).click();
   await page.locator(`#${section}-view`).waitFor({state:'visible'});
   if(section==='events'){await page.locator('#event-selector').selectOption(draft.id);await page.waitForFunction(()=>document.querySelector('#event-name').value==='Winter Festival');}
   else {await page.locator('#simulation-count').selectOption('1000');await page.locator('#simulation-run').click();await page.waitForFunction(()=>!document.querySelector('#simulation-export').hidden||document.querySelector('#simulation-results').textContent.includes('Repair the listed pools'));}
   await page.screenshot({path:path.join(out,`${section}-${width}.png`),fullPage:true});
   assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+2),'Horizontal overflow: '+section+' '+width);
  }
  assert.deepEqual(errors,[]);await page.close();
 }}finally{await browser.close();}
 view=await api('events',{action:'EVENT_LIST',id:draft.id});event=view.events.find(e=>e.id===draft.id);await api('events',{action:'EVENT_DELETE',id:event.id,expected:event.revision,reason:'Remove local QA event'});
 fs.writeFileSync(path.join(out,'result.txt'),'PASS: authenticated event/simulator APIs; real configuration application, conflict recovery and restoration; 100,000-pull request with invalid reward warnings and exact 64-bit seed; desktop/mobile navigation and controls; no JavaScript errors or horizontal overflow.\n');console.log('PASS release 4.1 web API and UI checks');
})().catch(e=>{console.error(e);process.exitCode=1;});
