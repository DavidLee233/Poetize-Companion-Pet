<template>
  <section class="settings-page">
    <div class="settings-hero">
      <div class="avatar-preview">{{ user?.username?.slice(0, 1) || "P" }}</div>
      <div><p class="eyebrow">ACCOUNT SETTINGS</p><h1>个人资料设置</h1><p>维护用于展示、登录和账号找回的基础信息。</p></div>
    </div>

    <el-card v-if="user" class="settings-card" shadow="never">
      <div class="card-heading"><div><h2>账号资料</h2><p>修改后会立即同步到文章作者和评论用户名。</p></div><el-tag effect="plain">用户 ID {{ user.id }}</el-tag></div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="profile-form">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" maxlength="32" show-word-limit placeholder="2-32 个字符" />
          <p class="field-tip">这是公开显示的名字，也可以用于登录。</p>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="邮箱" prop="email"><el-input v-model="form.email" placeholder="name@example.com" /></el-form-item>
          <el-form-item label="手机号" prop="phoneNumber"><el-input v-model="form.phoneNumber" maxlength="11" placeholder="中国大陆手机号" /></el-form-item>
        </div>
        <el-alert title="邮箱和手机号至少保留一项；修改后的邮箱或手机号也可以直接用于登录。" type="info" :closable="false" show-icon />
        <div class="form-actions"><el-button @click="resetForm">恢复当前资料</el-button><el-button type="primary" :loading="saving" @click="save">保存修改</el-button></div>
      </el-form>
    </el-card>

    <el-card v-else class="login-required" shadow="never">
      <div class="empty-icon">锁</div><h2>登录后才能修改资料</h2><p>登录后即可管理用户名、邮箱和手机号。</p><el-button type="primary" @click="openLoginDialog">立即登录</el-button>
    </el-card>
  </section>
</template>

<script setup>
import { reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { updateProfile } from "../api/app";
import { openLoginDialog, setCurrentUser, user } from "../state/session";

const formRef = ref(null);
const saving = ref(false);
const form = reactive({ username: "", email: "", phoneNumber: "" });
const rules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }, { min: 2, max: 32, message: "用户名长度必须为 2-32 个字符", trigger: "blur" }],
  email: [{ validator: (_rule, value, callback) => { if (!value || /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(value)) callback(); else callback(new Error("邮箱格式不正确")); }, trigger: "blur" }],
  phoneNumber: [{ validator: (_rule, value, callback) => { if (!value || /^1[3-9]\d{9}$/.test(value)) callback(); else callback(new Error("手机号格式不正确")); }, trigger: "blur" }]
};

function resetForm() {
  Object.assign(form, { username: user.value?.username || "", email: user.value?.email || "", phoneNumber: user.value?.phoneNumber || "" });
  formRef.value?.clearValidate();
}

async function save() {
  await formRef.value?.validate();
  if (!form.email.trim() && !form.phoneNumber.trim()) return ElMessage.warning("邮箱和手机号至少保留一项");
  saving.value = true;
  try {
    const profile = await updateProfile({ username: form.username.trim(), email: form.email.trim(), phoneNumber: form.phoneNumber.trim() });
    setCurrentUser(profile);
    resetForm();
    ElMessage.success("个人资料已更新");
  } catch (error) { ElMessage.error(error.message || "资料保存失败"); }
  finally { saving.value = false; }
}

watch(user, resetForm, { immediate: true });
</script>

<style scoped>
.settings-page { max-width: 1040px; margin: 0 auto; padding: 30px 0 70px; }.settings-hero { display: flex; align-items: center; gap: 22px; padding: 34px 38px; border-radius: 30px; color: #f9fffc; background: linear-gradient(125deg,#153d35,#28695a 70%,#c56f3a); box-shadow: 0 24px 55px rgba(21,61,53,.18); }.avatar-preview { width: 86px; height: 86px; flex: 0 0 auto; display: grid; place-items: center; border: 1px solid rgba(255,255,255,.32); border-radius: 28px 28px 28px 8px; background: rgba(255,255,255,.15); font: 700 38px Georgia,serif; backdrop-filter: blur(8px); }.eyebrow { margin: 0; color: #f1bd7c; font-size: 11px; font-weight: 800; letter-spacing: .2em; }.settings-hero h1 { margin: 8px 0 7px; font: 700 clamp(30px,5vw,46px) Georgia,"Microsoft YaHei",serif; }.settings-hero p:last-child { margin: 0; color: #c8dcd5; }
.settings-card,.login-required { margin-top: 22px; padding: 12px; border: 1px solid #eee1d3; border-radius: 24px; background: rgba(255,255,255,.86); }.card-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; padding: 6px 4px 24px; border-bottom: 1px solid #eee8df; }.card-heading h2 { margin: 0 0 6px; color: #183d35; }.card-heading p { margin: 0; color: #849089; }.profile-form { padding: 25px 4px 4px; }.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }.field-tip { margin: 6px 0 0; color: #9aa29e; font-size: 12px; }.form-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 26px; }.login-required { padding: 60px 25px; text-align: center; }.login-required h2 { margin: 16px 0 8px; color: #183d35; }.login-required p { margin: 0 0 22px; color: #7b8781; }.empty-icon { width: 60px; height: 60px; display: grid; place-items: center; margin: auto; border-radius: 20px; color: white; background: #c56f3a; }
@media (max-width:680px) { .settings-page { padding-top: 10px; }.settings-hero { padding: 25px 22px; }.avatar-preview { width: 62px; height: 62px; border-radius: 20px 20px 20px 6px; }.form-grid { grid-template-columns: 1fr; gap: 0; }.card-heading { display: block; }.card-heading .el-tag { margin-top: 12px; } }
</style>
