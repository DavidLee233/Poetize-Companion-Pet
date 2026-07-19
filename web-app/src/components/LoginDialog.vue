<template>
  <el-dialog v-model="loginDialogVisible" width="480px" class="account-dialog" destroy-on-close>
    <template #header>
      <div class="dialog-heading">
        <span class="dialog-mark">P</span>
        <div>
          <strong>Poetize Companion</strong>
          <small>欢迎回到陪伴型社区</small>
        </div>
      </div>
    </template>

    <section v-if="oauthBinding" class="oauth-binding">
      <button type="button" class="oauth-back" @click="cancelOAuthBinding">← 返回其他登录方式</button>
      <div class="oauth-profile">
        <img v-if="oauthBinding.avatar" :src="oauthBinding.avatar" alt="第三方账号头像" />
        <span v-else>{{ oauthBinding.suggestedUsername?.slice(0, 1)?.toUpperCase() }}</span>
        <div><small>{{ oauthBinding.providerName }} 首次登录</small><strong>{{ oauthBinding.suggestedUsername }}</strong></div>
      </div>
      <el-alert title="首次授权需要同时绑定并验证邮箱和手机号。以后可以使用第三方账号、邮箱或手机号登录。" type="info" show-icon :closable="false" />
      <el-form :model="oauthBindForm" label-position="top" class="oauth-bind-form">
        <el-form-item label="绑定邮箱">
          <el-input v-model="oauthBindForm.email" size="large" placeholder="name@example.com">
            <template #append><el-button :disabled="oauthEmailCountdown > 0" :loading="oauthSending === 'EMAIL'" @click="sendOAuthCode('EMAIL')">{{ oauthEmailCountdown > 0 ? `${oauthEmailCountdown} 秒` : "获取验证码" }}</el-button></template>
          </el-input>
        </el-form-item>
        <el-form-item label="邮箱验证码"><el-input v-model="oauthBindForm.emailCode" size="large" maxlength="6" placeholder="6 位邮箱验证码" /></el-form-item>
        <el-form-item label="绑定手机号">
          <el-input v-model="oauthBindForm.phoneNumber" size="large" maxlength="11" placeholder="请输入 11 位手机号">
            <template #append><el-button :disabled="oauthPhoneCountdown > 0" :loading="oauthSending === 'SMS'" @click="sendOAuthCode('SMS')">{{ oauthPhoneCountdown > 0 ? `${oauthPhoneCountdown} 秒` : "获取验证码" }}</el-button></template>
          </el-input>
        </el-form-item>
        <el-form-item label="短信验证码"><el-input v-model="oauthBindForm.phoneCode" size="large" maxlength="6" placeholder="6 位短信验证码" /></el-form-item>
        <el-button type="primary" size="large" class="full-width" :loading="oauthRegistering" @click="finishOAuthRegistration">完成绑定并登录</el-button>
      </el-form>
    </section>

    <template v-else>
    <div class="mode-switch">
      <button :class="{ active: mode === 'login' }" @click="switchMode('login')">登录</button>
      <button :class="{ active: mode === 'register' }" @click="switchMode('register')">注册</button>
      <button :class="{ active: mode === 'reset' }" @click="switchMode('reset')">找回密码</button>
    </div>

    <template v-if="mode === 'login'">
      <div class="method-switch">
        <button :class="{ active: loginMethod === 'password' }" @click="loginMethod = 'password'">密码登录</button>
        <button :class="{ active: loginMethod === 'code' }" @click="loginMethod = 'code'">验证码登录</button>
      </div>

      <el-form v-if="loginMethod === 'password'" :model="loginForm" label-position="top" @keyup.enter="handlePasswordLogin">
        <el-form-item label="账号">
          <el-input v-model="loginForm.account" size="large" placeholder="用户名 / 邮箱 / 手机号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="loginForm.password" size="large" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" size="large" class="full-width" :loading="loggingIn" @click="handlePasswordLogin">
          登录
        </el-button>
      </el-form>

      <el-form v-else :model="codeLoginForm" label-position="top" @keyup.enter="handleCodeLogin">
        <delivery-fields
          v-model:type="codeLoginForm.type"
          v-model:place="codeLoginForm.place"
          v-model:code="codeLoginForm.code"
          :countdown="countdown"
          :sending="sendingCode"
          @send="sendCode('LOGIN', codeLoginForm)"
        />
        <el-button type="primary" size="large" class="full-width" :loading="loggingIn" @click="handleCodeLogin">
          验证码登录
        </el-button>
      </el-form>

      <div class="oauth-divider"><span>或使用第三方账号继续</span></div>
      <div class="oauth-providers">
        <el-tooltip v-for="provider in oauthProviderOptions" :key="provider.code" :content="provider.enabled ? `使用 ${provider.label} 登录` : `${provider.label} 尚未在后台启用`" placement="top">
          <button type="button" class="oauth-provider" :class="[`oauth-${provider.code.toLowerCase()}`, { disabled: !provider.enabled }]" :disabled="oauthWorking" @click="beginOAuth(provider)">
            <span class="oauth-icon"><svg v-if="provider.code === 'GITHUB'" viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M12 .7A11.5 11.5 0 0 0 8.36 23.1c.58.1.79-.25.79-.56v-2.24c-3.22.7-3.9-1.37-3.9-1.37-.52-1.34-1.29-1.7-1.29-1.7-1.05-.72.08-.71.08-.71 1.17.08 1.78 1.2 1.78 1.2 1.04 1.78 2.72 1.27 3.38.97.1-.75.4-1.27.74-1.56-2.57-.29-5.27-1.28-5.27-5.68 0-1.26.45-2.28 1.19-3.09-.12-.29-.52-1.47.11-3.05 0 0 .97-.31 3.16 1.18a10.9 10.9 0 0 1 5.76 0c2.2-1.5 3.16-1.18 3.16-1.18.63 1.58.23 2.76.11 3.05.74.81 1.19 1.83 1.19 3.09 0 4.41-2.71 5.38-5.29 5.67.42.36.79 1.07.79 2.16v3.2c0 .31.21.67.8.56A11.5 11.5 0 0 0 12 .7Z"/></svg><b v-else>{{ provider.mark }}</b></span>
            <small>{{ provider.label }}</small>
          </button>
        </el-tooltip>
      </div>
    </template>

    <el-form v-else-if="mode === 'register'" :model="registerForm" label-position="top">
      <el-form-item label="用户名">
        <el-input v-model="registerForm.username" size="large" maxlength="32" placeholder="2-32 个字符" />
      </el-form-item>
      <el-form-item label="密码">
        <el-input v-model="registerForm.password" size="large" type="password" show-password placeholder="至少 6 位" />
      </el-form-item>
      <delivery-fields
        v-model:type="registerForm.type"
        v-model:place="registerForm.place"
        v-model:code="registerForm.code"
        :countdown="countdown"
        :sending="sendingCode"
        @send="sendCode('REGISTER', registerForm)"
      />
      <el-button type="primary" size="large" class="full-width" :loading="loggingIn" @click="handleRegister">
        创建账号并登录
      </el-button>
    </el-form>

    <el-form v-else :model="resetForm" label-position="top">
      <el-form-item label="新密码">
        <el-input v-model="resetForm.newPassword" size="large" type="password" show-password placeholder="至少 6 位" />
      </el-form-item>
      <delivery-fields
        v-model:type="resetForm.type"
        v-model:place="resetForm.place"
        v-model:code="resetForm.code"
        :countdown="countdown"
        :sending="sendingCode"
        @send="sendCode('RESET_PASSWORD', resetForm)"
      />
      <el-button type="primary" size="large" class="full-width" :loading="submittingReset" @click="handleResetPassword">
        重设密码
      </el-button>
    </el-form>
    </template>

    <p class="privacy-tip">验证码 5 分钟内有效，我们不会向任何人索要你的验证码。</p>
  </el-dialog>
