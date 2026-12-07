(function () {
    'use strict';
    const root = document.getElementById('d-workspace');
    const body = document.getElementById('d-body');
    const screen = root.dataset.screen;
    const menu=document.getElementById('d-menu');
    menu.addEventListener('click',()=>{const open=document.body.classList.toggle('d-menu-open');menu.setAttribute('aria-expanded',String(open));menu.textContent=open?'关闭菜单':'后台菜单';});
    const state = {page: 1, size: 20, keyword: '', status: '', days: 7};
    let rows = [], editId = null, chartData = null;
    const canManage = root.dataset[screen === 'comments' ? 'commentManage' : screen === 'sensitive' ? 'sensitiveManage' : 'recycleManage'] === 'true';
    const descriptions = {
        comments: '检索访客留言、处理违规评论。隐藏主评论后，其回复也不会出现在门户；删除主评论会同时删除回复。',
        sensitive: '词库变更提交后实时生效。替换词自动脱敏，拦截词拒绝发表；昵称与正文均参与检查。',
        recycle: '恢复后回到草稿并清除定时发布设置。彻底删除会清理文章、历史、审核及评论，无法恢复。',
        dashboard: '查看当前内容规模、发布趋势与访问排行。数据来自实际数据库，统计不含回收站文章。'
    };
    document.getElementById('d-description').textContent = descriptions[screen];
    root.querySelectorAll('.d-nav a').forEach(a => {
        if (new URL(a.href).pathname === location.pathname) a.setAttribute('aria-current', 'page');
    });
    const el = (tag, text, cls) => {
        const n = document.createElement(tag);
        if (text !== undefined) n.textContent = text;
        if (cls) n.className = cls;
        return n;
    };
    const button = (text, action) => {
        const b = el('button', text, 'btn btn-default');
        b.type = 'button'; b.addEventListener('click', () => run(action)); return b;
    };
    async function run(action) {
        try { document.getElementById('d-message').textContent = ''; await action(); }
        catch (error) {
            const text=error.msg || error.message || '操作失败，请重试';
            document.getElementById('d-message').textContent=text;
            const dialog=document.querySelector('dialog[open]');
            if(dialog){let note=dialog.querySelector('[role=alert]');if(!note){note=el('p');note.setAttribute('role','alert');dialog.prepend(note);}note.textContent=text;}
        }
    }
    const endpoint = () => screen === 'comments' ? '/api/admin/comments' : screen === 'sensitive' ? '/api/admin/sensitive' : '/api/admin/recycle/articles';
    function toolbar() {
        const bar = el('form', undefined, 'd-toolbar');
        const search = el('input'); search.type = 'search'; search.placeholder = screen === 'recycle' ? '搜索文章标题' : screen === 'sensitive' ? '搜索敏感词' : '搜索昵称或评论';
        search.setAttribute('aria-label', search.placeholder); search.value = state.keyword; bar.append(search);
        let filter;
        if (screen === 'comments') {
            filter = el('select'); filter.setAttribute('aria-label', '评论状态');
            [['', '全部状态'], ['1', '显示'], ['0', '隐藏']].forEach(([v,t]) => { const o = el('option',t); o.value = v; filter.append(o); });
            filter.value = state.status; bar.append(filter);
        }
        const submit = el('button','查询','btn btn-default'); submit.type='submit'; bar.append(submit);
        bar.addEventListener('submit', e => { e.preventDefault(); state.keyword=search.value.trim(); state.status=filter ? filter.value : ''; state.page=1; run(load); });
        if (screen === 'sensitive' && canManage) {
            bar.append(button('新增词条', () => edit(null)), button('批量导入', () => document.getElementById('d-import-dialog').showModal()));
        }
        if (screen === 'recycle' && canManage) {
            bar.append(button('恢复所选', () => recycleAction('restore', selected())), button('彻底删除所选', () => recycleAction('permanent', selected())));
        }
        return bar;
    }
    function selected() { return Array.from(body.querySelectorAll('input[name=article]:checked')).map(n=>Number(n.value)); }
    async function recycleAction(action, ids) {
        if (!ids.length) throw new Error('请先选择文章');
        if (!confirm(action === 'restore' ? '将所选文章恢复为草稿？' : '彻底删除文章及其关联数据？此操作无法恢复。')) return;
        const path='/api/admin/recycle/articles/'+action;
        if (action==='restore') await apiPost(path,{ids}); else await apiDelete(path,{ids});
        await load();
    }
    function edit(row) {
        editId = row ? row.id : null;
        const form=document.getElementById('d-form'); form.reset();
        form.elements.word.value=row ? row.word : '';
        form.elements.strategy.value=row ? row.strategy : 1;
        form.elements.replaceChar.value=row ? row.replaceChar : '***';
        document.getElementById('d-dialog-title').textContent = row ? '编辑敏感词' : '新增敏感词';
        document.querySelectorAll('#d-dialog [role=alert]').forEach(n=>n.remove());
        document.getElementById('d-dialog').showModal();
    }
    document.getElementById('d-form').addEventListener('submit', e => {
        e.preventDefault(); run(async () => {
            const f=e.target; const dto={word:f.elements.word.value.trim(),strategy:Number(f.elements.strategy.value),replaceChar:f.elements.replaceChar.value.trim()};
            if (editId) await apiPut('/api/admin/sensitive/'+editId,dto); else await apiPost('/api/admin/sensitive',dto);
            document.getElementById('d-dialog').close(); await load();
        });
    });
    document.getElementById('d-cancel').onclick=()=>document.getElementById('d-dialog').close();
    document.getElementById('d-import-cancel').onclick=()=>document.getElementById('d-import-dialog').close();
    document.getElementById('d-import-form').addEventListener('submit', e => {
        e.preventDefault(); run(async () => {
            const lines=e.target.elements.words.value.split(/\r?\n/).filter(x=>x.trim());
            const words=lines.map(line=>{
                const parts=line.split(',');
                if (parts.length>3) throw new Error('每行仅支持词语、策略、替换字符三列');
                return {word:parts[0].trim(),strategy:parts[1] ? Number(parts[1].trim()) : 1,replaceChar:parts[2] ? parts[2].trim() : '***'};
            });
            await apiPost('/api/admin/sensitive/import',{words}); document.getElementById('d-import-dialog').close(); await load();
        });
    });
    async function load() {
        body.setAttribute('aria-busy','true');
        try {
            if (screen === 'dashboard') { await dashboard(); return; }
            const result=await apiGet(endpoint(),{pageNum:state.page,pageSize:state.size,keyword:state.keyword,status:state.status});
            const data=result.data; rows=data.records;
            if (!rows.length && state.page>1) {state.page--; return await load();}
            body.replaceChildren(toolbar());
            if (!rows.length) body.append(el('div','当前条件下暂无记录。','d-empty'));
            else renderTable();
            const pager=el('div',undefined,'d-pager');
            pager.append(el('span','共 '+data.total+' 条 · 第 '+state.page+' / '+Math.max(1,data.pages)+' 页','d-muted'));
            const prev=button('上一页',()=>{state.page--;return load();});prev.disabled=state.page===1;
            const next=button('下一页',()=>{state.page++;return load();});next.disabled=state.page>=data.pages;
            pager.append(prev,next); body.append(pager);
        } finally { body.setAttribute('aria-busy','false'); }
    }
    function renderTable() {
        const wrap=el('div',undefined,'d-scroll'), table=el('table',undefined,'d-table');
        const headings=screen==='comments' ? ['评论者 / 文章','评论内容','状态','时间','操作'] : screen==='sensitive' ? ['敏感词','策略','替换字符','创建时间','操作'] : ['选择','文章标题','分类 / 创建人','移入时间','操作'];
        const thead=el('thead'), tr=el('tr'); headings.forEach(x=>tr.append(el('th',x)));thead.append(tr);table.append(thead);
        const tbody=el('tbody');
        rows.forEach(row=>{
            const tr=el('tr'), cells=headings.map(()=>el('td')); cells.forEach(c=>tr.append(c));
            if(screen==='comments') {
                cells[0].append(el('strong',row.nickname),el('small','文章 #'+row.articleId+' · '+(row.parentId ? '回复 #'+row.parentId : '主评论')));
                const link=el('a','查看评论区');link.href=CMS_CTX+'/portal/comments?articleId='+row.articleId;cells[0].append(link);
                cells[1].textContent=row.content;cells[1].className='d-content';
                cells[2].append(el('span',row.status===1?'显示':'隐藏','d-tag'+(row.status===1?'':' hidden')));
                cells[3].textContent=row.createTime || '—';
                if(canManage) cells[4].append(button(row.status===1?'隐藏':'显示',async()=>{await apiPut('/api/admin/comments/'+row.id+'/status',{status:row.status===1?0:1});await load();}),button('删除',async()=>{if(confirm('删除该评论及其回复？')){await apiDelete('/api/admin/comments/'+row.id);await load();}}));
            } else if(screen==='sensitive') {
                cells[0].textContent=row.word;cells[1].append(el('span',row.strategy===2?'拦截':'替换','d-tag'));cells[2].textContent=row.strategy===2?'—':row.replaceChar;cells[3].textContent=row.createTime || '—';
                if(canManage) cells[4].append(button('编辑',()=>edit(row)),button('删除',async()=>{if(confirm('删除此词条？')){await apiDelete('/api/admin/sensitive/'+row.id);await load();}}));
            } else {
                if(canManage){const check=el('input');check.type='checkbox';check.name='article';check.value=row.id;check.setAttribute('aria-label','选择 '+row.title);cells[0].append(check);}
                cells[1].textContent=row.title;cells[1].className='d-content';cells[2].append(el('span',row.categoryName || '—'),el('small',row.createBy || '—'));cells[3].textContent=row.updateTime || '—';
                if(canManage) cells[4].append(button('恢复',()=>recycleAction('restore',[row.id])),button('彻底删除',()=>recycleAction('permanent',[row.id])));
            }
            if(!canManage) cells[4].textContent='只读';
            tbody.append(tr);
        });
        table.append(tbody);wrap.append(table);body.append(wrap);
    }
    async function dashboard() {
        const {data}=await apiGet('/api/admin/dashboard/stats',{days:state.days}); chartData=data;
        body.replaceChildren();
        const toolbar=el('div',undefined,'d-toolbar');
        [7,30].forEach(days=>{const b=button('近 '+days+' 天',()=>{state.days=days;return load();});b.setAttribute('aria-pressed',days===state.days);toolbar.append(b);});body.append(toolbar);
        const kpis=el('div',undefined,'d-kpis');
        [['已发布文章',data.publishedCount],['待审核文章',data.pendingCount],['全站总浏览量',data.totalViews],['今日新增评论',data.todayComments]].forEach(([label,value])=>{const item=el('div');item.append(el('span',label),el('strong',Number(value).toLocaleString()));kpis.append(item);});body.append(kpis);
        const charts=el('div',undefined,'d-charts');
        const trend=el('section',undefined,'d-panel');trend.append(el('h2','发布趋势'));
        const line=el('canvas');line.id='d-line';line.setAttribute('role','img');line.setAttribute('aria-label','每日发布数量：'+data.trend.map(x=>x.label+' '+x.value+'篇').join('；'));trend.append(line,el('p','按当前文章发布时间汇总，包含已下架文章；不是完整状态变更事件数。','d-chart-note'));charts.append(trend);
        const category=el('section',undefined,'d-panel');category.append(el('h2','已发布文章分类占比'));
        const pie=el('canvas');pie.id='d-pie';pie.setAttribute('role','img');pie.setAttribute('aria-label',data.categories.map(x=>x.label+' '+x.value+'篇').join('；') || '暂无已发布文章');category.append(pie);
        const legend=el('ul',undefined,'d-legend');legend.id='d-legend';category.append(legend);charts.append(category);body.append(charts);
        const hot=el('section',undefined,'d-panel d-hot');hot.append(el('h2','热门文章 Top 10'));
        if(!data.hotArticles.length) hot.append(el('p','暂无可公开访问的文章。','d-muted'));
        const max=Math.max(1,...data.hotArticles.map(x=>x.viewCount));
        data.hotArticles.forEach(row=>{const r=el('div',undefined,'d-hot-row'),a=el('a',row.title);a.href=CMS_CTX+'/portal/article/'+row.id;
            const track=el('div',undefined,'d-bar'),bar=el('span');bar.style.width=(row.viewCount/max*100)+'%';track.append(bar);r.append(a,track,el('span',Number(row.viewCount).toLocaleString(),'d-num'));hot.append(r);});body.append(hot);
        drawCharts();
    }
    function canvas(id) {
        const n=document.getElementById(id),dpr=window.devicePixelRatio||1,w=n.clientWidth,h=220;
        n.width=w*dpr;n.height=h*dpr;const c=n.getContext('2d');c.scale(dpr,dpr);c.font='12px system-ui';return {c,w,h};
    }
    function drawCharts() {
        if(!chartData || !document.getElementById('d-line')) return;
        let {c,w,h}=canvas('d-line');const data=chartData.trend,left=36,right=14,top=16,bottom=32;
        const high=Math.max(4,Math.ceil(Math.max(...data.map(x=>x.value),0)/4)*4);
        c.strokeStyle='#e3e8ed';c.fillStyle='#586a78';
        for(let i=0;i<=4;i++){const y=top+(h-top-bottom)*i/4;c.beginPath();c.moveTo(left,y);c.lineTo(w-right,y);c.stroke();c.fillText(String(high-high*i/4),2,y+4);}
        c.strokeStyle='#317eaa';c.lineWidth=2;c.beginPath();data.forEach((p,i)=>{const x=left+(w-left-right)*i/(data.length-1),y=top+(h-top-bottom)*(1-p.value/high);if(i===0)c.moveTo(x,y);else c.lineTo(x,y);});c.stroke();
        c.fillStyle='#586a78';const step=Math.ceil((data.length-1)/Math.max(2,Math.floor(w/90)));data.forEach((p,i)=>{if(i%step===0){const x=left+(w-left-right)*i/(data.length-1);c.fillText(p.label.slice(5),Math.min(x,w-40),h-8);}});
        ({c,w,h}=canvas('d-pie'));const counts=chartData.categories.slice();
        if(counts.length>5){const tail=counts.splice(4);counts.push({label:'其他',value:tail.reduce((a,x)=>a+x.value,0)});}
        const total=counts.reduce((a,x)=>a+x.value,0),colors=['#317eaa','#6299b7','#91b5c9','#b8ceda','#dae5eb'];
        const legend=document.getElementById('d-legend');legend.replaceChildren();let angle=-Math.PI/2;
        if(!total){c.fillStyle='#5f6c79';c.fillText('暂无已发布文章',Math.max(8,w/2-45),110);return;}
        counts.forEach((p,i)=>{const next=angle+p.value/total*Math.PI*2;c.beginPath();c.moveTo(w/2,h/2);c.arc(w/2,h/2,82,angle,next);c.closePath();c.fillStyle=colors[i];c.fill();angle=next;
            const li=el('li'),swatch=el('i');swatch.style.background=colors[i];li.append(swatch,el('span',p.label),el('b',p.value+' · '+(p.value/total*100).toFixed(1)+'%'));legend.append(li);});
    }
    let timer;window.addEventListener('resize',()=>{clearTimeout(timer);timer=setTimeout(drawCharts,150);});
    document.getElementById('d-refresh').onclick=()=>run(load);
    run(load);
})();
