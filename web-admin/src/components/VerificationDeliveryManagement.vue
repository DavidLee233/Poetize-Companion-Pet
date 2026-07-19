<template>
  <section class="verification-admin" v-loading="loading">
    <div class="heading"><div><p>DELIVERY CHANNELS</p><h2>验证码服务</h2><span>邮箱支持 SMTP，短信可选择阿里云 PNVS 或通用 Webhook。</span></div><el-button @click="load">刷新配置</el-button></div>
    <el-alert title="SMTP 授权码、AccessKey Secret 和 Webhook Token 均会加密保存，后台接口不会返回明文。密钥输入框留空表示保持不变。" type="info" show-icon :closable="false" />
    <div class="channel-grid">
      <el-card shadow="never" class="channel-card">
        <template #header><div class="card-title"><span>✉️ 邮箱验证码</span><el-switch v-model="form.emailEnabled" active-text="启用" /></div></template>
        <el-form label-position="top">
          <div class="two-columns"><el-form-item label="SMTP 主机"><el-input v-model="form.smtpHost" placeholder="例如 smtp.qq.com" /></el-form-item><el-form-item label="SMTP 端口"><el-input-number v-model="form.smtpPort" :min="1" :max="65535" /></el-form-item></div>
          <el-form-item label="SMTP 发件账号"><el-input v-model="form.smtpUsername" placeholder="完整邮箱地址" /></el-form-item>
          <el-form-item label="SMTP 授权码 / 应用密码"><el-input v-model="form.smtpPassword" type="password" show-password :placeholder="form.smtpPasswordConfigured ? '已配置，留空保持不变' : '请输入邮箱授权码'" /></el-form-item>
          <el-form-item><el-checkbox v-model="form.clearSmtpPassword">清除已保存的 SMTP 授权码</el-checkbox></el-form-item>
          <el-form-item label="邮件 From 地址"><el-input v-model="form.emailFrom" placeholder="通常与发件账号相同" /></el-form-item>
          <div class="switches"><el-checkbox v-model="form.smtpAuth">SMTP AUTH</el-checkbox><el-checkbox v-model="form.smtpSslEnabled">SSL</el-checkbox><el-checkbox v-model="form.smtpStarttlsEnabled">STARTTLS</el-checkbox><el-checkbox v-model="form.smtpStarttlsRequired">强制 STARTTLS</el-checkbox></div>
          <el-divider>发送测试</el-divider><div class="test-row"><el-input v-model="emailTestTarget" placeholder="接收测试邮件的邮箱" /><el-button :loading="testingEmail" @click="testChannel('EMAIL')">发送测试邮件</el-button></div>
        </el-form>
      </el-card>
      <el-card shadow="never" class="channel-card">
        <template #header><div class="card-title"><span>📱 短信验证码</span><el-switch v-model="form.smsEnabled" active-text="启用" /></div></template>
        <el-form label-position="top">
          <el-form-item label="短信发送模式">
            <el-radio-group v-model="form.smsProvider">
              <el-radio-button value="ALIYUN_PNVS">阿里云短信认证 PNVS</el-radio-button>
              <el-radio-button value="WEBHOOK">通用 Webhook</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <template v-if="form.smsProvider === 'ALIYUN_PNVS'">
            <el-alert title="仅使用“号码认证服务 → 短信认证”的系统赠送签名和模板，不要填写普通短信 SMS 的自定义签名。" type="warning" show-icon :closable="false" class="channel-tip" />
            <el-form-item label="RAM AccessKey ID"><el-input v-model="form.aliyunAccessKeyId" placeholder="RAM 子用户的 AccessKey ID" /></el-form-item>
            <el-form-item label="RAM AccessKey Secret"><el-input v-model="form.aliyunAccessKeySecret" type="password" show-password :placeholder="form.aliyunAccessKeySecretConfigured ? '已配置，留空保持不变' : '请输入新生成的 AccessKey Secret'" /></el-form-item>
            <el-form-item><el-checkbox v-model="form.clearAliyunAccessKeySecret">清除已保存的 AccessKey Secret</el-checkbox></el-form-item>
            <el-form-item label="系统赠送签名名称"><el-input v-model="form.aliyunSignName" placeholder="从 PNVS 控制台当前可用签名列表完整复制" /></el-form-item>
            <el-form-item label="系统赠送模板 CODE"><el-input v-model="form.aliyunTemplateCode" placeholder="例如控制台显示的 100001，以实际值为准" /></el-form-item>
            <div class="payload-example"><strong>本项目发送参数</strong><span>有效期 300 秒 · 间隔 60 秒 · 失败自动换路重试 · 验证码仍由本站校验</span></div>
          </template>
          <template v-else>
            <el-form-item label="短信 Webhook 地址"><el-input v-model="form.smsWebhookUrl" placeholder="https://sms.example.com/send-code" /></el-form-item>
            <el-form-item label="Webhook Bearer Token"><el-input v-model="form.smsWebhookToken" type="password" show-password :placeholder="form.smsWebhookTokenConfigured ? '已配置，留空保持不变' : '无鉴权时可留空'" /></el-form-item>
            <el-form-item><el-checkbox v-model="form.clearSmsWebhookToken">清除已保存的 Webhook Token</el-checkbox></el-form-item>
            <div class="payload-example"><strong>Webhook 请求格式</strong><pre>{
  "phoneNumber": "13800138000",
  "code": "123456",
  "scene": "LOGIN"
}</pre><span>如配置 Token，请求头会携带 Authorization: Bearer &lt;Token&gt;</span></div>
          </template>
          <el-divider>发送测试</el-divider><div class="test-row"><el-input v-model="smsTestTarget" placeholder="接收测试短信的手机号" /><el-button :loading="testingSms" @click="testChannel('SMS')">发送测试短信</el-button></div>
        </el-form>
      </el-card>
    </div>
    <div class="save-bar"><span v-if="form.updateTime">最近保存：{{ form.updateTime }}</span><el-button type="primary" size="large" :loading="saving" @click="save">保存验证码配置</el-button></div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { fetchVerificationDeliveryConfig, testVerificationDelivery, updateVerificationDeliveryConfig } from "../api/admin";
