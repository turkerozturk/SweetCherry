const test=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const source=fs.readFileSync(require('node:path').join(__dirname,'../../main/resources/static/js/savedFilters.js'),'utf8');
async function setup(presetFields={}){
 const inputs=Object.fromEntries(['boldFilter','italicFilter','underlineFilter','strikethroughFilter'].map(k=>[k,{type:'select-one',value:''}]));
 const presets={value:'p',replaceChildren(){},add(){}},name={value:''},status={},buttons={},posts=[];
 let submitted=0;
 const box={dataset:{url:'/saved',deleteUrl:'/delete',empty:'Choose',error:'Error'},querySelector(selector){
  if(selector==='[data-presets]')return presets;if(selector==='[data-name]')return name;if(selector==='[data-status]')return status;
  return buttons[selector]??={};
 }};
 const page={value:'3'};
 const form={querySelectorAll(selector){const key=selector.match(/name="([^"]+)"/)?.[1];return inputs[key]?[inputs[key]]:[];},
 querySelector(selector){return selector==='[name="_csrf"]'?{value:'csrf'}:null;},elements:{namedItem:()=>page},requestSubmit(){submitted++;}};
 const state={revision:'r',presets:[{id:'p',name:'Styles',fields:presetFields}]};
 vm.runInNewContext(source,{document:{querySelector:()=>box,getElementById:()=>form},Option:class{constructor(text,value){this.text=text;this.value=value;}},confirm:()=>true,
 fetch:async(url,options)=>{if(options.body)posts.push(JSON.parse(options.body));return {ok:true,headers:{get:()=> 'application/json'},json:async()=>state};}});
 await new Promise(setImmediate);
 return {inputs,posts,name,presets,page,buttons,get submitted(){return submitted;}};
}
test('saving includes all four title-style tri-state values',async()=>{
 const ui=await setup();ui.name.value='Styles';ui.inputs.boldFilter.value='true';ui.inputs.italicFilter.value='false';ui.inputs.strikethroughFilter.value='true';
 await ui.buttons['[data-save]'].onclick();
 assert.deepEqual(ui.posts[0].fields.boldFilter,['true']);assert.deepEqual(ui.posts[0].fields.italicFilter,['false']);
 assert.deepEqual(ui.posts[0].fields.underlineFilter,['']);assert.deepEqual(ui.posts[0].fields.strikethroughFilter,['true']);
});
test('applying a saved search restores styles and resets pagination',async()=>{
 const ui=await setup({boldFilter:['false'],italicFilter:['true'],underlineFilter:[''],strikethroughFilter:['false']});ui.presets.value='p';
 ui.buttons['[data-apply]'].onclick();assert.equal(ui.inputs.boldFilter.value,'false');assert.equal(ui.inputs.italicFilter.value,'true');
 assert.equal(ui.inputs.underlineFilter.value,'');assert.equal(ui.inputs.strikethroughFilter.value,'false');assert.equal(ui.page.value,'0');assert.equal(ui.submitted,1);
});
test('legacy presets clear previously selected style filters',async()=>{
 const ui=await setup();ui.presets.value='p';Object.values(ui.inputs).forEach(input=>input.value='true');
 ui.buttons['[data-apply]'].onclick();Object.values(ui.inputs).forEach(input=>assert.equal(input.value,''));assert.equal(ui.submitted,1);
});
