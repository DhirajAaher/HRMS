import axiosClient from './axiosClient';

const unwrap = (res) => res.data.data;

export const authApi = {
  login: (payload) => axiosClient.post('/auth/login', payload).then(unwrap),
  me: () => axiosClient.get('/auth/me').then(unwrap),
  changePassword: (payload) => axiosClient.post('/auth/change-password', payload).then((r) => r.data),
  logout: () => axiosClient.post('/auth/logout').then((r) => r.data)
};

export const dashboardApi = {
  getDashboard: () => axiosClient.get('/dashboard').then(unwrap)
};

export const employeeApi = {
  search: (params) => axiosClient.get('/employees', { params }).then(unwrap),
  directory: () => axiosClient.get('/employees/directory').then(unwrap),
  team: () => axiosClient.get('/employees/team').then(unwrap),
  me: () => axiosClient.get('/employees/me').then(unwrap),
  updateMe: (payload) => axiosClient.put('/employees/me', payload).then(unwrap),
  getById: (id) => axiosClient.get(`/employees/${id}`).then(unwrap),
  create: (payload) => axiosClient.post('/employees', payload).then(unwrap),
  update: (id, payload) => axiosClient.put(`/employees/${id}`, payload).then(unwrap),
  deactivate: (id) => axiosClient.patch(`/employees/${id}/deactivate`).then(unwrap),
  activate: (id) => axiosClient.patch(`/employees/${id}/activate`).then(unwrap)
};

export const departmentApi = {
  list: (params) => axiosClient.get('/departments', { params }).then(unwrap),
  create: (payload) => axiosClient.post('/departments', payload).then(unwrap),
  update: (id, payload) => axiosClient.put(`/departments/${id}`, payload).then(unwrap),
  assignManager: (id, managerId) =>
    axiosClient.patch(`/departments/${id}/manager`, null, { params: { managerId } }).then(unwrap),
  toggleStatus: (id, active) =>
    axiosClient.patch(`/departments/${id}/status`, null, { params: { active } }).then(unwrap)
};

export const designationApi = {
  list: (params) => axiosClient.get('/designations', { params }).then(unwrap),
  create: (payload) => axiosClient.post('/designations', payload).then(unwrap),
  update: (id, payload) => axiosClient.put(`/designations/${id}`, payload).then(unwrap),
  toggleStatus: (id, active) =>
    axiosClient.patch(`/designations/${id}/status`, null, { params: { active } }).then(unwrap)
};

export const attendanceApi = {
  checkIn: (remarks = '') => axiosClient.post('/attendance/check-in', { remarks }).then(unwrap),
  checkOut: (remarks = '') => axiosClient.post('/attendance/check-out', { remarks }).then(unwrap),
  myToday: () => axiosClient.get('/attendance/today/me').then(unwrap),
  daily: (params) => axiosClient.get('/attendance/daily', { params }).then(unwrap),
  monthly: (params) => axiosClient.get('/attendance/monthly', { params }).then(unwrap),
  summary: (params) => axiosClient.get('/attendance/summary', { params }).then(unwrap),
  recordManual: (payload) => axiosClient.post('/attendance/manual', payload).then(unwrap)
};

export const leaveApi = {
  types: (activeOnly = false) => axiosClient.get('/leaves/types', { params: { activeOnly } }).then(unwrap),
  createType: (payload) => axiosClient.post('/leaves/types', payload).then(unwrap),
  updateType: (id, payload) => axiosClient.put(`/leaves/types/${id}`, payload).then(unwrap),
  myBalances: (year) => axiosClient.get('/leaves/balances/me', { params: { year } }).then(unwrap),
  employeeBalances: (employeeId, year) =>
    axiosClient.get(`/leaves/balances/employee/${employeeId}`, { params: { year } }).then(unwrap),
  allocateBalance: (payload) => axiosClient.post('/leaves/balances/allocate', payload).then(unwrap),
  list: (params) => axiosClient.get('/leaves', { params }).then(unwrap),
  apply: (payload) => axiosClient.post('/leaves', payload).then(unwrap),
  approve: (id, comment = '') => axiosClient.patch(`/leaves/${id}/approve`, { comment }).then(unwrap),
  reject: (id, comment = '') => axiosClient.patch(`/leaves/${id}/reject`, { comment }).then(unwrap),
  cancel: (id) => axiosClient.patch(`/leaves/${id}/cancel`).then(unwrap)
};

export const payrollApi = {
  salaryStructures: () => axiosClient.get('/payroll/salary-structures').then(unwrap),
  mySalaryStructure: () => axiosClient.get('/payroll/salary-structures/me').then(unwrap),
  upsertSalaryStructure: (payload) => axiosClient.post('/payroll/salary-structures', payload).then(unwrap),
  listPayrolls: (params) => axiosClient.get('/payroll', { params }).then(unwrap),
  generateSingle: (payload) => axiosClient.post('/payroll/generate', payload).then(unwrap),
  generateBulk: (year, month) =>
    axiosClient.post('/payroll/generate-bulk', null, { params: { year, month } }).then(unwrap),
  markPaid: (id) => axiosClient.patch(`/payroll/${id}/pay`).then(unwrap),
  myPayslips: () => axiosClient.get('/payroll/payslips/me').then(unwrap),
  getPayslip: (id) => axiosClient.get(`/payroll/payslips/${id}`).then(unwrap)
};

