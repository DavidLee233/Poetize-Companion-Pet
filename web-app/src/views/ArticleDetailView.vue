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
              <el-button round @click="router.push({ name: 'home' })">返回列表</el-button>
              <el-button round type="primary" :plain="!article.likedByCurrentUser" @click="handleArticleLike">
                👍 点赞 {{ formatCount(article.likeCount) }}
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

      <aside class="article-side">
        <div class="side-card">
          <strong>互动提醒</strong>
          <p>评论支持回复、点赞和表情插入。未登录时点击互动按钮会自动唤起登录框。</p>
        </div>
        <div class="side-card">
          <strong>文章信息</strong>
          <p>作者：{{ article.username }}</p>
          <p>发布时间：{{ formatDateTime(article.createTime) }}</p>
          <p>最近更新：{{ formatDateTime(article.updateTime) }}</p>
        </div>
      </aside>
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
          placeholder="聊聊你的想法，也可以插入表情让氛围更轻松。"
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
        <article v-for="comment in comments" :key="comment.id" class="comment-card">
          <div class="comment-main">
            <div class="avatar-dot">{{ comment.username?.slice(0, 1) }}</div>
            <div class="comment-body">
              <div class="comment-top">
                <strong>{{ comment.username }}</strong>
                <span>{{ formatDateTime(comment.createTime) }}</span>
              </div>
              <p class="comment-content">{{ comment.commentContent }}</p>
              <div class="comment-actions">
                <el-button link type="primary" @click="startReply(comment)">回复</el-button>
                <el-button link :type="comment.likedByCurrentUser ? 'danger' : 'info'" @click="handleCommentLike(comment)">
                  👍 {{ formatCount(comment.likeCount) }}
                </el-button>
              </div>

              <div v-if="comment.childComments?.length" class="reply-list">
                <div v-for="reply in comment.childComments" :key="reply.id" class="reply-card">
                  <div class="reply-top">
                    <strong>{{ reply.username }}</strong>
                    <span>回复 {{ reply.parentUsername || comment.username }}</span>
                    <time>{{ formatDateTime(reply.createTime) }}</time>
                  </div>
                  <p class="reply-content">{{ reply.commentContent }}</p>
                  <div class="comment-actions">
                    <el-button link type="primary" @click="startReply(reply, comment)">继续回复</el-button>
                    <el-button link :type="reply.likedByCurrentUser ? 'danger' : 'info'" @click="handleCommentLike(reply)">
                      👍 {{ formatCount(reply.likeCount) }}
                    </el-button>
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
import { ElMessage } from "element-plus";
import { computed, onMounted, reactive, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  createComment,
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

const commentEmojis = ["🙂", "😄", "🤔", "👏", "✨", "🐾", "🎵", "🔥"];
const reactionOptions = [
  { type: "LIKE", emoji: "👍", label: "赞同" },
  { type: "LOVE", emoji: "❤️", label: "喜欢" },
  { type: "LAUGH", emoji: "😄", label: "有趣" },
  { type: "WOW", emoji: "😮", label: "惊喜" },
  { type: "HUG", emoji: "🤝", label: "抱抱" }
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
  const item = article.value?.reactionSummary?.find((entry) => entry.reactionType === type);
  return item?.count || 0;
}

function hasCurrentReaction(type) {
  return !!article.value?.reactionSummary?.find((entry) => entry.reactionType === type && entry.reactedByCurrentUser);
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
    comments.value = data.records;
    commentsPage.total = data.total;
    if (article.value) {
      article.value.commentCount = data.total;
    }
  } catch (error) {
    ElMessage.error(error.message || "评论加载失败");
  }
}

async function refreshPage() {
  await Promise.all([loadArticle(), loadComments(1)]);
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
    ElMessage.error(error.message || "点赞失败");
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

watch(
  () => route.params.id,
  async () => {
    resetReplyTarget();
    commentForm.content = "";
    await refreshPage();
  }
);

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
  display: grid;
  gap: 20px;
  grid-template-columns: minmax(0, 1.65fr) minmax(280px, 0.75fr);
}

.article-shell,
.side-card,
.composer-card,
.comment-card {
  background: rgba(255, 255, 255, 0.92);
  border-radius: 28px;
  box-shadow: 0 24px 60px rgba(88, 98, 122, 0.12);
}

.article-shell {
  padding: 32px;
}