</template>

<script>
import { defineComponent, h } from "vue";
import { ElButton, ElFormItem, ElInput, ElRadioButton, ElRadioGroup } from "element-plus";

const DeliveryFields = defineComponent({
  name: "DeliveryFields",
  props: {
    type: String,
    place: String,
    code: String,
    countdown: Number,
    sending: Boolean
  },
  emits: ["update:type", "update:place", "update:code", "send"],
  setup(props, { emit }) {
    return () => h("div", [
      h(
        ElFormItem,
        { label: "接收方式" },
        () => h(
          ElRadioGroup,
          {
            modelValue: props.type,
            "onUpdate:modelValue": (value) => emit("update:type", value)
          },
          () => [
            h(ElRadioButton, { value: "EMAIL" }, () => "邮箱"),
            h(ElRadioButton, { value: "SMS" }, () => "手机")
          ]
        )
      ),
      h(
        ElFormItem,
        { label: props.type === "EMAIL" ? "邮箱" : "手机号" },
        () => h(ElInput, {
          modelValue: props.place,
          size: "large",
          placeholder: props.type === "EMAIL" ? "name@example.com" : "请输入 11 位手机号",
          "onUpdate:modelValue": (value) => emit("update:place", value)
        })
      ),
      h(
        ElFormItem,
        { label: "验证码" },
        () => h(
          ElInput,
          {
            modelValue: props.code,
            size: "large",
            maxlength: 6,
            placeholder: "6 位验证码",
            "onUpdate:modelValue": (value) => emit("update:code", value)
          },
          {
            append: () => h(
              ElButton,
              {
                disabled: props.countdown > 0 || props.sending,
                loading: props.sending,
                onClick: () => emit("send")
              },
              () => {
                if (props.sending) return "发送中";
                if (props.countdown > 0) return `${props.countdown} 秒`;
                return "获取验证码";
              }
            )
          }
        )
      )
    ]);
  }
});

