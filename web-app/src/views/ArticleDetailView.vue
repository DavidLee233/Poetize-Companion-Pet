<template>
  <div class="detail-view" v-loading="loading">
    <section v-if="article" class="article-layout">
      <article class="article-main">
        <div class="article-shell">
          <div class="crumb-row">
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ name: 'home' }">首页</el-breadcrumb-item>
              <el-breadcrumb-item>{{ article.sortName }}</el-breadcrumb-item>
              <el-breadcrumb-item>{{ article.articleTitle }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>

          <header class="article-header">
            <div class="title-wrap">
              <p class="eyebrow">{{ article.sortName }}</p>
              <h1>{{ article.articleTitle }}</h1>
              <p class="article-intro">
                {{ article.labelName }} · {{ article.username }} 发布于 {{ formatDateTime(article.createTime) }}
              </p>
            </div>
            <div class="header-actions">
              <el-popover placement="bottom-end" :width="390" trigger="hover" popper-class="article-reward-popover">
                <template #reference><el-button class="reward-button" round>🧧 打赏支持</el-button></template>
                <div class="reward-panel">
                  <div class="reward-heading"><strong>感谢支持小李 pet</strong><span>请使用支付宝或微信扫码</span></div>
                  <div class="reward-channels">
                    <figure v-for="channel in rewardChannels" :key="channel.name">
                      <img :src="channel.image" :alt="`${channel.name}收款码`" />
                      <figcaption>{{ channel.icon }} {{ channel.name }}</figcaption>
                    </figure>
                  </div>
                  <p>你的支持会让社区继续温暖地运转。</p>
                </div>
              </el-popover>
              <el-button round @click="router.push({ name: 'home' })">返回列表</el-button>
              <el-button round type="primary" :plain="!article.likedByCurrentUser" @click="handleArticleLike">
                点赞 {{ formatCount(article.likeCount) }}
              </el-button>
            </div>
          </header>

          <div class="meta-grid">
            <div class="meta-item">
              <strong>浏览</strong>
              <span>{{ formatCount(article.viewCount) }}</span>
            </div>
            <div class="meta-item">
              <strong>评论</strong>
              <span>{{ formatCount(article.commentCount) }}</span>
            </div>
            <div class="meta-item">
              <strong>分类</strong>
              <span>{{ article.sortName }}</span>
            </div>
            <div class="meta-item">
              <strong>标签</strong>
              <span>{{ article.labelName }}</span>
            </div>
          </div>

          <div class="reaction-panel">
            <span class="reaction-title">文章表情互动</span>
            <div class="reaction-list">
              <button
                v-for="item in reactionOptions"
                :key="item.type"
                class="reaction-chip"
                :class="{ active: hasCurrentReaction(item.type) }"
                @click="handleReaction(item.type)"
              >
                <span>{{ item.emoji }}</span>
                <span>{{ item.label }}</span>
                <strong>{{ reactionCount(item.type) }}</strong>
              </button>
            </div>
          </div>

          <div class="markdown-body" v-html="renderedArticleHtml"></div>
        </div>
      </article>

    </section>

    <section v-if="article" class="comment-section">
      <div class="comment-header">
        <div>
          <p class="comment-eyebrow">Comment Lounge</p>
          <h2>评论与回复</h2>
        </div>
        <el-tag type="info">{{ commentsPage.total }} 条主评论</el-tag>
      </div>

      <div class="composer-card">
        <div class="composer-head">
          <strong>{{ replyTarget ? `回复 @${replyTarget.username}` : "写下你的评论" }}</strong>
          <el-button v-if="replyTarget" link @click="resetReplyTarget">取消回复</el-button>
        </div>
        <el-input
          v-model="commentForm.content"
          type="textarea"
          :rows="4"
          resize="none"
          placeholder="聊聊你的想法，也可以插入表情让气氛更轻松。"
        />
        <div class="emoji-row">
          <button v-for="emoji in commentEmojis" :key="emoji" class="emoji-btn" @click="appendEmoji(emoji)">
            {{ emoji }}
          </button>
        </div>
        <div class="composer-actions">
          <el-text type="info">评论中会显示用户名和时间，支持继续回复楼层。</el-text>
          <el-button type="primary" :loading="submittingComment" @click="submitComment">发表评论</el-button>
        </div>
      </div>

      <div class="comment-list">
        <article v-for="comment in comments" :id="`comment-${comment.id}`" :key="comment.id" class="comment-card">
          <div class="comment-main">
            <div class="avatar-dot">{{ comment.username?.slice(0, 1) || "游" }}</div>
            <div class="comment-body">
              <div class="comment-top">
                <strong>{{ comment.username }}</strong>
                <span>{{ formatDateTime(comment.createTime) }}</span>
              </div>
              <p class="comment-content">{{ comment.commentContent }}</p>
              <div class="comment-actions">
                <el-button link type="primary" @click="startReply(comment)">回复</el-button>
                <el-button link :type="comment.likedByCurrentUser ? 'danger' : 'info'" @click="handleCommentLike(comment)">
                  点赞 {{ formatCount(comment.likeCount) }}
                </el-button>
                <el-button v-if="user?.id === comment.userId" link type="danger" @click="handleDeleteComment(comment)">删除</el-button>
              </div>

              <div v-if="comment.childComments?.length" class="reply-list">
                <div v-for="reply in comment.childComments" :id="`comment-${reply.id}`" :key="reply.id" class="reply-card">
                  <div class="reply-top">
                    <strong>{{ reply.username }}</strong>
                    <span>&nbsp;回复 {{ reply.parentUsername || comment.username }}</span>
                    <time>&nbsp;{{ formatDateTime(reply.createTime) }}</time>
                  </div>
                  <p class="reply-content">{{ reply.commentContent }}</p>
                  <div class="comment-actions">
                    <el-button link type="primary" @click="startReply(reply, comment)">继续回复</el-button>
                    <el-button link :type="reply.likedByCurrentUser ? 'danger' : 'info'" @click="handleCommentLike(reply)">
                      点赞 {{ formatCount(reply.likeCount) }}
                    </el-button>
                    <el-button v-if="user?.id === reply.userId" link type="danger" @click="handleDeleteComment(reply)">删除</el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </article>
      </div>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="commentsPage.page"
          v-model:page-size="commentsPage.size"
          background
          layout="total, prev, pager, next"
          :total="commentsPage.total"
          @current-change="loadComments"
        />
      </div>
    </section>
  </div>
</template>

<script setup>
import MarkdownIt from "markdown-it";
import { ElMessage, ElMessageBox } from "element-plus";
import { computed, nextTick, onMounted, reactive, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  createComment,
  deleteComment,
  fetchArticleDetail,
  fetchComments,
  toggleArticleLike,
  toggleArticleReaction,
  toggleCommentLike
} from "../api/app";
import { initializeSession, openLoginDialog, user } from "../state/session";
import { formatCount, formatDateTime } from "../utils/format";

const markdown = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true
});

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const submittingComment = ref(false);
const article = ref(null);
const comments = ref([]);
const replyTarget = ref(null);
const rootCommentTarget = ref(null);

