(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;else api.install(root);})(typeof window==='object'?window:globalThis,()=>{
    'use strict';
    function install(win){
        if(win.sweetCherryWebBookmarksInstalled)return;win.sweetCherryWebBookmarksInstalled=true;
        const doc=win.document,states=new Map(),writing=new WeakSet();
        async function load(root,state){
            state.controller?.abort();const controller=new AbortController();state.controller=controller;
            state.status.textContent=root.dataset.loading;state.frame.hidden=true;state.frame.removeAttribute('srcdoc');state.button.disabled=true;
            try{
                const url=new URL(root.dataset.endpoint,win.location.href);url.searchParams.set('_tenantView',root.dataset.tenantView);
                const response=await win.fetch(url,{credentials:'same-origin',cache:'no-store',redirect:'error',signal:controller.signal,headers:{Accept:'application/json'}});
                if(!root.isConnected||controller.signal.aborted||controller!==state.controller)return;
                if(response.status===401||response.status===409){state.stale=true;throw Error('stale');}
                if(!response.ok||response.redirected||!(response.headers.get('Content-Type')||'').includes('application/json'))throw Error('load');
                const data=await response.json();
                if(!root.isConnected||controller.signal.aborted||controller!==state.controller)return;
                if(typeof data?.html!=='string'||data.html.length>16_100_000)throw Error('load');
                // Never place remote markup in the application document or relax this sandbox.
                state.frame.setAttribute('sandbox','');state.frame.srcdoc=data.html;state.frame.hidden=false;state.status.textContent='';
            }catch(error){if(root.isConnected&&!controller.signal.aborted&&controller===state.controller)state.status.textContent=state.stale?root.dataset.stale:root.dataset.error;}
            finally{if(controller===state.controller)state.button.disabled=state.stale===true;}
        }
        async function perform(form){
            if(!form.isConnected||writing.has(form)||!win.confirm(form.dataset.confirm))return;
            writing.add(form);
            const button=form.querySelector('button'),status=form.closest('.workspace-node,.mobile-reader')?.querySelector('[data-web-operation-status]')||form.querySelector('[data-web-refresh-status]');
            const message=(text,error=false)=>{if(status){status.hidden=!text;status.textContent=text;status.classList?.toggle('text-danger',error);}};
            button.disabled=true;message(form.dataset.loading);
            try{
                const response=await win.fetch(form.dataset.source,{credentials:'same-origin',cache:'no-store',redirect:'error',headers:{Accept:'application/json'}});
                if(!response.ok)throw Error();const source=await response.json();
                const data=new URLSearchParams(new win.FormData(form));data.set('revision',source.revision);data.set('confirmed','true');
                const saved=await win.fetch(form.action,{method:'POST',body:data,credentials:'same-origin',redirect:'error',headers:{Accept:'application/json',...(data.get('_csrf')?{'X-CSRF-TOKEN':data.get('_csrf')}:{} )}});
                if(!saved.ok||!(saved.headers.get('Content-Type')||'').includes('application/json'))throw Error();
                const result=await saved.json();if(result.saved!==true)throw Error();
                if(!form.isConnected)return;
                if(result.skippedImages>0)win.alert?.(form.dataset.skipped.replace('{count}',String(result.skippedImages)));
                const snapshot=form.hasAttribute?.('data-web-snapshot');
                const id=snapshot?result.nodeId:form.action.match(/web-bookmarks\/(\d+)/)?.[1];
                if(snapshot&&!(typeof id==='string'&&/^[1-9][0-9]*$/.test(id)))throw Error();
                if(id&&win.SweetCherryWorkspace)await win.SweetCherryWorkspace.select(id);
                else if(snapshot)win.location.assign('/nodes/'+id+'?_tenantView='+encodeURIComponent(data.get('_tenantView')));
                else win.location.reload();
            }catch(_){message(form.dataset.error,true);}finally{writing.delete(form);if(form.isConnected)button.disabled=false;}
        }
        // Delegate from the document: AJAX-created/replaced menus never depend on copied data-bound flags.
        // A snapshot is an explicit button action, independent of native form validation/submission.
        doc.addEventListener('click',event=>{
            const button=event.target.closest?.('[data-web-action]');
            const form=button?.closest('form[data-web-refresh]');
            if(!form||button.disabled)return;
            event.preventDefault();return perform(form);
        },true);
        doc.addEventListener('submit',event=>{
            const form=event.target;if(!form.matches?.('[data-web-refresh]'))return;
            event.preventDefault();return perform(form);
        });
        function scan(){
            for(const [root,state] of states)if(!root.isConnected){state.controller?.abort();states.delete(root);}
            for(const root of doc.querySelectorAll('[data-web-bookmark]')){
                if(states.has(root))continue;
                const state={frame:root.querySelector('[data-web-bookmark-frame]'),status:root.querySelector('[data-web-bookmark-status]'),button:root.querySelector('[data-web-bookmark-reload]')};
                if(!state.frame||!state.status||!state.button)continue;
                states.set(root,state);state.button.addEventListener('click',()=>load(root,state));load(root,state);
            }
        }
        new win.MutationObserver(scan).observe(doc.body,{childList:true,subtree:true});
        doc.addEventListener('sweetcherry:content-loaded',scan);win.addEventListener('pagehide',()=>{for(const state of states.values())state.controller?.abort();});
        win.addEventListener('pageshow',event=>{if(event.persisted)for(const [root,state] of states)if(root.isConnected&&!state.stale)load(root,state);});scan();
    }
    return {install};
});
