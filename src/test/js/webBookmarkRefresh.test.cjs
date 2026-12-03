const test=require('node:test'),assert=require('node:assert/strict');
const {install}=require('../../main/resources/static/js/node/nodeWebBookmarks.js');
async function setup({confirmed=true,stale=false,detach=false,snapshot=false,childId='123',sharedStatus=false,auto=true}={}){
 const requests=[],selections=[],button={},status={},fallback={},handlers={};let confirmations=0;
 const form={closest:()=>sharedStatus?{querySelector:()=>status}:null,matches:s=>s==='[data-web-refresh]',action:'https://app.test/nodes/web-bookmarks/9/'+(snapshot?'snapshot':'refresh'),isConnected:true,hasAttribute:name=>name==='data-web-snapshot'&&snapshot,dataset:{bound:'true',source:'/nodes/web-bookmarks/9/source?_tenantView=t',confirm:'Overwrite?',loading:'Loading',error:'Error'},addEventListener(){throw Error('Do not bind copied forms directly');},querySelector:selector=>selector==='button'?button:sharedStatus?fallback:status};
 button.closest=()=>form;const icon={closest:selector=>selector==='[data-web-action]'?button:null};
 const win={document:{body:{},querySelectorAll:()=>[],addEventListener:(name,fn)=>handlers[name]=fn},confirm:()=>{confirmations++;return confirmed;},location:{href:'https://app.test/tree'},MutationObserver:class{observe(){}},addEventListener(){},
 FormData:class extends Map{constructor(){super([['_csrf','csrf'],['_tenantView','t']]);}},SweetCherryWorkspace:{select:id=>selections.push(id)},
 fetch:async(url,options)=>{requests.push({url,options});if(detach&&requests.length===2)form.isConnected=false;return {ok:!stale,headers:{get:()=> 'application/json'},json:async()=>requests.length===1?{revision:'r'}:{saved:true,nodeId:snapshot?childId:undefined,skippedImages:0}};}};
 install(win);
 const click=()=>handlers.click({target:icon,preventDefault(){}}),submit=()=>handlers.submit({target:form,preventDefault(){}});
 if(auto)await (snapshot?click():submit());return {requests,selections,status,button,form,win,click,submit,confirmations:()=>confirmations};
}
test('refresh requires confirmation before reading or writing and preserves CSRF and tenant fields',async()=>{
 const denied=await setup({confirmed:false});assert.equal(denied.requests.length,0);
 const c=await setup();assert.equal(c.requests.length,2);assert.equal(c.requests[1].options.method,'POST');
 assert.equal(c.requests[1].options.body.get('_csrf'),'csrf');assert.equal(c.requests[1].options.body.get('_tenantView'),'t');assert.equal(c.requests[1].options.body.get('revision'),'r');assert.equal(c.requests[1].options.body.get('confirmed'),'true');assert.deepEqual(c.selections,['9']);
});
test('stale source checks never issue an overwrite and detached views do not steal navigation',async()=>{
 const stale=await setup({stale:true});assert.equal(stale.requests.length,1);assert.equal(stale.status.textContent,'Error');assert.deepEqual(stale.selections,[]);
 const detached=await setup({detach:true});assert.equal(detached.requests.length,2);assert.deepEqual(detached.selections,[]);
});

test('snapshot opens only the validated new child and never navigates detached views',async()=>{
 const copied=await setup({snapshot:true});assert.deepEqual(copied.selections,['123']);
 const invalid=await setup({snapshot:true,childId:'../other'});assert.deepEqual(invalid.selections,[]);assert.equal(invalid.status.textContent,'Error');
 const detached=await setup({snapshot:true,detach:true});assert.deepEqual(detached.selections,[]);
});

test('snapshot failures remain visible outside the closed dropdown',async()=>{
 const failed=await setup({snapshot:true,stale:true,sharedStatus:true});
 assert.equal(failed.status.textContent,'Error');assert.equal(failed.status.hidden,false);
 assert.equal(failed.button.disabled,false);assert.deepEqual(failed.selections,[]);
});

test('a dynamically inserted snapshot reacts to its icon click without submitting or binding its form',async()=>{
 const c=await setup({snapshot:true,auto:false});assert.equal(c.requests.length,0);
 assert.equal(c.form.dataset.bound,'true');await c.click();
 assert.equal(c.requests[1].url,'https://app.test/nodes/web-bookmarks/9/snapshot');
 assert.equal(c.requests[1].options.body.get('confirmed'),'true');assert.deepEqual(c.selections,['123']);
});
test('cancelled snapshot clicks never fetch and disabled commands do not prompt',async()=>{
 const c=await setup({snapshot:true,confirmed:false});assert.equal(c.requests.length,0);assert.equal(c.confirmations(),1);
 c.button.disabled=true;await c.click();assert.equal(c.confirmations(),1);
});