const commentsPage = reactive({
  page: 1,
  size: 10,
  total: 0
});

const commentForm = reactive({
  content: ""
});

const commentEmojis = ["😀", "🥹", "😍", "👏", "✨", "🔥", "📚", "🫶"];
const reactionOptions = [
  { type: "LIKE", emoji: "👍", label: "赞同" },
  { type: "LOVE", emoji: "❤️", label: "喜欢" },
  { type: "LAUGH", emoji: "😄", label: "有趣" },
  { type: "WOW", emoji: "😮", label: "惊喜" },
  { type: "HUG", emoji: "🫶", label: "抱抱" }
];
const rewardChannels = [
  { name: "支付宝", icon: "支", image: "/payment/alipay-qr.svg" },
  { name: "微信", icon: "微", image: "/payment/wechat-qr.svg" }
];

const renderedArticleHtml = computed(() => {
  if (!article.value?.articleContent) {
    return "";
  }
  return markdown.render(article.value.articleContent);
});

function getArticleId() {
  return Number(route.params.id);
}

function ensureLogin() {
  if (!user.value) {
    openLoginDialog();
    return false;
  }
  return true;
}

function reactionCount(type) {
  const item = article.value?.reactionSummary?.find(entry => entry.reactionType === type);
  return item?.count || 0;
}

function hasCurrentReaction(type) {
  return !!article.value?.reactionSummary?.find(entry => entry.reactionType === type && entry.reactedByCurrentUser);
}

async function loadArticle() {
  loading.value = true;
  try {
    article.value = await fetchArticleDetail(getArticleId());
  } catch (error) {
    ElMessage.error(error.message || "文章详情加载失败");
  } finally {
    loading.value = false;
  }
}

async function loadComments(page = commentsPage.page) {
  commentsPage.page = page;
  try {
    const data = await fetchComments({
      source: getArticleId(),
      type: "ARTICLE",
      page: commentsPage.page,
      size: commentsPage.size
    });
    comments.value = data.records || [];
    commentsPage.total = data.total || 0;
    if (article.value) {
      article.value.commentCount = data.total || 0;
    }
  } catch (error) {
    ElMessage.error(error.message || "评论加载失败");
  }
}

async function refreshPage() {
  await Promise.all([loadArticle(), loadComments(1)]);
  await scrollToTargetComment();
}