export default { components: { DeliveryFields } };
</script>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { completeOAuthRegistration, fetchOAuthProviders, fetchOAuthResult, resetPassword, sendVerificationCode, startOAuthLogin } from "../api/app";
import { acceptAuthentication, loginDialogVisible, loggingIn, loginForm, submitCodeLogin, submitLogin, submitRegistration } from "../state/session";

const COMMON_EMAIL_DOMAIN_FIXES = {
  "gamil.com": "gmail.com",
  "gmial.com": "gmail.com",
  "gmai.com": "gmail.com",
  "gmail.con": "gmail.com",
  "outlok.com": "outlook.com",
  "outllok.com": "outlook.com",
  "outlook.con": "outlook.com",
  "hotmial.com": "hotmail.com",
  "hotmal.com": "hotmail.com",
  "qq.con": "qq.com",
  "163.con": "163.com"
};

const mode = ref("login");
const loginMethod = ref("password");
const countdown = ref(0);
const sendingCode = ref(false);
const submittingReset = ref(false);
const codeLoginForm = reactive({ type: "EMAIL", place: "", code: "" });
const registerForm = reactive({ type: "EMAIL", place: "", code: "", username: "", password: "" });
const resetForm = reactive({ type: "EMAIL", place: "", code: "", newPassword: "" });
const oauthProviderOptions = reactive([
  { code: "GITHUB", label: "GitHub", mark: "", enabled: false },
  { code: "GITEE", label: "Gitee", mark: "G", enabled: false },
  { code: "GOOGLE", label: "Gmail", mark: "G", enabled: false },
  { code: "LINUX_DO", label: "Linux.Do", mark: "L", enabled: false }
]);
const oauthBinding = ref(null);
const oauthState = ref("");
const oauthWorking = ref(false);
const oauthRegistering = ref(false);
const oauthSending = ref("");
const oauthEmailCountdown = ref(0);
const oauthPhoneCountdown = ref(0);
const oauthBindForm = reactive({ email: "", emailCode: "", phoneNumber: "", phoneCode: "" });

