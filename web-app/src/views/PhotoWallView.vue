<template>
  <div class="photo-wall-view">
    <section class="gallery-panel">
      <div class="section-heading">
        <div>
          <h2>公开照片</h2>
          <p>只展示审核通过且允许公开显示的内容。</p>
        </div>
        <el-button text @click="loadPhotos(pageState.page)">刷新</el-button>
      </div>

      <el-empty v-if="!photos.length && !loadingPhotos" description="照片墙暂时还没有公开内容" />

      <div v-else class="photo-grid" v-loading="loadingPhotos">
        <article v-for="photo in photos" :id="`photo-${photo.id}`" :key="photo.id" :class="['photo-card',{highlighted:Number(route.query.photo)===photo.id}]">
          <img :src="resolvePhotoUrl(photo.photoUrl)" :alt="photo.photoName || 'photo'" />
          <div class="photo-copy">
            <div class="photo-meta">
              <strong>{{ photo.username || "匿名用户" }}</strong>
              <span>{{ formatDateTime(photo.createTime) }}</span>
            </div>
            <h3>{{ photo.photoName || "未命名照片" }}</h3>
            <p>{{ photo.photoDescription || "分享了一张新的照片。" }}</p>
            <div class="photo-actions">
              <el-button
                size="small"
                :type="photo.likedByCurrentUser ? 'danger' : 'default'"
                @click="handlePhotoLike(photo)"
              >
                点赞 {{ formatCount(photo.likeCount) }}
              </el-button>
              <el-button size="small" type="primary" plain @click="openCommentDrawer(photo)">
                讨论 {{ formatCount(photo.commentCount) }}
              </el-button>
            </div>
          </div>
        </article>
      </div>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="pageState.page"
          v-model:page-size="pageState.size"
          layout="total, prev, pager, next"
          :total="pageState.total"
          @current-change="loadPhotos"
        />
      </div>
    </section>

    <el-drawer
      v-model="commentDrawerVisible"
      :title="selectedPhoto ? `照片讨论 · ${selectedPhoto.photoName || '未命名照片'}` : '照片讨论'"
      size="560px"
    >
      <template v-if="selectedPhoto">
        <div class="drawer-photo-card">
          <img :src="resolvePhotoUrl(selectedPhoto.photoUrl)" :alt="selectedPhoto.photoName || 'photo'" />
          <div>
            <strong>{{ selectedPhoto.username || "匿名用户" }}</strong>
            <p>{{ selectedPhoto.photoDescription || "这张照片还没有补充说明。" }}</p>
          </div>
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
            placeholder="聊聊你对这张照片的感觉。"
          />
          <div class="emoji-row">
            <button v-for="emoji in commentEmojis" :key="emoji" class="emoji-btn" @click="appendEmoji(emoji)">
              {{ emoji }}
            </button>
          </div>
          <div class="composer-actions">
            <el-text type="info">评论会显示用户名和时间，支持楼中回复。</el-text>
            <el-button type="primary" :loading="submittingComment" @click="submitPhotoComment">发表评论</el-button>
          </div>
        </div>

        <div class="comment-list" v-loading="loadingComments">
          <el-empty v-if="!photoComments.length && !loadingComments" description="还没有评论，来发第一条吧" />
          <article v-for="comment in photoComments" :key="comment.id" class="comment-card">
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
                  <el-button
                    link
                    :type="comment.likedByCurrentUser ? 'danger' : 'info'"
                    @click="handleCommentLike(comment)"
                  >
                    点赞 {{ formatCount(comment.likeCount) }}
                  </el-button>
                  <el-button v-if="user?.id === comment.userId" link type="danger" @click="handleDeleteComment(comment)">删除</el-button>
                </div>

                <div v-if="comment.childComments?.length" class="reply-list">
                  <div v-for="reply in comment.childComments" :key="reply.id" class="reply-card">
                    <div class="reply-top">
                      <strong>{{ reply.username }}</strong>
                      <span>&nbsp;回复 {{ reply.parentUsername || comment.username }}</span>
                      <time>&nbsp;{{ formatDateTime(reply.createTime) }}</time>
                    </div>
                    <p class="reply-content">{{ reply.commentContent }}</p>
                    <div class="comment-actions">
                      <el-button link type="primary" @click="startReply(reply, comment)">继续回复</el-button>
                      <el-button
                        link
                        :type="reply.likedByCurrentUser ? 'danger' : 'info'"
                        @click="handleCommentLike(reply)"
                      >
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

        <div class="pagination-row drawer-pagination">
          <el-pagination
            v-model:current-page="commentPage.page"
            v-model:page-size="commentPage.size"
            layout="total, prev, pager, next"
            :total="commentPage.total"
            @current-change="loadPhotoComments"
          />
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from "element-plus";
import { nextTick, onMounted, reactive, ref, watch } from "vue";
import { useRoute } from "vue-router";
import { createComment, deleteComment, fetchComments, fetchPhoto, fetchPhotos, toggleCommentLike, togglePhotoLike } from "../api/app";
import { initializeSession, openLoginDialog, user } from "../state/session";
import { formatCount, formatDateTime } from "../utils/format";

