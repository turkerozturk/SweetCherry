const test=require('node:test'),assert=require('node:assert/strict');
const {links,install}=require('../../main/resources/static/js/node/imageViewer.js');
test('only local CTB images offer annotation, keeping the source image and displayed occurrence separate',()=>{
 const value=links('/app/images/42/7?_tenantView=t','https://app.test/app/tree?nodeId=9','9');
 const edit=new URL(value.edit,'https://app.test');assert.equal(edit.pathname,'/app/image-gallery/42/7/annotate');
 assert.equal(edit.searchParams.get('returnView'),'tree');assert.equal(edit.searchParams.get('returnNode'),'9');assert.equal(edit.searchParams.get('_tenantView'),'t');
 assert.equal(new URL(links('/images/42/7','https://app.test/nodes/9','9').edit,'https://app.test').searchParams.get('returnView'),'reader');
 for(const source of ['https://external.test/images/42/7','data:image/png;base64,AAA=','blob:https://app.test/a'])assert.equal(links(source,'https://app.test/tree','9').edit,null);
 for(const source of ['javascript:alert(1)','data:text/html,hello','http://[bad'])assert.equal(links(source,'https://app.test/tree','9'),null);
});
function setup(allowed=true){
 const handlers={},nodes={image:{removeAttribute(){this.src='';}},edit:{removeAttribute(){this.href='';}},open:{},close:{focus(){},addEventListener(k,f){this.click=f;}}};
 const dialog={open:false,querySelector:s=>nodes[s.match(/viewer-(\w+)/)[1]],addEventListener(k,f){this[k]=f;},showModal(){this.open=true;},close(){this.open=false;this['close-event']?.();}};
 dialog.addEventListener=(k,f)=>dialog[k==='close'?'close-event':k]=f;
 const scope={dataset:{nodeId:'9'},querySelector:()=>allowed?{}:null};
 const image={src:'https://app.test/images/42/7?_tenantView=t',isConnected:true,focus(){this.focused=true;},closest:s=>s.includes('img:')?image:scope};
 const win={location:{href:'https://app.test/tree',origin:'https://app.test'},MutationObserver:class{observe(){}},document:{body:{},getElementById:()=>dialog,querySelectorAll:()=>[image],addEventListener:(k,f)=>handlers[k]=f}};win.parent=win;
 install(win);return {win,image,nodes,dialog,click:()=>handlers.click({target:image,preventDefault(){},stopPropagation(){}})};
}
test('reading-image clicks open a modal and close restores the original image focus without navigating',()=>{
 const c=setup();c.click();assert.equal(c.dialog.open,true);assert.equal(c.nodes.image.src,c.image.src);assert.equal(c.nodes.edit.hidden,false);assert.match(c.nodes.edit.href,/returnNode=9/);
 c.nodes.close.click();assert.equal(c.dialog.open,false);assert.equal(c.image.focused,true);assert.equal(c.nodes.image.src,'');
 const reader=setup(false);reader.click();assert.equal(reader.nodes.edit.hidden,true);
});
test('a split-pane image uses the parent viewer so the overlay covers both reading panes',()=>{
 const c=setup(),opened=[];c.win.parent={location:{origin:'https://app.test'},SweetCherryImageViewer:{open:i=>opened.push(i)}};c.click();assert.deepEqual(opened,[c.image]);assert.equal(c.dialog.open,false);
});
