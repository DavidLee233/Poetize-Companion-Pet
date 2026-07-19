<template>
  <section class="oauth-admin" v-loading="loading">
    <div class="heading"><div><p>CONNECTED ACCOUNTS</p><h2>第三方关联登录</h2><span>配置登录弹窗中的 GitHub、Gitee、Gmail（Google）和 Linux.Do OAuth。</span></div><el-button @click="load">刷新配置</el-button></div>
    <el-alert title="Client Secret 使用服务端 AES-GCM 加密保存，不会返回到浏览器。请先在各平台创建 OAuth 应用，并把对应卡片中的回调地址完整复制到平台控制台。" type="info" show-icon :closable="false" />
    <div class="provider-grid">
      <el-card v-for="provider in providers" :key="provider.provider" shadow="never" class="provider-card">
        <template #header>
          <div class="card-title"><div><span class="provider-mark" :class="provider.provider.toLowerCase()">{{ mark(provider.provider) }}</span><strong>{{ label(provider.provider) }}</strong></div><el-switch v-model="provider.enabled" active-text="启用" /></div>
        </template>
        <el-form label-position="top">
          <el-form-item label="Client ID"><el-input v-model="provider.clientId" autocomplete="off" /></el-form-item>
          <el-form-item label="Client Secret"><el-input v-model="provider.clientSecret" type="password" show-password autocomplete="new-password" :placeholder="provider.clientSecretConfigured ? '已加密保存，留空保持不变' : '请输入 Client Secret'" /></el-form-item>
          <el-checkbox v-model="provider.clearClientSecret">清除已保存的 Client Secret</el-checkbox>
          <el-form-item label="平台回调地址" class="callback-field"><el-input :model-value="provider.callbackUrl" readonly><template #append><el-button @click="copy(provider.callbackUrl)">复制</el-button></template></el-input></el-form-item>
          <p class="provider-tip">{{ tip(provider.provider) }}</p>
          <el-button type="primary" :loading="saving === provider.provider" @click="save(provider)">保存 {{ label(provider.provider) }} 配置</el-button>
        </el-form>
      </el-card>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { fetchOAuthProviderConfigs, updateOAuthProviderConfig } from "../api/admin";

const loading=ref(false),saving=ref(""),providers=ref([]);
const labels={GITHUB:"GitHub",GITEE:"Gitee",GOOGLE:"Gmail（Google）",LINUX_DO:"Linux.Do"};
const tips={
  GITHUB:"GitHub → Settings → Developer settings → OAuth Apps → Authorization callback URL。",
  GITEE:"Gitee → 设置 → 第三方应用 → 创建应用，并开启 user_info 与 emails 权限。",
  GOOGLE:"Google Cloud Console → APIs & Services → Credentials → OAuth 2.0 Client，添加已获授权的重定向 URI。",
  LINUX_DO:"Connect.Linux.Do → 我的应用接入 → 申请新接入，将此地址填写为回调地址。"
};
function label(code){return labels[code]||code} function mark(code){return ({GITHUB:"GH",GITEE:"G",GOOGLE:"G",LINUX_DO:"L"})[code]||"联"} function tip(code){return tips[code]||""}
async function load(){loading.value=true;try{providers.value=(await fetchOAuthProviderConfigs()).map(item=>({...item,clientSecret:"",clearClientSecret:false}));}catch(e){ElMessage.error(e.message)}finally{loading.value=false}}
async function save(provider){saving.value=provider.provider;try{const result=await updateOAuthProviderConfig(provider.provider,{enabled:provider.enabled,clientId:provider.clientId,clientSecret:provider.clientSecret,clearClientSecret:provider.clearClientSecret});Object.assign(provider,result,{clientSecret:"",clearClientSecret:false});ElMessage.success(`${label(provider.provider)} 登录配置已保存`) }catch(e){ElMessage.error(e.message)}finally{saving.value=""}}
async function copy(value){try{await navigator.clipboard.writeText(value);ElMessage.success("回调地址已复制")}catch{ElMessage.warning("复制失败，请手动选择地址")}}
onMounted(load);
</script>

<style scoped>
.oauth-admin{display:grid;gap:18px}.heading,.card-title,.card-title>div{display:flex;align-items:center;justify-content:space-between;gap:14px}.heading p{margin:0;color:#c56b35;font-size:12px;font-weight:800;letter-spacing:.2em}.heading h2{margin:7px 0 4px;font-size:28px}.heading span{color:#8490a2}.provider-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px}.provider-card{border-radius:20px}.card-title>div{justify-content:flex-start}.provider-mark{width:34px;height:34px;display:grid;place-items:center;border-radius:11px;color:#fff;background:#24292f;font-size:12px;font-weight:900}.provider-mark.gitee{background:#c71d23}.provider-mark.google{color:#4285f4;background:#f2f5fb}.provider-mark.linux_do{background:linear-gradient(#191919 0 56%,#efb629 56%)}.callback-field{margin-top:18px}.provider-tip{min-height:38px;margin:0 0 16px;color:#8490a2;font-size:12px;line-height:1.55}@media(max-width:1000px){.provider-grid{grid-template-columns:1fr}}@media(max-width:640px){.heading{align-items:flex-start;flex-direction:column}}
</style>
