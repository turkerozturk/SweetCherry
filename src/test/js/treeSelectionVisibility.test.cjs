const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm');
const source=fs.readFileSync(require('node:path').join(__dirname,'../../main/resources/static/js/node/treeWorkspace.js'),'utf8');
const helpers=source.slice(source.indexOf('    function scrollSelectionIntoView(id)'),source.indexOf('    /** Rebuilds loaded branches'));
function setup({y=50,x=30,width=120,embedded=false,missing=false,hidden=false}={}){
 const selected=[];let focus=0;
 const pane={scrollTop:100,scrollLeft:10,clientTop:2,clientLeft:2,clientHeight:hidden?0:200,clientWidth:300,getBoundingClientRect:()=>({top:20,left:20})};
 const link={setAttribute:(key,value)=>selected.push([key,value]),focus(){focus++;},getBoundingClientRect:()=>({top:y,bottom:y+22,left:x,right:x+width,height:22,width})};
 const context={pane,embedded,find:id=>!missing&&id===99?{querySelector:()=>link}:null,tree:{querySelectorAll:()=>[]},savedSearches:{markSelected:id=>selected.push(id)}};
 vm.createContext(context);vm.runInContext(helpers,context);
 return {pane,context,selected,get focus(){return focus;},mark:()=>context.markSelected(99),scroll:id=>context.scrollSelectionIntoView(id)};
}
test('already visible selected rows keep both tree scroll offsets and keyboard focus',()=>{
 const c=setup();c.mark();assert.equal(c.pane.scrollTop,100);assert.equal(c.pane.scrollLeft,10);assert.equal(c.focus,0);
 assert.deepEqual(c.selected,[99,['aria-current','page']]);
});
test('selected rows below or above the viewport scroll only the tree by the required distance',()=>{
 const below=setup({y:350});below.mark();assert.equal(below.pane.scrollTop,254);assert.equal(below.focus,0);
 const above=setup({y:0});above.mark();assert.equal(above.pane.scrollTop,74);assert.equal(above.focus,0);
});
test('deeply indented rows and long labels become readable without moving content focus',()=>{
 const right=setup({x:400,width:100});right.mark();assert.equal(right.pane.scrollLeft,192);assert.equal(right.pane.scrollTop,100);
 const long=setup({x:90,width:900});long.mark();assert.equal(long.pane.scrollLeft,74);assert.equal(long.focus,0);
});
test('hidden embedded trees and missing or root selections do not scroll',()=>{
 for(const options of [{embedded:true},{missing:true},{hidden:true}]){const c=setup({y:350,...options});c.mark();assert.equal(c.pane.scrollTop,100);}
 const root=setup({y:350});root.scroll(0);assert.equal(root.pane.scrollTop,100);
});
test('initialization reveals the selected row after restoring saved tree scroll',async()=>{
 const c=setup({y:350}),calls=[];
 const start=source.indexOf('    async function initialize() {'),end=source.indexOf('    initialize().finally(resolveReady);');
 Object.assign(c.context,{setWidth(){},preferredWidth:600,request:async()=>({json:async()=>({revision:'r'})}),url:()=>'',
 navigationRevision:{check:async(r,action)=>action()},tree:{append(){},querySelectorAll:()=>[]},state:{top:50,left:10,selected:99},expanded:[],
 URL,location:{href:'https://notes.test/tree?nodeId=99'},workspace:{dataset:{initialNode:'99'}},select:async()=>{},
 history:{replaceState(){}},historyState:()=>({}),save:()=>calls.push('saved'),split:{ready(){}},savedSearches:{reload(){}},window:{},stopped:false});
 let request=0;c.context.request=async()=>({json:async()=>++request===1?{revision:'r'}:[]});
 vm.runInContext(source.slice(start,end),c.context);await c.context.initialize();
 assert.equal(c.pane.scrollTop,204);assert.equal(c.pane.scrollLeft,10);assert.deepEqual(calls,['saved']);assert.equal(c.focus,0);
});