export const recruitmentApi = {
  jobs: (params) => axiosClient.get('/recruitment/jobs', { params }).then(unwrap),
  createJob: (payload) => axiosClient.post('/recruitment/jobs', payload).then(unwrap),
  updateJob: (id, payload) => axiosClient.put(`/recruitment/jobs/${id}`, payload).then(unwrap),
  candidates: (params) => axiosClient.get('/recruitment/candidates', { params }).then(unwrap),
  createCandidate: (payload) => axiosClient.post('/recruitment/candidates', payload).then(unwrap),
  updateCandidate: (id, payload) => axiosClient.put(`/recruitment/candidates/${id}`, payload).then(unwrap),
  applications: (params) => axiosClient.get('/recruitment/applications', { params }).then(unwrap),
  createApplication: (payload) => axiosClient.post('/recruitment/applications', payload).then(unwrap),
  updateApplicationStatus: (id, payload) =>
    axiosClient.patch(`/recruitment/applications/${id}/status`, payload).then(unwrap)
};

export const performanceApi = {
  list: (params) => axiosClient.get('/performance', { params }).then(unwrap),
  create: (payload) => axiosClient.post('/performance', payload).then(unwrap),
  update: (id, payload) => axiosClient.put(`/performance/${id}`, payload).then(unwrap),
  acknowledge: (id, employeeComments) =>
    axiosClient.patch(`/performance/${id}/acknowledge`, { employeeComments }).then(unwrap)
};

export const notificationApi = {
  list: (params) => axiosClient.get('/notifications', { params }).then(unwrap),
  unreadCount: () => axiosClient.get('/notifications/unread-count').then(unwrap),
  markRead: (id) => axiosClient.patch(`/notifications/${id}/read`).then(unwrap),
  markAllRead: () => axiosClient.patch('/notifications/read-all').then(unwrap),
  broadcast: (payload) => axiosClient.post('/notifications/announcement', payload).then(unwrap)
};

export const reportApi = {
  employees: (params) => axiosClient.get('/reports/employees', { params }).then(unwrap),
  attendance: (params) => axiosClient.get('/reports/attendance', { params }).then(unwrap),
  leaves: (params) => axiosClient.get('/reports/leaves', { params }).then(unwrap),
  payroll: (params) => axiosClient.get('/reports/payroll', { params }).then(unwrap),
  departments: () => axiosClient.get('/reports/departments').then(unwrap)
};

export const userApi = {
  list: (params) => axiosClient.get('/users', { params }).then(unwrap),
  create: (payload) => axiosClient.post('/users', payload).then(unwrap),
  update: (id, payload) => axiosClient.put(`/users/${id}`, payload).then(unwrap),
  resetPassword: (id, newPassword) =>
    axiosClient.patch(`/users/${id}/reset-password`, { newPassword }).then((r) => r.data),
  toggleStatus: (id, active) =>
    axiosClient.patch(`/users/${id}/status`, null, { params: { active } }).then(unwrap)
};

export const settingsApi = {
  get: () => axiosClient.get('/settings').then(unwrap),
  update: (payload) => axiosClient.put('/settings', payload).then(unwrap)
};

export const auditApi = {
  list: (params) => axiosClient.get('/audit-logs', { params }).then(unwrap)
};

export const onboardingApi = {
  me: () => axiosClient.get('/onboarding/me').then(unwrap),
  updateSteps: (payload) => axiosClient.put('/onboarding/me/steps', payload).then(unwrap),
  submit: () => axiosClient.post('/onboarding/me/submit').then(unwrap),
  uploadDocument: (documentType, title, file) => {
    const formData = new FormData();
    formData.append('documentType', documentType);
    if (title) formData.append('title', title);
    formData.append('file', file);
    return axiosClient
      .post('/onboarding/me/documents', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      .then(unwrap);
  },
  deleteDocument: (docId) => axiosClient.delete(`/onboarding/me/documents/${docId}`).then((r) => r.data),
  listEmployees: (params) => axiosClient.get('/onboarding/employees', { params }).then(unwrap),
  getEmployee: (employeeId) => axiosClient.get(`/onboarding/employees/${employeeId}`).then(unwrap),
  verifyDocument: (docId, payload) =>
    axiosClient.patch(`/onboarding/documents/${docId}/verify`, payload).then(unwrap),
  reviewEmployee: (employeeId, payload) =>
    axiosClient.patch(`/onboarding/employees/${employeeId}/review`, payload).then(unwrap),
  getDocumentLink: (docId) => axiosClient.get(`/onboarding/documents/${docId}/link`).then(unwrap),
  downloadDocument: (docId) =>
    axiosClient.get(`/onboarding/documents/${docId}/download`, { responseType: 'blob' })
};
