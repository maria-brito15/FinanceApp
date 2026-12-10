import api from './api';

/** Thin, typed-by-convention wrappers around the REST endpoints documented in docs/api-reference.md. */

export const authApi = {
  me: () => api.get('/auth/me').then((r) => r.data),
  login: (email, password) => api.post('/auth/login', { email, password }).then((r) => r.data),
  register: (username, email, password) =>
    api.post('/auth/register', { username, email, password }).then((r) => r.data),
  logout: () => api.post('/auth/logout'),
  forgotPassword: (email) => api.post('/auth/forgot-password', { email }),
  resetPassword: (token, newPassword) => api.post('/auth/reset-password', { token, newPassword }),
  verifyEmail: (token) => api.post('/auth/verify-email', { token }),
};

export const userApi = {
  update: (payload) => api.post('/api/user/edit', payload).then((r) => r.data),
  changePassword: (currentPassword, newPassword) =>
    api.post('/api/user/password', { currentPassword, newPassword }),
  resendVerification: () => api.post('/api/user/resend-verification'),
};

export const transactionApi = {
  list: () => api.get('/api/transactions').then((r) => r.data),
  summary: () => api.get('/api/transactions/summary').then((r) => r.data),
  create: (payload) => api.post('/api/transactions', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/api/transactions/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/api/transactions/${id}`),
};

export const categoryApi = {
  list: () => api.get('/api/categories').then((r) => r.data),
};
