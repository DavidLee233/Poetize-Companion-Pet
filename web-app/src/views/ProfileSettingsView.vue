<template>
  <section class="settings-page">
    <div class="settings-hero">
      <img class="avatar-preview" :src="resolveAvatar(user)" alt="当前头像" />
      <div>
        <p class="eyebrow">ACCOUNT SETTINGS</p>
        <h1>个人资料设置</h1>
        <p>维护用于展示、登录和账号找回的基础信息。</p>
      </div>
    </div>

    <el-card v-if="user" class="settings-card" shadow="never">
      <div v-if="membership" class="membership-card">
        <div>
          <p class="membership-label">MEMBERSHIP</p>
          <h2>{{ membership.displayName }}</h2>
          <p>{{ membership.free ? "当前使用社区基础权益" : `有效期至 ${formatDateTime(membership.endTime)}` }}</p>
        </div>
        <div class="entitlement-list">
          <el-tag v-for="item in membership.entitlements" :key="item" effect="plain">{{ entitlementName(item) }}</el-tag>
        </div>
      </div>

      <div class="avatar-setting">
        <img :src="resolveAvatar(user)" alt="头像预览" />
        <div class="avatar-copy">
          <h2>个人头像</h2>
          <p>未设置头像时会自动分配一款随机头像，也可以上传喜欢的图片进行更换。</p>
          <div class="avatar-actions">
            <el-button type="primary" :loading="uploading" @click="avatarInput?.click()">选择新头像</el-button>
            <span>支持 JPG、PNG、WebP、GIF，最大 5MB</span>
          </div>
          <input ref="avatarInput" class="avatar-input" type="file" accept="image/jpeg,image/png,image/webp,image/gif" @change="changeAvatar" />
        </div>
      </div>

      <div class="card-heading">
        <div><h2>账号资料</h2><p>修改后会立即同步到文章作者和评论用户名。</p></div>
        <el-tag effect="plain">用户 ID {{ user.id }}</el-tag>
      </div>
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

      <div class="password-setting">
        <div class="card-heading password-heading">
          <div><h2>修改登录密码</h2><p>需要验证当前密码；修改成功后，所有设备都需要重新登录。</p></div>
          <el-tag type="warning" effect="plain">安全设置</el-tag>
        </div>
        <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top" class="password-form">
          <el-form-item label="当前密码" prop="currentPassword">
            <el-input v-model="passwordForm.currentPassword" type="password" show-password autocomplete="current-password" placeholder="请输入当前密码" />
          </el-form-item>
          <div class="form-grid">
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password autocomplete="new-password" placeholder="6-72 位字符" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password autocomplete="new-password" placeholder="请再次输入新密码" @keyup.enter="submitPassword" />
            </el-form-item>
          </div>
          <div class="form-actions"><el-button @click="resetPasswordForm">清空</el-button><el-button type="primary" :loading="changingPassword" @click="submitPassword">修改密码</el-button></div>
        </el-form>
      </div>
    </el-card>

    <el-card v-else class="login-required" shadow="never">
      <div class="empty-icon">钥</div><h2>登录后才能修改资料</h2><p>登录后即可管理头像、用户名、邮箱和手机号。</p><el-button type="primary" @click="openLoginDialog">立即登录</el-button>
    </el-card>
  </section>
</template>

<script setup>
import { reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { changePassword, fetchMyMembership, updateProfile, uploadProfileAvatar } from "../api/app";
import { clearSession, openLoginDialog, setCurrentUser, user } from "../state/session";
import { resolveAvatar } from "../utils/avatar";
import { formatDateTime } from "../utils/format";

const formRef = ref(null);
const avatarInput = ref(null);
const saving = ref(false);
const uploading = ref(false);
const changingPassword = ref(false);
const membership = ref(null);
const form = reactive({ username: "", email: "", phoneNumber: "" });
const passwordFormRef = ref(null);
const passwordForm = reactive({ currentPassword: "", newPassword: "", confirmPassword: "" });
const rules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }, { min: 2, max: 32, message: "用户名长度必须为 2-32 个字符", trigger: "blur" }],
  email: [{ validator: (_rule, value, callback) => { if (!value || /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(value)) callback(); else callback(new Error("邮箱格式不正确")); }, trigger: "blur" }],
  phoneNumber: [{ validator: (_rule, value, callback) => { if (!value || /^1[3-9]\d{9}$/.test(value)) callback(); else callback(new Error("手机号格式不正确")); }, trigger: "blur" }]
};
const passwordRules = {
  currentPassword: [{ required: true, message: "请输入当前密码", trigger: "blur" }],
  newPassword: [{ required: true, message: "请输入新密码", trigger: "blur" }, { min: 6, max: 72, message: "密码长度必须为 6-72 位", trigger: "blur" }],
  confirmPassword: [{ validator: (_rule, value, callback) => { if (!value) callback(new Error("请再次输入新密码")); else if (value !== passwordForm.newPassword) callback(new Error("两次输入的新密码不一致")); else callback(); }, trigger: "blur" }]
};

function resetPasswordForm() {
  Object.assign(passwordForm, { currentPassword: "", newPassword: "", confirmPassword: "" });
  passwordFormRef.value?.clearValidate();
}

async function submitPassword() {
  await passwordFormRef.value?.validate();
  changingPassword.value = true;
  try {
    await changePassword({ currentPassword: passwordForm.currentPassword, newPassword: passwordForm.newPassword });
    resetPasswordForm();
    clearSession();
    ElMessage.success("密码已修改，请使用新密码重新登录");
    openLoginDialog();
  } catch (error) { ElMessage.error(error.message || "密码修改失败"); }
  finally { changingPassword.value = false; }
}

