import axiosClient from './axiosClient';

export const healthApi = {
  check: () => axiosClient.get('/health').then((r) => r.data),
};

export const authApi = {
  login: (payload) => axiosClient.post('/auth/login', payload).then((r) => r.data),
  registerParent: (payload) => axiosClient.post('/auth/register-parent', payload).then((r) => r.data),
  forgotPassword: (payload) => axiosClient.post('/auth/forgot-password', payload).then((r) => r.data),
  resetPassword: (payload) => axiosClient.post('/auth/reset-password', payload).then((r) => r.data),
  me: () => axiosClient.get('/auth/me').then((r) => r.data),
  updateProfile: (payload) => axiosClient.put('/auth/profile', payload).then((r) => r.data),
  changePassword: (payload) => axiosClient.post('/auth/change-password', payload).then((r) => r.data),
};

export const adminApi = {
  dashboard: () => axiosClient.get('/admin/dashboard').then((r) => r.data),
  // Drivers
  listDrivers: () => axiosClient.get('/admin/drivers').then((r) => r.data),
  createDriver: (p) => axiosClient.post('/admin/drivers', p).then((r) => r.data),
  updateDriver: (id, p) => axiosClient.put(`/admin/drivers/${id}`, p).then((r) => r.data),
  setDriverStatus: (id, active) => axiosClient.patch(`/admin/drivers/${id}/status`, { active }).then((r) => r.data),
  resetDriverPassword: (id, newPassword) => axiosClient.post(`/admin/drivers/${id}/reset-password`, { newPassword }).then((r) => r.data),
  driverRides: (id) => axiosClient.get(`/admin/drivers/${id}/rides`).then((r) => r.data),
  // Students
  listStudents: () => axiosClient.get('/admin/students').then((r) => r.data),
  createStudent: (p) => axiosClient.post('/admin/students', p).then((r) => r.data),
  updateStudent: (id, p) => axiosClient.put(`/admin/students/${id}`, p).then((r) => r.data),
  geocodeStudent: (id) => axiosClient.post(`/admin/students/${id}/geocode`).then((r) => r.data),
  // Parents
  listParents: () => axiosClient.get('/admin/parents').then((r) => r.data),
  linkParent: (p) => axiosClient.post('/admin/parents/link', p).then((r) => r.data),
  revokeLink: (linkId) => axiosClient.delete(`/admin/parents/links/${linkId}`).then((r) => r.data),
  // Vans
  listVans: () => axiosClient.get('/admin/vans').then((r) => r.data),
  createVan: (p) => axiosClient.post('/admin/vans', p).then((r) => r.data),
  updateVan: (id, p) => axiosClient.put(`/admin/vans/${id}`, p).then((r) => r.data),
  // Routes
  listRoutes: () => axiosClient.get('/admin/routes').then((r) => r.data),
  createRoute: (p) => axiosClient.post('/admin/routes', p).then((r) => r.data),
  addStop: (id, p) => axiosClient.post(`/admin/routes/${id}/stops`, p).then((r) => r.data),
  deleteStop: (id, stopId) => axiosClient.delete(`/admin/routes/${id}/stops/${stopId}`).then((r) => r.data),
  assignStudents: (id, p) => axiosClient.post(`/admin/routes/${id}/students`, p).then((r) => r.data),
  optimizeRoute: (p) => axiosClient.post('/admin/routes/optimize', p).then((r) => r.data),
  approveRoute: (id) => axiosClient.post(`/admin/routes/${id}/approve`).then((r) => r.data),
  assignResources: (id, p) => axiosClient.post(`/admin/routes/${id}/assign`, p).then((r) => r.data),
  delayAlert: (id, message) => axiosClient.post(`/admin/routes/${id}/delay-alert`, { message }).then((r) => r.data),
  // Operations & Reports
  listAttendance: (date) => axiosClient.get('/admin/attendance', { params: date ? { date } : {} }).then((r) => r.data),
  markAttendance: (p) => axiosClient.post('/admin/attendance', p).then((r) => r.data),
  listRides: () => axiosClient.get('/admin/rides').then((r) => r.data),
  listRatings: () => axiosClient.get('/admin/ratings').then((r) => r.data),
  moderateRating: (id, p) => axiosClient.patch(`/admin/ratings/${id}/moderate`, p).then((r) => r.data),
  driverReport: () => axiosClient.get('/admin/reports/drivers').then((r) => r.data),
  routeReport: () => axiosClient.get('/admin/reports/routes').then((r) => r.data),
  downloadDriverCsv: () => axiosClient.get('/admin/reports/drivers/csv', { responseType: 'blob' }),
  auditLogs: () => axiosClient.get('/admin/audit-logs').then((r) => r.data),
};

export const driverApi = {
  dashboard: () => axiosClient.get('/driver/dashboard').then((r) => r.data),
  route: () => axiosClient.get('/driver/route').then((r) => r.data),
  students: () => axiosClient.get('/driver/students').then((r) => r.data),
  rides: () => axiosClient.get('/driver/rides').then((r) => r.data),
  startRide: (p) => axiosClient.post('/rides/start', p || {}).then((r) => r.data),
  endRide: (p) => axiosClient.post('/rides/end', p).then((r) => r.data),
  sendLocation: (p) => axiosClient.post('/rides/location', p).then((r) => r.data),
  markSchoolArrived: (rideId) => axiosClient.post(`/rides/${rideId}/school-arrived`).then((r) => r.data),
  markAttendance: (p) => axiosClient.post('/attendance', p).then((r) => r.data),
};

export const parentApi = {
  dashboard: () => axiosClient.get('/parent/dashboard').then((r) => r.data),
  children: () => axiosClient.get('/parent/children').then((r) => r.data),
  tracking: (id) => axiosClient.get(`/parent/children/${id}/tracking`).then((r) => r.data),
  attendance: (id) => axiosClient.get(`/parent/children/${id}/attendance`).then((r) => r.data),
  rides: (id) => axiosClient.get(`/parent/children/${id}/rides`).then((r) => r.data),
  driver: (id) => axiosClient.get(`/parent/children/${id}/driver`).then((r) => r.data),
  requestLinkChild: (p) => axiosClient.post('/parent/children/link-request', p).then((r) => r.data),
  notifications: () => axiosClient.get('/parent/notifications').then((r) => r.data),
  markRead: (id) => axiosClient.patch(`/parent/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => axiosClient.post('/parent/notifications/read-all').then((r) => r.data),
  saveFcmToken: (p) => axiosClient.post('/parent/fcm-token', p).then((r) => r.data),
  submitRating: (p) => axiosClient.post('/parent/ratings', p).then((r) => r.data),
};