let countdownTimer;
let oauthEmailTimer;
let oauthPhoneTimer;
let oauthPollTimer;
let oauthPopup;

function switchMode(value) {
  mode.value = value;
  stopCountdown();
}

function getEmailSuggestion(place) {
  const normalized = place.trim().toLowerCase();
  const separatorIndex = normalized.lastIndexOf("@");
  if (separatorIndex <= 0) return "";
  const localPart = normalized.slice(0, separatorIndex);
  const domain = normalized.slice(separatorIndex + 1);
  const correctedDomain = COMMON_EMAIL_DOMAIN_FIXES[domain];
  return correctedDomain ? `${localPart}@${correctedDomain}` : "";
}

function validPlace(form) {
  const place = form.place.trim();
  if (form.type === "EMAIL") {
    if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(place)) {
      ElMessage.warning("请输入正确的邮箱地址");
      return false;
    }
    const suggestion = getEmailSuggestion(place);
    if (suggestion) {
      ElMessage.warning(`邮箱域名可能写错了，你是不是想输入 ${suggestion}？`);
      return false;
    }
  }
  if (form.type === "SMS" && !/^1[3-9]\d{9}$/.test(place)) {
    ElMessage.warning("请输入正确的手机号");
    return false;
  }
  return true;
}

function startCountdown() {
  stopCountdown();
  countdown.value = 60;
  countdownTimer = window.setInterval(() => {
    countdown.value -= 1;
    if (countdown.value <= 0) stopCountdown();
  }, 1000);
}

function stopCountdown() {
  if (countdownTimer) {
    window.clearInterval(countdownTimer);
  }
  countdownTimer = null;
  if (countdown.value < 0) countdown.value = 0;
}

async function sendCode(scene, form) {
  if (sendingCode.value || countdown.value > 0) return;
  if (!validPlace(form)) return;
  sendingCode.value = true;
  try {
    const result = await sendVerificationCode({
      place: form.place.trim(),
      type: form.type,
      scene
    });
    startCountdown();
    ElMessage.success(`验证码已发送至${result.type === "EMAIL" ? "邮箱" : "手机"}`);
  } catch (error) {
    ElMessage.error(error.message || "验证码发送失败");
  } finally {
    sendingCode.value = false;
  }
}

async function handlePasswordLogin() {
  if (!loginForm.account.trim() || !loginForm.password) {
    ElMessage.warning("请输入账号和密码");
    return;
  }
  try {
    await submitLogin();
    ElMessage.success("登录成功");
  } catch (error) {
    ElMessage.error(error.message || "登录失败");
  }
}

async function handleCodeLogin() {
  if (!validPlace(codeLoginForm) || !/^\d{6}$/.test(codeLoginForm.code)) {
    ElMessage.warning("请输入 6 位验证码");
    return;
  }
  try {
    await submitCodeLogin({ place: codeLoginForm.place.trim(), code: codeLoginForm.code });
    ElMessage.success("登录成功");
  } catch (error) {
    ElMessage.error(error.message || "登录失败");
  }
}

async function handleRegister() {
  if (registerForm.username.trim().length < 2 || registerForm.username.trim().length > 32) {
    ElMessage.warning("用户名长度必须为 2-32 个字符");
    return;
  }
  if (registerForm.password.length < 6) {
    ElMessage.warning("密码至少需要 6 位");
    return;
  }
  if (!validPlace(registerForm) || !/^\d{6}$/.test(registerForm.code)) {
    ElMessage.warning("请输入 6 位验证码");
    return;
  }
  const payload = {
    username: registerForm.username.trim(),
    password: registerForm.password,
    code: registerForm.code,
    email: registerForm.type === "EMAIL" ? registerForm.place.trim() : null,
    phoneNumber: registerForm.type === "SMS" ? registerForm.place.trim() : null
  };
  try {
    await submitRegistration(payload);
    ElMessage.success("注册成功，已自动登录");
  } catch (error) {
    ElMessage.error(error.message || "注册失败");
  }
}

