(function () {
  const Api = window.PetCareApi;
  const UI = window.PetCareUI;
  const C = window.PetCareConstants;

  let currentUser = null;
  let currentPage = 'dashboard';

  function syncApiBasePreview() {
    const base = Api.getApiBase();
    const input = document.getElementById('api-base-input');
    const preview = document.getElementById('api-base-preview');
    const pill = document.getElementById('server-pill');
    if (input) input.value = base;
    if (preview) preview.textContent = base;
    if (pill) pill.textContent = base;
  }

  function showAuthView() {
    document.getElementById('auth-view').classList.remove('hidden');
    document.getElementById('app-shell').classList.add('hidden');
    syncApiBasePreview();
  }

  function showAppShell(user) {
    currentUser = user;
    document.getElementById('auth-view').classList.add('hidden');
    document.getElementById('app-shell').classList.remove('hidden');

    document.getElementById('user-name-label').textContent = user.realName || user.username || '用户';
    document.getElementById('user-role-badge').textContent = C.ROLES[user.roleCode] || user.roleCode;
    syncApiBasePreview();

    renderSidebar(user.roleCode);
    navigate('dashboard');
  }

  function renderSidebar(roleCode) {
    const nav = document.getElementById('sidebar-nav');
    const allowed = C.NAV_ITEMS.filter((item) => item.roles.includes(roleCode));
    let lastGroup = '';
    nav.innerHTML = '';

    allowed.forEach((item) => {
      if (item.group !== lastGroup) {
        const g = document.createElement('div');
        g.className = 'nav-group-label';
        g.textContent = item.group;
        nav.appendChild(g);
        lastGroup = item.group;
      }
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `nav-item ${item.id === currentPage ? 'active' : ''}`;
      btn.dataset.page = item.id;
      btn.innerHTML = `<span>${item.icon}</span><span>${UI.esc(item.label)}</span>`;
      btn.addEventListener('click', () => {
        document.getElementById('sidebar').classList.remove('open');
        navigate(item.id);
      });
      nav.appendChild(btn);
    });
  }

  function navigate(pageId) {
    const item = C.NAV_ITEMS.find((x) => x.id === pageId);
    if (!item || !currentUser || !item.roles.includes(currentUser.roleCode)) {
      pageId = 'dashboard';
    }
    currentPage = pageId;

    document.querySelectorAll('#sidebar-nav .nav-item').forEach((el) => {
      el.classList.toggle('active', el.dataset.page === pageId);
    });
    const activeItem = C.NAV_ITEMS.find((x) => x.id === pageId);
    document.getElementById('page-title').textContent = activeItem ? activeItem.label : '工作台';

    const content = document.getElementById('page-content');
    const renderer = window.PetCarePages && window.PetCarePages[pageId];
    if (renderer) {
      content.innerHTML = '';
      renderer(content, currentUser);
    } else {
      content.innerHTML = '<div class="card"><div class="empty-state">页面模块未加载</div></div>';
    }
  }

  function bindGlobalEvents() {
    // 登录 / 注册 Tab 切换
    document.querySelectorAll('[data-auth-tab]').forEach((tab) => {
      tab.addEventListener('click', () => {
        const target = tab.dataset.authTab;
        document.querySelectorAll('[data-auth-tab]').forEach((t) => t.classList.toggle('active', t === tab));
        document.getElementById('login-form').classList.toggle('hidden', target !== 'login');
        document.getElementById('register-form').classList.toggle('hidden', target !== 'register');
      });
    });

    // 保存后端地址
    document.getElementById('save-api-base-btn').addEventListener('click', () => {
      Api.setApiBase(document.getElementById('api-base-input').value);
      syncApiBasePreview();
      UI.toast('后端地址已保存', 'success');
    });

    document.getElementById('server-pill').addEventListener('click', () => {
      const next = window.prompt('请输入后端服务基础地址（例如 http://localhost:8080/petcare-ssm）：', Api.getApiBase());
      if (next !== null) {
        Api.setApiBase(next);
        syncApiBasePreview();
        UI.toast('后端地址已更新', 'success');
      }
    });

    // 登录提交
    document.getElementById('login-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        const data = await Api.login(Object.fromEntries(fd.entries()));
        const token = data.token || data.accessToken;
        const user = data.user || data.userInfo || data;
        Api.setAuth(token, user);
        UI.toast('登录成功', 'success');
        showAppShell(user);
      } catch (err) {
        UI.toast(err.message, 'error');
      }
    });

    // 宠主注册提交
    document.getElementById('register-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await Api.register(Object.fromEntries(fd.entries()));
        UI.toast('注册成功，请使用新账号登录', 'success');
        document.querySelector('[data-auth-tab="login"]').click();
        document.getElementById('login-username').value = fd.get('username');
      } catch (err) {
        UI.toast(err.message, 'error');
      }
    });

    // 退出登录（调用服务端注销 Token 并清理本地会话）
    document.getElementById('logout-btn').addEventListener('click', async () => {
      try {
        if (Api.getToken()) {
          await Api.logout();
        }
      } catch (err) {
        // 即使网络异常或 Token 已过期也强制完成本地退出
      } finally {
        Api.clearAuth();
        currentUser = null;
        showAuthView();
        UI.toast('已退出登录', 'info');
      }
    });

    // 移动端侧边栏
    document.getElementById('sidebar-toggle-btn').addEventListener('click', () => {
      document.getElementById('sidebar').classList.add('open');
    });
    document.getElementById('sidebar-close-btn').addEventListener('click', () => {
      document.getElementById('sidebar').classList.remove('open');
    });

    // Modal 关闭
    document.getElementById('modal-close-btn').addEventListener('click', UI.closeModal);
    document.getElementById('modal-backdrop').addEventListener('click', (e) => {
      if (e.target === e.currentTarget) UI.closeModal();
    });
  }

  async function bootstrap() {
    bindGlobalEvents();
    const token = Api.getToken();
    const cachedUser = Api.getUser();
    if (!token) {
      showAuthView();
      return;
    }
    try {
      const me = await Api.me();
      Api.setAuth(token, me);
      showAppShell(me);
    } catch (e) {
      if (cachedUser && e.code !== 10002) {
        showAppShell(cachedUser);
      } else {
        Api.clearAuth();
        showAuthView();
      }
    }
  }

  window.PetCareApp = {
    navigate,
    onAuthExpired(msg) {
      currentUser = null;
      showAuthView();
      UI.toast(msg || '登录已过期，请重新登录', 'warning');
    }
  };

  document.addEventListener('DOMContentLoaded', bootstrap);
})();
