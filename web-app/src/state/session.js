import { reactive, ref } from "vue";
import { fetchMe, loginByCode, loginByPassword, logout, registerAccount } from "../api/app";
import { getAppToken, setAppToken } from "../api/http";

export const token = ref(getAppToken());
export const user = ref(null);
export const loginDialogVisible = ref(false);
export const loggingIn = ref(false);
export const sessionReady = ref(false);

export const loginForm = reactive({
  account: "Nuyoah",
  password: "123456"
});

let sessionPromise;

export async function initializeSession() {
  if (sessionPromise) {
    return sessionPromise;
  }
  sessionPromise = loadCurrentUser().finally(() => {
    sessionReady.value = true;
    sessionPromise = null;
  });
  return sessionPromise;
}

export async function loadCurrentUser() {
  if (!token.value) {
    user.value = null;
    return null;
  }
  try {
    user.value = await fetchMe();
    return user.value;
  } catch {
    clearSession();
    return null;
  }
}

export function openLoginDialog() {
  loginDialogVisible.value = true;
}

export function setCurrentUser(profile) {
  user.value = profile;
}

export function clearSession() {
  setAppToken("");
  token.value = "";
  user.value = null;
}

export function acceptAuthentication(data) {
  setAppToken(data.accessToken);
  token.value = data.accessToken;
  user.value = data.user;
  loginDialogVisible.value = false;
  return data.user;
}

export async function logoutSession() {
  try {
    if (token.value) {
      await logout();
    }
  } finally {
    clearSession();
  }
}

export async function submitLogin() {
  loggingIn.value = true;
  try {
    const data = await loginByPassword(loginForm);
    return acceptAuthentication(data);
  } finally {
    loggingIn.value = false;
  }
}

export async function submitCodeLogin(payload) {
  loggingIn.value = true;
  try { return acceptAuthentication(await loginByCode(payload)); }
  finally { loggingIn.value = false; }
}

export async function submitRegistration(payload) {
  loggingIn.value = true;
  try { return acceptAuthentication(await registerAccount(payload)); }
  finally { loggingIn.value = false; }
}
