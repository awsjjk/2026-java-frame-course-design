(function () {
  const { esc, money, toast, normalizePage } = window.PetCareUI;
  const Api = window.PetCareApi;
  const C = window.PetCareConstants;

  function drawRevenueChart(canvas, trendList) {
    if (!canvas || !canvas.getContext) return;
    const ctx = canvas.getContext('2d');
    const dpr = window.devicePixelRatio || 1;
    const w = canvas.clientWidth || 640;
    const h = canvas.clientHeight || 240;
    canvas.width = w * dpr;
    canvas.height = h * dpr;
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, w, h);

    if (!trendList || !trendList.length) {
      ctx.fillStyle = '#64748b';
      ctx.font = '13px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('暂无趋势数据', w / 2, h / 2);
      return;
    }

    const pad = { top: 20, right: 20, bottom: 34, left: 56 };
    const cw = w - pad.left - pad.right;
    const ch = h - pad.top - pad.bottom;
    const vals = trendList.map((d) => Number(d.amount || d.totalAmount || 0));
    const maxV = Math.max(100, ...vals);
    const barW = Math.max(10, Math.min(36, (cw / trendList.length) * 0.56));

    ctx.strokeStyle = '#e2e8f0';
    ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
      const y = pad.top + (ch / 4) * i;
      ctx.beginPath();
      ctx.moveTo(pad.left, y);
      ctx.lineTo(w - pad.right, y);
      ctx.stroke();

      ctx.fillStyle = '#64748b';
      ctx.font = '11px sans-serif';
      ctx.textAlign = 'right';
      const label = Math.round(maxV * (1 - i / 4));
      ctx.fillText(`¥${label}`, pad.left - 8, y + 4);
    }

    trendList.forEach((d, idx) => {
      const v = Number(d.amount || d.totalAmount || 0);
      const xCenter = pad.left + (cw / trendList.length) * (idx + 0.5);
      const barH = (v / maxV) * ch;
      const y = pad.top + ch - barH;

      ctx.fillStyle = '#0f766e';
      ctx.beginPath();
      ctx.roundRect ? ctx.roundRect(xCenter - barW / 2, y, barW, barH, [4, 4, 0, 0]) : ctx.rect(xCenter - barW / 2, y, barW, barH);
      ctx.fill();

      ctx.fillStyle = '#475569';
      ctx.font = '11px sans-serif';
      ctx.textAlign = 'center';
      const dt = String(d.date || d.statDate || '').slice(5);
      ctx.fillText(dt, xCenter, h - 12);
    });
  }

  async function renderDashboard(container, user) {
    const role = user.roleCode || 'OWNER';
    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <div>
            <div class="card-title">欢迎回来，${esc(user.realName || user.username)}</div>
            <div class="hint-text">当前身份：${esc(C.ROLES[role] || role)} · 请从左侧菜单进入对应业务模块</div>
          </div>
          <div class="actions-cell" id="dash-quick-actions"></div>
        </div>
      </div>
      <div id="dash-stats" class="stats-grid"></div>
      <div id="dash-extra"></div>
    `;

    const quickEl = container.querySelector('#dash-quick-actions');
    const quickMap = {
      OWNER: [
        { page: 'pets', text: '管理宠物档案' },
        { page: 'schedules', text: '在线挂号' },
        { page: 'cages', text: '预约寄养' },
        { page: 'bills', text: '我的账单' }
      ],
      DOCTOR: [
        { page: 'appointments', text: '待诊队列' },
        { page: 'vaccines', text: '录入免疫记录' },
        { page: 'inventory', text: '查看药品库存' }
      ],
      STAFF: [
        { page: 'schedules', text: '排班管理' },
        { page: 'boarding', text: '寄养入住/退房' },
        { page: 'inventory', text: '库存预警' },
        { page: 'bills', text: '线下收银' }
      ],
      ADMIN: [
        { page: 'users', text: '员工账号管理' },
        { page: 'inventory', text: '库存管理' },
        { page: 'bills', text: '财务账单' }
      ]
    };

    (quickMap[role] || []).forEach((q) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'btn btn-outline btn-sm';
      btn.textContent = q.text;
      btn.addEventListener('click', () => window.PetCareApp.navigate(q.page));
      quickEl.appendChild(btn);
    });

    const statsEl = container.querySelector('#dash-stats');
    const extraEl = container.querySelector('#dash-extra');

    if (role === 'ADMIN') {
      try {
        const report = await Api.getReportOverview({ days: 7 });
        const clinicRev = report.clinicRevenue || 0;
        const boardingRev = report.boardingRevenue || 0;
        const totalRev = report.totalRevenue !== undefined ? report.totalRevenue : Number(clinicRev) + Number(boardingRev);
        const lowStockCount = report.lowStockCount || 0;

        statsEl.innerHTML = `
          <div class="stat-card"><div class="stat-label">总营收</div><div class="stat-value">${money(totalRev)}</div><div class="stat-sub">近 7 天汇总</div></div>
          <div class="stat-card"><div class="stat-label">门诊诊疗营收</div><div class="stat-value">${money(clinicRev)}</div></div>
          <div class="stat-card"><div class="stat-label">宠物寄养营收</div><div class="stat-value">${money(boardingRev)}</div></div>
          <div class="stat-card"><div class="stat-label">低库存告警药品</div><div class="stat-value" style="color:${lowStockCount > 0 ? 'var(--danger)' : 'var(--primary)'}">${lowStockCount}</div></div>
        `;

        const topItems = report.topMedicines || report.topItems || [];
        extraEl.innerHTML = `
          <div class="card">
            <div class="card-header"><span class="card-title">营收趋势</span></div>
            <canvas id="revenue-chart" class="chart-canvas"></canvas>
          </div>
          <div class="card">
            <div class="card-header"><span class="card-title">高频用药 Top 10</span></div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>排名</th><th>药品名称</th><th>累计用量</th><th>金额</th></tr></thead>
                <tbody>
                  ${topItems.length ? topItems.map((it, i) => `
                    <tr>
                      <td>${i + 1}</td>
                      <td>${esc(it.itemName || it.name)}</td>
                      <td>${esc(it.totalQty || it.quantity || 0)}</td>
                      <td>${money(it.totalAmount || it.amount || 0)}</td>
                    </tr>
                  `).join('') : '<tr><td colspan="4" class="empty-state">暂无用药统计数据</td></tr>'}
                </tbody>
              </table>
            </div>
          </div>
        `;
        drawRevenueChart(extraEl.querySelector('#revenue-chart'), report.revenueTrend || report.trend || []);
      } catch (err) {
        statsEl.innerHTML = `<div class="card">报表加载失败：${esc(err.message)}</div>`;
      }
      return;
    }

    // 非 ADMIN 角色展示轻量汇总
    try {
      const [alertsRes, billsRes] = await Promise.allSettled([
        Api.listVaccineAlerts(),
        Api.listBills({ pageNum: 1, pageSize: 5, payStatus: 0 })
      ]);
      const alerts = alertsRes.status === 'fulfilled' ? normalizePage(alertsRes.value).list : [];
      const pendingBills = billsRes.status === 'fulfilled' ? normalizePage(billsRes.value) : { total: 0, list: [] };

      statsEl.innerHTML = `
        <div class="stat-card"><div class="stat-label">免疫到期预警</div><div class="stat-value">${alerts.length}</div><div class="stat-sub">未来 30 天内及已过期</div></div>
        <div class="stat-card"><div class="stat-label">待支付账单</div><div class="stat-value">${pendingBills.total}</div><div class="stat-sub">请及时核销或支付</div></div>
      `;
    } catch (e) {
      toast(e.message, 'warning');
    }
  }

  window.PetCarePages = window.PetCarePages || {};
  window.PetCarePages.dashboard = renderDashboard;
})();
