window.PetCareConstants = {
  ROLES: {
    ADMIN: '系统管理员',
    DOCTOR: '执业兽医',
    STAFF: '前台与护工',
    OWNER: '注册宠主'
  },
  PET_GENDER: { 0: '未知', 1: '公', 2: '母' },
  VACCINE_TYPE: { 1: '核心疫苗', 2: '狂犬疫苗', 3: '体内驱虫', 4: '体外驱虫' },
  TIME_SLOT: {
    1: '上午 (08:30-12:00)',
    2: '下午 (13:30-17:30)',
    3: '急诊夜班 (18:00-21:00)'
  },
  SCHEDULE_STATUS: {
    0: { text: '停诊', cls: 'badge-gray' },
    1: { text: '可预约', cls: 'badge-green' }
  },
  APPT_STATUS: {
    0: { text: '待就诊', cls: 'badge-blue' },
    1: { text: '就诊中', cls: 'badge-amber' },
    2: { text: '已完成', cls: 'badge-green' },
    3: { text: '已取消', cls: 'badge-gray' },
    4: { text: '已爽约', cls: 'badge-red' }
  },
  ROOM_TYPE: {
    1: '猫咪标准间',
    2: '猫咪豪华别墅',
    3: '犬类标准间',
    4: '大型犬独立间',
    5: '医疗隔离间'
  },
  CAGE_STATUS: {
    0: { text: '停用维修', cls: 'badge-gray' },
    1: { text: '可用', cls: 'badge-green' },
    2: { text: '入住中', cls: 'badge-amber' },
    3: { text: '待消毒', cls: 'badge-red' }
  },
  BOARDING_STATUS: {
    0: { text: '待入住', cls: 'badge-blue' },
    1: { text: '寄养中', cls: 'badge-amber' },
    2: { text: '待结算', cls: 'badge-teal' },
    3: { text: '已完成', cls: 'badge-green' },
    4: { text: '已取消', cls: 'badge-gray' }
  },
  CARE_CONDITION: {
    1: { text: '正常', cls: 'badge-green' },
    2: { text: '偏少/偏软', cls: 'badge-amber' },
    3: { text: '异常需关注', cls: 'badge-red' }
  },
  INVENTORY_CATEGORY: {
    1: '处方药',
    2: '疫苗驱虫',
    3: '医疗耗材',
    4: '寄养食品与洗护'
  },
  STOCK_CHANGE_TYPE: {
    1: '采购入库',
    2: '处方出库',
    3: '盘盈调增',
    4: '盘亏/报损调减',
    5: '退药回库'
  },
  BILL_BIZ_TYPE: { 1: '门诊诊疗', 2: '宠物寄养' },
  PAY_STATUS: {
    0: { text: '待支付', cls: 'badge-amber' },
    1: { text: '已支付', cls: 'badge-green' },
    2: { text: '已作废', cls: 'badge-gray' }
  },
  PAY_METHOD: { 0: '未支付', 1: '微信', 2: '支付宝', 3: '现金', 4: '刷卡' },
  AUDIT_MODULES: {
    USER: '用户与档案',
    CLINIC: '门诊诊疗',
    BOARDING: '寄养照护',
    FINANCE: '库存财务',
    COMMON: '公共服务'
  },
  AUDIT_STATUS: {
    SUCCESS: { text: '成功', cls: 'badge-green' },
    FAIL: { text: '失败', cls: 'badge-red' }
  },

  NAV_ITEMS: [
    { group: '总览', id: 'dashboard', label: '工作台 / 报表', icon: '📊', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '后台管理', id: 'adminDashboard', label: '后台数据总览', icon: '🛠️', roles: ['ADMIN'] },
    { group: '用户与档案', id: 'pets', label: '宠物档案', icon: '🐶', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '用户与档案', id: 'vaccines', label: '免疫与预警', icon: '💉', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '用户与档案', id: 'users', label: '人员与账号', icon: '👥', roles: ['STAFF', 'ADMIN'] },
    { group: '用户与档案', id: 'auditLogs', label: '操作审计日志', icon: '🧾', roles: ['ADMIN'] },
    { group: '门诊诊疗', id: 'schedules', label: '排班与挂号', icon: '📅', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '门诊诊疗', id: 'appointments', label: '预约与接诊', icon: '🩺', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '寄养照护', id: 'cages', label: '寄养笼位', icon: '🏠', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '寄养照护', id: 'boarding', label: '寄养订单', icon: '🛎️', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '寄养照护', id: 'reviews', label: '服务评价', icon: '⭐', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '库存财务', id: 'inventory', label: '药品与耗材库', icon: '💊', roles: ['DOCTOR', 'STAFF', 'ADMIN'] },
    { group: '库存财务', id: 'bills', label: '财务账单', icon: '💳', roles: ['OWNER', 'DOCTOR', 'STAFF', 'ADMIN'] }
  ]
};
