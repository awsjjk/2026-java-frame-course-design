(function () {
  const { esc, badge, toast, openModal, renderPagination, bindImageUpload, todayStr, normalizePage } = window.PetCareUI;
  const Api = window.PetCareApi;
  const C = window.PetCareConstants;

  // ==================== 1. 宠物档案 ====================
  async function renderPets(container, user) {
    const state = { pageNum: 1, pageSize: 10, species: '', keyword: '', sortBy: 'pet_id', sortOrder: 'desc' };
    const canManage = ['OWNER', 'STAFF', 'ADMIN'].includes(user.roleCode);
    const isAdmin = user.roleCode === 'ADMIN';

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">宠物档案列表</span>
          <div class="actions-cell">
            ${isAdmin ? '<button id="batch-del-pet-btn" class="btn btn-danger btn-sm" type="button">批量删除</button>' : ''}
            ${canManage ? '<button id="add-pet-btn" class="btn btn-primary btn-sm" type="button">+ 新增宠物</button>' : ''}
          </div>
        </div>
        <div class="toolbar">
          <select id="pet-species">
            <option value="">全部物种</option>
            <option value="猫">猫</option>
            <option value="狗">狗</option>
            <option value="异宠">异宠</option>
          </select>
          <select id="pet-sort">
            <option value="pet_id:desc">默认排序（最新建档）</option>
            <option value="weight_kg:desc">体重由重到轻</option>
            <option value="weight_kg:asc">体重由轻到重</option>
            <option value="created_at:asc">建档时间正序</option>
          </select>
          <input id="pet-keyword" type="text" placeholder="按宠物名或宠主手机号搜索" />
          <button id="pet-search-btn" class="btn btn-outline btn-sm" type="button">查询</button>
        </div>
        <div class="table-wrap" id="pet-table-wrap"></div>
        <div id="pet-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listPets(state));
        const wrap = container.querySelector('#pet-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无宠物档案</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead>
                <tr>
                  ${isAdmin ? '<th><input type="checkbox" id="pet-check-all" /></th>' : ''}
                  <th>照片</th><th>昵称</th><th>物种 / 品种</th><th>性别</th><th>体重(kg)</th><th>绝育</th><th>过敏/病史</th><th>操作</th>
                </tr>
              </thead>
              <tbody>
                ${res.list.map((p) => `
                  <tr>
                    ${isAdmin ? `<td><input type="checkbox" class="pet-row-check" value="${p.petId}" /></td>` : ''}
                    <td>${p.photoUrl ? `<img class="thumb-img" src="${esc(Api.resolveAssetUrl(p.photoUrl))}" alt="pet" />` : '🐾'}</td>
                    <td><strong>${esc(p.petName)}</strong></td>
                    <td>${esc(p.species)} / ${esc(p.breed || '-')}</td>
                    <td>${esc(C.PET_GENDER[p.gender] || '未知')}</td>
                    <td>${esc(p.weightKg ?? '-')}</td>
                    <td>${p.isNeutered === 1 ? '已绝育' : '未绝育'}</td>
                    <td>${esc(p.allergyNote || '-')}</td>
                    <td class="actions-cell">
                      <button class="btn btn-outline btn-sm" data-act="vaccines" data-id="${p.petId}" data-name="${esc(p.petName)}">免疫史</button>
                      <button class="btn btn-outline btn-sm" data-act="emrs" data-id="${p.petId}" data-name="${esc(p.petName)}">病历</button>
                      ${canManage ? `<button class="btn btn-outline btn-sm" data-act="edit" data-id="${p.petId}">编辑</button>` : ''}
                      ${canManage ? `<button class="btn btn-danger btn-sm" data-act="del" data-id="${p.petId}">删除</button>` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;

          const checkAll = wrap.querySelector('#pet-check-all');
          if (checkAll) {
            checkAll.addEventListener('change', () => {
              wrap.querySelectorAll('.pet-row-check').forEach((cb) => { cb.checked = checkAll.checked; });
            });
          }

          wrap.querySelectorAll('[data-act]').forEach((btn) => {
            const id = Number(btn.dataset.id);
            const act = btn.dataset.act;
            const pet = res.list.find((x) => Number(x.petId) === id);
            btn.addEventListener('click', () => {
              if (act === 'edit') openPetModal(pet, load);
              else if (act === 'del') deletePet(id, load);
              else if (act === 'vaccines') openPetVaccinesModal(id, btn.dataset.name);
              else if (act === 'emrs') window.PetCarePages.openPetEmrModal(id, btn.dataset.name);
            });
          });
        }
        renderPagination(container.querySelector('#pet-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#pet-search-btn').addEventListener('click', () => {
      state.species = container.querySelector('#pet-species').value;
      const [sortBy, sortOrder] = container.querySelector('#pet-sort').value.split(':');
      state.sortBy = sortBy;
      state.sortOrder = sortOrder;
      state.keyword = container.querySelector('#pet-keyword').value.trim();
      state.pageNum = 1;
      load();
    });
    const addBtn = container.querySelector('#add-pet-btn');
    if (addBtn) addBtn.addEventListener('click', () => openPetModal(null, load));

    const batchDelBtn = container.querySelector('#batch-del-pet-btn');
    if (batchDelBtn) {
      batchDelBtn.addEventListener('click', async () => {
        const ids = Array.from(container.querySelectorAll('.pet-row-check:checked')).map((cb) => Number(cb.value));
        if (!ids.length) {
          toast('请先勾选要删除的宠物档案', 'warning');
          return;
        }
        if (!window.confirm(`确认批量逻辑删除选中的 ${ids.length} 条宠物档案？`)) return;
        try {
          await Api.batchDeletePets(ids);
          toast(`已批量删除 ${ids.length} 条宠物档案`, 'success');
          load();
        } catch (err) {
          toast(err.message, 'error');
        }
      });
    }

    load();
  }

  function openPetModal(pet, onDone) {
    const isEdit = Boolean(pet);
    openModal({
      title: isEdit ? `编辑宠物：${pet.petName}` : '新增宠物档案',
      bodyHtml: `
        <form id="pet-form">
          <div class="form-grid-2">
            <div class="form-group"><label>宠物昵称 *</label><input name="petName" required value="${esc(pet ? pet.petName : '')}" /></div>
            <div class="form-group"><label>物种 *</label>
              <select name="species">
                ${['猫', '狗', '异宠'].map((s) => `<option value="${s}" ${pet && pet.species === s ? 'selected' : ''}>${s}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="form-grid-3">
            <div class="form-group"><label>品种</label><input name="breed" value="${esc(pet ? pet.breed : '')}" /></div>
            <div class="form-group"><label>性别</label>
              <select name="gender">
                <option value="0" ${pet && pet.gender === 0 ? 'selected' : ''}>未知</option>
                <option value="1" ${pet && pet.gender === 1 ? 'selected' : ''}>公</option>
                <option value="2" ${pet && pet.gender === 2 ? 'selected' : ''}>母</option>
              </select>
            </div>
            <div class="form-group"><label>绝育状态</label>
              <select name="isNeutered">
                <option value="0" ${pet && pet.isNeutered === 0 ? 'selected' : ''}>未绝育</option>
                <option value="1" ${pet && pet.isNeutered === 1 ? 'selected' : ''}>已绝育</option>
              </select>
            </div>
          </div>
          <div class="form-grid-2">
            <div class="form-group"><label>出生日期</label><input type="date" name="birthDate" value="${esc(pet && pet.birthDate ? pet.birthDate : '')}" /></div>
            <div class="form-group"><label>体重 (kg)</label><input type="number" step="0.01" min="0" name="weightKg" value="${esc(pet && pet.weightKg !== undefined ? pet.weightKg : '0.00')}" /></div>
          </div>
          <div class="form-group"><label>过敏史与既往病史</label><textarea name="allergyNote">${esc(pet ? pet.allergyNote : '')}</textarea></div>
          <div class="form-group">
            <label>宠物照片</label>
            <div class="upload-row">
              <input name="photoUrl" placeholder="/uploads/..." value="${esc(pet ? pet.photoUrl : '')}" />
              <input type="file" accept="image/png,image/jpeg,image/webp" data-upload-for="photoUrl" style="width:180px" />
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
            const fd = new FormData(body.querySelector('#pet-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.gender = Number(payload.gender);
            payload.isNeutered = Number(payload.isNeutered);
            payload.weightKg = Number(payload.weightKg || 0);
            if (!payload.birthDate) delete payload.birthDate;
            try {
              if (isEdit) await Api.updatePet(pet.petId, payload);
              else await Api.createPet(payload);
              toast(isEdit ? '宠物档案已更新' : '宠物档案已创建', 'success');
              close();
              onDone();
            } catch (err) {
              toast(err.message, 'error');
            }
          }
        }
      ]
    });
    bindImageUpload(document.getElementById('modal-body'), 'photoUrl');
  }

  async function deletePet(petId, onDone) {
    if (!window.confirm('确认逻辑删除该宠物档案吗？')) return;
    try {
      await Api.deletePet(petId);
      toast('已删除宠物档案', 'success');
      onDone();
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  async function openPetVaccinesModal(petId, petName) {
    try {
      const res = normalizePage(await Api.listVaccines({ petId }));
      openModal({
        title: `${petName} - 免疫与驱虫记录`,
        large: true,
        bodyHtml: res.list.length ? `
          <div class="table-wrap">
            <table>
              <thead><tr><th>名称</th><th>类型</th><th>接种日期</th><th>下次到期</th><th>批号</th><th>备注</th></tr></thead>
              <tbody>
                ${res.list.map((v) => `
                  <tr>
                    <td>${esc(v.vaccineName)}</td>
                    <td>${esc(C.VACCINE_TYPE[v.vaccineType] || v.vaccineType)}</td>
                    <td>${esc(v.vaccinatedDate)}</td>
                    <td>${esc(v.nextDueDate)}</td>
                    <td>${esc(v.batchNo || '-')}</td>
                    <td>${esc(v.remark || '-')}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        ` : '<div class="empty-state">暂无免疫与驱虫记录</div>',
        buttons: [{ text: '关闭', cls: 'btn-primary' }]
      });
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  // ==================== 2. 免疫预警与录入 ====================
  async function renderVaccines(container, user) {
    const canWrite = ['DOCTOR', 'STAFF', 'ADMIN'].includes(user.roleCode);
    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">免疫与驱虫到期预警（未来 30 天及已过期）</span>
          ${canWrite ? '<button id="add-vaccine-btn" class="btn btn-primary btn-sm" type="button">+ 录入免疫/驱虫</button>' : ''}
        </div>
        <div class="table-wrap" id="vaccine-alert-wrap"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listVaccineAlerts());
        const wrap = container.querySelector('#vaccine-alert-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无即将到期或过期的免疫预警</div>';
          return;
        }
        const today = todayStr();
        wrap.innerHTML = `
          <table>
            <thead><tr><th>宠物</th><th>疫苗/驱虫名称</th><th>类型</th><th>上次接种</th><th>到期日期</th><th>状态</th></tr></thead>
            <tbody>
              ${res.list.map((v) => {
                const expired = v.nextDueDate && v.nextDueDate < today;
                return `
                  <tr>
                    <td>${esc(v.petName || `#${v.petId}`)}</td>
                    <td>${esc(v.vaccineName)}</td>
                    <td>${esc(C.VACCINE_TYPE[v.vaccineType] || v.vaccineType)}</td>
                    <td>${esc(v.vaccinatedDate)}</td>
                    <td>${esc(v.nextDueDate)}</td>
                    <td><span class="badge ${expired ? 'badge-red' : 'badge-amber'}">${expired ? '已过期' : '即将到期'}</span></td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        `;
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    const addBtn = container.querySelector('#add-vaccine-btn');
    if (addBtn) {
      addBtn.addEventListener('click', async () => {
        let pets = [];
        try {
          pets = normalizePage(await Api.listPets({ pageNum: 1, pageSize: 100 })).list;
        } catch (e) {}
        openModal({
          title: '录入免疫 / 驱虫记录',
          bodyHtml: `
            <form id="vaccine-form">
              <div class="form-group"><label>选择宠物 *</label>
                <select name="petId" required>
                  ${pets.map((p) => `<option value="${p.petId}">${esc(p.petName)} (${esc(p.species)})</option>`).join('')}
                </select>
              </div>
              <div class="form-grid-2">
                <div class="form-group"><label>疫苗/驱虫药名称 *</label><input name="vaccineName" required placeholder="如：猫三联 / 狂犬疫苗" /></div>
                <div class="form-group"><label>类型 *</label>
                  <select name="vaccineType">
                    <option value="1">核心疫苗</option><option value="2">狂犬疫苗</option>
                    <option value="3">体内驱虫</option><option value="4">体外驱虫</option>
                  </select>
                </div>
              </div>
              <div class="form-grid-2">
                <div class="form-group"><label>接种日期 *</label><input type="date" name="vaccinatedDate" required value="${todayStr()}" /></div>
                <div class="form-group"><label>下次到期日期 *</label><input type="date" name="nextDueDate" required value="${todayStr(365)}" /></div>
              </div>
              <div class="form-group"><label>批号</label><input name="batchNo" /></div>
              <div class="form-group"><label>备注 / 不良反应</label><textarea name="remark"></textarea></div>
            </form>
          `,
          buttons: [
            { text: '取消', cls: 'btn-outline' },
            {
              text: '提交',
              cls: 'btn-primary',
              onClick: async (close, body) => {
                const fd = new FormData(body.querySelector('#vaccine-form'));
                const payload = Object.fromEntries(fd.entries());
                payload.petId = Number(payload.petId);
                payload.vaccineType = Number(payload.vaccineType);
                try {
                  await Api.createVaccine(payload);
                  toast('免疫记录已保存', 'success');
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

  // ==================== 3. 人员与账号管理 ====================
  async function renderUsers(container, user) {
    const state = { pageNum: 1, pageSize: 10, roleCode: '', keyword: '', status: '', sortBy: 'user_id', sortOrder: 'desc' };
    const isAdmin = user.roleCode === 'ADMIN';

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">用户与员工账号管理</span>
          <div class="actions-cell">
            ${isAdmin ? '<button id="batch-enable-user-btn" class="btn btn-outline btn-sm" type="button">批量启用</button>' : ''}
            ${isAdmin ? '<button id="batch-disable-user-btn" class="btn btn-danger btn-sm" type="button">批量禁用</button>' : ''}
            ${isAdmin ? '<button id="add-staff-btn" class="btn btn-primary btn-sm" type="button">+ 新增员工账号</button>' : ''}
          </div>
        </div>
        <div class="toolbar">
          <select id="u-role">
            <option value="">全部角色</option>
            <option value="OWNER">宠主</option>
            <option value="DOCTOR">执业兽医</option>
            <option value="STAFF">前台与护工</option>
            <option value="ADMIN">系统管理员</option>
          </select>
          <select id="u-status">
            <option value="">全部状态</option>
            <option value="1">正常</option>
            <option value="0">禁用</option>
          </select>
          <select id="u-sort">
            <option value="user_id:desc">默认排序（最新注册）</option>
            <option value="user_id:asc">按 ID 正序</option>
            <option value="status:asc">按状态（禁用优先）</option>
            <option value="status:desc">按状态（正常优先）</option>
          </select>
          <input id="u-keyword" type="text" placeholder="姓名 / 用户名 / 手机号" />
          <button id="u-search-btn" class="btn btn-outline btn-sm" type="button">查询</button>
        </div>
        <div class="table-wrap" id="user-table-wrap"></div>
        <div id="user-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listUsers(state));
        const wrap = container.querySelector('#user-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无用户数据</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead>
                <tr>
                  ${isAdmin ? '<th><input type="checkbox" id="user-check-all" /></th>' : ''}
                  <th>ID</th><th>用户名</th><th>真实姓名</th><th>手机号</th><th>角色</th><th>擅长/职称</th><th>状态</th><th>操作</th>
                </tr>
              </thead>
              <tbody>
                ${res.list.map((u) => `
                  <tr>
                    ${isAdmin ? `<td><input type="checkbox" class="user-row-check" value="${u.userId}" /></td>` : ''}
                    <td>${u.userId}</td>
                    <td>${esc(u.username)}</td>
                    <td>${esc(u.realName)}</td>
                    <td>${esc(u.phone)}</td>
                    <td><span class="badge badge-teal">${esc(C.ROLES[u.roleCode] || u.roleCode)}</span></td>
                    <td>${esc(u.specialty || '-')}</td>
                    <td>${u.status === 1 ? '<span class="badge badge-green">正常</span>' : '<span class="badge badge-red">禁用</span>'}</td>
                    <td class="actions-cell">
                      ${isAdmin ? `
                        <button class="btn btn-outline btn-sm" data-role-id="${u.userId}">分配角色</button>
                        <button class="btn btn-outline btn-sm" data-toggle-id="${u.userId}" data-next="${u.status === 1 ? 0 : 1}">${u.status === 1 ? '禁用' : '启用'}</button>
                      ` : '-'}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;
          const checkAll = wrap.querySelector('#user-check-all');
          if (checkAll) {
            checkAll.addEventListener('change', () => {
              wrap.querySelectorAll('.user-row-check').forEach((cb) => { cb.checked = checkAll.checked; });
            });
          }
          wrap.querySelectorAll('[data-role-id]').forEach((btn) => {
            const targetUser = res.list.find((x) => Number(x.userId) === Number(btn.dataset.roleId));
            btn.addEventListener('click', () => openRoleModal(targetUser, load));
          });
          wrap.querySelectorAll('[data-toggle-id]').forEach((btn) => {
            btn.addEventListener('click', async () => {
              try {
                await Api.updateUserStatus(Number(btn.dataset.toggleId), Number(btn.dataset.next));
                toast('用户状态已更新', 'success');
                load();
              } catch (err) {
                toast(err.message, 'error');
              }
            });
          });
        }
        renderPagination(container.querySelector('#user-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#u-search-btn').addEventListener('click', () => {
      state.roleCode = container.querySelector('#u-role').value;
      state.status = container.querySelector('#u-status').value;
      const [sortBy, sortOrder] = container.querySelector('#u-sort').value.split(':');
      state.sortBy = sortBy;
      state.sortOrder = sortOrder;
      state.keyword = container.querySelector('#u-keyword').value.trim();
      state.pageNum = 1;
      load();
    });

    async function runBatchStatus(nextStatus) {
      const ids = Array.from(container.querySelectorAll('.user-row-check:checked')).map((cb) => Number(cb.value));
      if (!ids.length) {
        toast('请先勾选要操作的用户账号', 'warning');
        return;
      }
      const actionText = nextStatus === 1 ? '启用' : '禁用';
      if (!window.confirm(`确认批量${actionText}选中的 ${ids.length} 个用户账号？`)) return;
      try {
        await Api.batchUpdateUserStatus(ids, nextStatus);
        toast(`已批量${actionText} ${ids.length} 个用户账号`, 'success');
        load();
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    const batchEnableBtn = container.querySelector('#batch-enable-user-btn');
    if (batchEnableBtn) batchEnableBtn.addEventListener('click', () => runBatchStatus(1));
    const batchDisableBtn = container.querySelector('#batch-disable-user-btn');
    if (batchDisableBtn) batchDisableBtn.addEventListener('click', () => runBatchStatus(0));

    const addStaffBtn = container.querySelector('#add-staff-btn');
    if (addStaffBtn) {
      addStaffBtn.addEventListener('click', () => {
        openModal({
          title: '新增员工账号',
          bodyHtml: `
            <form id="staff-form">
              <div class="form-grid-2">
                <div class="form-group"><label>登录账号 *</label><input name="username" required /></div>
                <div class="form-group"><label>初始密码 *</label><input type="password" name="password" required /></div>
              </div>
              <div class="form-grid-2">
                <div class="form-group"><label>真实姓名 *</label><input name="realName" required /></div>
                <div class="form-group"><label>手机号 *</label><input name="phone" required /></div>
              </div>
              <div class="form-grid-2">
                <div class="form-group"><label>角色 *</label>
                  <select name="roleId">
                    <option value="2">执业兽医 (DOCTOR)</option>
                    <option value="3">前台与护工 (STAFF)</option>
                    <option value="1">系统管理员 (ADMIN)</option>
                  </select>
                </div>
                <div class="form-group"><label>擅长科室/职称</label><input name="specialty" placeholder="如：猫科主治医师" /></div>
              </div>
            </form>
          `,
          buttons: [
            { text: '取消', cls: 'btn-outline' },
            {
              text: '创建',
              cls: 'btn-primary',
              onClick: async (close, body) => {
                const fd = new FormData(body.querySelector('#staff-form'));
                const payload = Object.fromEntries(fd.entries());
                payload.roleId = Number(payload.roleId);
                try {
                  await Api.createStaff(payload);
                  toast('员工账号已创建', 'success');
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

  async function openRoleModal(targetUser, onDone) {
    if (!targetUser) return;
    let roles = [
      { roleId: 1, roleCode: 'ADMIN', roleName: '系统管理员' },
      { roleId: 2, roleCode: 'DOCTOR', roleName: '执业兽医' },
      { roleId: 3, roleCode: 'STAFF', roleName: '前台与护工' },
      { roleId: 4, roleCode: 'OWNER', roleName: '注册宠主' }
    ];
    try {
      const remoteRoles = await Api.listRoles();
      if (Array.isArray(remoteRoles) && remoteRoles.length) {
        roles = remoteRoles;
      }
    } catch (err) {
      // 使用内置角色列表兜底
    }

    openModal({
      title: `分配角色：${targetUser.realName || targetUser.username}`,
      bodyHtml: `
        <form id="role-assign-form">
          <div class="form-group">
            <label>目标角色 *</label>
            <select name="roleId" required>
              ${roles.map((r) => `<option value="${r.roleId}" ${r.roleCode === targetUser.roleCode ? 'selected' : ''}>${esc(r.roleName)} (${esc(r.roleCode)})</option>`).join('')}
            </select>
          </div>
          <div class="form-group">
            <label>医生擅长科室/职称（分配为执业兽医时可填写）</label>
            <input name="specialty" value="${esc(targetUser.specialty || '')}" placeholder="如：内科主治医师" />
          </div>
        </form>
      `,
      buttons: [
        { text: '取消', cls: 'btn-outline' },
        {
          text: '保存分配',
          cls: 'btn-primary',
          onClick: async (close, body) => {
            const fd = new FormData(body.querySelector('#role-assign-form'));
            const payload = Object.fromEntries(fd.entries());
            payload.roleId = Number(payload.roleId);
            try {
              await Api.updateUserRole(targetUser.userId, payload);
              toast('用户角色已更新', 'success');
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

  // ==================== 4. 系统操作审计日志（管理员） ====================
  async function renderAuditLogs(container) {
    const state = { pageNum: 1, pageSize: 15, module: '', status: '', keyword: '' };

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">系统操作审计日志</span>
        </div>
        <div class="toolbar">
          <select id="al-module">
            <option value="">全部模块</option>
            <option value="USER">用户与档案 (USER)</option>
            <option value="CLINIC">门诊诊疗 (CLINIC)</option>
            <option value="BOARDING">寄养照护 (BOARDING)</option>
            <option value="FINANCE">库存财务 (FINANCE)</option>
            <option value="COMMON">公共服务 (COMMON)</option>
          </select>
          <select id="al-status">
            <option value="">全部状态</option>
            <option value="SUCCESS">成功 (SUCCESS)</option>
            <option value="FAIL">失败 (FAIL)</option>
          </select>
          <input id="al-keyword" type="text" placeholder="搜索操作描述 / 操作人 / 接口路径" />
          <button id="al-search-btn" class="btn btn-outline btn-sm" type="button">查询</button>
        </div>
        <div class="table-wrap" id="audit-log-table-wrap"></div>
        <div id="audit-log-pagination"></div>
      </div>
    `;

    async function load() {
      try {
        const res = normalizePage(await Api.listAuditLogs(state));
        const wrap = container.querySelector('#audit-log-table-wrap');
        if (!res.list.length) {
          wrap.innerHTML = '<div class="empty-state">暂无审计日志记录</div>';
        } else {
          wrap.innerHTML = `
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>时间</th>
                  <th>模块</th>
                  <th>操作</th>
                  <th>操作人 / 角色</th>
                  <th>请求接口</th>
                  <th>状态</th>
                  <th>耗时(ms)</th>
                  <th>失败说明</th>
                </tr>
              </thead>
              <tbody>
                ${res.list.map((log) => `
                  <tr>
                    <td>${log.logId}</td>
                    <td>${esc(log.createdAt || '-')}</td>
                    <td><span class="badge badge-teal">${esc(C.AUDIT_MODULES[log.module] || log.module)}</span></td>
                    <td><strong>${esc(log.action)}</strong></td>
                    <td>${esc(log.username || (log.userId ? `#${log.userId}` : '匿名'))} ${log.roleCode ? `<span class="badge badge-gray">${esc(C.ROLES[log.roleCode] || log.roleCode)}</span>` : ''}</td>
                    <td><code>${esc(log.requestMethod || '')} ${esc(log.requestUri || '-')}</code></td>
                    <td>${badge(C.AUDIT_STATUS, log.status)}</td>
                    <td>${esc(log.costMs ?? 0)}</td>
                    <td>${esc(log.errorMessage || '-')}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          `;
        }
        renderPagination(container.querySelector('#audit-log-pagination'), res, (pg) => {
          state.pageNum = pg;
          load();
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    }

    container.querySelector('#al-search-btn').addEventListener('click', () => {
      state.module = container.querySelector('#al-module').value;
      state.status = container.querySelector('#al-status').value;
      state.keyword = container.querySelector('#al-keyword').value.trim();
      state.pageNum = 1;
      load();
    });

    load();
  }

  // ==================== 5. 后台系统数据总览（管理员） ====================
  async function renderAdminDashboard(container) {
    container.innerHTML = '<div class="card"><div class="empty-state">正在加载后台数据总览...</div></div>';
    try {
      const d = await Api.getAdminDashboard();
      const roleRows = Object.entries(d.roleCounts || {});
      const speciesRows = Object.entries(d.speciesCounts || {});

      container.innerHTML = `
        <div class="stats-grid">
          <div class="stat-card">
            <div class="stat-label">系统用户总数</div>
            <div class="stat-value">${esc(d.totalUsers ?? 0)}</div>
            <div class="stat-sub">正常 ${esc(d.activeUsers ?? 0)} / 禁用 ${esc(d.disabledUsers ?? 0)}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">宠物档案总数</div>
            <div class="stat-value">${esc(d.totalPets ?? 0)}</div>
            <div class="stat-sub">覆盖全院未删除建档宠物</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">30天免疫预警数</div>
            <div class="stat-value">${esc(d.vaccineAlertCount ?? 0)}</div>
            <div class="stat-sub">含即将到期与已超期记录</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">系统审计日志</div>
            <div class="stat-value">${esc(d.totalAuditLogs ?? 0)}</div>
            <div class="stat-sub">成功 ${esc(d.successAuditLogs ?? 0)} / 失败 ${esc(d.failAuditLogs ?? 0)}</div>
          </div>
        </div>

        <div class="form-grid-2" style="margin-top:16px;">
          <div class="card">
            <div class="card-header">
              <span class="card-title">用户角色分布</span>
              <button class="btn btn-outline btn-sm" type="button" data-nav="users">管理用户与角色</button>
            </div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>角色</th><th>编码</th><th>人数</th></tr></thead>
                <tbody>
                  ${roleRows.length ? roleRows.map(([code, cnt]) => `
                    <tr>
                      <td>${esc(C.ROLES[code] || code)}</td>
                      <td><span class="badge badge-teal">${esc(code)}</span></td>
                      <td><strong>${esc(cnt)}</strong></td>
                    </tr>
                  `).join('') : '<tr><td colspan="3">暂无数据</td></tr>'}
                </tbody>
              </table>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <span class="card-title">宠物物种分布</span>
              <button class="btn btn-outline btn-sm" type="button" data-nav="pets">管理宠物数据</button>
            </div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>物种</th><th>建档数量</th></tr></thead>
                <tbody>
                  ${speciesRows.length ? speciesRows.map(([sp, cnt]) => `
                    <tr>
                      <td>${esc(sp)}</td>
                      <td><strong>${esc(cnt)}</strong></td>
                    </tr>
                  `).join('') : '<tr><td colspan="2">暂无宠物数据</td></tr>'}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div class="card" style="margin-top:16px;">
          <div class="card-header">
            <span class="card-title">后台快捷入口</span>
          </div>
          <div class="actions-cell">
            <button class="btn btn-primary btn-sm" type="button" data-nav="users">👥 人员与角色分配 / 批量启停</button>
            <button class="btn btn-outline btn-sm" type="button" data-nav="pets">🐶 宠物档案集中管理 / 批量删除</button>
            <button class="btn btn-outline btn-sm" type="button" data-nav="vaccines">💉 免疫驱虫与到期预警</button>
            <button class="btn btn-outline btn-sm" type="button" data-nav="auditLogs">🧾 查看操作审计日志</button>
          </div>
        </div>
      `;

      container.querySelectorAll('[data-nav]').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (window.PetCareApp && window.PetCareApp.navigate) {
            window.PetCareApp.navigate(btn.dataset.nav);
          }
        });
      });
    } catch (err) {
      container.innerHTML = `<div class="card"><div class="empty-state">加载失败：${esc(err.message)}</div></div>`;
      toast(err.message, 'error');
    }
  }

  window.PetCarePages = window.PetCarePages || {};
  window.PetCarePages.pets = renderPets;
  window.PetCarePages.vaccines = renderVaccines;
  window.PetCarePages.users = renderUsers;
  window.PetCarePages.auditLogs = renderAuditLogs;
  window.PetCarePages.adminDashboard = renderAdminDashboard;
})();
