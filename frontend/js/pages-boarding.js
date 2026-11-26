(function () {
  const { esc, badge, toast, openModal, renderPagination, bindImageUpload, todayStr, money, normalizePage } = window.PetCareUI;
  const Api = window.PetCareApi;
  const C = window.PetCareConstants;

  // ==================== 1. 寄养笼位与预订 ====================
  async function renderCages(container, user) {
    const canManage = ['STAFF', 'ADMIN'].includes(user.roleCode);
    const canBook = ['OWNER', 'STAFF'].includes(user.roleCode);

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">寄养笼位查询与预约</span>
          ${canManage ? '<button id="add-cage-btn" class="btn btn-primary btn-sm" type="button">+ 新增笼位</button>' : ''}
        </div>
        <div class="toolbar">
          <input id="cg-in" type="date" value="${todayStr()}" title="入住日期" />
          <input id="cg-out" type="date" value="${todayStr(2)}" title="离店日期" />
          <select id="cg-room">
            <option value="">全部房型</option>
            ${Object.entries(C.ROOM_TYPE).map(([k, v]) => `<option value="${k}">${esc(v)}</option>`).join('')}
          </select>
          <button id="cg-search-btn" class="btn btn-outline btn-sm" type="button">查询可用笼位</button>
        </div>
        <div class="table-wrap" id="cage-table-wrap"></div>
      </div>
    `;

    async function load() {
      try {
        const params = {
          checkInDate: container.querySelector('#cg-in').value,
          checkOutDate: container.querySelector('#cg-out').value,
          roomType: container.querySelector('#cg-room').value
        };
        const res = normalizePage(await Api.listAvailableCages(params));
        const wrap = container.querySelector('#cage-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">所选日期段暂无可用笼位</div>';
          return;
        }
        wrap.innerHTML = `
          <table>
            <thead><tr><th>编号</th><th>房型</th><th>适用物种</th><th>日单价</th><th>物理状态</th><th>设施描述</th><th>操作</th></tr></thead>
            <tbody>
              ${res.list.map((c) => `
                <tr>
                  <td><code>${esc(c.cageCode)}</code></td>
                  <td>${esc(C.ROOM_TYPE[c.roomType] || c.roomType)}</td>
                  <td>${esc(c.suitableSpecies)}</td>
                  <td>${money(c.dailyPrice)}/晚</td>
                  <td>${badge(C.CAGE_STATUS, c.status)}</td>
                  <td>${esc(c.description || '-')}</td>
                  <td class="actions-cell">
                    ${canBook && c.status !== 0 ? `<button class="btn btn-primary btn-sm" data-book="${c.cageId}" data-code="${esc(c.cageCode)}">预订寄养</button>` : ''}
                    ${canManage ? `<button class="btn btn-outline btn-sm" data-edit="${c.cageId}">编辑</button>` : ''}
                    ${canManage && c.status === 3 ? `<button class="btn btn-warning btn-sm" data-status="${c.cageId}" data-next="1">消毒完成</button>` : ''}
                    ${canManage && c.status === 1 ? `<button class="btn btn-outline btn-sm" data-status="${c.cageId}" data-next="0">停用</button>` : ''}
                    ${canManage && c.status === 0 ? `<button class="btn btn-outline btn-sm" data-status="${c.cageId}" data-next="1">启用</button>` : ''}
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        `;

        wrap.querySelectorAll('[data-book]').forEach((btn) => {
          btn.addEventListener('click', () => openBookBoardingModal(
            Number(btn.dataset.book),
            btn.dataset.code,
            container.querySelector('#cg-in').value,
            container.querySelector('#cg-out').value,
            load
          ));
        });
        wrap.querySelectorAll('[data-edit]').forEach((btn) => {
          const cage = res.list.find((x) => Number(x.cageId) === Number(btn.dataset.edit));
          btn.addEventListener('click', () => openCageModal(cage, load));
        });
        wrap.querySelectorAll('[data-status]').forEach((btn) => {
          btn.addEventListener('click', async () => {
            try {
              await Api.updateCageStatus(Number(btn.dataset.status), Number(btn.dataset.next));
              toast('笼位状态已更新', 'success');
              load();
            } catch (err) {
              toast(err.message, 'error');
            }
          });
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#cg-search-btn').addEventListener('click', load);
    const addBtn = container.querySelector('#add-cage-btn');
    if (addBtn) addBtn.addEventListener('click', () => openCageModal(null, load));

    load();
  }

  function openCageModal(cage, onDone) {
    const isEdit = Boolean(cage);
    openModal({
      title: isEdit ? `编辑笼位：${cage.cageCode}` : '新增寄养笼位',
      bodyHtml: `
        <form id="cage-form">
          <div class="form-grid-2">
            <div class="form-group"><label>笼位编号 *</label><input name="cageCode" required value="${esc(cage ? cage.cageCode : '')}" placeholder="如 CAT-A01" /></div>
            <div class="form-group"><label>房型 *</label>
              <select name="roomType">
                ${Object.entries(C.ROOM_TYPE).map(([k, v]) => `<option value="${k}" ${cage && String(cage.roomType) === k ? 'selected' : ''}>${esc(v)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="form-grid-2">
            <div class="form-group"><label>适用物种 *</label>
              <select name="suitableSpecies">
                ${['猫', '狗', '通用'].map((s) => `<option value="${s}" ${cage && cage.suitableSpecies === s ? 'selected' : ''}>${s}</option>`).join('')}
              </select>
            </div>
            <div class="form-group"><label>每日寄养单价 (元) *</label><input type="number" step="0.01" min="0" name="dailyPrice" required value="${esc(cage ? cage.dailyPrice : '80.00')}" /></div>
          </div>
          <div class="form-group"><label>设施与尺寸描述</label><textarea name="description">${esc(cage ? cage.description : '')}</textarea></div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '保存',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#cage-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.roomType = Number(payload.roomType);
            payload.dailyPrice = Number(payload.dailyPrice);
            try {
              if (isEdit) await Api.updateCage(cage.cageId, payload);
              else await Api.createCage(payload);
              toast(isEdit ? '笼位已更新' : '笼位已创建', 'success');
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

  async function openBookBoardingModal(cageId, cageCode, inDate, outDate, onDone) {
    let pets = [];
    try {
      pets = normalizePage(await Api.listPets({ pageNum: 1, pageSize: 100 })).list;
    } catch (e) {}
    if (!pets.length) {
      toast('请先创建宠物档案后再预约寄养', 'warning');
      return;
    }

    openModal({
      title: `预约寄养笼位：${cageCode}`,
      bodyHtml: `
        <form id="bd-form">
          <div class="form-group"><label>入住宠物 *</label>
            <select name="petId" required>
              ${pets.map((p) => `<option value="${p.petId}">${esc(p.petName)} (${esc(p.species)})</option>`).join('')}
            </select>
          </div>
          <div class="form-grid-2">
            <div class="form-group"><label>计划入住日期 *</label><input type="date" name="checkInDate" required value="${esc(inDate)}" /></div>
            <div class="form-group"><label>计划离店日期 *</label><input type="date" name="checkOutDate" required value="${esc(outDate)}" /></div>
          </div>
          <div class="form-group"><label>饮食习惯与特殊照护叮嘱</label><textarea name="specialNote" placeholder="如：每日喂食2次，需陪伴玩耍"></textarea></div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '提交预约',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#bd-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.cageId = cageId;
            payload.petId = Number(payload.petId);
            try {
              await Api.createBoardingOrder(payload);
              toast('寄养预约创建成功', 'success');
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

  // ==================== 2. 寄养订单与照护日志 ====================
  async function renderBoardingOrders(container, user) {
    const state = { pageNum: 1, pageSize: 10, status: '' };
    const canManage = ['STAFF', 'ADMIN'].includes(user.roleCode);
    const canCancel = ['OWNER', 'STAFF', 'ADMIN'].includes(user.roleCode);
    const isOwner = user.roleCode === 'OWNER';

    container.innerHTML = `
      <div class="card">
        <div class="card-header"><span class="card-title">寄养订单管理</span></div>
        <div class="toolbar">
          <select id="bd-status">
            <option value="">全部状态</option>
            <option value="0">待入住</option>
            <option value="1">寄养中</option>
            <option value="2">待结算</option>
            <option value="3">已完成</option>
            <option value="4">已取消</option>
          </select>
          <button id="bd-search-btn" class="btn btn-outline btn-sm" type="button">筛选</button>
        </div>
        <div class="table-wrap" id="bd-table-wrap"></div>
        <div id="bd-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listBoardingOrders(state));
        const wrap = container.querySelector('#bd-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无寄养订单</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead><tr><th>订单号</th><th>宠物</th><th>笼位</th><th>计划日期</th><th>预估 / 实结</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                ${res.list.map((o) => `
                  <tr>
                    <td><code>${esc(o.orderNo)}</code></td>
                    <td>${esc(o.petName || `#${o.petId}`)}</td>
                    <td>${esc(o.cageCode || `#${o.cageId}`)}</td>
                    <td>${esc(o.checkInDate)} ~ ${esc(o.checkOutDate)}</td>
                    <td>${money(o.estimatedAmount)} / ${o.actualAmount !== null && o.actualAmount !== undefined ? money(o.actualAmount) : '-'}</td>
                    <td>${badge(C.BOARDING_STATUS, o.status)}</td>
                    <td class="actions-cell">
                      ${canManage && o.status === 0 ? `<button class="btn btn-primary btn-sm" data-checkin="${o.orderId}">办理入住</button>` : ''}
                      ${canManage && o.status === 1 ? `<button class="btn btn-warning btn-sm" data-checkout="${o.orderId}">退房结算</button>` : ''}
                      ${canCancel && o.status === 0 ? `<button class="btn btn-danger btn-sm" data-cancel="${o.orderId}">取消</button>` : ''}
                      <button class="btn btn-outline btn-sm" data-logs="${o.orderId}">照护日志</button>
                      ${isOwner && o.status === 3 ? `<button class="btn btn-primary btn-sm" data-review="${o.orderId}">评价</button>` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;

          wrap.querySelectorAll('[data-checkin]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              try {
                await Api.checkInBoardingOrder(Number(btn.dataset.checkin));
                toast('已办理入住', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
          wrap.querySelectorAll('[data-checkout]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              if (!window.confirm('确认办理退房并自动生成寄养账单？')) return;
              try {
                await Api.checkOutBoardingOrder(Number(btn.dataset.checkout), { actualCheckoutDate: todayStr() });
                toast('退房结算成功，已生成账单', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
          wrap.querySelectorAll('[data-cancel]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              if (!window.confirm('确认取消该寄养订单？')) return;
              try {
                await Api.cancelBoardingOrder(Number(btn.dataset.cancel));
                toast('已取消订单', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
          wrap.querySelectorAll('[data-logs]').forEach((btn) => {
            btn.addEventListener('click', () => openCareLogsModal(Number(btn.dataset.logs), canManage));
          });
          wrap.querySelectorAll('[data-review]').forEach((btn) => {
            btn.addEventListener('click', () => openReviewModal(Number(btn.dataset.review), load));
          });
        }
        renderPagination(container.querySelector('#bd-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#bd-search-btn').addEventListener('click', () => {
      state.status = container.querySelector('#bd-status').value;
      state.pageNum = 1;
      load();
    });

    load();
  }

  async function openCareLogsModal(orderId, canAdd) {
    async function renderBody() {
      const res = normalizePage(await Api.listCareLogs(orderId));
      return `
        ${canAdd ? `
          <form id="care-log-form" class="card" style="box-shadow:none;background:#f8fafc;">
            <div class="form-grid-3">
              <div class="form-group"><label>记录日期</label><input type="date" name="logDate" required value="${todayStr()}" /></div>
              <div class="form-group"><label>进食状态</label>
                <select name="appetiteStatus"><option value="1">正常</option><option value="2">偏少</option><option value="3">异常</option></select>
              </div>
              <div class="form-group"><label>排便状态</label>
                <select name="stoolStatus"><option value="1">正常</option><option value="2">偏软</option><option value="3">异常</option></select>
              </div>
            </div>
            <div class="form-group"><label>照护活动记录 *</label><textarea name="activityNote" required placeholder="记录精神状态、喂食与遛弯情况"></textarea></div>
            <div class="form-group">
              <label>现场照片</label>
              <div class="upload-row">
                <input name="photoUrl" placeholder="/uploads/..." />
                <input type="file" accept="image/png,image/jpeg,image/webp" data-upload-for="photoUrl" style="width:180px" />
                <button type="submit" class="btn btn-primary btn-sm">发布打卡</button>
              </div>
            </div>
          </form>
        ` : ''}
        <div class="table-wrap">
          <table>
            <thead><tr><th>日期</th><th>进食</th><th>排便</th><th>照护记录</th><th>照片</th></tr></thead>
            <tbody>
              ${res.list.length ? res.list.map((l) => `
                <tr>
                  <td>${esc(l.logDate)}</td>
                  <td>${badge(C.CARE_CONDITION, l.appetiteStatus)}</td>
                  <td>${badge(C.CARE_CONDITION, l.stoolStatus)}</td>
                  <td>${esc(l.activityNote)}</td>
                  <td>${l.photoUrl ? `<img class="thumb-img" src="${esc(Api.resolveAssetUrl(l.photoUrl))}" alt="care" />` : '-'}</td>
                </tr>
              `).join('') : '<tr><td colspan="5" class="empty-state">暂无照护日志</td></tr>'}
            </tbody>
          </table>
        </div>
      `;
    }

    try {
      openModal({
        title: `寄养订单 #${orderId} - 每日照护日志`,
        large: true,
        bodyHtml: await renderBody(),
        buttons: [{ text: '关闭', cls: 'btn-primary' }]
      });

      const bodyEl = document.getElementById('modal-body');
      bindImageUpload(bodyEl, 'photoUrl');
      const form = bodyEl.querySelector('#care-log-form');
      if (form) {
        form.addEventListener('submit', async (e) => {
          e.preventDefault();
          const fd = new FormData(form);
          const payload = Object.fromEntries(fd.entries());
          payload.appetiteStatus = Number(payload.appetiteStatus);
          payload.stoolStatus = Number(payload.stoolStatus);
          try {
            await Api.createCareLog(orderId, payload);
            toast('照护日志已发布', 'success');
            openCareLogsModal(orderId, canAdd);
          } catch (err) {
            toast(err.message, 'error');
          }
        });
      }
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  function openReviewModal(orderId, onDone) {
    openModal({
      title: '评价寄养服务',
      bodyHtml: `
        <form id="review-form">
          <div class="form-group"><label>星级评分 (1~5) *</label>
            <select name="rating">
              <option value="5">5 星 - 非常满意</option>
              <option value="4">4 星 - 满意</option>
              <option value="3">3 星 - 一般</option>
              <option value="2">2 星 - 较差</option>
              <option value="1">1 星 - 不满意</option>
            </select>
          </div>
          <div class="form-group"><label>评价内容</label><textarea name="content" placeholder="分享本次寄养体验"></textarea></div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '提交评价',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#review-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.orderId = orderId;
            payload.rating = Number(payload.rating);
            try {
              await Api.createReview(payload);
              toast('评价提交成功', 'success');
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

  // ==================== 3. 服务评价广场 ====================
  async function renderReviews(container, user) {
    const canReply = ['STAFF', 'ADMIN'].includes(user.roleCode);
    const state = { pageNum: 1, pageSize: 10 };

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">寄养服务评价</span>
          <span id="review-avg" class="badge badge-amber"></span>
        </div>
        <div class="table-wrap" id="review-table-wrap"></div>
        <div id="review-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const raw = await Api.listReviews(state);
        const res = normalizePage(raw);
        if (raw && raw.avgRating !== undefined) {
          container.querySelector('#review-avg').textContent = `平均评分：${raw.avgRating} ★`;
        }
        const wrap = container.querySelector('#review-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无评价记录</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead><tr><th>订单ID</th><th>评分</th><th>评价正文</th><th>院方回复</th><th>时间</th><th>操作</th></tr></thead>
              <tbody>
                ${res.list.map((r) => `
                  <tr>
                    <td>#${r.orderId}</td>
                    <td><span class="badge badge-amber">${'★'.repeat(r.rating || 5)}</span></td>
                    <td>${esc(r.content || '-')}</td>
                    <td>${esc(r.replyContent || '-')}</td>
                    <td>${esc(r.createdAt || '-')}</td>
                    <td>
                      ${canReply ? `<button class="btn btn-outline btn-sm" data-reply="${r.reviewId}">回复</button>` : '-'}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;
          wrap.querySelectorAll('[data-reply]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              const text = window.prompt('请输入院方客服回复：');
              if (!text) return;
              try {
                await Api.replyReview(Number(btn.dataset.reply), text);
                toast('回复成功', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
        }
        renderPagination(container.querySelector('#review-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    load();
  }

  window.PetCarePages = window.PetCarePages || {};
  window.PetCarePages.cages = renderCages;
  window.PetCarePages.boarding = renderBoardingOrders;
  window.PetCarePages.reviews = renderReviews;
})();
