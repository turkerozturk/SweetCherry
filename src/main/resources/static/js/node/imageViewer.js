(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;else api.install(root);})(typeof window==='object'?window:globalThis,()=>{
 'use strict';
 const selector='.workspace-rendered img:not(.sc-inline-icon),[data-node-reading] img:not(.sc-inline-icon)';
 function links(source,origin,node){
  try{const url=new URL(source,origin);if(!['http:','https:','blob:'].includes(url.protocol)&&!/^data:image\/(png|jpeg|gif|webp);base64,/i.test(source))return null;
  const match=['http:','https:'].includes(url.protocol)&&url.origin===new URL(origin).origin&&url.pathname.match(/^(.*)\/images\/([1-9][0-9]*)\/([0-9]+)$/);
  const edit=match?new URL(match[1]+'/image-gallery/'+match[2]+'/'+match[3]+'/annotate',origin):null;
  if(edit){edit.searchParams.set('_tenantView',url.searchParams.get('_tenantView')||'');edit.searchParams.set('returnView',new URL(origin).pathname.endsWith('/tree')?'tree':'reader');
   edit.searchParams.set('returnNode',/^[1-9][0-9]*$/.test(String(node))?node:match[2]);}
  return {source:url.href,edit:edit?edit.pathname+edit.search:null};}catch(_){return null;}
 }
 function install(win){
  const doc=win.document,dialog=doc.getElementById('node-image-viewer');if(!dialog)return;
  const picture=dialog.querySelector('[data-image-viewer-image]'),edit=dialog.querySelector('[data-image-viewer-edit]'),external=dialog.querySelector('[data-image-viewer-open]');let previous;
  function open(image){
   try{if(win.parent!==win&&win.parent.location.origin===win.location.origin&&win.parent.SweetCherryImageViewer)return win.parent.SweetCherryImageViewer.open(image);}catch(_){}
   const owner=image.ownerDocument,origin=owner?.defaultView?.location.href||win.location.href;
   const node=image.closest('.workspace-node')?.dataset.nodeId||owner?.body?.dataset.selectedId;
   const target=links(image.currentSrc||image.src,origin,node);if(!target)return;
   previous=image;picture.src=target.source;picture.alt=image.alt||'';external.href=target.source;
   const scope=image.closest('.workspace-node')||owner?.body;
   if(edit){edit.hidden=!target.edit||!scope?.querySelector('[data-toolbar-item="add"]');if(!edit.hidden)edit.href=target.edit;else edit.removeAttribute('href');}
   if(!dialog.open)dialog.showModal();dialog.querySelector('[data-image-viewer-close]').focus();
  }
  dialog.querySelector('[data-image-viewer-close]').addEventListener('click',()=>dialog.close());
  dialog.addEventListener('close',()=>{picture.removeAttribute('src');if(previous?.isConnected)previous.focus({preventScroll:true});previous=null;});
  doc.addEventListener('click',event=>{const image=event.target.closest?.(selector);if(!image)return;event.preventDefault();event.stopPropagation();open(image);},true);
  doc.addEventListener('keydown',event=>{if(['Enter',' '].includes(event.key)&&event.target.matches?.(selector)){event.preventDefault();event.stopPropagation();open(event.target);}},true);
  function scan(){for(const image of doc.querySelectorAll(selector))image.tabIndex=0;}
  new win.MutationObserver(scan).observe(doc.body,{childList:true,subtree:true});scan();win.SweetCherryImageViewer={open};
 }
 return {install,links};
});
