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

    <el-alert v-if="debugCode" class="debug-code" type="warning" :closable="false" show-icon>
      <template #title>开发环境验证码：<strong>{{ debugCode }}</strong>（已自动填入）</template>
    </el-alert>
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
import { onBeforeUnmount, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { resetPassword, sendVerificationCode } from "../api/app";
import { loginDialogVisible, loggingIn, loginForm, submitCodeLogin, submitLogin, submitRegistration } from "../state/session";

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
const debugCode = ref("");
const sendingCode = ref(false);
const submittingReset = ref(false);
const codeLoginForm = reactive({ type: "EMAIL", place: "", code: "" });
const registerForm = reactive({ type: "EMAIL", place: "", code: "", username: "", password: "" });
const resetForm = reactive({ type: "EMAIL", place: "", code: "", newPassword: "" });

let countdownTimer;

function switchMode(value) {
  mode.value = value;
  debugCode.value = "";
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
    debugCode.value = result.debugCode || "";
    if (result.debugCode) form.code = result.debugCode;
    startCountdown();
    ElMessage.success(result.debugCode ? "开发验证码已生成" : "验证码已发送");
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

onBeforeUnmount(stopCountdown);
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

.debug-code {
  margin-top: 16px;
}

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
}
</style>
