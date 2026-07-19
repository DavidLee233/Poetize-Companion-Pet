<template>
  <div class="shop-page" v-loading="loading">
    <section class="shop-hero">
      <div>
        <p class="eyebrow">CARD STORE · 即买即发</p>
        <h1>{{ settings.shop_name || "小李 Pet 发卡商城" }}</h1>
        <p>{{ settings.shop_notice || "数字商品自动发货，订单与社区账号相互关联。" }}</p>
      </div>
      <div class="hero-actions">
        <el-button round @click="orderDialog = true">🔎 查询订单</el-button>
        <el-button v-if="user" type="primary" round @click="openMine">📦 我的购买</el-button>
        <el-button v-if="user" round @click="openAccount">💰 商城账户</el-button>
      </div>
    </section>

    <section class="store-layout">
      <aside class="category-panel">
        <div class="panel-title"><span>商品分类</span><small>{{ products.length }} 件</small></div>
        <button :class="{ active: selectedCategory === 0 }" @click="selectedCategory = 0"><b>✨</b><span>全部商品</span></button>
        <button v-for="item in categories" :key="item.id" :class="{ active: selectedCategory === item.id }" @click="selectedCategory = item.id">
          <b><img v-if="isImage(item.icon)" :src="item.icon" :alt="item.name" /><span v-else>{{ item.icon || "🎁" }}</span></b><span>{{ item.name }}</span>
        </button>
        <div class="safe-tip">🛡️ 卡密仅在支付完成后展示，请妥善保存订单号。</div>
      </aside>

      <main class="products-panel">
        <div class="product-toolbar">
          <div><strong>{{ currentCategoryName }}</strong><span>选择喜欢的数字商品</span></div>
          <el-input v-model="keyword" clearable prefix-icon="Search" placeholder="搜索商品" />
        </div>
        <div v-if="filteredProducts.length" class="product-grid">
          <article v-for="product in filteredProducts" :key="product.id" class="product-card" @click="openProduct(product)">
            <div class="cover-wrap">
              <img v-if="product.cover_url" :src="product.cover_url" :alt="product.name" />
              <span v-else>🎫</span>
              <i v-if="product.recommended">店长推荐</i>
              <em v-if="product.seckill_enabled">限时秒杀</em>
            </div>
            <div class="product-copy">
              <small>{{ product.category_name }}</small><h3>{{ product.name }}</h3>
              <p>{{ plainText(product.description) || "购买后自动显示卡密信息" }}</p>
              <div class="stock-line"><span v-if="!product.inventory_hidden">库存 {{ product.inventory }}</span><span>已售 {{ product.purchase_count }}</span></div>
              <div class="price-line"><span>¥<strong>{{ money(product.price) }}</strong></span><button>立即购买</button></div>
            </div>
          </article>
        </div>
        <el-empty v-else description="当前分类还没有上架商品" />
      </main>
    </section>

    <el-dialog v-model="productDialog" width="min(760px, 94vw)" class="purchase-dialog" destroy-on-close>
      <template #header><div class="dialog-title"><span>🎁</span><div><strong>{{ selectedProduct?.name }}</strong><small>{{ selectedProduct?.category_name }}</small></div></div></template>
      <div class="product-detail" v-html="selectedProduct?.description || '暂无商品说明'" />
      <el-form :model="purchase" label-position="top">
        <div class="form-grid">
          <el-form-item label="购买数量"><el-input-number v-model="purchase.quantity" :min="selectedProduct?.minimum || 1" :max="selectedProduct?.maximum || 999" /></el-form-item>
          <el-form-item label="联系方式"><el-input v-model="purchase.contact" :placeholder="contactPlaceholder" /></el-form-item>
          <el-form-item v-if="selectedProduct?.query_password_required" label="订单查询密码"><el-input v-model="purchase.queryPassword" show-password type="password" /></el-form-item>
          <el-form-item v-if="selectedProduct?.coupon_enabled" label="优惠券"><el-input v-model="purchase.couponCode" placeholder="没有可不填" /></el-form-item>
        </div>
        <el-form-item label="支付方式">
          <el-radio-group v-model="purchase.paymentMethodId" class="pay-methods">
            <el-radio-button v-for="pay in paymentMethods" :key="pay.id" :value="pay.id"><span class="pay-option"><b :class="`pay-${pay.code}`">{{ pay.icon || pay.name.slice(0,1) }}</b>{{ pay.name }}</span></el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div class="amount-box"><span>应付金额 <small>优惠和手续费以订单结算结果为准</small></span><strong>¥ {{ estimatedAmount }}</strong></div>
      <template #footer><el-button @click="productDialog=false">再看看</el-button><el-button type="primary" :loading="submitting" @click="submitOrder">确认下单</el-button></template>
    </el-dialog>

    <el-dialog v-model="orderDialog" title="查询我的订单" width="min(620px, 94vw)">
      <el-form :model="query" label-position="top"><el-form-item label="订单号"><el-input v-model="query.tradeNo" /></el-form-item><el-form-item label="下单联系方式"><el-input v-model="query.contact" /></el-form-item><el-form-item label="查询密码（如设置）"><el-input v-model="query.password" type="password" show-password /></el-form-item></el-form>
      <template #footer><el-button type="primary" :loading="querying" @click="findOrder">查询订单</el-button></template>
    </el-dialog>

    <el-drawer v-model="resultDrawer" title="订单与发货信息" size="min(640px, 94vw)">
      <div v-if="currentOrder" class="order-result">
        <div class="order-status"><span>{{ statusLabel(currentOrder.status) }}</span><strong>¥ {{ money(currentOrder.total_amount) }}</strong></div>
        <dl><dt>订单号</dt><dd>{{ currentOrder.trade_no }}</dd><dt>商品</dt><dd>{{ currentOrder.product_name }} × {{ currentOrder.quantity }}</dd><dt>联系方式</dt><dd>{{ currentOrder.contact }}</dd><dt>下单时间</dt><dd>{{ currentOrder.create_time }}</dd></dl>
        <div v-if="currentOrder.delivered_secret" class="secret-box"><span>发货内容</span><pre>{{ currentOrder.delivered_secret }}</pre><el-button @click="copySecret">复制全部</el-button></div>
        <el-alert v-else :title="currentOrder.status === 'PAID' ? '订单已支付，等待商家发货' : '订单尚未支付'" :type="currentOrder.status === 'PAID' ? 'success' : 'warning'" show-icon :closable="false" />
      </div>
    </el-drawer>
    <el-drawer v-model="accountDrawer" title="商城账户" size="min(720px,94vw)">
      <div v-if="accountData.account" class="account-center">
        <div class="account-balance"><span>可用余额<small>{{ accountData.account.group_name || "普通会员" }}</small></span><strong>¥ {{ money(accountData.account.balance) }}</strong></div>
        <el-tabs>
          <el-tab-pane label="资金账单"><el-table :data="accountData.bills || []" max-height="430"><el-table-column prop="create_time" label="时间" width="170"/><el-table-column prop="type" label="类型" width="100"/><el-table-column prop="log" label="说明"/><el-table-column label="金额" width="110"><template #default="{row}"><span :class="row.direction==='IN'?'income':'expense'">{{ row.direction==='IN'?'+':'-' }}¥{{ money(row.amount) }}</span></template></el-table-column></el-table></el-tab-pane>
          <el-tab-pane label="申请提现"><el-form :model="cashForm" label-position="top"><el-form-item label="提现金额"><el-input-number v-model="cashForm.amount" :min="1" :precision="2" /></el-form-item><el-form-item label="收款方式"><el-radio-group v-model="cashForm.channel"><el-radio-button value="ALIPAY">支付宝</el-radio-button><el-radio-button value="WECHAT">微信</el-radio-button></el-radio-group></el-form-item><el-form-item label="收款账号或二维码说明"><el-input v-model="cashForm.account" /></el-form-item><el-button type="primary" @click="submitCash">提交提现审核</el-button></el-form></el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { useRoute } from "vue-router";
