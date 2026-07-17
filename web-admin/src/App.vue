<template>
  <div v-if="!token" class="login-shell">
    <section class="login-intro">
      <div class="brand-mark">P</div>
      <p class="eyebrow">POETIZE COMPANION</p>
      <h1>让内容管理<br />简单而有温度</h1>
      <p class="intro-copy">统一管理文章、评论、分类与用户，为社区的每一次表达保留秩序。</p>
      <div class="intro-pills"><span>MySQL 8.0</span><span>NAS Ready</span><span>Vue 3</span></div>
    </section>
    <el-card class="login-card" shadow="never">
      <p class="eyebrow">ADMIN CONSOLE</p>
      <h2>欢迎回来</h2>
      <p class="muted">使用站长或管理员账号登录</p>
      <el-form :model="loginForm" label-position="top" @keyup.enter="handleLogin">
        <el-form-item label="账号">
          <el-input v-model="loginForm.account" size="large" placeholder="用户名 / 邮箱 / 手机号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="loginForm.password" size="large" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" size="large" class="full-width" :loading="loggingIn" @click="handleLogin">
          进入管理后台
        </el-button>
      </el-form>
    </el-card>
  </div>

  <div v-else class="admin-layout">
    <aside class="sidebar">
      <div class="side-brand"><div class="brand-mark small">P</div><div><strong>Poetize</strong><span>Companion Admin</span></div></div>
      <nav class="side-nav">
        <button v-for="item in navItems" :key="item.name" :class="{ active: activeTab === item.name }" @click="activeTab = item.name">
          <span class="nav-icon">{{ item.icon }}</span><span>{{ item.label }}</span>
        </button>
      </nav>
      <div class="side-footer">
        <span>当前环境</span><strong>本地开发 · MySQL 8.0</strong>
        <el-button plain class="logout-btn" @click="handleLogout">退出登录</el-button>
      </div>
    </aside>

    <main class="content">
      <header class="topbar">
        <div><p class="eyebrow">CONTENT OPERATIONS</p><h1>{{ currentTitle }}</h1></div>
        <div class="status-chip"><i></i>服务运行中</div>
      </header>

      <section v-show="activeTab === 'articles'" class="panel-stack">
        <div class="metric-grid">
          <article class="metric-card"><span>文章总数</span><strong>{{ state.articleTotal }}</strong><small>当前数据库内容</small></article>
          <article class="metric-card accent"><span>当前页推荐</span><strong>{{ recommendedCount }}</strong><small>已开启推荐展示</small></article>
          <article class="metric-card"><span>分类 / 标签</span><strong>{{ state.sorts.length }} / {{ state.labels.length }}</strong><small>内容组织结构</small></article>
        </div>
        <el-card class="data-card" shadow="never">
          <div class="toolbar">
            <el-input v-model="articleQuery.search" clearable placeholder="搜索文章标题" class="search-input" @keyup.enter="reloadArticles" />
            <el-select v-model="articleQuery.sortId" clearable placeholder="全部分类" @change="onArticleSortChange">
              <el-option v-for="sort in state.sorts" :key="sort.id" :label="sort.sortName" :value="sort.id" />
            </el-select>
            <el-select v-model="articleQuery.labelId" clearable placeholder="全部标签">
              <el-option v-for="label in articleFilterLabels" :key="label.id" :label="label.labelName" :value="label.id" />
            </el-select>
            <el-select v-model="articleQuery.recommendStatus" clearable placeholder="推荐状态">
              <el-option label="已推荐" :value="true" /><el-option label="未推荐" :value="false" />
            </el-select>
            <el-button type="primary" @click="reloadArticles">查询</el-button>
            <el-button @click="resetArticleQuery">重置</el-button>
          </div>
          <el-table :data="state.articles" v-loading="state.loadingArticles" row-key="id">
            <el-table-column prop="id" label="ID" width="76" />
            <el-table-column label="文章" min-width="280">
              <template #default="{ row }"><div class="title-cell"><strong>{{ row.articleTitle }}</strong><span>{{ row.username || '未知作者' }} · {{ formatTime(row.createTime) }}</span></div></template>
            </el-table-column>
            <el-table-column label="分类 / 标签" width="180">
              <template #default="{ row }"><el-tag effect="plain">{{ row.sortName || '未分类' }}</el-tag><span class="label-text">{{ row.labelName || '无标签' }}</span></template>
            </el-table-column>
            <el-table-column prop="viewCount" label="浏览" width="82" />
            <el-table-column prop="commentCount" label="评论" width="82" />
            <el-table-column label="评论开放" width="105">
              <template #default="{ row }"><el-switch :model-value="row.commentStatus" @change="value => onArticleStatus(row, { commentStatus: value })" /></template>
            </el-table-column>
            <el-table-column label="推荐" width="88">
              <template #default="{ row }"><el-switch :model-value="row.recommendStatus" @change="value => onArticleStatus(row, { recommendStatus: value })" /></template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }"><el-button link type="primary" @click="openArticleEditor(row.id)">编辑</el-button><el-button link type="danger" @click="onDeleteArticle(row)">删除</el-button></template>
            </el-table-column>
          </el-table>
          <div class="pagination-row"><el-pagination v-model:current-page="articleQuery.page" v-model:page-size="articleQuery.size" layout="total, sizes, prev, pager, next" :total="state.articleTotal" @change="reloadArticles" /></div>
        </el-card>
      </section>

      <section v-show="activeTab === 'comments'" class="panel-stack">
        <el-card class="data-card" shadow="never">
          <div class="toolbar">
            <el-input v-model.number="commentQuery.source" clearable placeholder="按文章 ID 筛选" class="search-input" />
            <el-button type="primary" @click="reloadComments">查询</el-button><el-button @click="resetCommentQuery">重置</el-button>
          </div>
          <el-table :data="state.comments" v-loading="state.loadingComments" row-key="id">
            <el-table-column prop="id" label="ID" width="76" />
            <el-table-column prop="sourceTitle" label="所属文章" min-width="220" show-overflow-tooltip />
            <el-table-column label="评论人" width="130"><template #default="{ row }"><strong>{{ row.username || '未知用户' }}</strong></template></el-table-column>
            <el-table-column label="评论内容" min-width="300"><template #default="{ row }"><div class="comment-cell"><span v-if="row.parentUsername" class="reply-prefix">回复 @{{ row.parentUsername }}</span>{{ row.commentContent }}</div></template></el-table-column>
            <el-table-column label="发布时间" width="170"><template #default="{ row }">{{ formatTime(row.createTime) }}</template></el-table-column>
            <el-table-column label="操作" width="90"><template #default="{ row }"><el-button link type="danger" @click="onDeleteComment(row)">删除</el-button></template></el-table-column>
          </el-table>
          <div class="pagination-row"><el-pagination v-model:current-page="commentQuery.page" v-model:page-size="commentQuery.size" layout="total, sizes, prev, pager, next" :total="state.commentTotal" @change="reloadComments" /></div>
        </el-card>
      </section>

      <section v-show="activeTab === 'categories'" class="category-grid">
        <el-card class="data-card" shadow="never">
          <template #header><div class="card-heading"><div><strong>文章分类</strong><span>控制内容的一级归属</span></div><el-button type="primary" plain @click="openSortDialog()">新增分类</el-button></div></template>
          <el-table :data="state.sorts" v-loading="state.loadingCategories">
            <el-table-column label="名称" min-width="150"><template #default="{ row }"><div class="title-cell"><strong>{{ row.sortName }}</strong><span>{{ row.sortDescription || '暂无描述' }}</span></div></template></el-table-column>
            <el-table-column prop="countOfSort" label="文章" width="70" /><el-table-column prop="priority" label="排序" width="70" />
            <el-table-column label="操作" width="130"><template #default="{ row }"><el-button link @click="openSortDialog(row)">编辑</el-button><el-button link type="danger" @click="onDeleteSort(row)">删除</el-button></template></el-table-column>
          </el-table>
        </el-card>
        <el-card class="data-card" shadow="never">
          <template #header><div class="card-heading"><div><strong>文章标签</strong><span>标签必须归属于一个分类</span></div><el-button type="primary" plain @click="openLabelDialog()">新增标签</el-button></div></template>
          <el-table :data="state.labels" v-loading="state.loadingCategories">
            <el-table-column label="标签" min-width="150"><template #default="{ row }"><div class="title-cell"><strong>{{ row.labelName }}</strong><span>{{ row.labelDescription || '暂无描述' }}</span></div></template></el-table-column>
            <el-table-column label="所属分类" width="120"><template #default="{ row }">{{ sortName(row.sortId) }}</template></el-table-column>
            <el-table-column prop="countOfLabel" label="文章" width="70" />
            <el-table-column label="操作" width="130"><template #default="{ row }"><el-button link @click="openLabelDialog(row)">编辑</el-button><el-button link type="danger" @click="onDeleteLabel(row)">删除</el-button></template></el-table-column>
          </el-table>
        </el-card>
      </section>

      <section v-show="activeTab === 'users'" class="panel-stack">
        <el-card class="data-card" shadow="never">
          <div class="toolbar"><el-input v-model="userQuery.search" clearable placeholder="搜索用户名、邮箱或手机号" class="search-input" @keyup.enter="reloadUsers" /><el-button type="primary" @click="reloadUsers">查询</el-button><el-button @click="resetUserQuery">重置</el-button></div>
          <el-table :data="state.users" v-loading="state.loadingUsers" row-key="id">
            <el-table-column prop="id" label="ID" width="76" /><el-table-column prop="username" label="用户名" min-width="140" /><el-table-column prop="email" label="邮箱" min-width="190" /><el-table-column prop="phoneNumber" label="手机号" width="150" />
            <el-table-column label="角色" width="130"><template #default="{ row }"><el-select :model-value="row.userType" size="small" @change="value => onChangeUserType(row, value)"><el-option :value="0" label="站长" /><el-option :value="1" label="管理员" /><el-option :value="2" label="普通用户" /></el-select></template></el-table-column>
            <el-table-column label="等级" width="110"><template #default="{ row }"><el-select :model-value="row.userLevel" size="small" @change="value => onChangeUserLevel(row, value)"><el-option v-for="level in 10" :key="level" :value="level" :label="`Lv.${level}`" /></el-select></template></el-table-column>
            <el-table-column label="启用" width="88"><template #default="{ row }"><el-switch :model-value="row.userStatus" @change="value => onToggleUserStatus(row, value)" /></template></el-table-column>
            <el-table-column label="操作" width="100" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openUserDialog(row)">编辑资料</el-button></template></el-table-column>
          </el-table>
          <div class="pagination-row"><el-pagination v-model:current-page="userQuery.page" v-model:page-size="userQuery.size" layout="total, sizes, prev, pager, next" :total="state.userTotal" @change="reloadUsers" /></div>
        </el-card>
      </section>
    </main>
  </div>

  <el-drawer v-model="articleDrawerVisible" title="编辑文章" size="min(820px, 92vw)" destroy-on-close>
    <el-form v-if="articleForm.id" :model="articleForm" label-position="top" class="article-form">
      <el-form-item label="文章标题"><el-input v-model="articleForm.articleTitle" maxlength="255" show-word-limit /></el-form-item>
      <div class="form-grid"><el-form-item label="分类"><el-select v-model="articleForm.sortId" class="full-width" @change="onEditorSortChange"><el-option v-for="sort in state.sorts" :key="sort.id" :label="sort.sortName" :value="sort.id" /></el-select></el-form-item><el-form-item label="标签"><el-select v-model="articleForm.labelId" class="full-width"><el-option v-for="label in editorLabels" :key="label.id" :label="label.labelName" :value="label.id" /></el-select></el-form-item></div>
      <el-form-item label="正文（Markdown）"><el-input v-model="articleForm.articleContent" type="textarea" :rows="18" resize="vertical" /></el-form-item>
      <el-form-item label="封面地址"><el-input v-model="articleForm.articleCover" placeholder="可留空" /></el-form-item>
      <div class="form-grid"><el-form-item label="访问方式"><el-select v-model="articleForm.viewType" class="full-width"><el-option label="公开" value="PUBLIC" /><el-option label="密码访问" value="PASSWORD" /><el-option label="用户等级" value="USER_LEVEL" /></el-select></el-form-item><el-form-item v-if="articleForm.viewType !== 'PUBLIC'" label="访问参数"><el-input v-model="articleForm.viewValue" /></el-form-item></div>
      <div class="switch-row"><span>允许评论 <el-switch v-model="articleForm.commentStatus" /></span><span>推荐文章 <el-switch v-model="articleForm.recommendStatus" /></span></div>
      <div class="drawer-actions"><el-button @click="articleDrawerVisible = false">取消</el-button><el-button type="primary" :loading="savingArticle" @click="submitArticle">保存修改</el-button></div>
    </el-form>
  </el-drawer>

  <el-dialog v-model="sortDialogVisible" :title="sortForm.id ? '编辑分类' : '新增分类'" width="520px">
    <el-form :model="sortForm" label-position="top"><el-form-item label="分类名称"><el-input v-model="sortForm.sortName" /></el-form-item><el-form-item label="分类描述"><el-input v-model="sortForm.sortDescription" type="textarea" /></el-form-item><div class="form-grid"><el-form-item label="分类类型"><el-input-number v-model="sortForm.sortType" :min="0" :max="1" /></el-form-item><el-form-item label="显示顺序"><el-input-number v-model="sortForm.priority" :min="0" :max="999" /></el-form-item></div></el-form>
    <template #footer><el-button @click="sortDialogVisible = false">取消</el-button><el-button type="primary" @click="submitSort">保存</el-button></template>
  </el-dialog>
  <el-dialog v-model="labelDialogVisible" :title="labelForm.id ? '编辑标签' : '新增标签'" width="520px">
    <el-form :model="labelForm" label-position="top"><el-form-item label="所属分类"><el-select v-model="labelForm.sortId" class="full-width"><el-option v-for="sort in state.sorts" :key="sort.id" :label="sort.sortName" :value="sort.id" /></el-select></el-form-item><el-form-item label="标签名称"><el-input v-model="labelForm.labelName" /></el-form-item><el-form-item label="标签描述"><el-input v-model="labelForm.labelDescription" type="textarea" /></el-form-item></el-form>
    <template #footer><el-button @click="labelDialogVisible = false">取消</el-button><el-button type="primary" @click="submitLabel">保存</el-button></template>
  </el-dialog>
  <el-dialog v-model="userDialogVisible" title="编辑用户资料" width="520px">
    <el-form :model="userForm" label-position="top">
      <el-form-item label="用户名"><el-input v-model="userForm.username" maxlength="32" show-word-limit /></el-form-item>
      <el-form-item label="邮箱"><el-input v-model="userForm.email" placeholder="例如 name@example.com" /></el-form-item>
      <el-form-item label="手机号"><el-input v-model="userForm.phoneNumber" maxlength="11" placeholder="中国大陆手机号" /></el-form-item>
      <el-alert title="邮箱和手机号至少保留一项；用户名、邮箱和手机号均不能与其他账号重复。" type="info" :closable="false" show-icon />
    </el-form>
    <template #footer><el-button @click="userDialogVisible = false">取消</el-button><el-button type="primary" :loading="savingUser" @click="submitUserProfile">保存资料</el-button></template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { adminLogin, deleteArticle, fetchArticleDetail, updateArticle, updateUserProfile } from "./api/admin";
