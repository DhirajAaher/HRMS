import axios from 'axios';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: {
    'Content-Type': 'application/json'
  },
  timeout: 15000
});

axiosClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('hrsp_token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const reqUrl = error.config?.url || '';
    if (status === 401 && !reqUrl.includes('/auth/login')) {
      localStorage.removeItem('hrsp_token');
      localStorage.removeItem('hrsp_user');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export const extractErrorMessage = (error, fallback = 'Operation failed') => {
  const data = error?.response?.data;
  if (data?.errors && typeof data.errors === 'object') {
    const firstErr = Object.values(data.errors)[0];
    if (firstErr) return firstErr;
  }
  return data?.message || error?.message || fallback;
};

export default axiosClient;
