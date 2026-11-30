/* Persistent desktop navigation; node content changes independently from the tree. */
(() => {
    'use strict';
    function statusIcons(node) {
        const flags=[];
        if(node.readOnly)flags.push(['ct_locked','locked']);
        if(node.excludedFromSearch)flags.push(['ct_ghost','excluded']);
        if(node.bookmarked)flags.push(['ct_pin','pinned']);
        if(!flags.length)return null;
        const stack=document.createElement('span');stack.className='node-state-stack';stack.dataset.count=String(flags.length);
        const labels=document.getElementById('nodeStatusLabels')?.dataset||{};
        for(const [name,key] of flags){const icon=document.createElement('img');icon.src='/img/ctbicons/'+name+'.png';icon.alt=labels[key]||'';icon.title=labels[key]||'';stack.append(icon);}
        return stack;
    }
    const workspace = document.getElementById('tree-workspace');
    if (!workspace) return;
    const token = workspace.dataset.tenantView;
    const tree = document.getElementById('workspace-tree');
    const pane = document.getElementById('workspace-tree-pane');
    const content = document.getElementById('workspace-content');
    const status = document.getElementById('workspace-status');
    const scrollTopButton = document.getElementById('scrollToTopBtn');
    /** Follow the reading pane's scroll position, rather than the non-scrolling window. */
    function updateScrollTopButton() {
        const reading = content.querySelector('.workspace-rendered, .workspace-root-content');
        scrollTopButton.hidden = !reading || reading.scrollTop <= 300;
    }
    content.addEventListener('scroll', updateScrollTopButton, true);
    scrollTopButton.addEventListener('click', () => {
        const reading = content.querySelector('.workspace-rendered, .workspace-root-content');
        reading?.scrollTo({top: 0, behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth'});
    });
    /** Open the original image in a separate tab, preserving the selected node and tree. */
    function openContentImage(image) {
        const source = image.currentSrc || image.src;
        if (!source) return;
        const target = new URL(source, location.origin);
        if (['http:', 'https:', 'blob:'].includes(target.protocol) || /^data:image\//i.test(source)) {
            window.open(source, '_blank', 'noopener,noreferrer');
        }
    }
    content.addEventListener('keydown', event => {
        if ((event.key === 'Enter' || event.key === ' ') && event.target.matches('.workspace-rendered img:not(.sc-inline-icon)')) {
            event.preventDefault(); openContentImage(event.target);
        }
    });
    const splitter = document.getElementById('workspace-splitter');
    const embedded = window.SweetCherrySplitState?.embedded(window) === true;
    const storageKey = 'sweetcherry-tree:' + token + (embedded ? ':split-pane' : '');
    const widthKey = 'sweetcherry-tree-width';
    const defaultWidth = Math.max(20, Math.min(1900, Number(workspace.dataset.defaultTreeWidth) || 600));
    const preferred = value => {
        const width = Number(value);
        return Number.isFinite(width) && width >= 20 && width <= 1900 ? Math.round(width) : defaultWidth;
    };
    let preferredWidth = defaultWidth;
    try { preferredWidth = preferred(localStorage.getItem(widthKey)); } catch (_) { }
    let state = {expanded: [], selected: 0, width: preferredWidth, top: 0, left: 0};
    try { state = {...state, ...JSON.parse(sessionStorage.getItem(storageKey) || '{}'), width: preferredWidth}; } catch (_) { }
    const expanded = new Set(Array.isArray(state.expanded) ? state.expanded : []);
    let inlineEditor;
    let historyIndex=Number.isInteger(history.state?.scTreeIndex)?history.state.scTreeIndex:0,restoringHistory=false;
    const historyState=id=>({nodeId:Number(id),scTreeIndex:historyIndex});
    let controller;
    let stopped = false;
    const navigationRevision = window.SweetCherryNavigationRevision();

    function save() {
        try { const {width, ...navigation} = state; sessionStorage.setItem(storageKey, JSON.stringify({...navigation, expanded: [...expanded], top: pane.scrollTop, left: pane.scrollLeft})); } catch (_) { }
    }
    function url(path, params = {}) {
        const target = new URL(path, location.origin);
        Object.entries({...params, _tenantView: token}).forEach(([key, value]) => target.searchParams.set(key, value));
        return target.pathname + target.search;
    }
    /** Stops further actions when the session or selected database is no longer valid. */
    function stop(message) {
        stopped = true;
        const editing=inlineEditor?.active()||split?.hasEditor?.();
        inlineEditor?.invalidate(message);
        split?.stop(message);
        savedSearches?.stop();
        controller?.abort();
        scrollTopButton.hidden = true;
        if(editing){pane.inert=true;status.textContent=message;return;}
        workspace.replaceChildren();
        const text = document.createElement('p');
        text.textContent = message;
        const home = document.createElement('a');
        home.href = '/';
        home.textContent = 'SweetCherry';
        workspace.append(text, home);
        status.textContent = message;
    }
    async function request(path, signal) {
        const response = await fetch(path, {credentials: 'same-origin', cache: 'no-store', signal});
        if (response.status === 409) { stop(workspace.dataset.stale); throw new Error('stale'); }
        const loginRedirect = response.redirected && new URL(response.url, location.origin).pathname === '/login';
        if (loginRedirect || response.status === 401) { stop(workspace.dataset.expired); throw new Error('expired'); }
        if (!response.ok) {
            const error = new Error('load');
            error.status = response.status;
            throw error;
        }
        if (response.redirected) throw new Error('unexpected redirect');
        return response;
    }
    function image(name) {
        const img = document.createElement('img');
        img.src = '/img/icons/' + encodeURIComponent(name) + '.svg';
        img.alt = '';
        return img;
    }
    /** Builds navigation with textContent so titles are never interpreted as HTML. */
    function row(child) {
        const li = document.createElement('li');
        li.dataset.nodeId = String(child.nodeId);
        const line = document.createElement('div');
        line.className = 'workspace-tree-row';
        const fold = document.createElement(child.hasChildren ? 'button' : 'span');
        fold.className = 'workspace-fold';
        if (child.hasChildren) {
            fold.type = 'button';
            fold.textContent = '▸';
            fold.setAttribute('aria-expanded', 'false');
            fold.setAttribute('aria-label', workspace.dataset.expand);
            fold.addEventListener('click', () => toggle(li).catch(() => { if (!stopped) status.textContent = workspace.dataset.error; }));
        } else fold.setAttribute('aria-hidden', 'true');
        const link = document.createElement('a');
        link.href = url('/tree', {nodeId: child.nodeId});
        link.title = child.name;
        link.append(image(child.iconName));
        const states=statusIcons(child);if(states)link.append(states);
        const name = document.createElement('span');
        name.textContent = child.name; name.dataset.inlineSymbols="true";
        if (/^#[0-9a-fA-F]{1,6}$/.test(child.titleColor)) name.style.color = '#' + child.titleColor.slice(1).padStart(6, '0');
        if (child.bold) name.style.fontWeight = 'bold';
        for (const [key, value] of [['id', child.displayId], ['date', child.displayDate]]) {
            if (typeof value !== 'string' || !value) continue;
            const metadata = document.createElement('span');
            metadata.className = 'workspace-tree-' + key;
            metadata.textContent = value;
            link.append(metadata);
        }
        // Only the fixed server-generated title style vocabulary is accepted.
        const titleCss = typeof child.titleStyleCss === 'string' ? child.titleStyleCss : '';
        if (/^font-style:(normal|italic);text-decoration:(none|underline|line-through|underline line-through);$/.test(titleCss)) {
            name.style.fontStyle = titleCss.includes('font-style:italic;') ? 'italic' : 'normal';
            name.style.textDecoration = titleCss.split('text-decoration:')[1].replace(';','');
        }
        link.append(name);
        if (child.shared === true || child.sharedMaster === true) {
            const marker = document.createElement('sup');
            marker.className = 'workspace-reference-indicator';
            marker.textContent = child.shared === true ? 'ref' : 'orig';
            marker.title = (child.shared === true ? workspace.dataset.sharedReference : workspace.dataset.sharedMaster) || marker.textContent;
            marker.setAttribute('aria-label', marker.title);
            link.append(marker);
        }
        if (workspace.dataset.showTagIndicator === 'true' && child.hasTags === true) {
            const marker = document.createElement('sup');
            marker.className = 'workspace-tag-indicator';
            marker.textContent = '#';
            const tags = typeof child.tags === 'string' ? child.tags.trim() : '';
            const description = workspace.dataset.hasTags + (tags ? ': ' + tags : '');
            marker.title = description;
            marker.setAttribute('aria-label', description);
            link.append(marker);
        }
        line.append(fold, link);
        li.append(line);
        return li;
    }
    /** Loads only one branch, leaving other branches and scroll positions untouched. */
    async function toggle(li, forceOpen = false, signal) {
        if (stopped) return;
        const fold = li.querySelector(':scope > .workspace-tree-row > button');
        if (!fold || fold.disabled) return;
        let branch = li.querySelector(':scope > ul');
        if (!branch) {
            fold.disabled = true;
            try {
                const response = await request(url('/nodes/navigation/children', {fatherId: li.dataset.nodeId}), signal);
                const children = await response.json();
                if (signal?.aborted) return;
                branch = document.createElement('ul');
                branch.hidden = true;
                children.forEach(child => branch.append(row(child)));
                li.append(branch);
            } finally { fold.disabled = false; }
        }
        branch.hidden = forceOpen ? false : !branch.hidden;
        fold.textContent = branch.hidden ? '▸' : '▾';
        fold.setAttribute('aria-expanded', String(!branch.hidden));
        fold.setAttribute('aria-label', branch.hidden ? workspace.dataset.expand : workspace.dataset.collapse);
        if (branch.hidden) expanded.delete(li.dataset.nodeId); else expanded.add(li.dataset.nodeId);
        save();
    }
    function find(id) { return tree.querySelector('li[data-node-id="' + String(id).replace(/[^0-9]/g, '') + '"]'); }
    /** Scroll only the tree pane, without moving reading panes, the page or keyboard focus. */
    function scrollSelectionIntoView(id) {
        if (embedded || pane.clientHeight <= 0 || pane.clientWidth <= 0) return;
        const link = find(id)?.querySelector(':scope > .workspace-tree-row > a');
        if (!link) return;
        const box = pane.getBoundingClientRect(), target = link.getBoundingClientRect();
        const top = box.top + pane.clientTop, left = box.left + pane.clientLeft;
        const bottom = top + pane.clientHeight, right = left + pane.clientWidth;
        const margin = 4;
        if (target.top < top + margin || target.height > pane.clientHeight - margin * 2)
            pane.scrollTop += target.top - top - margin;
        else if (target.bottom > bottom - margin)
            pane.scrollTop += target.bottom - bottom + margin;
        if (target.left < left + margin || target.width > pane.clientWidth - margin * 2)
            pane.scrollLeft += target.left - left - margin;
        else if (target.right > right - margin)
            pane.scrollLeft += target.right - right + margin;
    }
    function markSelected(id) {
        savedSearches?.markSelected(id);
        tree.querySelectorAll('[aria-current]').forEach(link => link.removeAttribute('aria-current'));
        const li = find(id);
        if (li) li.querySelector(':scope > .workspace-tree-row > a').setAttribute('aria-current', 'page');
        scrollSelectionIntoView(id);
    }
    /** Rebuilds loaded branches only after an external tree/title change, retaining expansion and scroll state. */
    async function refreshNavigation(active) {
        const response = await request(url('/nodes/navigation/revision'), active.signal);
        const revision = (await response.json()).revision;
        if (active !== controller) throw new DOMException('Superseded', 'AbortError');
        return navigationRevision.check(revision, async () => {
            const roots = await request(url('/nodes/navigation/children', {fatherId: 0}), active.signal);
            const children = await roots.json();
            if (active !== controller) throw new DOMException('Superseded', 'AbortError');
            const top = pane.scrollTop, left = pane.scrollLeft;
            const pending = new Set(expanded);
            tree.replaceChildren(); children.forEach(child => tree.append(row(child)));
            let progress;
            do {
                progress = false;
                for (const id of [...pending]) {
                    const li = find(id);
                    if (!li) continue;
                    pending.delete(id); progress = true;
                    await toggle(li, true, active.signal);
                    if (active !== controller) throw new DOMException('Superseded', 'AbortError');
                }
            } while (progress && pending.size);
            pane.scrollTop = top; pane.scrollLeft = left;
        });
    }
    /** Fetches server-rendered content with existing role, CSRF and tenant safeguards. */
    async function select(id, push = true, reveal = false) {
        if (stopped || inlineEditor&&!inlineEditor.beforeNavigate()) return;
        controller?.abort();
        const active = new AbortController();
        controller = active;
        content.setAttribute('aria-busy', 'true');
        status.textContent = workspace.dataset.loading;
        split?.message(workspace.dataset.loading);
        try {
            const treeChanged = await refreshNavigation(active);
            const response = await request(url('/tree/content/' + id), active.signal);
            const html = await response.text();
            if (active !== controller || stopped) return;
            const parsed = new DOMParser().parseFromString(html, 'text/html');
            const fragment = parsed.querySelector('.workspace-node');
            if (!fragment) throw new Error('fragment');
            fragment.querySelectorAll('a[href]').forEach(link => {
                const target = new URL(link.getAttribute('href'), location.origin);
                if (target.origin === location.origin && !link.getAttribute('href').startsWith('#')) {
                    target.searchParams.set('_tenantView', token);
                    link.href = target.pathname + target.search + target.hash;
                }
            });
            content.replaceChildren(document.importNode(fragment, true));
            content.scrollTop = 0;
            updateScrollTopButton();
            content.querySelectorAll('.workspace-rendered img:not(.sc-inline-icon)').forEach(image => {
                image.tabIndex = 0;
                image.title = image.title || workspace.dataset.imageTitle;
            });
            const template = content.querySelector('template[data-workspace-status]');
            status.replaceChildren(template.content.cloneNode(true));
            state.selected = Number(id);
            document.title = fragment.dataset.nodeTitle + ' — SweetCherry';
            if (push) {historyIndex++;history.pushState(historyState(id), '', url('/tree', {nodeId: id}));}
            document.dispatchEvent(new CustomEvent('sweetcherry:content-loaded', {detail: {root: content}}));
            if (reveal || treeChanged) {
                const path = content.querySelector('[data-path-ids]')?.dataset.pathIds || '';
                for (const ancestor of path.split(',').filter(part => /^\d+$/.test(part) && Number(part) !== Number(id))) {
                    if (active !== controller) return;
                    const li = find(ancestor);
                    if (li) await toggle(li, true, active.signal);
                }
            }
            if (active === controller) {
                markSelected(id); save();
                split?.loaded(Number(id),fragment.dataset.nodeTitle,content.querySelector('[data-path-ids]')?.dataset.pathIds||'');
            }
        } catch (error) {
            // A deleted node may still be selected in this tab or in an old URL; keep the session usable.
            if (error.status === 404 && Number(id) !== 0 && !stopped && active === controller) {
                state.selected = 0;
                expanded.delete(String(id));
                save();
                history.replaceState(historyState(0), '', url('/tree', {nodeId: 0}));
                await select(0, false, false);
                if (!stopped) {status.textContent = workspace.dataset.missing;split?.message(workspace.dataset.missing);}
                return;
            }
            if (error.name !== 'AbortError'  && !stopped && active === controller) {status.textContent = workspace.dataset.error;split?.message(workspace.dataset.error);}
        } finally { if (active === controller) content.removeAttribute('aria-busy'); }
    }
    workspace.addEventListener('click', event => {
        const contentImage = event.target.closest('.workspace-rendered img:not(.sc-inline-icon)');
        if (contentImage && event.button === 0 && !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) {
            event.preventDefault(); openContentImage(contentImage); return;
        }
        if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        const link = event.target.closest('a[href]');
        if (!link || link.target === '_blank' || link.hasAttribute('download')) return;
        if(link.hasAttribute('data-tree-edit')){
            event.preventDefault();
            if(!stopped&&!inlineEditor.open(link.href,state.selected))status.textContent=workspace.dataset.editorBusy;
            return;
        }
        const target = new URL(link.href, location.href);
        if (target.origin !== location.origin) return;
        const match = target.pathname.match(/^\/nodes\/(\d+)$/);
        const id = match ? match[1] : target.pathname === '/tree' ? target.searchParams.get('nodeId') || '0' : null;
        if (id !== null && /^\d+$/.test(id)) { event.preventDefault(); split.navigate(id, true, !pane.contains(link)||Boolean(savedSearchBox?.contains(link))); }
    });
    window.SweetCherryTreeKeyboard?.install({tree, select:id=>split.navigate(id, true, false), toggle,
        stopped:()=>stopped, onError:()=>{if(!stopped)status.textContent=workspace.dataset.error;}});
    document.addEventListener('sweetcherry:node-renamed',event=>{
        if(event.detail?.id===String(state.selected))select(state.selected,false,false);
    });
    window.addEventListener('popstate', event => {
        if(restoringHistory){restoringHistory=false;return;}
        const next=Number.isInteger(event.state?.scTreeIndex)?event.state.scTreeIndex:null;
        if(inlineEditor?.active()&&!inlineEditor.canLeave()){
            if(next!==null&&next!==historyIndex){restoringHistory=true;history.go(historyIndex-next);}
            else history.replaceState(historyState(state.selected),'',url('/tree',{nodeId:state.selected}));
            return;
        }
        historyIndex=next??0;
        select(new URL(location.href).searchParams.get('nodeId')||'0',false,true);
    });
    pane.addEventListener('scroll', save, {passive: true});

    function setWidth(value) {
        const reserve=document.getElementById('workspace-readers')?.dataset.splitOpen==='true'?Math.min(600,workspace.clientWidth*.6):28;
        const maximum = Math.max(20, Math.min(1900, workspace.clientWidth - reserve));
        const requested = Number.isFinite(Number(value)) ? Number(value) : defaultWidth;
        state.width = Math.round(Math.max(20, Math.min(maximum, requested)));
        workspace.style.setProperty('--tree-width', state.width + 'px');
        splitter.setAttribute('aria-valuenow', String(state.width));
        splitter.setAttribute('aria-valuemax', String(maximum));
    }
    splitter.addEventListener('pointerdown', event => {
        splitter.setPointerCapture(event.pointerId);
        document.body.classList.add('resizing');
    });
    splitter.addEventListener('pointermove', event => {
        if (splitter.hasPointerCapture(event.pointerId)) setWidth(event.clientX - workspace.getBoundingClientRect().left);
    });
    function rememberWidth() {
        preferredWidth = state.width;
        try { localStorage.setItem(widthKey, String(preferredWidth)); } catch (_) { }
        save();
    }
    function endResize() { document.body.classList.remove('resizing'); rememberWidth(); }
    splitter.addEventListener('pointerup', endResize);
    splitter.addEventListener('pointercancel', endResize);
    splitter.addEventListener('keydown', event => {
        if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
            event.preventDefault(); setWidth(state.width + (event.key === 'ArrowRight' ? 20 : -20)); rememberWidth();
        }
    });
    window.addEventListener('resize', () => setWidth(preferredWidth));
    window.addEventListener('sweetcherry:split-layout', () => setWidth(preferredWidth));
    window.addEventListener('storage', event => {
        if (event.key === widthKey || event.key === null) {
            preferredWidth = preferred(event.newValue);
            setWidth(preferredWidth);
        }
    });
    /** Highlight the active pane's path without replacing either pane's content. */
    async function revealSelection(id, path) {
        if(stopped)return;
        controller?.abort();const active=new AbortController();controller=active;
        content.removeAttribute('aria-busy');
        await refreshNavigation(active);
        for(const ancestor of path.split(',').filter(part=>/^\d+$/.test(part)&&Number(part)!==Number(id))){
            if(active!==controller)return;const li=find(ancestor);if(li)await toggle(li,true,active.signal);
        }
        if(active===controller){markSelected(id);save();}
    }
    let resolveReady;const ready=new Promise(resolve=>{resolveReady=resolve;});
    inlineEditor=window.SweetCherryTreeEditing.install({workspace,content,token,getSelected:()=>state.selected,
        async onSaved(id,scroll){
            await select(id,false,false);
            const scroller=content.querySelector('.workspace-rendered');
            if(scroller){scroller.scrollTop=scroll.top;scroller.scrollLeft=scroll.left;scroller.focus({preventScroll:true});}
        }});
    window.SweetCherryWorkspace={editorActive:()=>inlineEditor.active(),canLeaveEditor:()=>inlineEditor.canLeave(),invalidateEditor:message=>inlineEditor.invalidate(message),selected:()=>state.selected,select:id=>ready.then(()=>select(id,true,true)),
        status:()=>content.querySelector('template[data-workspace-status]')?.content,
        move:direction=>{
            if(stopped||inlineEditor.active()||!['UP','DOWN','LEFT','RIGHT'].includes(direction))return;
            const form=content.querySelector('[data-node-move]');
            const button=form?.querySelector('[data-move="'+direction+'"]');
            if(form?.dataset.moveReady==='ready'&&button&&!button.disabled)form.requestSubmit(button);
        }};
    const split=window.SweetCherrySplitView.install({workspace,token,getSelected:()=>state.selected,selectLocal:select,reveal:revealSelection,stop});
    const savedSearchBox=document.getElementById('workspace-saved-searches');
    const savedSearches=!embedded&&savedSearchBox&&window.SweetCherryTreeSavedSearches
        ?window.SweetCherryTreeSavedSearches.install({box:savedSearchBox,request,url,row,keyboard:window.SweetCherryTreeKeyboard,select:id=>split.navigate(id,true,true)}):null;
    /** Restores expanded branches only within this browser tab and selected CTB. */
    async function initialize() {
        setWidth(preferredWidth);
        try {
            const revisionResponse = await request(url('/nodes/navigation/revision'));
            await navigationRevision.check((await revisionResponse.json()).revision, async () => {});
            const response = await request(url('/nodes/navigation/children', {fatherId: 0}));
            const children = await response.json();
            children.forEach(child => tree.append(row(child)));
            const top = state.top, left = state.left;
            for (const id of [...expanded]) { const li = find(id); if (li) await toggle(li, true); }
            const query = new URL(location.href).searchParams;
            const id = query.has('nodeId') ? workspace.dataset.initialNode : state.selected;
            await select(/^\d+$/.test(String(id)) ? id : 0, false, true);
            pane.scrollTop = top; pane.scrollLeft = left;
            scrollSelectionIntoView(state.selected); save();
            history.replaceState(historyState(state.selected), '', url('/tree', {nodeId: state.selected}));
            split.ready();
            savedSearches?.reload();
            if(workspace.dataset.focusNode===String(state.selected)){
                if(embedded)split.restoreFocus(state.selected);
                else window.SweetCherryTreeKeyboard?.focusNode(tree,workspace.dataset.focusNode);
            }
        } catch (_) { if (!stopped) {status.textContent = workspace.dataset.error;split?.message(workspace.dataset.error);} }
    }
    initialize().finally(resolveReady);
})();