import { createShopOrder, fetchMyShopOrders, fetchShopAccount, fetchShopStorefront, queryShopOrder, requestShopCash } from "../api/app";
import { openLoginDialog, user } from "../state/session";

const loading=ref(false),submitting=ref(false),querying=ref(false),productDialog=ref(false),orderDialog=ref(false),resultDrawer=ref(false),accountDrawer=ref(false);
const route=useRoute();
const categories=ref([]),products=ref([]),paymentMethods=ref([]),settings=ref({}),selectedCategory=ref(0),keyword=ref(""),selectedProduct=ref(null),currentOrder=ref(null);
const purchase=reactive({quantity:1,contact:"",queryPassword:"",couponCode:"",paymentMethodId:null});
const query=reactive({tradeNo:"",contact:"",password:""});
const accountData=ref({});const cashForm=reactive({amount:1,channel:"ALIPAY",account:""});
const filteredProducts=computed(()=>products.value.filter(p=>(!selectedCategory.value||p.category_id===selectedCategory.value)&&(!keyword.value||p.name.toLowerCase().includes(keyword.value.toLowerCase()))));
const currentCategoryName=computed(()=>selectedCategory.value?categories.value.find(c=>c.id===selectedCategory.value)?.name||"商品":"全部商品");
const estimatedAmount=computed(()=>money((Number(selectedProduct.value?.price)||0)*purchase.quantity));
const contactPlaceholder=computed(()=>"请输入接收支付结果和卡密的邮箱");
onMounted(async()=>{await load();await restoreReturnedOrder();});
async function load(){loading.value=true;try{const data=await fetchShopStorefront();settings.value=data.settings||{};categories.value=data.categories||[];products.value=data.products||[];paymentMethods.value=(data.paymentMethods||[]).filter(item=>["epay","alipay","wxpay"].includes(String(item.code).toLowerCase()));}catch(e){ElMessage.error(e.message);}finally{loading.value=false;}}
function openProduct(product){if(!user.value){openLoginDialog();ElMessage.info("请先登录，支付与卡密信息将同步发送到邮箱和互动消息");return;}selectedProduct.value=product;purchase.quantity=product.minimum||1;purchase.contact=user.value?.email||"";purchase.queryPassword="";purchase.couponCode="";purchase.paymentMethodId=paymentMethods.value[0]?.id||null;productDialog.value=true;}
async function submitOrder(){if(!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(purchase.contact.trim()))return ElMessage.warning("请填写正确的接收邮箱");if(!purchase.paymentMethodId)return ElMessage.warning("请选择支付方式");submitting.value=true;try{currentOrder.value=await createShopOrder({productId:selectedProduct.value.id,...purchase});productDialog.value=false;if(currentOrder.value.pay_url&&currentOrder.value.status==="UNPAID"){sessionStorage.setItem(`shop-pending-${currentOrder.value.trade_no}`,JSON.stringify({contact:purchase.contact.trim(),password:purchase.queryPassword||""}));ElMessage.success("订单已创建，正在前往支付页面");window.location.assign(currentOrder.value.pay_url);return;}resultDrawer.value=true;ElMessage.success(currentOrder.value.status==="PAID"?"支付成功，已生成订单":"订单已创建");await load();}catch(e){ElMessage.error(e.message);}finally{submitting.value=false;}}
async function restoreReturnedOrder(){const orderId=Number(route.query.order||0);if(orderId&&user.value){try{const rows=await fetchMyShopOrders();const found=rows.find(item=>Number(item.id)===orderId);if(found){currentOrder.value=found;resultDrawer.value=true;return;}}catch{}}const tradeNo=String(route.query.tradeNo||"");if(!tradeNo)return;let credentials={};try{credentials=JSON.parse(sessionStorage.getItem(`shop-pending-${tradeNo}`)||"{}");}catch{}if(!credentials.contact&&user.value){try{const rows=await fetchMyShopOrders();const found=rows.find(item=>item.trade_no===tradeNo);if(found){currentOrder.value=found;resultDrawer.value=true;return;}}catch{}}if(!credentials.contact)return;for(let attempt=0;attempt<8;attempt++){try{currentOrder.value=await queryShopOrder({tradeNo,contact:credentials.contact,password:credentials.password||""});if(currentOrder.value.status==="PAID")break;}catch{}if(attempt<7)await new Promise(resolve=>setTimeout(resolve,1200));}if(currentOrder.value){resultDrawer.value=true;if(currentOrder.value.status==="PAID"){sessionStorage.removeItem(`shop-pending-${tradeNo}`);ElMessage.success("支付成功，卡密与订单邮件已发送");}else ElMessage.info("支付结果正在确认，可稍后再次查询订单");}}
async function findOrder(){if(!query.tradeNo||!query.contact)return ElMessage.warning("请填写订单号和联系方式");querying.value=true;try{currentOrder.value=await queryShopOrder(query);orderDialog.value=false;resultDrawer.value=true;}catch(e){ElMessage.error(e.message);}finally{querying.value=false;}}
async function openMine(){try{const rows=await fetchMyShopOrders();if(!rows.length)return ElMessage.info("还没有购买记录");currentOrder.value=rows[0];resultDrawer.value=true;}catch(e){ElMessage.error(e.message);}}
async function openAccount(){try{accountData.value=await fetchShopAccount();accountDrawer.value=true;}catch(e){ElMessage.error(e.message);}}
async function submitCash(){if(!cashForm.account.trim())return ElMessage.warning("请填写收款账户");try{accountData.value=await requestShopCash(cashForm);ElMessage.success("提现申请已提交");}catch(e){ElMessage.error(e.message);}}
async function copySecret(){await navigator.clipboard.writeText(currentOrder.value.delivered_secret);ElMessage.success("发货内容已复制");}
function money(v){return Number(v||0).toFixed(2);} function plainText(v){return String(v||"").replace(/<[^>]+>/g,"").slice(0,64);} function statusLabel(v){return {PAID:"已支付",UNPAID:"待支付",CANCELLED:"已取消",REFUNDED:"已退款"}[v]||v;}
function isImage(value){return /^(https?:\/\/|\/uploads\/)/i.test(String(value||""));}
</script>

