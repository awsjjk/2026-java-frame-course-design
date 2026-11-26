(function () {
  const { esc, badge, toast, openModal, renderPagination, money, normalizePage } = window.PetCareUI;
  const Api = window.PetCareApi;
  const C = window.PetCareConstants;

  // ==================== 1. 药品与耗材库存 ====================
  async function renderInventory(container, user) {
    const canManage = ['STAFF', 'ADMIN'].includes(user.roleCode);
    const state = { pageNum: 1, pageSize: 10, category: '', keyword: '', lowStockOnly: '' };

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">药品与耗材库存</span>
          <div class="actions-cell">
            ${canManage ? '<button id="view-stock-logs-btn" class="btn btn-outline btn-sm" type="button">出入库流水</button>' : ''}
            ${canManage ? '<button id="add-inv-btn" class="btn btn-primary btn-sm" type="button">+ 新增药品/耗材</button>' : ''}
          </div>
        </div>
        <div class="toolbar">
          <select id="inv-cat">
            <option value="">全部分类</option>
            ${Object.entries(C.INVENTORY_CATEGORY).map(([k, v]) => `<option value="${k}">${esc(v)}</option>`).join('')}
          </select>
          <input id="inv-kw" type="text" placeholder="品名 / SKU 编码" />
          <label style="display:flex;align-items:center;gap:6px;font-size:13px;cursor:pointer;">
            <input id="inv-low" type="checkbox" style="width:auto" /> 仅看低库存预警
          </label>
          <button id="inv-search-btn" class="btn btn-outline btn-sm" type="button">查询</button>
        </div>
        <div class="table-wrap" id="inv-table-wrap"></div>
        <div id="inv-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listInventory(state));
        const wrap = container.querySelector('#inv-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无库存数据</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead><tr><th>SKU</th><th>品名</th><th>分类</th><th>规格/单位</th><th>单价</th><th>库存 / 阈值</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                ${res.list.map((it) => {
                  const isLow = Number(it.stockQty) <= Number(it.warningThreshold);
                  return `
                    <tr>
                      <td><code>${esc(it.skuCode)}</code></td>
                      <td><strong>${esc(it.itemName)}</strong></td>
                      <td>${esc(C.INVENTORY_CATEGORY[it.category] || it.category)}</td>
                      <td>${esc(it.spec || '-')} / ${esc(it.unit)}</td>
                      <td>${money(it.unitPrice)}</td>
                      <td><span class="badge ${isLow ? 'badge-red' : 'badge-green'}">${it.stockQty}</span> / ${it.warningThreshold}</td>
                      <td>${it.status === 1 ? '<span class="badge badge-green">上架</span>' : '<span class="badge badge-gray">下架</span>'}</td>
                      <td class="actions-cell">
                        ${canManage ? `<button class="btn btn-primary btn-sm" data-in="${it.itemId}" data-name="${esc(it.itemName)}">入库</button>` : ''}
                        ${canManage ? `<button class="btn btn-warning btn-sm" data-adj="${it.itemId}" data-name="${esc(it.itemName)}">调减</button>` : ''}
                        ${canManage ? `<button class="btn btn-outline btn-sm" data-edit="${it.itemId}">编辑</button>` : ''}
                      </td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          `;

          wrap.querySelectorAll('[data-in]').forEach((btn) => {
            btn.addEventListener('click', () => openStockChangeModal(Number(btn.dataset.in), btn.dataset.name, true, load));
          });
          wrap.querySelectorAll('[data-adj]').forEach((btn) => {
            btn.addEventListener('click', () => openStockChangeModal(Number(btn.dataset.adj), btn.dataset.name, false, load));
          });
          wrap.querySelectorAll('[data-edit]').forEach((btn) => {
            const item = res.list.find((x) => Number(x.itemId) === Number(btn.dataset.edit));
            btn.addEventListener('click', () => openInventoryModal(item, load));
          });
        }
        renderPagination(container.querySelector('#inv-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#inv-search-btn').addEventListener('click', () => {
      state.category = container.querySelector('#inv-cat').value;
      state.keyword = container.querySelector('#inv-kw').value.trim();
      state.lowStockOnly = container.querySelector('#inv-low').checked ? true : '';
      state.pageNum = 1;
      load();
    });

    const addBtn = container.querySelector('#add-inv-btn');
    if (addBtn) addBtn.addEventListener('click', () => openInventoryModal(null, load));

    const logsBtn = container.querySelector('#view-stock-logs-btn');
    if (logsBtn) logsBtn.addEventListener('click', openStockLogsModal);

    load();
  }

  function openInventoryModal(item, onDone) {
    const isEdit = Boolean(item);
    openModal({
      title: isEdit ? `编辑药品：${item.itemName}` : '新增药品 / 耗材',
      bodyHtml: `
        <form id="inv-form">
          <div class="form-grid-2">
            <div class="form-group"><label>SKU 编码 *</label><input name="skuCode" required ${isEdit ? 'readonly' : ''} value="${esc(item ? item.skuCode : '')}" /></div>
            <div class="form-group"><label>品名 *</label><input name="itemName" required value="${esc(item ? item.itemName : '')}" /></div>
          </div>
          <div class="form-grid-3">
            <div class="form-group"><label>分类 *</label>
              <select name="category">
                ${Object.entries(C.INVENTORY_CATEGORY).map(([k, v]) => `<option value="${k}" ${item && String(item.category) === k ? 'selected' : ''}>${esc(v)}</option>`).join('')}
              </select>
            </div>
            <div class="form-group"><label>计量单位 *</label><input name="unit" required value="${esc(item ? item.unit : '盒')}" /></div>
            <div class="form-group"><label>单价 (元) *</label><input type="number" step="0.01" min="0" name="unitPrice" required value="${esc(item ? item.unitPrice : '0.00')}" /></div>
          </div>
          <div class="form-grid-3">
            <div class="form-group"><label>规格</label><input name="spec" value="${esc(item ? item.spec : '')}" /></div>
            <div class="form-group"><label>预警阈值 *</label><input type="number" min="0" name="warningThreshold" required value="${esc(item ? item.warningThreshold : '10')}" /></div>
            <div class="form-group"><label>上下架状态</label>
              <select name="status">
                <option value="1" ${!item || item.status === 1 ? 'selected' : ''}>上架</option>
                <option value="0" ${item && item.status === 0 ? 'selected' : ''}>下架</option>
              </select>
            </div>
          </div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '保存',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#inv-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.category = Number(payload.category);
            payload.unitPrice = Number(payload.unitPrice);
            payload.warningThreshold = Number(payload.warningThreshold);
            payload.status = Number(payload.status);
            try {
              if (isEdit) await Api.updateInventory(item.itemId, payload);
              else await Api.createInventory(payload);
              toast(isEdit ? '药品信息已更新' : '药品已创建', 'success');
              close();
              onDone();
            } catch (err) {
              toast(err.message, 'error');
            }
          }
        }
      ]
    });
  }

  function openStockChangeModal(itemId, itemName, isIn, onDone) {
    openModal({
      title: `${isIn ? '采购入库 / 盘盈' : '盘亏 / 报损调减'}：${itemName}`,
      bodyHtml: `
        <form id="stock-form">
          <div class="form-grid-2">
            <div class="form-group"><label>变动类型 *</label>
              <select name="changeType">
                ${isIn ? '<option value="1">采购入库</option><option value="3">盘盈调增</option>' : '<option value="4">盘亏/报损调减</option>'}
              </select>
            </div>
            <div class="form-group"><label>数量 (正整数) *</label><input type="number" min="1" name="quantity" required value="10" /></div>
          </div>
          <div class="form-group"><label>备注</label><input name="remark" placeholder="请输入入库单号或调减原因" /></div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '确认提交',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#stock-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.changeType = Number(payload.changeType);
            payload.quantity = Number(payload.quantity);
            try {
              if (isIn) await Api.stockIn(itemId, payload);
              else await Api.stockAdjust(itemId, payload);
              toast('库存变动成功', 'success');
              close();
              onDone();
            } catch (err) {
              toast(err.message, 'error');
            }
          }
        }
      ]
    });
  }

  async function openStockLogsModal() {
    try {
      const res = normalizePage(await Api.listStockLogs({ pageNum: 1, pageSize: 30 }));
      openModal({
        title: '最近出入库流水',
        large: true,
        bodyHtml: res.list.length ? `
          <div class="table-wrap">
            <table>
              <thead><tr><th>时间</th><th>药品</th><th>类型</th><th>变动</th><th>变动前 → 后</th><th>备注</th></tr></thead>
              <tbody>
                ${res.list.map((l) => `
                  <tr>
                    <td>${esc(l.createdAt || '-')}</td>
                    <td>${esc(l.itemName || `#${l.itemId}`)}</td>
                    <td>${esc(C.STOCK_CHANGE_TYPE[l.changeType] || l.changeType)}</td>
                    <td><strong>${l.changeQty > 0 ? `+${l.changeQty}` : l.changeQty}</strong></td>
                    <td>${l.beforeQty} → ${l.afterQty}</td>
                    <td>${esc(l.remark || '-')}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        ` : '<div class="empty-state">暂无出入库流水</div>',
        buttons: [{ text: '关闭', cls: 'btn-primary' }]
      });
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  // ==================== 2. 统一财务账单 ====================
  async function renderBills(container, user) {
    const state = { pageNum: 1, pageSize: 10, payStatus: '', bizType: '' };
    const canPay = ['OWNER', 'STAFF', 'ADMIN'].includes(user.roleCode);
    const isAdmin = user.roleCode === 'ADMIN';

    container.innerHTML = `
      <div class="card">
        <div class="card-header"><span class="card-title">统一财务账单与结算</span></div>
        <div class="toolbar">
          <select id="bl-status">
            <option value="">全部支付状态</option>
            <option value="0">待支付</option>
            <option value="1">已支付</option>
            <option value="2">已作废</option>
          </select>
          <select id="bl-biz">
            <option value="">全部来源</option>
            <option value="1">门诊诊疗</option>
            <option value="2">宠物寄养</option>
          </select>
          <button id="bl-search-btn" class="btn btn-outline btn-sm" type="button">查询</button>
        </div>
        <div class="table-wrap" id="bill-table-wrap"></div>
        <div id="bill-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listBills(state));
        const wrap = container.querySelector('#bill-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无账单记录</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead><tr><th>账单编号</th><th>来源</th><th>应付金额</th><th>状态</th><th>支付方式</th><th>生单时间</th><th>操作</th></tr></thead>
              <tbody>
                ${res.list.map((b) => `
                  <tr>
                    <td><code>${esc(b.billNo)}</code></td>
                    <td>${esc(C.BILL_BIZ_TYPE[b.bizType] || b.bizType)}</td>
                    <td><strong>${money(b.totalAmount)}</strong></td>
                    <td>${badge(C.PAY_STATUS, b.payStatus)}</td>
                    <td>${esc(C.PAY_METHOD[b.payMethod] || '-')}</td>
                    <td>${esc(b.createdAt || '-')}</td>
                    <td class="actions-cell">
                      <button class="btn btn-outline btn-sm" data-detail="${b.billId}">明细</button>
                      ${canPay && b.payStatus === 0 ? `<button class="btn btn-primary btn-sm" data-pay="${b.billId}" data-amt="${b.totalAmount}">支付核销</button>` : ''}
                      ${isAdmin && b.payStatus === 0 ? `<button class="btn btn-danger btn-sm" data-void="${b.billId}">作废</button>` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;

          wrap.querySelectorAll('[data-detail]').forEach((btn) => {
            btn.addEventListener('click', () => openBillDetailModal(Number(btn.dataset.detail)));
          });
          wrap.querySelectorAll('[data-pay]').forEach((btn) => {
            btn.addEventListener('click', () => openPayModal(Number(btn.dataset.pay), btn.dataset.amt, load));
          });
          wrap.querySelectorAll('[data-void]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              if (!window.confirm('确认作废该未支付账单？')) return;
              try {
                await Api.voidBill(Number(btn.dataset.void));
                toast('账单已作废', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
        }
        renderPagination(container.querySelector('#bill-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#bl-search-btn').addEventListener('click', () => {
      state.payStatus = container.querySelector('#bl-status').value;
      state.bizType = container.querySelector('#bl-biz').value;
      state.pageNum = 1;
      load();
    });

    load();
  }

  async function openBillDetailModal(billId) {
    try {
      const bill = await Api.getBillDetail(billId);
      const details = bill.details || bill.items || [];
      openModal({
        title: `账单详情：${bill.billNo || `#${billId}`}`,
        large: true,
        bodyHtml: `
          <dl class="detail-kv" style="margin-bottom:14px;">
            <dt>账单来源</dt><dd>${esc(C.BILL_BIZ_TYPE[bill.bizType] || bill.bizType)}</dd>
            <dt>总金额</dt><dd><strong>${money(bill.totalAmount)}</strong></dd>
            <dt>支付状态</dt><dd>${badge(C.PAY_STATUS, bill.payStatus)}</dd>
            <dt>支付时间</dt><dd>${esc(bill.paidAt || '-')}</dd>
          </dl>
          <div class="table-wrap">
            <table>
              <thead><tr><th>费用项</th><th>单价</th><th>数量/天数</th><th>小计</th></tr></thead>
              <tbody>
                ${details.length ? details.map((d) => `
                  <tr>
                    <td>${esc(d.feeName)}</td>
                    <td>${money(d.unitPrice)}</td>
                    <td>${d.quantity}</td>
                    <td><strong>${money(d.subtotalAmount)}</strong></td>
                  </tr>
                `).join('') : '<tr><td colspan="4" class="empty-state">暂无费用明细</td></tr>'}
              </tbody>
            </table>
          </div>
        `,
        buttons: [{ text: '关闭', cls: 'btn-primary' }]
      });
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  function openPayModal(billId, totalAmount, onDone) {
    openModal({
      title: `账单支付核销（应付 ${money(totalAmount)}）`,
      bodyHtml: `
        <form id="pay-form">
          <div class="form-group"><label>选择支付方式 *</label>
            <select name="payMethod">
              <option value="1">微信支付</option>
              <option value="2">支付宝</option>
              <option value="3">现金</option>
              <option value="4">刷卡</option>
            </select>
          </div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '确认支付',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const method = Number(body.querySelector('[name="payMethod"]').value);
            try {
              await Api.payBill(billId, method);
              toast('支付成功', 'success');
              close();
              onDone();
            } catch (err) {
              toast(err.message, 'error');
            }
          }
        }
      ]
    });
  }

  window.PetCarePages = window.PetCarePages || {};
  window.PetCarePages.inventory = renderInventory;
  window.PetCarePages.bills = renderBills;
})();