function resetForm() {
  Object.assign(form, { username: user.value?.username || "", email: user.value?.email || "", phoneNumber: user.value?.phoneNumber || "" });
  formRef.value?.clearValidate();
}

const ENTITLEMENT_NAMES = {
  COMMUNITY_BASE: "社区基础功能",
  PET_BASIC: "基础宠物互动",
  GAME_RANKING: "小游戏排行",
  PET_ADVANCED: "进阶宠物能力",
  MUSIC_PREMIUM: "会员音乐",
  PROFILE_BADGE: "会员身份标识"
};

function entitlementName(code) { return ENTITLEMENT_NAMES[code] || code; }

async function loadMembership(value) {
  if (!value) { membership.value = null; return; }
  try { membership.value = await fetchMyMembership(); }
  catch { membership.value = null; }
}

async function changeAvatar(event) {
  const file = event.target.files?.[0];
  event.target.value = "";
  if (!file) return;
  if (!["image/jpeg", "image/png", "image/webp", "image/gif"].includes(file.type)) return ElMessage.warning("请选择 JPG、PNG、WebP 或 GIF 图片");
  if (file.size > 5 * 1024 * 1024) return ElMessage.warning("头像图片不能超过 5MB");
  uploading.value = true;
  try {
    setCurrentUser(await uploadProfileAvatar(file));
    ElMessage.success("头像已更新");
  } catch (error) { ElMessage.error(error.message || "头像上传失败"); }
  finally { uploading.value = false; }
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
watch(user, loadMembership, { immediate: true });
</script>

<style scoped>
.settings-page { max-width: 1040px; margin: 0 auto; padding: 30px 0 70px; }
.settings-hero { display: flex; align-items: center; gap: 22px; padding: 34px 38px; border-radius: 30px; color: #f9fffc; background: linear-gradient(125deg,#153d35,#28695a 70%,#c56f3a); box-shadow: 0 24px 55px rgba(21,61,53,.18); }
.avatar-preview { width: 86px; height: 86px; flex: 0 0 auto; border: 1px solid rgba(255,255,255,.32); border-radius: 28px 28px 28px 8px; background: rgba(255,255,255,.15); object-fit: cover; backdrop-filter: blur(8px); }
.eyebrow { margin: 0; color: #f1bd7c; font-size: 11px; font-weight: 800; letter-spacing: .2em; }
.settings-hero h1 { margin: 8px 0 7px; font: 700 clamp(30px,5vw,46px) Georgia,"Microsoft YaHei",serif; }
.settings-hero p:last-child { margin: 0; color: #c8dcd5; }
.settings-card,.login-required { margin-top: 22px; padding: 12px; border: 1px solid #eee1d3; border-radius: 24px; background: rgba(255,255,255,.86); }
.membership-card { display: flex; align-items: center; justify-content: space-between; gap: 24px; margin-bottom: 18px; padding: 22px; border-radius: 20px; color: #f8fbff; background: linear-gradient(135deg,#15263f,#264f67 62%,#9a6038); box-shadow: 0 14px 32px rgba(21,38,63,.15); }
.membership-card h2 { margin: 3px 0 6px; }.membership-card p { margin: 0; color: #cbd9e5; }.membership-label { color: #75e5e0 !important; font-size: 11px; font-weight: 800; letter-spacing: .18em; }
.entitlement-list { display: flex; justify-content: flex-end; flex-wrap: wrap; gap: 8px; }.entitlement-list :deep(.el-tag) { color: #eafcff; border-color: rgba(117,229,224,.35); background: rgba(255,255,255,.08); }
.avatar-setting { display: flex; align-items: center; gap: 22px; margin-bottom: 24px; padding: 20px; border-radius: 19px; background: linear-gradient(135deg,#eefaf6,#fff5ea); }
.avatar-setting > img { width: 92px; height: 92px; flex: 0 0 auto; border: 4px solid white; border-radius: 28px; object-fit: cover; box-shadow: 0 12px 26px rgba(34,92,75,.16); }
.avatar-copy h2 { margin: 0 0 6px; color: #183d35; }.avatar-copy p { margin: 0 0 14px; color: #788780; }
.avatar-actions { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; }.avatar-actions span { color: #9aa29e; font-size: 12px; }.avatar-input { display: none; }
.card-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; padding: 6px 4px 24px; border-bottom: 1px solid #eee8df; }
.card-heading h2 { margin: 0 0 6px; color: #183d35; }.card-heading p { margin: 0; color: #849089; }
.profile-form { padding: 25px 4px 4px; }.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }.field-tip { margin: 6px 0 0; color: #9aa29e; font-size: 12px; }
.password-setting { margin-top: 26px; padding-top: 6px; border-top: 1px solid #eee8df; }.password-heading { padding-top: 22px; }.password-form { padding: 25px 4px 4px; }
.form-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 26px; }.login-required { padding: 60px 25px; text-align: center; }.login-required h2 { margin: 16px 0 8px; color: #183d35; }.login-required p { margin: 0 0 22px; color: #7b8781; }.empty-icon { width: 60px; height: 60px; display: grid; place-items: center; margin: auto; border-radius: 20px; color: white; background: #c56f3a; }
@media (max-width:680px) { .settings-page { padding-top: 10px; }.settings-hero { padding: 25px 22px; }.avatar-preview { width: 62px; height: 62px; border-radius: 20px 20px 20px 6px; }.membership-card { align-items: flex-start; flex-direction: column; }.entitlement-list { justify-content: flex-start; }.avatar-setting { align-items: flex-start; padding: 16px; }.avatar-setting > img { width: 70px; height: 70px; border-radius: 22px; }.form-grid { grid-template-columns: 1fr; gap: 0; }.card-heading { display: block; }.card-heading .el-tag { margin-top: 12px; } }
</style>
