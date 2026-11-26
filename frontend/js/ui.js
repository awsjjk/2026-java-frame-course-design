(function () {
  function esc(val) {
    if (val === undefined || val === null) return '';
    return String(val)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function toast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const el = document.createElement('div');
    el.className = `toast toast-${type}`;
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => {
      el.remove();
    }, 3400);
  }

  function badge(map, val, fallback = '未知') {
    const item = map && map[val];
    if (!item) return `<span class="badge badge-gray">${esc(fallback)}</span>`;
    return `<span class="badge ${item.cls}">${esc(item.text)}</span>`;
  }

  function openModal({ title, bodyHtml, large = false, buttons = [] }) {
    const backdrop = document.getElementById('modal-backdrop');
    const dialog = document.getElementById('modal-dialog');
    const titleEl = document.getElementById('modal-title');
    const bodyEl = document.getElementById('modal-body');
    const footerEl = document.getElementById('modal-footer');

    dialog.classList.toggle('modal-lg', Boolean(large));
    titleEl.textContent = title || '';
    bodyEl.innerHTML = bodyHtml || '';
    footerEl.innerHTML = '';

    buttons.forEach((btnCfg) => {
      const b = document.createElement('button');
      b.type = 'button';
      b.className = `btn ${btnCfg.cls || 'btn-outline'}`;
      b.textContent = btnCfg.text;
      b.addEventListener('click', () => {
        if (btnCfg.onClick) btnCfg.onClick(closeModal, bodyEl);
        else closeModal();
      });
      footerEl.appendChild(b);
    });

    backdrop.classList.remove('hidden');
  }

  function closeModal() {
    document.getElementById('modal-backdrop').classList.add('hidden');
    document.getElementById('modal-body').innerHTML = '';
    document.getElementById('modal-footer').innerHTML = '';
  }

  function renderPagination(container, pageData, onChange) {
    const total = Number(pageData && pageData.total ? pageData.total : 0);
    const pageNum = Number(pageData && pageData.pageNum ? pageData.pageNum : 1);
    const pageSize = Number(pageData && pageData.pageSize ? pageData.pageSize : 10);
    const totalPages = Math.max(1, Math.ceil(total / pageSize));

    container.innerHTML = `
      <div class="pagination">
        <span>共 ${total} 条记录 · 第 ${pageNum} / ${totalPages} 页</span>
        <div class="pagination-btns">
          <button type="button" class="btn btn-outline btn-sm" data-pg="prev" ${pageNum <= 1 ? 'disabled' : ''}>上一页</button>
          <button type="button" class="btn btn-outline btn-sm" data-pg="next" ${pageNum >= totalPages ? 'disabled' : ''}>下一页</button>
        </div>
      </div>
    `;
    const prev = container.querySelector('[data-pg="prev"]');
    const next = container.querySelector('[data-pg="next"]');
    if (prev) prev.addEventListener('click', () => onChange(pageNum - 1));
    if (next) next.addEventListener('click', () => onChange(pageNum + 1));
  }

  function bindImageUpload(container, inputName) {
    const fileInput = container.querySelector(`[data-upload-for="${inputName}"]`);
    const urlInput = container.querySelector(`[name="${inputName}"]`);
    const previewImg = container.querySelector(`[data-preview-for="${inputName}"]`);
    if (!fileInput || !urlInput) return;

    fileInput.addEventListener('change', async () => {
      const file = fileInput.files && fileInput.files[0];
      if (!file) return;
      try {
        const res = await window.PetCareApi.uploadFile(file);
        const path = typeof res === 'string' ? res : (res && (res.url || res.path)) || '';
        urlInput.value = path;
        if (previewImg && path) {
          previewImg.src = window.PetCareApi.resolveAssetUrl(path);
          previewImg.classList.remove('hidden');
        }
        toast('图片上传成功', 'success');
      } catch (err) {
        toast(err.message, 'error');
      } finally {
        fileInput.value = '';
      }
    });
  }

  function todayStr(offsetDays = 0) {
    const d = new Date();
    d.setDate(d.getDate() + offsetDays);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function money(v) {
    const n = Number(v || 0);
    return `¥${n.toFixed(2)}`;
  }

  function normalizePage(data) {
    if (Array.isArray(data)) {
      return { total: data.length, pageNum: 1, pageSize: data.length || 10, list: data };
    }
    return {
      total: Number((data && data.total) || 0),
      pageNum: Number((data && data.pageNum) || 1),
      pageSize: Number((data && data.pageSize) || 10),
      list: (data && data.list) || []
    };
  }

  window.PetCareUI = {
    esc,
    toast,
    badge,
    openModal,
    closeModal,
    renderPagination,
    bindImageUpload,
    todayStr,
    money,
    normalizePage
  };
})();