const loading=ref(false),saving=ref(false),testingEmail=ref(false),testingSms=ref(false),emailTestTarget=ref(""),smsTestTarget=ref("");
const form=reactive({emailEnabled:false,smtpHost:"",smtpPort:465,smtpUsername:"",smtpPassword:"",smtpPasswordConfigured:false,clearSmtpPassword:false,emailFrom:"",smtpAuth:true,smtpSslEnabled:true,smtpStarttlsEnabled:false,smtpStarttlsRequired:false,smsEnabled:false,smsProvider:"ALIYUN_PNVS",smsWebhookUrl:"",smsWebhookToken:"",smsWebhookTokenConfigured:false,clearSmsWebhookToken:false,aliyunAccessKeyId:"",aliyunAccessKeySecret:"",aliyunAccessKeySecretConfigured:false,clearAliyunAccessKeySecret:false,aliyunSignName:"",aliyunTemplateCode:"",updateTime:null});
onMounted(load);
async function load(){loading.value=true;try{Object.assign(form,await fetchVerificationDeliveryConfig(),{smtpPassword:"",smsWebhookToken:"",aliyunAccessKeySecret:"",clearSmtpPassword:false,clearSmsWebhookToken:false,clearAliyunAccessKeySecret:false});}catch(e){ElMessage.error(e.message);}finally{loading.value=false;}}
async function save(){saving.value=true;try{const data=await updateVerificationDeliveryConfig({...form});Object.assign(form,data,{smtpPassword:"",smsWebhookToken:"",aliyunAccessKeySecret:"",clearSmtpPassword:false,clearSmsWebhookToken:false,clearAliyunAccessKeySecret:false});ElMessage.success("验证码服务配置已保存并立即生效");}catch(e){ElMessage.error(e.message);}finally{saving.value=false;}}
async function testChannel(type){const target=type==="EMAIL"?emailTestTarget.value:smsTestTarget.value;if(!target.trim())return ElMessage.warning(type==="EMAIL"?"请填写测试邮箱":"请填写测试手机号");const state=type==="EMAIL"?testingEmail:testingSms;state.value=true;try{await testVerificationDelivery({type,target:target.trim()});ElMessage.success(type==="EMAIL"?"测试邮件已进入后台发送队列":"阿里云已接受测试短信发送请求");}catch(e){ElMessage.error(e.message);}finally{state.value=false;}}
</script>

<style scoped>
.verification-admin{display:grid;gap:18px}.heading,.card-title,.save-bar,.test-row{display:flex;align-items:center;justify-content:space-between;gap:14px}.heading p{margin:0;color:#c56b35;font-size:12px;font-weight:800;letter-spacing:.2em}.heading h2{margin:7px 0 4px;font-size:28px}.heading span,.save-bar span{color:#8490a2}.channel-grid{display:grid;grid-template-columns:1fr 1fr;gap:18px}.channel-card{border-radius:20px}.card-title>span{font-size:18px;font-weight:800}.two-columns{display:grid;grid-template-columns:1fr 160px;gap:14px}.switches{display:flex;flex-wrap:wrap;gap:6px 18px}.test-row .el-input{flex:1}.channel-tip{margin-bottom:18px}.payload-example{padding:16px;border-radius:15px;background:#f5f7fa;color:#5f6c7c}.payload-example strong,.payload-example span{display:block}.payload-example pre{margin:12px 0;padding:12px;border-radius:10px;color:#d7e5ff;background:#172033}.payload-example span{font-size:12px}.save-bar{padding:16px 20px;border:1px solid #edf0f4;border-radius:18px;background:#fff}@media(max-width:1000px){.channel-grid{grid-template-columns:1fr}}@media(max-width:640px){.two-columns{grid-template-columns:1fr}.heading,.save-bar,.test-row{align-items:flex-start;flex-direction:column}.test-row .el-input{width:100%}}
</style>