const photos = ref([]);
const route = useRoute();
const loadingPhotos = ref(false);
const commentDrawerVisible = ref(false);
const selectedPhoto = ref(null);
const photoComments = ref([]);
const loadingComments = ref(false);
const submittingComment = ref(false);
const replyTarget = ref(null);
const rootCommentTarget = ref(null);

const pageState = reactive({
  page: 1,
  size: 24,
  total: 0
});

const commentPage = reactive({
  page: 1,
  size: 10,
  total: 0
});

const commentForm = reactive({
  content: ""
});

const commentEmojis = ["😀", "🥹", "😍", "👏", "✨", "📷", "🌤", "🐾"];

function resolvePhotoUrl(url) {
  if (!url) {
    return "";
  }
  return url;
}

function ensureLogin() {
  if (!user.value) {
    openLoginDialog();
    return false;
  }
  return true;
}

async function loadPhotos(page = pageState.page) {
  loadingPhotos.value = true;
  pageState.page = page;
  try {
    const data = await fetchPhotos({
      page: pageState.page,
      size: pageState.size
    });
    photos.value = data.records || [];
    pageState.total = data.total || 0;
  } catch (error) {
    ElMessage.error(error.message || "公开照片加载失败");
  } finally {
    loadingPhotos.value = false;
  }
}

async function openLinkedPhoto() {
  const photoId = Number(route.query.photo);
  if (!photoId) return;
  let photo = photos.value.find(item => item.id === photoId);
  if (!photo) {
    try { photo = await fetchPhoto(photoId); photos.value.unshift(photo); }
    catch (error) { ElMessage.error(error.message || "对应照片加载失败"); return; }
  }
  await nextTick();
  document.getElementById(`photo-${photoId}`)?.scrollIntoView({ behavior: "smooth", block: "center" });
  await openCommentDrawer(photo);
}

async function handlePhotoLike(photo) {
  if (!ensureLogin()) {
    return;
  }
  try {
    const data = await togglePhotoLike(photo.id);
    photo.likeCount = data.likeCount;
    photo.likedByCurrentUser = data.liked;
    if (selectedPhoto.value?.id === photo.id) {
      selectedPhoto.value.likeCount = data.likeCount;
      selectedPhoto.value.likedByCurrentUser = data.liked;
    }
  } catch (error) {
    ElMessage.error(error.message || "照片点赞失败");
  }
}

async function openCommentDrawer(photo) {
  selectedPhoto.value = { ...photo };
  commentDrawerVisible.value = true;
  resetReplyTarget();
  commentForm.content = "";
  await loadPhotoComments(1);
}