import { getAdminToken, setAdminToken } from "./api/http";
import { useAdminData } from "./composables/useAdminData";

const navItems = [{ name: "articles", label: "文章管理", icon: "文" }, { name: "comments", label: "评论管理", icon: "评" }, { name: "categories", label: "分类与标签", icon: "签" }, { name: "users", label: "用户管理", icon: "人" }];
const token = ref(getAdminToken());
const activeTab = ref("articles");
const loggingIn = ref(false);
const savingArticle = ref(false);
const articleDrawerVisible = ref(false);
const sortDialogVisible = ref(false);
const labelDialogVisible = ref(false);
const userDialogVisible = ref(false);
const savingUser = ref(false);
const loginForm = reactive({ account: "Nuyoah", password: "123456" });
const articleQuery = reactive({ page: 1, size: 10, search: "", sortId: null, labelId: null, recommendStatus: null });
const commentQuery = reactive({ page: 1, size: 10, source: null, commentType: "ARTICLE" });
const userQuery = reactive({ page: 1, size: 10, search: "" });
const articleForm = reactive({ id: null, articleTitle: "", articleContent: "", articleCover: "", videoUrl: "", viewValue: "", tips: "", viewType: "PUBLIC", commentStatus: true, recommendStatus: false, sortId: null, labelId: null });
const sortForm = reactive({ id: null, sortName: "", sortDescription: "", sortType: 0, priority: 0 });
const labelForm = reactive({ id: null, sortId: null, labelName: "", labelDescription: "" });
const userForm = reactive({ userId: null, username: "", email: "", phoneNumber: "" });
const { state, loadUsers, loadArticles, loadComments, loadCategories, changeUserStatus, changeUserType, changeUserLevel, changeArticleStatus, removeComment, saveSort, removeSort, saveLabel, removeLabel } = useAdminData();