async function handleResetPassword() {
  if (resetForm.newPassword.length < 6) {
    ElMessage.warning("新密码至少需要 6 位");
    return;
  }
  if (!validPlace(resetForm) || !/^\d{6}$/.test(resetForm.code)) {
    ElMessage.warning("请输入 6 位验证码");
    return;
  }
  submittingReset.value = true;
  try {
    await resetPassword({
      place: resetForm.place.trim(),
      code: resetForm.code,
      newPassword: resetForm.newPassword
    });
    loginForm.account = resetForm.place.trim();
    loginForm.password = "";
    switchMode("login");
    loginMethod.value = "password";
    ElMessage.success("密码已重置，请使用新密码登录");
  } catch (error) {
    ElMessage.error(error.message || "密码重置失败");
  } finally {
    submittingReset.value = false;
  }
}

async function loadOAuthProviders() {
  try {
    const enabled = new Set((await fetchOAuthProviders()).map(item => item.provider));
    oauthProviderOptions.forEach(item => { item.enabled = enabled.has(item.code); });
  } catch {
    oauthProviderOptions.forEach(item => { item.enabled = false; });
  }
}

async function beginOAuth(provider) {
  if (!provider.enabled) {
    ElMessage.info(`请先让管理员在后台配置并启用 ${provider.label} 登录`);
    return;
  }
  oauthWorking.value = true;
  try {
    const result = await startOAuthLogin(provider.code);
    oauthState.value = result.state;
    oauthPopup = window.open(result.authorizationUrl, "companion-oauth", "popup=yes,width=620,height=760,left=220,top=80");
    if (!oauthPopup) throw new Error("浏览器阻止了授权弹窗，请允许本站打开弹窗后重试");
    stopOAuthPolling();
    oauthPollTimer = window.setInterval(checkOAuthResult, 1200);
  } catch (error) {
    oauthWorking.value = false;
    ElMessage.error(error.message || "第三方授权启动失败");
  }
}

async function checkOAuthResult() {
  if (!oauthState.value) return;
  try {
    const result = await fetchOAuthResult(oauthState.value);
    if (result.status === "PENDING") return;
    stopOAuthPolling();
    oauthWorking.value = false;
    if (result.status === "AUTHENTICATED" && result.authentication) {
      acceptAuthentication(result.authentication);
      oauthPopup?.close();
      ElMessage.success(`已通过 ${result.providerName} 登录`);
      return;
    }
    if (result.status === "NEEDS_BINDING") {
      oauthBinding.value = result;
      oauthBindForm.email = result.suggestedEmail || "";
      oauthBindForm.emailCode = "";
      oauthBindForm.phoneNumber = "";
      oauthBindForm.phoneCode = "";
      oauthPopup?.close();
      return;
    }
    throw new Error(result.message || "第三方授权失败");
  } catch (error) {
    stopOAuthPolling();
    oauthWorking.value = false;
    ElMessage.error(error.message || "第三方登录结果读取失败");
  }
}

function handleOAuthMessage(event) {
  if (event.source !== oauthPopup || event.data?.type !== "companion-oauth-complete" || event.data?.state !== oauthState.value) return;
  checkOAuthResult();
}

