/* C 模块只需加载此脚本即可复用已有 #cms-comment-mount；D 不修改 C 的详情页。 */
(function () {
    'use strict';
    const mount=document.getElementById('cms-comment-mount');if(!mount)return;
    const articleId=Number(mount.dataset.articleId || new URLSearchParams(location.search).get('articleId'));
    const back=document.getElementById('d-back-article');if(back)back.href=CMS_CTX+'/portal/article/'+articleId;
    let page=1,parentId=0,submitting=false;
    const make=(tag,text)=>{const n=document.createElement(tag);if(text!==undefined)n.textContent=text;return n;};
    const message=make('p');message.setAttribute('role','status');
    const list=make('div'),pager=make('div'),form=make('form');form.className='d-comment-form';
    const target=make('p');target.className='d-reply-target';
    const nickLabel=make('label','昵称'),nickname=make('input');nickname.name='nickname';nickname.required=true;nickname.maxLength=50;nickLabel.append(nickname);
    const textLabel=make('label','评论内容'),content=make('textarea');content.name='content';content.required=true;content.maxLength=1000;content.rows=4;textLabel.append(content);
    const send=make('button','发表评论');send.type='submit';const cancel=make('button','取消回复');cancel.type='button';cancel.hidden=true;
    cancel.onclick=()=>{parentId=0;target.textContent='';cancel.hidden=true;};
    form.append(target,nickLabel,textLabel,send,cancel);mount.replaceChildren(message,list,pager,form);
    async function request(method,body) {
        const response=await fetch(CMS_CTX+'/api/portal/comments'+(method==='GET'?'?articleId='+articleId+'&pageNum='+page:''),{
            method,credentials:'same-origin',headers:{'Accept':'application/json','Content-Type':'application/json'},body:body?JSON.stringify(body):undefined});
        const result=await response.json();if(!response.ok||result.code!==200)throw new Error(result.msg||'请求失败');return result.data;
    }
    function renderComment(row,isReply) {
        const item=make('article');item.className='d-comment';item.append(make('strong',row.nickname));
        const time=make('time',row.createTime||'');item.append(time);
        if(isReply&&row.replyToNickname)item.append(make('p','回复 '+row.replyToNickname));
        item.append(make('p',row.content));const reply=make('button','回复');reply.type='button';reply.onclick=()=>{parentId=row.id;target.textContent='正在回复 '+row.nickname;cancel.hidden=false;content.focus();};item.append(reply);
        if(row.replies&&row.replies.length){const children=make('div');children.className='d-replies';row.replies.forEach(r=>children.append(renderComment(r,true)));item.append(children);}
        return item;
    }
    async function load() {
        try {
            message.textContent='正在加载评论…';const data=await request('GET');list.replaceChildren();
            data.records.forEach(row=>list.append(renderComment(row,false)));
            message.textContent=data.total ? '共 '+data.total+' 条主评论' : '暂无评论，欢迎留言讨论。';
            pager.replaceChildren();const prev=make('button','上一页'),next=make('button','下一页');prev.disabled=page<=1;next.disabled=page>=data.pages;
            prev.onclick=()=>{page--;load();};next.onclick=()=>{page++;load();};pager.append(prev,make('span',' 第 '+page+' 页 '),next);
        }catch(e){message.textContent=e.message;}
    }
    form.addEventListener('submit',async e=>{
        e.preventDefault();if(submitting)return;submitting=true;send.disabled=true;
        try{await request('POST',{articleId,parentId,nickname:nickname.value.trim(),content:content.value.trim()});content.value='';cancel.click();page=1;await load();}
        catch(error){message.textContent=error.message;}finally{submitting=false;send.disabled=false;}
    });
    if(!Number.isSafeInteger(articleId)||articleId<=0){message.textContent='请从有效的文章链接进入评论区。';form.hidden=true;}else load();
})();