const currentTitle = computed(() => navItems.find(item => item.name === activeTab.value)?.label || "管理后台");
const recommendedCount = computed(() => state.articles.filter(item => item.recommendStatus).length);
const articleFilterLabels = computed(() => articleQuery.sortId ? state.labels.filter(item => item.sortId === articleQuery.sortId) : state.labels);
const editorLabels = computed(() => state.labels.filter(item => item.sortId === articleForm.sortId));

function formatTime(value) { return value ? new Date(value).toLocaleString("zh-CN", { hour12: false }) : "-"; }
function sortName(id) { return state.sorts.find(item => item.id === id)?.sortName || `分类 ${id}`; }
async function bootstrap() { await loadCategories(); await Promise.all([reloadArticles(), reloadComments(), reloadUsers()]); }
async function handleLogin() { loggingIn.value = true; try { const data = await adminLogin(loginForm); setAdminToken(data.accessToken); token.value = data.accessToken; await bootstrap(); ElMessage.success("登录成功"); } catch (error) { ElMessage.error(error.message || "登录失败"); } finally { loggingIn.value = false; } }
function handleLogout() { setAdminToken(""); token.value = ""; ElMessage.success("已退出登录"); }
async function reloadArticles() { await loadArticles({ ...articleQuery, search: articleQuery.search || undefined, sortId: articleQuery.sortId || undefined, labelId: articleQuery.labelId || undefined }); }
async function reloadComments() { await loadComments({ ...commentQuery, source: commentQuery.source || undefined }); }
async function reloadUsers() { await loadUsers({ ...userQuery, search: userQuery.search || undefined }); }
function resetArticleQuery() { Object.assign(articleQuery, { page: 1, size: 10, search: "", sortId: null, labelId: null, recommendStatus: null }); reloadArticles(); }
function resetCommentQuery() { Object.assign(commentQuery, { page: 1, size: 10, source: null, commentType: "ARTICLE" }); reloadComments(); }
function resetUserQuery() { Object.assign(userQuery, { page: 1, size: 10, search: "" }); reloadUsers(); }
function onArticleSortChange() { articleQuery.labelId = null; }
function onEditorSortChange() { if (!editorLabels.value.some(item => item.id === articleForm.labelId)) articleForm.labelId = editorLabels.value[0]?.id || null; }
async function onArticleStatus(row, payload) { try { await changeArticleStatus(row.id, payload); Object.assign(row, payload); ElMessage.success("文章状态已更新"); } catch (error) { ElMessage.error(error.message); await reloadArticles(); } }
async function openArticleEditor(id) { try { const detail = await fetchArticleDetail(id); Object.assign(articleForm, detail); articleDrawerVisible.value = true; } catch (error) { ElMessage.error(error.message); } }
async function submitArticle() { if (!articleForm.articleTitle.trim() || !articleForm.articleContent.trim() || !articleForm.sortId || !articleForm.labelId) { ElMessage.warning("请完整填写标题、正文、分类和标签"); return; } savingArticle.value = true; try { const { id, username, sortName: _, labelName: __, viewCount: ___, likeCount: ____, commentCount: _____, createTime: ______, updateTime: _______, likedByCurrentUser: ________, reactionSummary: _________, userId: __________, ...payload } = articleForm; await updateArticle(id, payload); articleDrawerVisible.value = false; await reloadArticles(); ElMessage.success("文章已保存"); } catch (error) { ElMessage.error(error.message); } finally { savingArticle.value = false; } }
async function onDeleteArticle(row) { try { await ElMessageBox.confirm(`删除《${row.articleTitle}》后，关联评论、点赞和表情记录也会清除，且不可恢复。`, "确认删除文章", { type: "warning", confirmButtonText: "确认删除", cancelButtonText: "取消" }); await deleteArticle(row.id); await reloadArticles(); ElMessage.success("文章已删除"); } catch (error) { if (error !== "cancel") ElMessage.error(error.message || "删除失败"); } }
async function onDeleteComment(row) { try { await ElMessageBox.confirm(`确认删除 ${row.username || "该用户"} 的这条评论吗？`, "删除评论", { type: "warning" }); await removeComment(row.id); await reloadComments(); ElMessage.success("评论已删除"); } catch (error) { if (error !== "cancel") ElMessage.error(error.message || "删除失败"); } }
function openSortDialog(row = null) { Object.assign(sortForm, row ? { id: row.id, sortName: row.sortName, sortDescription: row.sortDescription, sortType: row.sortType, priority: row.priority } : { id: null, sortName: "", sortDescription: "", sortType: 0, priority: 0 }); sortDialogVisible.value = true; }
function openLabelDialog(row = null) { Object.assign(labelForm, row ? { id: row.id, sortId: row.sortId, labelName: row.labelName, labelDescription: row.labelDescription } : { id: null, sortId: state.sorts[0]?.id || null, labelName: "", labelDescription: "" }); labelDialogVisible.value = true; }
async function submitSort() { if (!sortForm.sortName.trim()) return ElMessage.warning("请输入分类名称"); try { await saveSort({ ...sortForm }); sortDialogVisible.value = false; await loadCategories(); ElMessage.success("分类已保存"); } catch (error) { ElMessage.error(error.message); } }
async function submitLabel() { if (!labelForm.sortId || !labelForm.labelName.trim()) return ElMessage.warning("请选择分类并填写标签名称"); try { await saveLabel({ ...labelForm }); labelDialogVisible.value = false; await loadCategories(); ElMessage.success("标签已保存"); } catch (error) { ElMessage.error(error.message); } }
async function onDeleteSort(row) { try { await ElMessageBox.confirm(`确认删除分类“${row.sortName}”吗？`, "删除分类", { type: "warning" }); await removeSort(row.id); await loadCategories(); ElMessage.success("分类已删除"); } catch (error) { if (error !== "cancel") ElMessage.error(error.message); } }
async function onDeleteLabel(row) { try { await ElMessageBox.confirm(`确认删除标签“${row.labelName}”吗？`, "删除标签", { type: "warning" }); await removeLabel(row.id); await loadCategories(); ElMessage.success("标签已删除"); } catch (error) { if (error !== "cancel") ElMessage.error(error.message); } }
async function onToggleUserStatus(row, value) { try { await changeUserStatus(row.id, value); row.userStatus = value; ElMessage.success("用户状态已更新"); } catch (error) { ElMessage.error(error.message); await reloadUsers(); } }
async function onChangeUserType(row, value) { try { await changeUserType(row.id, value); row.userType = value; ElMessage.success("用户角色已更新"); } catch (error) { ElMessage.error(error.message); await reloadUsers(); } }
async function onChangeUserLevel(row, value) { try { await changeUserLevel(row.id, value); row.userLevel = value; ElMessage.success("用户等级已更新"); } catch (error) { ElMessage.error(error.message); await reloadUsers(); } }
function openUserDialog(row) { Object.assign(userForm, { userId: row.id, username: row.username || "", email: row.email || "", phoneNumber: row.phoneNumber || "" }); userDialogVisible.value = true; }
async function submitUserProfile() { if (!userForm.username.trim()) return ElMessage.warning("请输入用户名"); savingUser.value = true; try { await updateUserProfile({ ...userForm }); userDialogVisible.value = false; await reloadUsers(); ElMessage.success("用户资料已更新"); } catch (error) { ElMessage.error(error.message); } finally { savingUser.value = false; } }
onMounted(async () => { if (token.value) { try { await bootstrap(); } catch (error) { if (!getAdminToken()) token.value = ""; ElMessage.error(error.message || "后台数据加载失败"); } } });
</script>