async function loadPhotoComments(page = commentPage.page) {
  if (!selectedPhoto.value) {
    return;
  }
  loadingComments.value = true;
  commentPage.page = page;
  try {
    const data = await fetchComments({
      source: selectedPhoto.value.id,
      type: "PHOTO",
      page: commentPage.page,
      size: commentPage.size
    });
    photoComments.value = data.records || [];
    commentPage.total = data.total || 0;
    selectedPhoto.value.commentCount = data.total || 0;
    const target = photos.value.find(item => item.id === selectedPhoto.value.id);
    if (target) {
      target.commentCount = data.total || 0;
    }
  } catch (error) {
    ElMessage.error(error.message || "照片评论加载失败");
  } finally {
    loadingComments.value = false;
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

async function submitPhotoComment() {
  if (!ensureLogin()) {
    return;
  }
  if (!selectedPhoto.value) {
    return;
  }
  if (!commentForm.content.trim()) {
    ElMessage.warning("评论内容不能为空");
    return;
  }
  submittingComment.value = true;
  try {
    await createComment({
      source: selectedPhoto.value.id,
      type: "PHOTO",
      parentCommentId: replyTarget.value ? replyTarget.value.id : null,
      parentUserId: replyTarget.value ? replyTarget.value.userId : null,
      floorCommentId: rootCommentTarget.value ? rootCommentTarget.value.id : null,
      commentContent: commentForm.content,
      commentInfo: replyTarget.value ? `reply:${replyTarget.value.id}` : "root"
    });
    commentForm.content = "";
    resetReplyTarget();
    await loadPhotoComments(1);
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
    await loadPhotoComments(commentPage.page);
    if (!photoComments.value.length && commentPage.page > 1) await loadPhotoComments(commentPage.page - 1);
    ElMessage.success("评论已删除");
  } catch (error) {
    if (error === "cancel" || error === "close") return;
    ElMessage.error(error.message || "评论删除失败");
  }
}

onMounted(async () => {
  await initializeSession();
  await loadPhotos(1);
  await openLinkedPhoto();
});

watch(() => route.query.photo, openLinkedPhoto);
</script>

<style scoped>
.photo-wall-view {
  display: grid;
  gap: 24px;
}

.gallery-panel {
  min-height: calc(100vh - 150px);
  display: flex;
  flex-direction: column;
  padding: 28px 30px;
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(88, 98, 122, 0.1);
}

.section-heading,
.photo-meta,
.composer-actions,
.comment-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.reply-top {
  display: flex;
  align-items: baseline;
  justify-content: flex-start;
  gap: 0;
  flex-wrap: wrap;
}

.section-heading h2 {
  margin: 0;
  color: #0f172a;
}

.section-heading p,
.photo-copy p {
  color: #475569;
  line-height: 1.8;
}

.photo-grid {
  flex: 1;
  align-content: start;
  display: grid;
  gap: 14px;
  margin-top: 18px;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
}

.photo-card,
.composer-card,
.comment-card,
.drawer-photo-card {
  border: 1px solid rgba(194, 106, 24, 0.12);
  border-radius: 22px;
  background: #fffdf9;
}

.photo-card {
  overflow: hidden;
}

.photo-card.highlighted { outline: 3px solid rgba(198,110,58,.38); box-shadow:0 16px 36px rgba(198,110,58,.16); }

.photo-card img {
  width: 100%;
  height: 158px;
  object-fit: cover;
  display: block;
  background: #f8fafc;
}

.photo-copy {
  padding: 13px 14px 14px;
}

.photo-copy h3 {
  margin: 10px 0 6px;
  overflow: hidden;
  font-size: 16px;
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.photo-copy p {
  display: -webkit-box;
  min-height: 40px;
  margin: 0;
  overflow: hidden;
  font-size: 13px;
  line-height: 1.55;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.photo-copy span {
  color: #94a3b8;
}

.photo-actions {
  display: flex;
  gap: 10px;
  margin-top: 11px;
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.drawer-photo-card {
  display: grid;
  grid-template-columns: 120px 1fr;
  gap: 16px;
  padding: 16px;
}

.drawer-photo-card img {
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 16px;
}

.drawer-photo-card strong {
  display: block;
  margin-bottom: 8px;
}

.composer-card,
.comment-card {
  padding: 18px;
  margin-top: 18px;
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
  background: linear-gradient(135deg, #f3c38d, #d97706);
  color: white;
  font-weight: 700;
}

.comment-body {
  flex: 1;
}

.comment-top span,
.reply-top span,
.reply-top time {
  color: #94a3b8;
  font-size: 13px;
}

.comment-content,
.reply-content {
  margin: 10px 0;
  line-height: 1.8;
  color: #334155;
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

.drawer-pagination {
  margin-top: 18px;
}

@media (max-width: 860px) {
  .section-heading,
  .composer-actions,
  .comment-top {
    flex-direction: column;
    align-items: flex-start;
  }

  .gallery-panel {
    min-height: calc(100vh - 118px);
    padding: 22px 18px;
  }

  .photo-grid {
    gap: 12px;
    grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  }

  .drawer-photo-card {
    grid-template-columns: 1fr;
  }

  .drawer-photo-card img {
    width: 100%;
    height: 220px;
  }

  .pagination-row {
    justify-content: flex-start;
    overflow-x: auto;
  }
}

@media (max-width: 480px) {
  .photo-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .photo-card img { height: 128px; }
  .photo-copy { padding: 11px; }
  .photo-meta { align-items: flex-start; flex-direction: column; gap: 2px; }
  .photo-actions { align-items: stretch; flex-direction: column; gap: 6px; }
  .photo-actions :deep(.el-button) { width: 100%; margin-left: 0; }
}
</style>
