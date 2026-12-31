import axios from 'axios';

export const TOKEN_KEY = 'svt_access_token';
export const USER_KEY = 'svt_user';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status ?? null;
    if (status === 401 && !error.config?.url?.includes('/auth/login')) {
      window.dispatchEvent(new CustomEvent('svt:unauthorized'));
    }
    const message =
      error.response?.data?.error ||
      error.response?.data?.message ||
      (error.response?.data?.fields
        ? Object.values(error.response.data.fields).join(' ')
        : null) ||
      error.message ||
      'Request failed. Please try again.';
    return Promise.reject({
      status,
      code: error.response?.data?.code ?? null,
      message,
      fields: error.response?.data?.fields ?? null,
      data: error.response?.data ?? null,
    });
  }
);

export default axiosClient;