async function sendOAuthCode(type) {
  const place = type === "EMAIL" ? oauthBindForm.email.trim() : oauthBindForm.phoneNumber.trim();
  const valid = type === "EMAIL" ? /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(place) : /^1[3-9]\d{9}$/.test(place);
  if (!valid) return ElMessage.warning(type === "EMAIL" ? "请输入正确的邮箱地址" : "请输入正确的手机号");
  oauthSending.value = type;
  try {
    await sendVerificationCode({ place, type, scene: "REGISTER" });
    startOAuthCountdown(type);
    ElMessage.success(type === "EMAIL" ? "邮箱验证码已发送" : "短信验证码已发送");
  } catch (error) { ElMessage.error(error.message || "验证码发送失败"); }
  finally { oauthSending.value = ""; }
}

function startOAuthCountdown(type) {
  const counter = type === "EMAIL" ? oauthEmailCountdown : oauthPhoneCountdown;
  const oldTimer = type === "EMAIL" ? oauthEmailTimer : oauthPhoneTimer;
  if (oldTimer) window.clearInterval(oldTimer);
  counter.value = 60;
  const timer = window.setInterval(() => {
    counter.value -= 1;
    if (counter.value <= 0) window.clearInterval(timer);
  }, 1000);
  if (type === "EMAIL") oauthEmailTimer = timer; else oauthPhoneTimer = timer;
}

async function finishOAuthRegistration() {
  if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(oauthBindForm.email.trim())) return ElMessage.warning("请输入正确的邮箱地址");
  if (!/^\d{6}$/.test(oauthBindForm.emailCode)) return ElMessage.warning("请输入 6 位邮箱验证码");
  if (!/^1[3-9]\d{9}$/.test(oauthBindForm.phoneNumber.trim())) return ElMessage.warning("请输入正确的手机号");
  if (!/^\d{6}$/.test(oauthBindForm.phoneCode)) return ElMessage.warning("请输入 6 位短信验证码");
  oauthRegistering.value = true;
  try {
    const authentication = await completeOAuthRegistration({ state: oauthState.value, ...oauthBindForm, email: oauthBindForm.email.trim(), phoneNumber: oauthBindForm.phoneNumber.trim() });
    acceptAuthentication(authentication);
    oauthBinding.value = null;
    oauthState.value = "";
    ElMessage.success("第三方账号已关联，注册并登录成功");
  } catch (error) { ElMessage.error(error.message || "账号绑定失败"); }
  finally { oauthRegistering.value = false; }
}

function cancelOAuthBinding() {
  oauthBinding.value = null;
  oauthState.value = "";
}

function stopOAuthPolling() {
  if (oauthPollTimer) window.clearInterval(oauthPollTimer);
  oauthPollTimer = null;
}

onMounted(() => {
  loadOAuthProviders();
  window.addEventListener("message", handleOAuthMessage);
});
watch(loginDialogVisible, visible => {
  if (visible) loadOAuthProviders();
  else {
    stopOAuthPolling();
    oauthPopup?.close();
    oauthWorking.value = false;
  }
});
onBeforeUnmount(() => {
  stopCountdown();
  stopOAuthPolling();
  if (oauthEmailTimer) window.clearInterval(oauthEmailTimer);
  if (oauthPhoneTimer) window.clearInterval(oauthPhoneTimer);
  window.removeEventListener("message", handleOAuthMessage);
});
</script>

<style scoped>
.dialog-heading {
  display: flex;
  align-items: center;
  gap: 12px;
}

.dialog-heading strong,
.dialog-heading small {
  display: block;
}

.dialog-heading strong {
  color: #183d35;
  font: 700 20px Georgia, "Microsoft YaHei", serif;
}

.dialog-heading small {
  margin-top: 3px;
  color: #8a9690;
  font-size: 12px;
}

.dialog-mark {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 14px 14px 14px 4px;
  color: white;
  background: #c56f3a;
  font: 700 23px Georgia, serif;
}

.mode-switch {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 5px;
  padding: 5px;
  margin-bottom: 20px;
  border-radius: 14px;
  background: #f3f1eb;
}