<style scoped>
:global(*) { box-sizing: border-box; }
:global(body) { margin: 0; color: #25312d; font-family: "Microsoft YaHei", "PingFang SC", sans-serif; background: #f3f1ea; }
.login-shell { min-height: 100vh; display: grid; grid-template-columns: 1.1fr .9fr; align-items: center; gap: 8vw; padding: 8vw; background: radial-gradient(circle at 18% 20%, #f8d99c 0, transparent 28%), linear-gradient(135deg, #e7efe8, #f7f2e8 52%, #ecd8bc); }
.login-intro h1 { margin: 12px 0 22px; font-family: Georgia, "Microsoft YaHei", serif; font-size: clamp(44px, 6vw, 78px); line-height: 1.08; color: #163d35; }
.eyebrow { margin: 0; color: #b26736; font-size: 12px; font-weight: 800; letter-spacing: .22em; }
.intro-copy { max-width: 520px; color: #5d6c66; font-size: 18px; line-height: 1.8; }
.intro-pills { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 28px; }.intro-pills span { padding: 8px 13px; border: 1px solid rgba(22,61,53,.2); border-radius: 99px; color: #39554c; font-size: 12px; }
.brand-mark { width: 62px; height: 62px; display: grid; place-items: center; border-radius: 19px 19px 19px 5px; color: white; background: #c56f3a; box-shadow: 0 14px 30px rgba(123,67,32,.22); font: 700 32px Georgia, serif; }.brand-mark.small { width: 42px; height: 42px; border-radius: 13px 13px 13px 4px; font-size: 23px; box-shadow: none; }
.login-card { width: min(440px, 100%); padding: 22px; border: 1px solid rgba(255,255,255,.7); border-radius: 28px; background: rgba(255,255,255,.78); backdrop-filter: blur(18px); box-shadow: 0 30px 70px rgba(44,57,49,.12); }.login-card h2 { margin: 10px 0 4px; font-size: 34px; }.muted { margin: 0 0 28px; color: #89918d; }.full-width { width: 100%; }
.admin-layout { min-height: 100vh; display: grid; grid-template-columns: 244px 1fr; }.sidebar { position: sticky; top: 0; height: 100vh; display: flex; flex-direction: column; padding: 24px 18px; color: #e9f2ed; background: #153d35; }.side-brand { display: flex; align-items: center; gap: 12px; padding: 3px 8px 30px; }.side-brand strong,.side-brand span { display: block; }.side-brand strong { font: 700 21px Georgia, serif; }.side-brand span { margin-top: 3px; color: #9eb8af; font-size: 11px; letter-spacing: .08em; }
.side-nav { display: grid; gap: 7px; }.side-nav button { display: flex; align-items: center; gap: 12px; width: 100%; padding: 12px; border: 0; border-radius: 12px; color: #b9cdc6; background: transparent; cursor: pointer; font: inherit; text-align: left; transition: .2s ease; }.side-nav button:hover,.side-nav button.active { color: #fff; background: rgba(255,255,255,.1); transform: translateX(2px); }.nav-icon { width: 29px; height: 29px; display: grid; place-items: center; border-radius: 9px; background: rgba(255,255,255,.09); font-size: 13px; }.side-nav button.active .nav-icon { color: #153d35; background: #efb66f; }
.side-footer { margin-top: auto; padding: 16px 10px 2px; border-top: 1px solid rgba(255,255,255,.1); }.side-footer span,.side-footer strong { display: block; }.side-footer span { color: #87a59b; font-size: 11px; }.side-footer strong { margin-top: 5px; font-size: 12px; }.logout-btn { width: 100%; margin-top: 16px; color: #fff; background: transparent; border-color: rgba(255,255,255,.26); }
.content { min-width: 0; padding: 30px clamp(22px, 4vw, 56px) 60px; }.topbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 28px; }.topbar h1 { margin: 6px 0 0; font: 700 34px Georgia, "Microsoft YaHei", serif; color: #183d35; }.status-chip { padding: 9px 13px; border: 1px solid #d8ddd5; border-radius: 99px; color: #67736d; background: rgba(255,255,255,.55); font-size: 12px; }.status-chip i { display: inline-block; width: 7px; height: 7px; margin-right: 7px; border-radius: 50%; background: #47a575; box-shadow: 0 0 0 4px rgba(71,165,117,.13); }
.panel-stack { display: grid; gap: 18px; }.metric-grid { display: grid; grid-template-columns: repeat(3, minmax(0,1fr)); gap: 16px; }.metric-card { min-height: 136px; padding: 22px; border: 1px solid #e1ded3; border-radius: 20px; background: rgba(255,255,255,.68); }.metric-card.accent { color: white; border-color: #c86d39; background: linear-gradient(135deg,#c86d39,#dc955a); }.metric-card span,.metric-card small { display: block; }.metric-card span { font-size: 13px; }.metric-card strong { display: block; margin: 12px 0 7px; font: 700 35px Georgia, serif; }.metric-card small { opacity: .7; }
.data-card { border: 1px solid #e1ded3; border-radius: 18px; background: rgba(255,255,255,.78); }.toolbar { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 18px; }.toolbar .search-input { width: min(320px,100%); }.title-cell { display: grid; gap: 5px; }.title-cell strong { color: #243b34; }.title-cell span { color: #909893; font-size: 12px; }.label-text { margin-left: 8px; color: #718078; font-size: 12px; }.comment-cell { line-height: 1.65; }.reply-prefix { margin-right: 7px; color: #c56f3a; }.pagination-row { display: flex; justify-content: flex-end; margin-top: 20px; }.category-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }.card-heading { display: flex; justify-content: space-between; align-items: center; }.card-heading strong,.card-heading span { display: block; }.card-heading span { margin-top: 4px; color: #919995; font-size: 12px; }
.article-form { padding: 0 4px 28px; }.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }.switch-row { display: flex; gap: 30px; padding: 14px 0 22px; }.switch-row span { display: flex; align-items: center; gap: 10px; }.drawer-actions { position: sticky; bottom: 0; display: flex; justify-content: flex-end; padding: 16px 0; background: white; }
:deep(.el-button--primary) { --el-button-bg-color: #c56f3a; --el-button-border-color: #c56f3a; --el-button-hover-bg-color: #ae5e30; --el-button-hover-border-color: #ae5e30; }.article-form :deep(textarea) { font-family: Consolas, "Microsoft YaHei", monospace; line-height: 1.7; }
@media (max-width: 900px) { .admin-layout { grid-template-columns: 76px 1fr; }.sidebar { padding: 18px 10px; }.side-brand>div:last-child,.side-nav button span:last-child,.side-footer span,.side-footer strong { display: none; }.side-brand { padding: 0 7px 25px; }.side-nav button { justify-content: center; padding: 9px; }.side-footer { padding: 12px 0; }.logout-btn { padding: 8px 4px; font-size: 0; }.logout-btn::after { content: "退出"; font-size: 12px; }.category-grid { grid-template-columns: 1fr; } }
@media (max-width: 680px) { .login-shell { grid-template-columns: 1fr; padding: 28px 18px; }.login-intro { display: none; }.content { padding: 22px 14px 40px; }.topbar { align-items: flex-end; }.status-chip { display: none; }.metric-grid { grid-template-columns: 1fr; }.metric-card { min-height: 108px; }.form-grid { grid-template-columns: 1fr; }.toolbar>* { width: 100% !important; } }
</style>