.crumb-row {
  margin-bottom: 20px;
}

.article-header {
  display: flex;
  justify-content: space-between;
  gap: 20px;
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
  letter-spacing: 0.18em;
  color: #c26a18;
}

.article-intro {
  margin: 14px 0 0;
  color: #64748b;
  line-height: 1.8;
}

.header-actions {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin: 28px 0;
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 18px;
  border-radius: 20px;
  background: linear-gradient(135deg, #fff9f3 0%, #f8fbff 100%);
  border: 1px solid rgba(194, 106, 24, 0.12);
}

.reaction-panel {
  display: grid;
  gap: 12px;
  margin-bottom: 26px;
}

.reaction-title {
  font-weight: 700;
  color: #334155;
}

.reaction-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.reaction-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border: 1px solid rgba(148, 163, 184, 0.35);
  border-radius: 999px;
  background: #ffffff;
  cursor: pointer;
  transition: 0.2s ease;
}

.reaction-chip.active {
  border-color: #f59e0b;
  background: #fff7ed;
  color: #b45309;
}

.markdown-body {
  line-height: 1.88;
  color: #334155;
  word-break: break-word;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  margin-top: 1.4em;
  margin-bottom: 0.6em;
  color: #0f172a;
}

.markdown-body :deep(p),
.markdown-body :deep(ul),
.markdown-body :deep(ol),
.markdown-body :deep(pre),
.markdown-body :deep(blockquote) {
  margin: 0 0 1em;
}

.markdown-body :deep(pre) {
  overflow-x: auto;
  padding: 14px 16px;
  border-radius: 14px;
  background: #0f172a;
  color: #e2e8f0;
}

.markdown-body :deep(code) {
  font-family: Consolas, "Courier New", monospace;
}

.markdown-body :deep(:not(pre) > code) {
  padding: 2px 6px;
  border-radius: 6px;
  background: #f3f4f6;
  color: #b45309;
}

.markdown-body :deep(img) {
  max-width: 100%;
  border-radius: 16px;
}

.article-side {
  display: grid;
  gap: 16px;
  align-content: start;
}

.side-card {
  padding: 22px;
}

.side-card p {
  margin: 10px 0 0;
  color: #64748b;
  line-height: 1.75;
}

.comment-section {
  display: grid;
  gap: 20px;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: end;
  gap: 12px;
}

.comment-header h2 {
  margin: 8px 0 0;
  font-size: 32px;
}

.composer-card {
  padding: 24px;
}

.composer-head,
.composer-actions,
.comment-top,
.reply-top,
.comment-main {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.composer-head {
  align-items: center;
  margin-bottom: 14px;
}

.emoji-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.emoji-btn {
  border: 0;
  border-radius: 12px;
  background: #fff7ed;
  padding: 8px 10px;
  cursor: pointer;
}

.composer-actions {
  align-items: center;
  margin-top: 16px;
}

.comment-list {
  display: grid;
  gap: 18px;
}

.comment-card {
  padding: 22px;
}

.comment-main {
  align-items: flex-start;
}

.avatar-dot {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #fed7aa 0%, #bfdbfe 100%);
  color: #7c2d12;
  font-weight: 700;
  flex-shrink: 0;
}

.comment-body {
  flex: 1;
}

.comment-top {
  align-items: center;
  color: #64748b;
}

.comment-content,
.reply-content {
  margin: 10px 0 0;
  line-height: 1.8;
  white-space: pre-wrap;
  color: #1e293b;
}

.comment-actions {
  display: flex;
  gap: 12px;
  margin-top: 10px;
}

.reply-list {
  display: grid;
  gap: 12px;
  margin-top: 16px;
}

.reply-card {
  padding: 14px 16px;
  border-radius: 18px;
  background: #fffaf5;
  border: 1px solid rgba(194, 106, 24, 0.1);
}

.reply-top {
  align-items: center;
  flex-wrap: wrap;
  color: #64748b;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
}

@media (max-width: 1080px) {
  .article-layout {
    grid-template-columns: 1fr;
  }

  .article-header,
  .header-actions,
  .comment-header,
  .composer-actions {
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
  .comment-card,
  .side-card {
    padding: 20px;
    border-radius: 22px;
  }

  .meta-grid {
    grid-template-columns: 1fr;
  }

  .comment-main {
    flex-direction: column;
  }
}
</style>