.mode-switch button,
.method-switch button {
  padding: 10px;
  border: 0;
  border-radius: 10px;
  color: #77817c;
  background: transparent;
  cursor: pointer;
}

.mode-switch button.active {
  color: #183d35;
  background: white;
  box-shadow: 0 4px 14px rgba(42, 55, 48, 0.08);
  font-weight: 700;
}

.method-switch {
  display: flex;
  gap: 18px;
  margin: 0 0 18px;
  border-bottom: 1px solid #ece8df;
}

.method-switch button {
  padding: 8px 2px 11px;
  border-radius: 0;
}

.method-switch button.active {
  color: #c56f3a;
  border-bottom: 2px solid #c56f3a;
  font-weight: 700;
}

.full-width {
  width: 100%;
}

.oauth-divider { position:relative; margin:22px 0 15px; text-align:center; color:#9aa39f; font-size:12px; }
.oauth-divider::before { content:""; position:absolute; left:0; right:0; top:50%; height:1px; background:#ece8df; }
.oauth-divider span { position:relative; padding:0 12px; background:white; }
.oauth-providers { display:grid; grid-template-columns:repeat(4,1fr); gap:10px; }
.oauth-provider { display:grid; justify-items:center; gap:6px; padding:10px 4px; border:1px solid #e8e4dc; border-radius:14px; color:#52615d; background:white; cursor:pointer; transition:.2s; }
.oauth-provider:hover:not(.disabled) { transform:translateY(-2px); border-color:#d7b397; box-shadow:0 8px 18px rgba(71,61,52,.09); }
.oauth-provider.disabled { opacity:.42; cursor:not-allowed; }
.oauth-icon { width:32px; height:32px; display:grid; place-items:center; border-radius:10px; font:800 17px Arial,sans-serif; }
.oauth-icon svg { width:23px; height:23px; }
.oauth-provider small { font-size:11px; }
.oauth-github .oauth-icon { color:white; background:#24292f; }
.oauth-gitee .oauth-icon { color:white; background:#c71d23; }
.oauth-google .oauth-icon { color:#4285f4; background:conic-gradient(from -45deg,#4285f4 0 25%,#34a853 0 43%,#fbbc05 0 67%,#ea4335 0 84%,#4285f4 0); }
.oauth-google .oauth-icon b { width:22px; height:22px; display:grid; place-items:center; border-radius:50%; background:white; }
.oauth-linux_do .oauth-icon { color:white; background:linear-gradient(#191919 0 56%,#f1b927 56%); }
.oauth-binding { display:grid; gap:16px; }
.oauth-back { justify-self:start; padding:0; border:0; color:#9b633e; background:transparent; cursor:pointer; }
.oauth-profile { display:flex; align-items:center; gap:13px; padding:14px; border-radius:17px; background:#fff7ef; }
.oauth-profile>img,.oauth-profile>span { width:48px; height:48px; display:grid; place-items:center; object-fit:cover; border-radius:15px; color:white; background:#c56f3a; font-size:20px; font-weight:800; }
.oauth-profile small,.oauth-profile strong { display:block; }.oauth-profile small{color:#8d9994;margin-bottom:3px}.oauth-profile strong{color:#263f39;font-size:17px}
.oauth-bind-form { padding-top:2px; }

.privacy-tip {
  margin: 18px 0 0;
  color: #9aa39f;
  font-size: 12px;
  text-align: center;
}

:deep(.el-input-group__append) {
  padding: 0 8px;
}

:deep(.el-input-group__append .el-button) {
  margin: 0;
}

:deep(.el-radio-button__inner) {
  min-width: 90px;
}

@media (max-width: 520px) {
  :deep(.el-dialog) {
    width: calc(100vw - 24px) !important;
  }

  .mode-switch button {
    padding: 9px 3px;
    font-size: 12px;
  }
  .oauth-providers { grid-template-columns:repeat(2,1fr); }
}
</style>