async function scrollToTargetComment() {
  const commentId = Number(route.query.comment);
  if (!commentId) return;
  await nextTick();
  document.getElementById(`comment-${commentId}`)?.scrollIntoView({ behavior: "smooth", block: "center" });
}

async function handleArticleLike() {
  if (!ensureLogin()) {
    return;
  }
  try {
    const data = await toggleArticleLike(getArticleId());
    article.value.likeCount = data.likeCount;
    article.value.likedByCurrentUser = data.liked;
  } catch (error) {
    ElMessage.error(error.message || "文章点赞失败");
  }
}

async function handleReaction(type) {
  if (!ensureLogin()) {
    return;
  }
  try {
    article.value.reactionSummary = await toggleArticleReaction(getArticleId(), type);
  } catch (error) {
    ElMessage.error(error.message || "表情互动失败");
  }
}

function startReply(comment, rootComment = null) {
  replyTarget.value = comment;
  rootCommentTarget.value = rootComment || comment;
}

function resetReplyTarget() {
  replyTarget.value = null;
  rootCommentTarget.value = null;
}

function appendEmoji(emoji) {
  commentForm.content += emoji;
}

async function submitComment() {
  if (!ensureLogin()) {
    return;
  }
  if (!commentForm.content.trim()) {
    ElMessage.warning("评论内容不能为空");
    return;
  }
  submittingComment.value = true;
  try {
    await createComment({
      source: getArticleId(),
      type: "ARTICLE",
      parentCommentId: replyTarget.value ? replyTarget.value.id : null,
      parentUserId: replyTarget.value ? replyTarget.value.userId : null,
      floorCommentId: rootCommentTarget.value ? rootCommentTarget.value.id : null,
      commentContent: commentForm.content,
      commentInfo: replyTarget.value ? `reply:${replyTarget.value.id}` : "root"
    });
    commentForm.content = "";
    resetReplyTarget();
    await loadComments(1);
    ElMessage.success("评论已发布");
  } catch (error) {
    ElMessage.error(error.message || "评论发布失败");
  } finally {
    submittingComment.value = false;
  }
}

async function handleCommentLike(target) {
  if (!ensureLogin()) {
    return;
  }
  try {
    const data = await toggleCommentLike(target.id);
    target.likeCount = data.likeCount;
    target.likedByCurrentUser = data.liked;
  } catch (error) {
    ElMessage.error(error.message || "评论点赞失败");
  }
}

async function handleDeleteComment(target) {
  try {
    await ElMessageBox.confirm(
      target.childComments?.length ? "删除后，此评论下的全部回复也会被永久删除。是否继续？" : "此评论将被永久删除。是否继续？",
      "删除评论",
      { confirmButtonText: "删除", cancelButtonText: "取消", type: "warning" }
    );
    await deleteComment(target.id);
    await loadComments(commentsPage.page);
    if (!comments.value.length && commentsPage.page > 1) await loadComments(commentsPage.page - 1);
    ElMessage.success("评论已删除");
  } catch (error) {
    if (error === "cancel" || error === "close") return;
    ElMessage.error(error.message || "评论删除失败");
  }
}

watch(
  () => route.params.id,
  async () => {
    resetReplyTarget();
    commentForm.content = "";
    await refreshPage();
  }
);

watch(() => route.query.comment, scrollToTargetComment);

onMounted(async () => {
  await initializeSession();
  await refreshPage();
});
</script>

<style scoped>
.detail-view {
  display: grid;
  gap: 28px;
}

.article-layout {
  display: block;
}

.article-main { min-width: 0; width: 100%; }

.article-shell,
.composer-card,
.comment-card {
  background: rgba(255, 255, 255, 0.92);
  border-radius: 28px;
  box-shadow: 0 24px 60px rgba(88, 98, 122, 0.12);
}

.article-shell {
  padding: 32px;
  width: 100%;
  overflow: hidden;
}

