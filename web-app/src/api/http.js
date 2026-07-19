import axios from "axios";

const TOKEN_KEY = "companion-app-token";

export function getAppToken() {
  return window.localStorage.getItem(TOKEN_KEY) || "";
}

export function setAppToken(token) {
  if (token) {
    window.localStorage.setItem(TOKEN_KEY, token);
  } else {
    window.localStorage.removeItem(TOKEN_KEY);
  }
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/api",
  timeout: 15000,
  headers: {
    "Cache-Control": "no-cache",
    Pragma: "no-cache"
  }
});

http.interceptors.request.use((config) => {
  const token = getAppToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  if (import.meta.env.DEV) {
    config.params = { ...(config.params || {}), _t: Date.now() };
  }
  return config;
});

http.interceptors.response.use(
  (response) => {
    const payload = response.data;
    if (payload && payload.code !== 0) {
      return Promise.reject(new Error(payload.message || "请求失败"));
    }
    return payload?.data;
  },
  (error) => Promise.reject(new Error(error.response?.data?.message || error.message || "请求失败"))
);

export default http;
