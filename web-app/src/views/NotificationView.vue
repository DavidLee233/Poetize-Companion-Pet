<template>
  <div class="notification-view">
    <section v-if="!user" class="login-card">
      <span>💌</span><h1>互动消息需要登录</h1><p>登录后即可查看文章、照片的点赞评论和回复。</p>
      <el-button type="primary" round @click="openLoginDialog">登录查看</el-button>
    </section>

    <template v-else>
      <section class="notification-hero">
        <div><p class="eyebrow">INTERACTIONS</p><h1>互动消息</h1><p>你的作品被看见，以及评论被回复的消息都会留在这里。</p></div>
        <div class="hero-actions"><el-segmented v-model="unreadOnly" :options="filterOptions" @change="reload" /><el-button :disabled="!notificationUnreadCount" @click="readAll">全部已读</el-button></div>
      </section>

      <section class="message-panel" v-loading="loading">
        <el-empty v-if="!records.length&&!loading" description="这里暂时没有互动消息" />
        <button v-for="item in records" :key="item.id" type="button" :class="['message-card',{unread:!item.read}]" @click="openMessage(item)">
          <span class="event-icon">{{ eventIcon(item.eventType) }}</span>
          <span class="message-body">
            <span class="message-top"><strong>{{ eventTitle(item) }}</strong><time>{{ formatDateTime(item.createTime) }}</time></span>
            <span class="source-line">{{ sourceName(item.sourceType) }}《{{ item.sourceTitle || "未命名内容" }}》</span>
            <span v-if="item.content" class="comment-content">“{{ item.content }}”</span>
            <span class="open-hint">点击进入对应{{ sourceName(item.sourceType) }} →</span>
          </span>
          <i v-if="!item.read" class="unread-dot"></i>
        </button>
        <div class="pagination"><el-pagination v-model:current-page="page.page" v-model:page-size="page.size" layout="total, prev, pager, next" :total="page.total" @current-change="loadMessages" /></div>
      </section>
    </template>
  </div>
</template>

<script setup>
import{ElMessage}from"element-plus";import{onMounted,reactive,ref,watch}from"vue";import{useRouter}from"vue-router";import{fetchNotifications,markAllNotificationsRead,markNotificationRead}from"../api/app";import{notificationUnreadCount,refreshNotificationUnreadCount}from"../state/notifications";import{openLoginDialog,user}from"../state/session";import{formatDateTime}from"../utils/format";
const router=useRouter(),loading=ref(false),records=ref([]),unreadOnly=ref(false);const page=reactive({page:1,size:12,total:0});const filterOptions=[{label:"全部消息",value:false},{label:"只看未读",value:true}];
async function loadMessages(target=page.page){if(!user.value)return;loading.value=true;page.page=target;try{const data=await fetchNotifications({unreadOnly:unreadOnly.value,page:page.page,size:page.size});records.value=data?.records||[];page.total=data?.total||0}catch(error){ElMessage.error(error.message||"互动消息加载失败")}finally{loading.value=false}}
function reload(){loadMessages(1)}async function readAll(){try{await markAllNotificationsRead();records.value.forEach(item=>item.read=true);notificationUnreadCount.value=0;ElMessage.success("互动消息已全部标记为已读")}catch(error){ElMessage.error(error.message||"操作失败")}}
async function openMessage(item){if(!item.read){await markNotificationRead(item.id);item.read=true;await refreshNotificationUnreadCount()}if(item.sourceType==="SHOP_ORDER")await router.push({name:"shop",query:{order:item.sourceId}});else if(item.sourceType==="ARTICLE")await router.push({name:"article-detail",params:{id:item.sourceId},query:item.commentId?{comment:item.commentId}:{}});else await router.push({name:"photo-wall",query:{photo:item.sourceId,...(item.commentId?{comment:item.commentId}:{})}})}
function sourceName(type){return type==="ARTICLE"?"文章":type==="PHOTO"?"照片":"商城订单"}function eventIcon(type){return type==="SHOP_ORDER_PAID"?"📦":type.includes("LIKE")?"💖":type==="COMMENT_REPLY"?"↩️":"💬"}function eventTitle(item){if(item.eventType==="SHOP_ORDER_PAID")return"商城订单支付成功，卡密已发放";if(item.eventType==="ARTICLE_LIKE")return`${item.actorUsername} 点赞了你的文章`;if(item.eventType==="PHOTO_LIKE")return`${item.actorUsername} 点赞了你的照片`;if(item.eventType==="COMMENT_REPLY")return`${item.actorUsername} 回复了你的评论`;return`${item.actorUsername} 评论了你的${item.sourceType==="ARTICLE"?"文章":"照片"}`}
watch(user,value=>{if(value)loadMessages(1)});onMounted(async()=>{if(user.value)await Promise.all([loadMessages(1),refreshNotificationUnreadCount()])});
</script>

<style scoped>
.notification-view{display:grid;gap:24px}.notification-hero,.message-panel,.login-card{border-radius:28px;background:rgba(255,255,255,.92);box-shadow:0 24px 60px rgba(88,98,122,.1)}.notification-hero{display:flex;justify-content:space-between;align-items:center;padding:34px 40px}.eyebrow{margin:0 0 8px;color:#b45309;letter-spacing:.18em;font-size:12px}.notification-hero h1,.login-card h1{margin:0;color:#17243a}.notification-hero p,.login-card p{color:#64748b}.hero-actions{display:flex;align-items:center;gap:12px}.message-panel{display:grid;gap:12px;padding:24px}.message-card{position:relative;display:grid;grid-template-columns:52px 1fr;gap:14px;width:100%;padding:18px;border:1px solid #edf0f1;border-radius:20px;text-align:left;background:#fff;cursor:pointer;transition:.2s}.message-card:hover{transform:translateY(-2px);border-color:#e0b99c;box-shadow:0 12px 24px rgba(55,75,69,.08)}.message-card.unread{background:linear-gradient(135deg,#fffaf4,#fff)}.event-icon{width:52px;height:52px;display:grid;place-items:center;border-radius:17px;background:#fff0e5;font-size:25px}.message-body,.message-top{display:flex}.message-body{flex-direction:column;gap:7px}.message-top{justify-content:space-between;gap:18px}.message-top time{color:#94a3b8;font-size:12px}.source-line{color:#80583d}.comment-content{padding:10px 13px;border-radius:12px;color:#475569;background:#f7f8f8;line-height:1.6}.open-hint{color:#2f7c6c;font-size:12px}.unread-dot{position:absolute;right:14px;bottom:14px;width:8px;height:8px;border-radius:50%;background:#f06b56}.pagination{display:flex;justify-content:flex-end;margin-top:10px}.login-card{padding:70px;text-align:center}.login-card>span{font-size:60px}@media(max-width:720px){.notification-hero{align-items:flex-start;flex-direction:column;padding:24px}.hero-actions{align-items:stretch;flex-direction:column;width:100%}.message-panel{padding:14px}.message-card{grid-template-columns:42px 1fr}.event-icon{width:42px;height:42px}.message-top{flex-direction:column;gap:4px}}
</style>
