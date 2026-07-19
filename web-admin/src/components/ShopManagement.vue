<template>
  <section class="shop-admin">
    <div class="shop-heading">
      <div><p>FAKA OPERATIONS</p><h2>发卡商城管理</h2><span>商品、库存、订单、支付、商户和资金统一管理</span></div>
      <el-button @click="reload">刷新数据</el-button>
    </div>
    <div class="metrics" v-loading="loadingDashboard">
      <article><span>商品总数</span><strong>{{ dashboard.productCount || 0 }}</strong><i>🎁</i></article>
      <article><span>可售卡密</span><strong>{{ dashboard.availableCards || 0 }}</strong><i>🎫</i></article>
      <article><span>今日订单</span><strong>{{ dashboard.todayOrders || 0 }}</strong><i>🧾</i></article>
      <article class="revenue"><span>今日实收</span><strong>¥ {{ money(dashboard.todayRevenue) }}</strong><i>💰</i></article>
      <article><span>待发货</span><strong>{{ dashboard.pendingDelivery || 0 }}</strong><i>📦</i></article>
      <article><span>待提现</span><strong>{{ dashboard.processingCash || 0 }}</strong><i>🏦</i></article>
    </div>

    <el-card shadow="never" class="workbench">
      <el-tabs v-model="activeResource" @tab-change="loadResource">
        <el-tab-pane v-for="item in resources" :key="item.name" :name="item.name"><template #label><span>{{ item.icon }} {{ item.label }}</span></template></el-tab-pane>
      </el-tabs>
      <div class="toolbar">
        <el-input v-model="query.search" clearable placeholder="搜索当前模块" @keyup.enter="loadResource" />
        <el-button type="primary" @click="loadResource">查询</el-button>
        <el-button v-if="currentSpec.creatable" type="success" @click="openEditor()">新增{{ currentSpec.label }}</el-button>
        <el-button v-if="activeResource==='cards'" @click="importDialog=true">批量导入卡密</el-button>
      </div>
      <el-table :data="records" v-loading="loading" row-key="id" max-height="580">
        <el-table-column v-for="column in currentSpec.columns" :key="column.prop" :prop="column.prop" :label="column.label" :min-width="column.width || 120" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="column.tag" :type="tagType(row[column.prop])">{{ row[column.prop] }}</el-tag>
            <span v-else-if="column.money">¥ {{ money(row[column.prop]) }}</span>
            <span v-else-if="column.bool">{{ row[column.prop] ? "启用" : "停用" }}</span>
            <img v-else-if="column.image && row[column.prop]" :src="row[column.prop]" :alt="column.label" class="table-image" />
            <span v-else>{{ row[column.prop] ?? "-" }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="currentSpec.editable || currentSpec.deletable" label="操作" fixed="right" width="145">
          <template #default="{row}"><el-button v-if="currentSpec.editable" link type="primary" @click="openEditor(row)">编辑</el-button><el-button v-if="currentSpec.deletable" link type="danger" @click="remove(row)">删除</el-button></template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="query.page" v-model:page-size="query.size" layout="total,sizes,prev,pager,next" :total="total" @change="loadResource" /></div>
    </el-card>

    <el-dialog v-model="editor.visible" :title="`${editor.id ? '编辑' : '新增'}${currentSpec.label}`" width="min(720px,94vw)" destroy-on-close>
      <el-alert
        v-if="activeResource==='payments'"
        class="payment-tip"
        type="info"
        :closable="false"
        show-icon
        title="易支付兼容配置"
        description='处理插件填写 EPAY；插件 JSON 填写 {"gateway":"https://支付网关域名","pid":"商户ID","key":"商户密钥","type":"alipay"}。支付宝使用 alipay，微信使用 wxpay。'
      />
      <el-form label-position="top"><div class="editor-grid">
        <el-form-item v-for="field in currentSpec.fields" :key="field.key" :label="field.label">
          <div v-if="field.type==='image'" class="image-upload-field">
            <div class="image-preview"><img v-if="editor.form[field.key]" :src="editor.form[field.key]" :alt="field.label" /><span v-else>暂无图片</span></div>
            <el-upload :auto-upload="false" :show-file-list="false" accept="image/jpeg,image/png,image/gif,image/webp" :on-change="file=>uploadEditorImage(file,field.key)"><el-button type="primary" plain>选择并上传图片</el-button></el-upload>
            <el-button v-if="editor.form[field.key]" link type="danger" @click="editor.form[field.key]=''">移除图片</el-button>
          </div>
          <el-select v-else-if="field.type==='category'" v-model="editor.form[field.key]" placeholder="请选择分类" filterable><el-option v-for="option in categoryOptions" :key="option.id" :label="`${option.icon || '📁'} ${option.name}`" :value="option.id" /></el-select>
          <el-select v-else-if="field.type==='product'" v-model="editor.form[field.key]" placeholder="请选择商品" filterable clearable><el-option v-for="option in productOptions" :key="option.id" :label="option.name" :value="option.id" /></el-select>
          <el-switch v-else-if="field.type==='bool'" v-model="editor.form[field.key]" />
          <el-input-number v-else-if="field.type==='number'" v-model="editor.form[field.key]" :min="field.min ?? 0" :precision="field.precision" controls-position="right" />
          <el-select v-else-if="field.type==='select'" v-model="editor.form[field.key]" clearable><el-option v-for="option in field.options" :key="option" :label="option" :value="option" /></el-select>
          <el-input v-else v-model="editor.form[field.key]" :type="field.type==='textarea'?'textarea':'text'" :rows="field.type==='textarea'?4:undefined" />
        </el-form-item>
      </div></el-form>
      <template #footer><el-button @click="editor.visible=false">取消</el-button><el-button type="primary" :loading="editor.saving" @click="save">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="importDialog" title="批量导入卡密" width="min(620px,94vw)">
      <el-form label-position="top"><el-form-item label="商品 ID"><el-input-number v-model="cardImport.productId" :min="1" /></el-form-item><el-form-item label="卡密内容（一行一条，卡号与密码可用 ---- 分隔）"><el-input v-model="cardImport.text" type="textarea" :rows="12" placeholder="card-number----secret&#10;single-secret" /></el-form-item></el-form>
      <template #footer><el-button @click="importDialog=false">取消</el-button><el-button type="primary" @click="importCards">导入</el-button></template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { createShopResource, deleteShopResource, fetchShopDashboard, fetchShopResource, importShopCards, updateShopResource, uploadShopImage } from "../api/admin";

const f=(key,label,type="text",extra={})=>({key,label,type,...extra});
const resources=[
  {name:"products",label:"商品",icon:"🎁",creatable:true,editable:true,deletable:true,columns:[c("id","ID"),c("name","商品名",180),c("category_id","分类"),c("price","售价",0,"money"),c("member_price","会员价",0,"money"),c("status","状态",0,"tag"),c("purchase_count","销量")],fields:[f("category_id","商品分类","category"),f("name","商品名称"),f("description","商品说明","textarea"),f("cover_url","商品封面","image"),f("factory_price","成本价","number",{precision:2,default:0}),f("price","销售价","number",{precision:2,default:0}),f("member_price","会员价","number",{precision:2,default:0}),f("status","销售状态","select",{options:["ON_SALE","OFF_SALE"],default:"ON_SALE"}),f("delivery_way","发货方式","select",{options:["AUTO","MANUAL","PLUGIN"],default:"AUTO"}),f("delivery_mode","卡密顺序","select",{options:["RANDOM","OLD","NEW"],default:"RANDOM"}),f("contact_type","联系方式","select",{options:["ANY","EMAIL","PHONE","QQ"],default:"ANY"}),f("minimum","最少购买","number",{default:1}),f("maximum","最多购买（0 不限）","number",{default:0}),f("coupon_enabled","允许优惠券","bool",{default:true}),f("query_password_required","要求查询密码","bool",{default:false}),f("login_required","仅登录用户","bool",{default:false}),f("recommended","店长推荐","bool",{default:false}),f("inventory_hidden","隐藏库存","bool",{default:false}),f("hidden","隐藏商品","bool",{default:false})]},
  {name:"categories",label:"分类",icon:"🗂️",creatable:true,editable:true,deletable:true,columns:[c("id","ID"),c("icon","图标",80,"image"),c("name","名称",180),c("sort_order","排序"),c("enabled","启用",0,"bool"),c("hidden","隐藏",0,"bool")],fields:[f("name","分类名称"),f("icon","分类图标","image"),f("sort_order","排序","number"),f("enabled","启用","bool",{default:true}),f("hidden","隐藏","bool")]},
  {name:"cards",label:"卡密",icon:"🎫",creatable:true,editable:true,deletable:true,columns:[c("id","ID"),c("product_id","商品 ID"),c("card_no","卡号",180),c("secret","密码/密钥",220),c("status","状态",0,"tag"),c("note","备注",160)],fields:[f("product_id","所属商品","product"),f("card_no","卡号"),f("secret","密码/密钥"),f("status","状态","select",{options:["AVAILABLE","SOLD","LOCKED"],default:"AVAILABLE"}),f("note","备注"),f("race","类别")]},
  {name:"orders",label:"订单",icon:"🧾",creatable:false,editable:true,deletable:true,columns:[c("trade_no","订单号",180),c("product_name","商品",180),c("contact","联系方式",160),c("quantity","数量"),c("total_amount","金额",0,"money"),c("status","支付",0,"tag"),c("delivery_status","发货",0,"tag"),c("create_time","下单时间",170)],fields:[f("status","支付状态","select",{options:["UNPAID","PAID","CANCELLED","REFUNDED"]}),f("delivery_status","发货状态","select",{options:["PENDING","DELIVERED"]}),f("delivered_secret","发货内容","textarea"),f("pay_url","支付链接")]},
  {name:"coupons",label:"优惠券",icon:"🏷️",creatable:true,editable:true,deletable:true,columns:[c("id","ID"),c("code","券码",180),c("money","优惠",0,"money"),c("mode","模式"),c("status","状态",0,"tag"),c("life","次数"),c("expire_time","到期时间",170)],fields:[f("code","券码"),f("product_id","限定商品 ID","number"),f("category_id","限定分类 ID","number"),f("money","优惠值","number",{precision:2}),f("mode","模式","select",{options:["FIXED","PERCENT"]}),f("status","状态","select",{options:["AVAILABLE","USED","LOCKED"]}),f("expire_time","到期时间（YYYY-MM-DD HH:mm:ss）"),f("life","可用次数","number"),f("note","备注")]},
  {name:"payments",label:"支付",icon:"💳",creatable:true,editable:true,deletable:true,columns:[c("id","ID"),c("icon","图标"),c("name","名称"),c("code","代码"),c("handler","插件"),c("product_enabled","商品支付",0,"bool"),c("recharge_enabled","充值",0,"bool"),c("cost","手续费")],fields:[f("name","支付名称"),f("icon","图标/地址"),f("code","支付代码"),f("handler","处理插件"),f("plugin_config","插件 JSON","textarea"),f("product_enabled","商品支付启用","bool"),f("recharge_enabled","充值启用","bool"),f("sort_order","排序","number"),f("equipment","设备","select",{options:["ALL","MOBILE","DESKTOP"]}),f("cost","手续费","number",{precision:3}),f("cost_type","手续费类型","select",{options:["FIXED","PERCENT"]})]},
  simple("accounts","会员资产","👥",[c("user_id","用户 ID"),c("balance","余额",0,"money"),c("coin","硬币"),c("integral","积分"),c("user_group_id","会员组"),c("business_level_id","商户等级"),c("status","状态",0,"tag")],[f("balance","余额","number",{precision:2}),f("coin","硬币","number",{precision:2}),f("integral","积分","number"),f("parent_user_id","上级用户 ID","number"),f("user_group_id","会员组 ID","number"),f("business_level_id","商户等级 ID","number"),f("real_name","真实姓名"),f("alipay","支付宝账号"),f("wechat_qr","微信收款码"),f("settlement_type","结算方式","select",{options:["ALIPAY","WECHAT"]}),f("status","状态","select",{options:["ACTIVE","FROZEN"]})],false,true,false),
  simple("businesses","分站商户","🏪",[c("id","ID"),c("user_id","用户"),c("shop_name","店铺名",180),c("subdomain","子域名"),c("top_domain","独立域名"),c("status","状态",0,"tag")],[f("user_id","用户 ID","number"),f("shop_name","店铺名"),f("title","标题"),f("notice","公告","textarea"),f("service_qq","客服 QQ"),f("service_url","客服链接"),f("subdomain","子域名"),f("top_domain","独立域名"),f("master_display","主站展示","bool"),f("status","状态","select",{options:["ACTIVE","CLOSED"]})]),
  simple("groups","会员等级","⭐",[c("id","ID"),c("name","等级"),c("discount","折扣"),c("recharge_threshold","累计充值"),c("enabled","启用",0,"bool")],[f("name","等级名称"),f("icon","图标"),f("discount","折扣","number",{precision:3}),f("cost","升级费用","number",{precision:2}),f("recharge_threshold","充值门槛","number",{precision:2}),f("enabled","启用","bool")]),
  simple("business-levels","商户等级","🏅",[c("id","ID"),c("name","等级"),c("price","价格",0,"money"),c("accrual","利润比例"),c("substation","分站",0,"bool"),c("supplier","供货",0,"bool")],[f("name","等级名称"),f("icon","图标"),f("price","价格","number",{precision:2}),f("cost","成本","number",{precision:2}),f("accrual","利润比例","number",{precision:3}),f("substation","允许分站","bool"),f("top_domain","允许独立域名","bool"),f("supplier","允许供货","bool"),f("enabled","启用","bool")]),
  readOnly("bills","资金账单","📒",[c("id","ID"),c("user_id","用户"),c("direction","方向",0,"tag"),c("amount","金额",0,"money"),c("balance_after","余额",0,"money"),c("type","类型"),c("log","说明",180),c("create_time","时间",170)]),
  simple("recharges","充值订单","💵",[c("trade_no","订单号",180),c("user_id","用户"),c("amount","金额",0,"money"),c("status","状态",0,"tag"),c("create_time","时间",170)],[f("status","状态","select",{options:["UNPAID","PAID","CANCELLED"]}),f("pay_url","支付链接"),f("pay_time","支付时间")],false,true,false),
  simple("cash","提现审核","🏦",[c("id","ID"),c("user_id","用户"),c("amount","金额",0,"money"),c("channel","方式"),c("account","账号",180),c("status","状态",0,"tag"),c("create_time","申请时间",170)],[f("status","审核状态","select",{options:["PROCESSING","SUCCESS","FAILED","FROZEN"]}),f("message","处理说明"),f("arrive_time","到账时间")],false,true,false),
  simple("shared-stores","共享货源","🔗",[c("id","ID"),c("name","名称"),c("type","类型"),c("domain","域名",180),c("balance","余额",0,"money"),c("enabled","启用",0,"bool")],[f("type","接口类型"),f("name","名称"),f("domain","域名"),f("app_id","App ID"),f("app_key","App Key"),f("balance","余额","number",{precision:2}),f("enabled","启用","bool")]),
  simple("settings","商城设置","⚙️",[c("setting_key","配置键",180),c("setting_value","配置值",240),c("description","说明",180),c("update_time","更新时间",170)],[f("setting_value","配置值","textarea"),f("description","说明")],false,true,false),
  readOnly("logs","操作日志","🧭",[c("id","ID"),c("module","模块"),c("action","动作"),c("target_id","目标"),c("detail","详情",220),c("create_time","时间",170)])
];
function c(prop,label,width=0,kind=""){return {prop,label,width,[kind]:!!kind};} function simple(name,label,icon,columns,fields,creatable=true,editable=true,deletable=true){return{name,label,icon,columns,fields,creatable,editable,deletable};} function readOnly(name,label,icon,columns){return simple(name,label,icon,columns,[],false,false,false);}
const activeResource=ref("products"),dashboard=ref({}),records=ref([]),total=ref(0),loading=ref(false),loadingDashboard=ref(false),importDialog=ref(false),categoryOptions=ref([]),productOptions=ref([]);const query=reactive({page:1,size:20,search:""});const editor=reactive({visible:false,saving:false,id:null,form:{}});const cardImport=reactive({productId:null,text:""});
const currentSpec=computed(()=>resources.find(r=>r.name===activeResource.value)||resources[0]);onMounted(reload);
async function reload(){loadingDashboard.value=true;try{dashboard.value=await fetchShopDashboard();await Promise.all([loadReferences(),loadResource()]);}catch(e){ElMessage.error(e.message);}finally{loadingDashboard.value=false;}}
async function loadReferences(){const [categories,products]=await Promise.all([fetchShopResource("categories",{page:1,size:100}),fetchShopResource("products",{page:1,size:100})]);categoryOptions.value=categories.records||[];productOptions.value=products.records||[];if(!cardImport.productId&&productOptions.value.length)cardImport.productId=productOptions.value[0].id;}
async function loadResource(){loading.value=true;try{const data=await fetchShopResource(activeResource.value,query);records.value=data.records||[];total.value=data.total||0;}catch(e){ElMessage.error(e.message);}finally{loading.value=false;}}
async function openEditor(row){if(!row&&activeResource.value==="products"&&!categoryOptions.value.length){ElMessage.warning("请先新增一个商品分类");activeResource.value="categories";query.page=1;await loadResource();return;}editor.id=row?.id??row?.user_id??row?.setting_key??null;editor.form={};for(const field of currentSpec.value.fields){let value=row?.[field.key];if(!row&&field.key==="category_id")value=categoryOptions.value[0]?.id;if(field.type==="bool"&&value!=null)value=Boolean(value);if(field.type==="number"&&value!=null)value=Number(value);editor.form[field.key]=value??field.default??(field.type==="bool"?false:field.type==="number"?0:"");}editor.visible=true;}
async function save(){editor.saving=true;try{if(editor.id!=null)await updateShopResource(activeResource.value,editor.id,editor.form);else await createShopResource(activeResource.value,editor.form);editor.visible=false;ElMessage.success("保存成功");await reload();}catch(e){ElMessage.error(e.message);}finally{editor.saving=false;}}
async function remove(row){try{await ElMessageBox.confirm("删除后不可恢复，确定继续吗？","确认删除",{type:"warning"});await deleteShopResource(activeResource.value,row.id);ElMessage.success("已删除");await reload();}catch(e){if(e!=="cancel"&&e!=="close")ElMessage.error(e.message);}}
async function importCards(){const lines=cardImport.text.split(/\r?\n/).filter(Boolean);if(!lines.length)return ElMessage.warning("请输入卡密");try{const result=await importShopCards({productId:cardImport.productId,lines});importDialog.value=false;cardImport.text="";ElMessage.success(`已导入 ${result.imported} 条卡密`);await reload();}catch(e){ElMessage.error(e.message);}}
async function uploadEditorImage(file,key){const data=new FormData();data.append("file",file.raw);try{const result=await uploadShopImage(data);editor.form[key]=result.url;ElMessage.success(key==="icon"?"分类图标已上传":"商品图片已上传");}catch(e){ElMessage.error(e.message);}}
function money(v){return Number(v||0).toFixed(2);}function tagType(v){if(["PAID","DELIVERED","AVAILABLE","ACTIVE","SUCCESS"].includes(v))return"success";if(["UNPAID","PENDING","PROCESSING","LOCKED"].includes(v))return"warning";if(["FAILED","FROZEN","CANCELLED","OFF_SALE"].includes(v))return"danger";return"info";}
</script>

<style scoped>
.shop-admin{display:grid;gap:18px}.shop-heading{display:flex;justify-content:space-between;align-items:center}.shop-heading p{margin:0;color:#c56b35;font-size:12px;font-weight:800;letter-spacing:.2em}.shop-heading h2{margin:7px 0 4px;font-size:28px}.shop-heading span{color:#8490a2}.metrics{display:grid;grid-template-columns:repeat(6,1fr);gap:12px}.metrics article{position:relative;overflow:hidden;padding:18px;border:1px solid #edf0f4;border-radius:18px;background:#fff}.metrics span,.metrics strong{display:block}.metrics span{color:#8490a2;font-size:12px}.metrics strong{margin-top:8px;font-size:24px}.metrics i{position:absolute;right:12px;bottom:5px;opacity:.17;font-size:42px;font-style:normal}.metrics .revenue{background:linear-gradient(135deg,#fff7ed,#fff)}.workbench{border-radius:20px}.toolbar{display:flex;gap:10px;margin:5px 0 16px}.toolbar .el-input{max-width:280px}.pager{display:flex;justify-content:flex-end;margin-top:16px}.editor-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 16px}.editor-grid .el-input-number,.editor-grid .el-select{width:100%}@media(max-width:1200px){.metrics{grid-template-columns:repeat(3,1fr)}}@media(max-width:760px){.metrics{grid-template-columns:repeat(2,1fr)}.editor-grid{grid-template-columns:1fr}.shop-heading{align-items:flex-start;gap:12px}}
.payment-tip{margin-bottom:18px}.table-image{width:42px;height:42px;display:block;border-radius:11px;object-fit:cover}.image-upload-field{display:flex;align-items:center;gap:12px;width:100%}.image-preview{width:72px;height:72px;display:grid;place-items:center;overflow:hidden;border:1px dashed #d7dde6;border-radius:15px;color:#a0a9b7;background:#f7f9fb;font-size:11px}.image-preview img{width:100%;height:100%;object-fit:cover}
</style>
