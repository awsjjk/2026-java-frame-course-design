(function () {
  const { esc, badge, toast, openModal, renderPagination, todayStr, money, normalizePage } = window.PetCareUI;
  const Api = window.PetCareApi;
  const C = window.PetCareConstants;

  // ==================== 1. 医生排班与在线挂号 ====================
  async function renderSchedules(container, user) {
    const canManage = ['STAFF', 'ADMIN'].includes(user.roleCode);
    const canBook = ['OWNER', 'STAFF'].includes(user.roleCode);
    let doctors = [];
    try {
      doctors = normalizePage(await Api.listDoctors()).list;
    } catch (e) {}

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">医生坐诊排班</span>
          ${canManage ? '<button id="add-schedule-btn" class="btn btn-primary btn-sm" type="button">+ 新增排班</button>' : ''}
        </div>
        <div class="toolbar">
          <select id="sc-doctor">
            <option value="">全部医生</option>
            ${doctors.map((d) => `<option value="${d.userId}">${esc(d.realName)} (${esc(d.specialty || '全科')})</option>`).join('')}
          </select>
          <input id="sc-start" type="date" value="${todayStr()}" />
          <input id="sc-end" type="date" value="${todayStr(7)}" />
          <label style="display:flex;align-items:center;gap:6px;font-size:13px;cursor:pointer;">
            <input id="sc-avail" type="checkbox" style="width:auto" /> 仅看有余号
          </label>
          <button id="sc-search-btn" class="btn btn-outline btn-sm" type="button">查询</button>
        </div>
        <div class="table-wrap" id="schedule-table-wrap"></div>
      </div>
    `;

    async function load() {
      try {
        const params = {
          doctorId: container.querySelector('#sc-doctor').value,
          startDate: container.querySelector('#sc-start').value,
          endDate: container.querySelector('#sc-end').value,
          onlyAvailable: container.querySelector('#sc-avail').checked ? true : ''
        };
        const res = normalizePage(await Api.listSchedules(params));
        const wrap = container.querySelector('#schedule-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">当前条件暂无排班</div>';
          return;
        }
        wrap.innerHTML = `
          <table>
            <thead><tr><th>日期</th><th>时段</th><th>医生</th><th>诊疗费</th><th>余号 / 总号</th><th>状态</th><th>操作</th></tr></thead>
            <tbody>
              ${res.list.map((s) => `
                <tr>
                  <td>${esc(s.workDate)}</td>
                  <td>${esc(C.TIME_SLOT[s.timeSlot] || s.timeSlot)}</td>
                  <td>${esc(s.doctorName || `#${s.doctorId}`)}</td>
                  <td>${money(s.consultFee)}</td>
                  <td><strong>${s.remainingQuota}</strong> / ${s.totalQuota}</td>
                  <td>${badge(C.SCHEDULE_STATUS, s.status)}</td>
                  <td class="actions-cell">
                    ${canBook && s.status === 1 && s.remainingQuota > 0 ? `<button class="btn btn-primary btn-sm" data-book="${s.scheduleId}">立即挂号</button>` : ''}
                    ${canManage ? `<button class="btn btn-outline btn-sm" data-toggle="${s.scheduleId}" data-next="${s.status === 1 ? 0 : 1}">${s.status === 1 ? '停诊' : '恢复'}</button>` : ''}
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        `;

        wrap.querySelectorAll('[data-book]').forEach((btn) => {
          btn.addEventListener('click', () => openBookModal(Number(btn.dataset.book), load));
        });
        wrap.querySelectorAll('[data-toggle]').forEach((btn) => {
          btn.addEventListener('click', async () => {
            try {
              await Api.updateScheduleStatus(Number(btn.dataset.toggle), Number(btn.dataset.next));
              toast('排班状态已更新', 'success');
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

    container.querySelector('#sc-search-btn').addEventListener('click', load);
    const addBtn = container.querySelector('#add-schedule-btn');
    if (addBtn) {
      addBtn.addEventListener('click', () => {
        openModal({
          title: '新增医生排班',
          bodyHtml: `
            <form id="schedule-form">
              <div class="form-group"><label>坐诊医生 *</label>
                <select name="doctorId" required>
                  ${doctors.map((d) => `<option value="${d.userId}">${esc(d.realName)} (${esc(d.specialty || '全科')})</option>`).join('')}
                </select>
              </div>
              <div class="form-grid-2">
                <div class="form-group"><label>坐诊日期 *</label><input type="date" name="workDate" required value="${todayStr()}" /></div>
                <div class="form-group"><label>时段 *</label>
                  <select name="timeSlot">
                    <option value="1">上午 (08:30-12:00)</option>
                    <option value="2">下午 (13:30-17:30)</option>
                    <option value="3">急诊夜班 (18:00-21:00)</option>
                  </select>
                </div>
              </div>
              <div class="form-grid-2">
                <div class="form-group"><label>挂号诊疗费 (元) *</label><input type="number" step="0.01" min="0" name="consultFee" required value="30.00" /></div>
                <div class="form-group"><label>总号源数 *</label><input type="number" min="1" name="totalQuota" required value="15" /></div>
              </div>
            </form>
          `,
          buttons: [
            { text: '取消', cls: 'btn-outline' },
            {
              text: '创建排班',
              cls: 'btn-primary',
              onClick: async (close, body) => {
                const fd = new FormData(body.querySelector('#schedule-form'));
                const payload = Object.fromEntries(fd.entries());
                payload.doctorId = Number(payload.doctorId);
                payload.timeSlot = Number(payload.timeSlot);
                payload.consultFee = Number(payload.consultFee);
                payload.totalQuota = Number(payload.totalQuota);
                try {
                  await Api.createSchedule(payload);
                  toast('排班创建成功', 'success');
                  close();
                  load();
                } catch (err) {
                  toast(err.message, 'error');
                }
              }
            }
          ]
        });
      });
    }

    load();
  }

  async function openBookModal(scheduleId, onDone) {
    let pets = [];
    try {
      pets = normalizePage(await Api.listPets({ pageNum: 1, pageSize: 100 })).list;
    } catch (e) {}
    if (!pets.length) {
      toast('请先在“宠物档案”中创建宠物后再挂号', 'warning');
      return;
    }

    openModal({
      title: '提交门诊挂号预约',
      bodyHtml: `
        <form id="appt-form">
          <div class="form-group"><label>选择就诊宠物 *</label>
            <select name="petId" required>
              ${pets.map((p) => `<option value="${p.petId}">${esc(p.petName)} (${esc(p.species)})</option>`).join('')}
            </select>
          </div>
          <div class="form-group"><label>主诉症状描述 *</label>
            <textarea name="chiefComplaint" required placeholder="请描述宠物症状、持续时间等"></textarea>
          </div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '确认挂号',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#appt-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.scheduleId = scheduleId;
            payload.petId = Number(payload.petId);
            const selectedPet = pets.find((p) => Number(p.petId) === payload.petId);
            payload.ownerId = selectedPet ? selectedPet.ownerId : undefined;
            try {
              await Api.createAppointment(payload);
              toast('挂号成功', 'success');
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

  // ==================== 2. 门诊预约与接诊 ====================
  async function renderAppointments(container, user) {
    const state = { pageNum: 1, pageSize: 10, status: '' };
    const isDoctor = user.roleCode === 'DOCTOR';
    const canCancel = ['OWNER', 'STAFF', 'ADMIN'].includes(user.roleCode);

    container.innerHTML = `
      <div class="card">
        <div class="card-header"><span class="card-title">门诊预约与接诊队列</span></div>
        <div class="toolbar">
          <select id="ap-status">
            <option value="">全部状态</option>
            <option value="0">待就诊</option>
            <option value="1">就诊中</option>
            <option value="2">已完成</option>
            <option value="3">已取消</option>
            <option value="4">已爽约</option>
          </select>
          <button id="ap-search-btn" class="btn btn-outline btn-sm" type="button">筛选</button>
        </div>
        <div class="table-wrap" id="appt-table-wrap"></div>
        <div id="appt-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listAppointments(state));
        const wrap = container.querySelector('#appt-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无预约记录</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead><tr><th>挂号单号</th><th>宠物</th><th>医生</th><th>就诊日期</th><th>主诉症状</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                ${res.list.map((a) => `
                  <tr>
                    <td><code>${esc(a.apptNo)}</code></td>
                    <td>${esc(a.petName || `#${a.petId}`)}</td>
                    <td>${esc(a.doctorName || '-')}</td>
                    <td>${esc(a.workDate || a.createdAt || '-')}</td>
                    <td>${esc(a.chiefComplaint)}</td>
                    <td>${badge(C.APPT_STATUS, a.status)}</td>
                    <td class="actions-cell">
                      ${isDoctor && a.status === 0 ? `<button class="btn btn-primary btn-sm" data-call="${a.apptId}">叫号接诊</button>` : ''}
                      ${isDoctor && a.status === 1 ? `<button class="btn btn-warning btn-sm" data-emr="${a.apptId}">开具病历处方</button>` : ''}
                      ${a.emrId ? `<button class="btn btn-outline btn-sm" data-view-emr="${a.emrId}">查看病历</button>` : ''}
                      ${canCancel && a.status === 0 ? `<button class="btn btn-danger btn-sm" data-cancel="${a.apptId}">退号</button>` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;

          wrap.querySelectorAll('[data-call]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              try {
                await Api.callAppointment(Number(btn.dataset.call));
                toast('已叫号，进入就诊中', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
          wrap.querySelectorAll('[data-emr]').forEach((btn) => {
            btn.addEventListener('click', () => openEmrSubmitModal(Number(btn.dataset.emr), load));
          });
          wrap.querySelectorAll('[data-view-emr]').forEach((btn) => {
            btn.addEventListener('click', () => openEmrDetailModal(Number(btn.dataset.viewEmr)));
          });
          wrap.querySelectorAll('[data-cancel]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              const reason = window.prompt('请输入退号原因（可留空）：', '个人时间调整');
              if (reason === null) return;
              try {
                await Api.cancelAppointment(Number(btn.dataset.cancel), reason);
                toast('已取消预约并返还号源', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
        }
        renderPagination(container.querySelector('#appt-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#ap-search-btn').addEventListener('click', () => {
      state.status = container.querySelector('#ap-status').value;
      state.pageNum = 1;
      load();
    });

    load();
  }

  async function openEmrSubmitModal(apptId, onDone) {
    let items = [];
    try {
      items = normalizePage(await Api.listInventory({ pageNum: 1, pageSize: 100, status: 1 })).list;
    } catch (e) {}

    openModal({
      title: '开具电子病历与处方',
      large: true,
      bodyHtml: `
        <form id="emr-form">
          <div class="form-group"><label>临床诊断结论 *</label><textarea name="diagnosis" required></textarea></div>
          <div class="form-group"><label>处置与治疗方案 *</label><textarea name="treatmentPlan" required></textarea></div>
          <div class="form-group"><label>居家护理医嘱</label><input name="doctorAdvice" /></div>
          <div class="form-group">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
              <label style="margin:0">处方明细（自动扣库存并生成账单）</label>
              <button type="button" id="add-presc-row" class="btn btn-outline btn-sm">+ 添加药品</button>
            </div>
            <div id="presc-rows"></div>
          </div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '提交病历并生单',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#emr-form'));
            const prescriptions = [];
            body.querySelectorAll('.presc-row').forEach((row) => {
              const itemId = Number(row.querySelector('[data-field="itemId"]').value);
              const quantity = Number(row.querySelector('[data-field="quantity"]').value);
              const dosageInstruction = row.querySelector('[data-field="dosage"]').value.trim();
              if (itemId && quantity > 0) {
                prescriptions.push({ itemId, quantity, dosageInstruction: dosageInstruction || '遵医嘱' });
              }
            });
            const payload = {
              apptId,
              diagnosis: fd.get('diagnosis'),
              treatmentPlan: fd.get('treatmentPlan'),
              doctorAdvice: fd.get('doctorAdvice') || '',
              prescriptions
            };
            try {
              await Api.submitMedicalRecord(payload);
              toast('电子病历已提交，库存扣减与账单生成完成', 'success');
              close();
              onDone();
            } catch (err) {
              toast(err.message, 'error');
            }
          }
        }
      ]
    });

    const rowsEl = document.getElementById('presc-rows');
    function addRow() {
      if (!items.length) {
        toast('暂无可用上架药品', 'warning');
        return;
      }
      const div = document.createElement('div');
      div.className = 'presc-row';
      div.innerHTML = `
        <select data-field="itemId">
          ${items.map((it) => `<option value="${it.itemId}">${esc(it.itemName)} (库存:${it.stockQty} · ${money(it.unitPrice)})</option>`).join('')}
        </select>
        <input type="number" min="1" value="1" data-field="quantity" placeholder="数量" />
        <input type="text" data-field="dosage" placeholder="用法用量，如每日2次每次1片" />
        <button type="button" class="btn btn-danger btn-sm">删</button>
      `;
      div.querySelector('button').addEventListener('click', () => div.remove());
      rowsEl.appendChild(div);
    }
    document.getElementById('add-presc-row').addEventListener('click', addRow);
  }

  async function openEmrDetailModal(emrId) {
    try {
      const emr = await Api.getMedicalRecord(emrId);
      const list = emr.prescriptions || emr.items || [];
      openModal({
        title: `电子病历详情 #${emrId}`,
        large: true,
        bodyHtml: `
          <dl class="detail-kv" style="margin-bottom:16px;">
            <dt>临床诊断</dt><dd>${esc(emr.diagnosis)}</dd>
            <dt>治疗方案</dt><dd>${esc(emr.treatmentPlan)}</dd>
            <dt>居家医嘱</dt><dd>${esc(emr.doctorAdvice || '-')}</dd>
            <dt>接诊时间</dt><dd>${esc(emr.visitTime || '-')}</dd>
          </dl>
          <div class="table-wrap">
            <table>
              <thead><tr><th>药品快照</th><th>单价</th><th>数量</th><th>用法用量</th></tr></thead>
              <tbody>
                ${list.length ? list.map((p) => `
                  <tr>
                    <td>${esc(p.itemNameSnapshot)}</td>
                    <td>${money(p.unitPriceSnapshot)}</td>
                    <td>${p.quantity}</td>
                    <td>${esc(p.dosageInstruction)}</td>
                  </tr>
                `).join('') : '<tr><td colspan="4" class="empty-state">无处方药品</td></tr>'}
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

  async function openPetEmrModal(petId, petName) {
    try {
      const res = normalizePage(await Api.listPetMedicalRecords(petId));
      openModal({
        title: `${petName} - 历史电子病历时间线`,
        large: true,
        bodyHtml: res.list.length ? res.list.map((e) => `
          <div class="card" style="box-shadow:none;margin-bottom:10px;">
            <div style="display:flex;justify-content:space-between;margin-bottom:6px;">
              <strong>接诊时间：${esc(e.visitTime || e.createdAt)}</strong>
              <button type="button" class="btn btn-outline btn-sm" data-open-emr="${e.emrId}">处方详情</button>
            </div>
            <div>诊断：${esc(e.diagnosis)}</div>
            <div class="hint-text">方案：${esc(e.treatmentPlan)}</div>
          </div>
        `).join('') : '<div class="empty-state">该宠物暂无历史病历</div>',
        buttons: [{ text: '关闭', cls: 'btn-primary' }]
      });
      document.getElementById('modal-body').querySelectorAll('[data-open-emr]').forEach((b) => {
        b.addEventListener('click', () => openEmrDetailModal(Number(b.dataset.openEmr)));
      });
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  window.PetCarePages = window.PetCarePages || {};
  window.PetCarePages.schedules = renderSchedules;
  window.PetCarePages.appointments = renderAppointments;
  window.PetCarePages.openPetEmrModal = openPetEmrModal;
})();