<style scoped>
.shop-page{display:grid;gap:24px}.shop-hero,.category-panel,.products-panel{border:1px solid rgba(203,116,55,.13);background:rgba(255,255,255,.86);box-shadow:0 18px 48px rgba(77,91,112,.09)}.shop-hero{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:36px 42px;border-radius:32px;background:radial-gradient(circle at 85% 20%,rgba(252,176,115,.25),transparent 26%),rgba(255,255,255,.88)}.eyebrow{margin:0;color:#c46b31;letter-spacing:.25em;font-weight:800}.shop-hero h1{margin:10px 0;font:800 clamp(30px,4vw,52px) Georgia,"Microsoft YaHei"}.shop-hero p:not(.eyebrow){margin:0;color:#66758b}.hero-actions{display:flex;gap:12px}.store-layout{display:grid;grid-template-columns:230px minmax(0,1fr);gap:22px}.category-panel,.products-panel{border-radius:28px;padding:22px}.panel-title,.product-toolbar,.price-line,.stock-line,.amount-box,.order-status{display:flex;align-items:center;justify-content:space-between}.panel-title{padding:4px 6px 16px;font-weight:800}.panel-title small{color:#a0aabd}.category-panel button{width:100%;display:flex;gap:12px;align-items:center;border:0;border-radius:15px;padding:13px 14px;margin:5px 0;background:transparent;color:#40516a;text-align:left;cursor:pointer}.category-panel button:hover,.category-panel button.active{background:linear-gradient(135deg,#fff0e4,#edf5ff);color:#b85f25;box-shadow:inset 0 0 0 1px rgba(216,122,55,.15)}.category-panel button b{font-size:20px}.safe-tip{margin-top:24px;padding:14px;border-radius:15px;background:#f5f8fb;color:#718096;font-size:12px;line-height:1.7}.product-toolbar{gap:20px;margin-bottom:20px}.product-toolbar div:first-child{display:grid;gap:3px}.product-toolbar strong{font-size:20px}.product-toolbar span{color:#94a0b2;font-size:12px}.product-toolbar .el-input{max-width:260px}.product-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:18px}.product-card{overflow:hidden;border:1px solid #f1e6dc;border-radius:21px;background:#fff;cursor:pointer;transition:.22s}.product-card:hover{transform:translateY(-5px);box-shadow:0 20px 38px rgba(91,70,55,.13)}.cover-wrap{height:154px;position:relative;display:grid;place-items:center;background:linear-gradient(145deg,#fff3e9,#edf4ff);font-size:60px}.cover-wrap img{width:100%;height:100%;object-fit:cover}.cover-wrap i,.cover-wrap em{position:absolute;top:12px;padding:5px 9px;border-radius:10px;color:#fff;font-size:11px;font-style:normal}.cover-wrap i{left:12px;background:#e17b3f}.cover-wrap em{right:12px;background:#eb5c6a}.product-copy{padding:16px}.product-copy small,.stock-line{color:#9aa6b7;font-size:12px}.product-copy h3{margin:6px 0;font-size:17px}.product-copy p{height:38px;margin:0 0 12px;overflow:hidden;color:#66758b;font-size:13px;line-height:1.5}.stock-line{padding:10px 0;border-top:1px dashed #eee}.price-line{margin-top:8px}.price-line>span{color:#cf692c}.price-line strong{font-size:25px}.price-line button{border:0;border-radius:12px;padding:9px 13px;color:#fff;background:linear-gradient(135deg,#e48a4f,#ca672c);cursor:pointer}.dialog-title{display:flex;align-items:center;gap:12px}.dialog-title>span{font-size:34px}.dialog-title div{display:grid}.dialog-title small{color:#9aa5b5}.product-detail{padding:15px;border-radius:14px;background:#f7f9fb;color:#526177;line-height:1.75}.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 16px;margin-top:14px}.amount-box{padding:16px 18px;border-radius:16px;background:#fff5ec}.amount-box span{display:grid}.amount-box small{color:#9d897a}.amount-box strong{color:#c96028;font-size:25px}.order-result{display:grid;gap:20px}.order-status{padding:22px;border-radius:20px;background:linear-gradient(135deg,#fff0e4,#edf6ff);font-size:20px}.order-status strong{color:#c8622d}.order-result dl{display:grid;grid-template-columns:100px 1fr;gap:14px;margin:0}.order-result dt{color:#94a0b2}.order-result dd{margin:0;word-break:break-all}.secret-box{padding:18px;border:1px solid #b8dfd3;border-radius:18px;background:#effbf7}.secret-box span{font-weight:800}.secret-box pre{white-space:pre-wrap;word-break:break-all;color:#23685c}.pay-methods{display:flex;flex-wrap:wrap}@media(max-width:1100px){.product-grid{grid-template-columns:repeat(2,1fr)}}@media(max-width:760px){.shop-hero{align-items:flex-start;flex-direction:column;padding:25px}.store-layout{grid-template-columns:1fr}.category-panel{display:flex;overflow:auto}.category-panel .panel-title,.safe-tip{display:none}.category-panel button{min-width:max-content}.product-grid{grid-template-columns:1fr}.product-toolbar{align-items:flex-start;flex-direction:column}.form-grid{grid-template-columns:1fr}}
.account-center{display:grid;gap:18px}.account-balance{display:flex;align-items:center;justify-content:space-between;padding:24px;border-radius:20px;background:linear-gradient(135deg,#fff0e4,#eef7ff)}.account-balance span{display:grid;color:#7b8798}.account-balance small{margin-top:5px}.account-balance strong{color:#bd5d27;font-size:32px}.income{color:#1c8f70}.expense{color:#df5d61}
.category-panel button b{width:28px;height:28px;display:grid;place-items:center;overflow:hidden;border-radius:8px}.category-panel button b img{width:100%;height:100%;object-fit:cover}
.pay-option{display:flex;align-items:center;gap:7px}.pay-option b{width:24px;height:24px;display:grid;place-items:center;border-radius:7px;color:white;background:#6b7280}.pay-option .pay-alipay{background:#1677ff}.pay-option .pay-wxpay{background:#07c160}.pay-option .pay-epay{background:#d97732}
</style>
