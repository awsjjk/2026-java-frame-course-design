(function () {
  const TOKEN_KEY = 'petcare_jwt_token';
  const USER_KEY = 'petcare_user_info';
  const API_BASE_KEY = 'petcare_api_base';

  function defaultApiBase() {
    if (window.location.protocol.startsWith('http') && window.location.pathname.includes('/petcare-ssm')) {
      return window.location.origin + '/petcare-ssm';
    }
    return 'http://localhost:8080/petcare-ssm';
  }

  function getApiBase() {
    return (localStorage.getItem(API_BASE_KEY) || defaultApiBase()).replace(/\/+$/, '');
  }

  function setApiBase(url) {
    const cleaned = (url || '').trim().replace(/\/+$/, '');
    if (cleaned) {
      localStorage.setItem(API_BASE_KEY, cleaned);
    } else {
      localStorage.removeItem(API_BASE_KEY);
    }
  }

  function getToken() {
    return localStorage.getItem(TOKEN_KEY) || '';
  }

  function setAuth(token, user) {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    if (user) localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function getUser() {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY) || 'null');
    } catch (e) {
      return null;
    }
  }

  function clearAuth() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }

  function buildQuery(params) {
    if (!params) return '';
    const sp = new URLSearchParams();
    Object.keys(params).forEach((k) => {
      const v = params[k];
      if (v !== undefined && v !== null && v !== '') {
        sp.append(k, String(v));
      }
    });
    const qs = sp.toString();
    return qs ? `?${qs}` : '';
  }

  async function request(method, path, body, params) {
    const url = `${getApiBase()}${path}${buildQuery(params)}`;
    const headers = {};
    const token = getToken();
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const opts = { method, headers };
    if (body instanceof FormData) {
      opts.body = body;
    } else if (body !== undefined && body !== null) {
      headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(body);
    }

    let res;
    try {
      res = await fetch(url, opts);
    } catch (err) {
      throw new Error(`无法连接后端服务 (${getApiBase()})，请检查服务是否启动或跨域配置`);
    }

    let json;
    try {
      json = await res.json();
    } catch (e) {
      throw new Error(`服务返回非 JSON 响应 (HTTP ${res.status})`);
    }

    if (json && json.code === 200) {
      return json.data;
    }

    const code = json && json.code ? json.code : res.status;
    const msg = (json && json.message) || `请求失败 (${code})`;
    if (code === 10002) {
      clearAuth();
      if (window.PetCareApp && window.PetCareApp.onAuthExpired) {
        window.PetCareApp.onAuthExpired(msg);
      }
    }
    const err = new Error(`[${code}] ${msg}`);
    err.code = code;
    throw err;
  }

  function resolveAssetUrl(path) {
    if (!path) return '';
    if (path.startsWith('http://') || path.startsWith('https://')) return path;
    return `${getApiBase()}${path.startsWith('/') ? '' : '/'}${path}`;
  }

  window.PetCareApi = {
    getApiBase,
    setApiBase,
    getToken,
    setAuth,
    getUser,
    clearAuth,
    resolveAssetUrl,
    uploadFile(file) {
      const allowed = ['image/jpeg', 'image/png', 'image/webp'];
      if (file.size > 5 * 1024 * 1024) {
        return Promise.reject(new Error('文件大小不能超过 5MB'));
      }
      if (file.type && !allowed.includes(file.type)) {
        return Promise.reject(new Error('仅支持 jpg/jpeg/png/webp 图片格式'));
      }
      const fd = new FormData();
      fd.append('file', file);
      return request('POST', '/api/files/upload', fd);
    },
    // 模块 A：用户与宠物档案
    register: (data) => request('POST', '/api/auth/register', data),
    login: (data) => request('POST', '/api/auth/login', data),
    logout: () => request('POST', '/api/auth/logout'),
    me: () => request('GET', '/api/auth/me'),
    createStaff: (data) => request('POST', '/api/users/staff', data),
    listUsers: (params) => request('GET', '/api/users', null, params),
    listDoctors: () => request('GET', '/api/users/doctors'),
    listRoles: () => request('GET', '/api/users/roles'),
    updateUserStatus: (userId, status) => request('PUT', `/api/users/${userId}/status`, { status }),
    batchUpdateUserStatus: (userIds, status) => request('PUT', '/api/users/batch-status', { userIds, status }),
    updateUserRole: (userId, data) => request('PUT', `/api/users/${userId}/role`, data),
    listAuditLogs: (params) => request('GET', '/api/audit-logs', null, params),
    getAdminDashboard: () => request('GET', '/api/admin/dashboard'),
    createPet: (data) => request('POST', '/api/pets', data),
    listPets: (params) => request('GET', '/api/pets', null, params),
    updatePet: (petId, data) => request('PUT', `/api/pets/${petId}`, data),
    deletePet: (petId) => request('DELETE', `/api/pets/${petId}`),
    batchDeletePets: (petIds) => request('DELETE', '/api/pets/batch', { petIds }),
    createVaccine: (data) => request('POST', '/api/vaccines', data),
    listVaccines: (params) => request('GET', '/api/vaccines', null, params),
    listVaccineAlerts: (params) => request('GET', '/api/vaccines/alerts', null, params),
    // 模块 B：挂号与门诊诊疗
    createSchedule: (data) => request('POST', '/api/schedules', data),
    listSchedules: (params) => request('GET', '/api/schedules', null, params),
    updateScheduleStatus: (scheduleId, status) => request('PUT', `/api/schedules/${scheduleId}/status`, { status }),
    createAppointment: (data) => request('POST', '/api/appointments', data),
    listAppointments: (params) => request('GET', '/api/appointments', null, params),
    cancelAppointment: (apptId, cancelReason) => request('PUT', `/api/appointments/${apptId}/cancel`, { cancelReason }),
    callAppointment: (apptId) => request('PUT', `/api/appointments/${apptId}/call`),
    submitMedicalRecord: (data) => request('POST', '/api/medical-records', data),
    getMedicalRecord: (emrId) => request('GET', `/api/medical-records/${emrId}`),
    listPetMedicalRecords: (petId) => request('GET', `/api/medical-records/pet/${petId}`),
    // 模块 C：寄养与照护
    createCage: (data) => request('POST', '/api/cages', data),
    updateCage: (cageId, data) => request('PUT', `/api/cages/${cageId}`, data),
    listAvailableCages: (params) => request('GET', '/api/cages/available', null, params),
    updateCageStatus: (cageId, status) => request('PUT', `/api/cages/${cageId}/status`, { status }),
    createBoardingOrder: (data) => request('POST', '/api/boarding-orders', data),
    listBoardingOrders: (params) => request('GET', '/api/boarding-orders', null, params),
    cancelBoardingOrder: (orderId) => request('PUT', `/api/boarding-orders/${orderId}/cancel`),
    checkInBoardingOrder: (orderId) => request('PUT', `/api/boarding-orders/${orderId}/check-in`),
    checkOutBoardingOrder: (orderId, data) => request('PUT', `/api/boarding-orders/${orderId}/check-out`, data || {}),
    createCareLog: (orderId, data) => request('POST', `/api/boarding-orders/${orderId}/care-logs`, data),
    listCareLogs: (orderId) => request('GET', `/api/boarding-orders/${orderId}/care-logs`),
    createReview: (data) => request('POST', '/api/reviews', data),
    replyReview: (reviewId, replyContent) => request('PUT', `/api/reviews/${reviewId}/reply`, { replyContent }),
    listReviews: (params) => request('GET', '/api/reviews', null, params),
    // 模块 D：库存与财务
    createInventory: (data) => request('POST', '/api/inventory', data),
    updateInventory: (itemId, data) => request('PUT', `/api/inventory/${itemId}`, data),
    listInventory: (params) => request('GET', '/api/inventory', null, params),
    stockIn: (itemId, data) => request('POST', `/api/inventory/${itemId}/stock-in`, data),
    stockAdjust: (itemId, data) => request('POST', `/api/inventory/${itemId}/stock-adjust`, data),
    listStockLogs: (params) => request('GET', '/api/stock-logs', null, params),
    listBills: (params) => request('GET', '/api/bills', null, params),
    getBillDetail: (billId) => request('GET', `/api/bills/${billId}`),
    payBill: (billId, payMethod) => request('POST', `/api/bills/${billId}/pay`, { payMethod }),
    voidBill: (billId) => request('PUT', `/api/bills/${billId}/void`),
    getReportOverview: (params) => request('GET', '/api/reports/overview', null, params)
  };
})();