.markdown-body { max-width: 100%; overflow-wrap: anywhere; line-height: 1.85; }
.markdown-body :deep(img), .markdown-body :deep(video) { display: block; max-width: 100%; height: auto; margin: 20px auto; }
.markdown-body :deep(pre) {
  position: relative;
  max-width: 100%;
  overflow-x: auto;
  padding: 22px 24px;
  border: 1px solid rgba(56, 189, 248, 0.28);
  border-radius: 16px;
  background:
    linear-gradient(rgba(34, 211, 238, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(34, 211, 238, 0.035) 1px, transparent 1px),
    radial-gradient(circle at 100% 0, rgba(59, 130, 246, 0.2), transparent 38%),
    linear-gradient(145deg, #071426 0%, #0b1d35 58%, #102a46 100%);
  background-size: 24px 24px, 24px 24px, auto, auto;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.06),
    0 14px 34px rgba(15, 23, 42, 0.18);
  color: #d9f5ff;
  line-height: 1.75;
  scrollbar-color: #38bdf8 #0b1d35;
}
.markdown-body :deep(pre code) {
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  font-family: "JetBrains Mono", "Cascadia Code", Consolas, monospace;
  text-shadow: 0 0 12px rgba(125, 211, 252, 0.12);
}
.markdown-body :deep(pre::-webkit-scrollbar) { height: 10px; }
.markdown-body :deep(pre::-webkit-scrollbar-track) { background: rgba(7, 20, 38, 0.9); }
.markdown-body :deep(pre::-webkit-scrollbar-thumb) {
  border: 3px solid #0b1d35;
  border-radius: 999px;
  background: linear-gradient(90deg, #22d3ee, #6366f1);
}
.markdown-body :deep(table) { display: block; max-width: 100%; overflow-x: auto; border-collapse: collapse; }

.crumb-row {
  margin-bottom: 20px;
}

.article-header,
.comment-header,
.composer-actions,
.comment-top {
  display: flex;
  justify-content: space-between;
  gap: 20px;
}

.reply-top {
  display: flex;
  align-items: baseline;
  justify-content: flex-start;
  gap: 0;
  flex-wrap: wrap;
}

.title-wrap h1 {
  margin: 6px 0 0;
  font-size: clamp(28px, 4vw, 48px);
  line-height: 1.15;
}

.eyebrow,
.comment-eyebrow {
  margin: 0;
  text-transform: uppercase;
  letter-spacing: 0.2em;
  color: #b45309;
}

.article-intro {
  color: #64748b;
  line-height: 1.8;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.reward-button { color: #a94817; border-color: #efc7ae; background: linear-gradient(135deg,#fff8ed,#fff0e3); }
:global(.article-reward-popover) { border-radius: 20px !important; padding: 18px !important; }
.reward-heading { display: flex; flex-direction: column; gap: 4px; color: #183d35; }.reward-heading span { color: #839089; font-size: 13px; }
.reward-channels { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-top: 14px; }.reward-channels figure { margin: 0; padding: 10px; border-radius: 14px; text-align: center; background: #faf7f2; }.reward-channels img { display: block; width: 138px; max-width: 100%; aspect-ratio: 1; margin: auto; border-radius: 9px; object-fit: cover; }.reward-channels figcaption { margin-top: 7px; font-weight: 700; }.reward-panel > p { margin: 12px 0 0; color: #9a8c82; font-size: 11px; text-align: center; }

.meta-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin: 30px 0;
}

.meta-item {
  padding: 18px;
  border-radius: 20px;
  background: #f8fafc;
}

.meta-item strong,
.meta-item span {
  display: block;
}

.meta-item strong {
  margin-bottom: 8px;
  color: #0f172a;
}

.meta-item span {
  color: #475569;
}

.reaction-panel {
  padding: 18px;
  border-radius: 22px;
  background: #fff7ed;
  margin-bottom: 28px;
}

.reaction-title {
  display: block;
  margin-bottom: 12px;
  color: #9a3412;
  font-weight: 600;
}

.reaction-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.reaction-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 999px;
  border: 1px solid #fed7aa;
  background: white;
  cursor: pointer;
}

.reaction-chip.active {
  border-color: #fb923c;
  background: #ffedd5;
}

.comment-section {
  display: grid;
  gap: 18px;
}

.composer-card,
.comment-card {
  padding: 22px;
}

.composer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.emoji-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 12px 0 14px;
}

.emoji-btn {
  border: 1px solid #ead6c7;
  background: #fff;
  border-radius: 999px;
  padding: 8px 12px;
  cursor: pointer;
}

.comment-main {
  display: flex;
  gap: 14px;
}

.avatar-dot {
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #fdba74, #ea580c);
  color: white;
  font-weight: 700;
}

.comment-body {
  flex: 1;
}

.comment-content,
.reply-content {
  margin: 10px 0;
  line-height: 1.8;
  color: #334155;
}

.comment-top span,
.reply-top span,
.reply-top time {
  color: #94a3b8;
  font-size: 13px;
}

.comment-actions {
  display: flex;
  gap: 10px;
}

.reply-list {
  display: grid;
  gap: 12px;
  margin-top: 14px;
}

.reply-card {
  padding: 12px 14px;
  border-radius: 16px;
  background: #fff7ed;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 980px) {
  .article-header,
  .comment-header,
  .composer-actions,
  .comment-top {
    flex-direction: column;
    align-items: flex-start;
  }

  .meta-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .article-shell,
  .composer-card,
  .comment-card {
    padding: 18px;
  }

  .meta-grid {
    grid-template-columns: 1fr;
  }

  .pagination-wrap {
    justify-content: flex-start;
    overflow-x: auto;
  }
}
</style>
