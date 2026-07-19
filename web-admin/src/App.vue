<template>
  <div v-if="!token" class="login-shell">
    <section class="login-intro">
      <div class="brand-mark">P</div>
      <p class="eyebrow">POETIZE COMPANION</p>
      <h1>让社区内容管理更稳、更清晰</h1>
      <p class="intro-copy">
        统一管理文章、评论、分类、用户和照片墙。公开站点只负责浏览、评论和点赞，照片上传统一收口到管理后台。
      </p>
      <div class="intro-pills">
        <span>MySQL 8.0</span>
        <span>Spring Boot</span>
        <span>Vue 3</span>
      </div>
    </section>

    <el-card class="login-card" shadow="never">
      <p class="eyebrow">ADMIN CONSOLE</p>
      <h2>后台登录</h2>
      <p class="muted">使用管理员或站长账号进入控制台</p>
      <el-form :model="loginForm" label-position="top" @keyup.enter="handleLogin">
        <el-form-item label="账号">
          <el-input
            v-model="loginForm.account"
            size="large"
            placeholder="用户名 / 邮箱 / 手机号"
          />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="loginForm.password"
            size="large"
            type="password"
            show-password
            placeholder="请输入密码"
          />
        </el-form-item>
        <el-button
          type="primary"
          size="large"
          class="full-width"
          :loading="loggingIn"
          @click="handleLogin"
        >
          进入管理后台
        </el-button>
      </el-form>
    </el-card>
  </div>

  <div v-else class="admin-layout">
    <aside class="sidebar">
      <div class="side-brand">
        <div class="brand-mark small">P</div>
        <div>
          <strong>Poetize</strong>
          <span>Companion Admin</span>
        </div>
      </div>

      <nav class="side-nav">
        <button
          v-for="item in navItems"
          :key="item.name"
          :class="{ active: activeTab === item.name }"
          @click="activeTab = item.name"
        >
          <span class="nav-icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </button>
      </nav>

      <div class="side-footer">
        <span>当前环境</span>
        <strong>本地开发 · MySQL 8.0</strong>
        <el-button plain class="logout-btn" @click="handleLogout">退出登录</el-button>
      </div>
    </aside>

    <main class="content">
      <header class="topbar">
        <div>
          <p class="eyebrow">CONTENT OPERATIONS</p>
          <h1>{{ currentTitle }}</h1>
        </div>
        <div class="status-chip"><i></i>服务运行中</div>
      </header>

      <section v-show="activeTab === 'articles'" class="panel-stack">
        <div class="metric-grid">
          <article class="metric-card">
            <span>文章总数</span>
            <strong>{{ state.articleTotal }}</strong>
            <small>当前数据库内文章</small>
          </article>
          <article class="metric-card accent">
            <span>推荐文章</span>
            <strong>{{ recommendedCount }}</strong>
            <small>本页结果中的推荐内容</small>
          </article>
          <article class="metric-card">
            <span>分类 / 标签</span>
            <strong>{{ state.sorts.length }} / {{ state.labels.length }}</strong>
            <small>内容组织结构</small>
          </article>
        </div>

        <el-card class="data-card" shadow="never">
          <div class="toolbar">
            <el-input
              v-model="articleQuery.search"
              clearable
              placeholder="搜索文章标题"
              class="search-input"
              @keyup.enter="reloadArticles"
            />
            <el-select v-model="articleQuery.sortId" clearable placeholder="全部分类" @change="onArticleSortChange">
              <el-option v-for="sort in state.sorts" :key="sort.id" :label="sort.sortName" :value="sort.id" />
            </el-select>
            <el-select v-model="articleQuery.labelId" clearable placeholder="全部标签">
              <el-option
                v-for="label in articleFilterLabels"
                :key="label.id"
                :label="label.labelName"
                :value="label.id"
              />
            </el-select>
            <el-select v-model="articleQuery.recommendStatus" clearable placeholder="推荐状态">
              <el-option label="已推荐" :value="true" />
              <el-option label="未推荐" :value="false" />
            </el-select>
            <el-button type="primary" @click="reloadArticles">查询</el-button>
            <el-button @click="resetArticleQuery">重置</el-button>
          </div>

          <el-table :data="state.articles" v-loading="state.loadingArticles" row-key="id">
            <el-table-column prop="id" label="ID" width="76" />
            <el-table-column label="文章" min-width="280">
              <template #default="{ row }">
                <div class="title-cell">
                  <strong>{{ row.articleTitle }}</strong>
                  <span>{{ row.username || "未知作者" }} · {{ formatTime(row.createTime) }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="分类 / 标签" width="190">
              <template #default="{ row }">
                <el-tag effect="plain">{{ row.sortName || "未分类" }}</el-tag>
                <span class="label-text">{{ row.labelName || "无标签" }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="viewCount" label="浏览" width="82" />
            <el-table-column prop="commentCount" label="评论" width="82" />
            <el-table-column label="评论开放" width="110">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.commentStatus"
                  @change="value => onArticleStatus(row, { commentStatus: value })"
                />
              </template>
            </el-table-column>
            <el-table-column label="推荐" width="88">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.recommendStatus"
                  @change="value => onArticleStatus(row, { recommendStatus: value })"
                />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openArticleEditor(row.id)">编辑</el-button>
                <el-button link type="danger" @click="onDeleteArticle(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-row">
            <el-pagination
              v-model:current-page="articleQuery.page"
              v-model:page-size="articleQuery.size"
              layout="total, sizes, prev, pager, next"
              :total="state.articleTotal"
              @change="reloadArticles"
            />
          </div>
        </el-card>
      </section>

      <section v-show="activeTab === 'comments'" class="panel-stack">
        <el-card class="data-card" shadow="never">
          <div class="toolbar">
            <el-input
              v-model="commentQuery.source"
              clearable
              placeholder="按文章 ID 筛选"
              class="search-input"
            />
            <el-button type="primary" @click="reloadComments">查询</el-button>
            <el-button @click="resetCommentQuery">重置</el-button>
          </div>

          <el-table :data="state.comments" v-loading="state.loadingComments" row-key="id">
            <el-table-column prop="id" label="ID" width="76" />
            <el-table-column prop="sourceTitle" label="所属文章" min-width="220" show-overflow-tooltip />
            <el-table-column label="评论人" width="130">
              <template #default="{ row }">
                <strong>{{ row.username || "未知用户" }}</strong>
              </template>
            </el-table-column>
            <el-table-column label="评论内容" min-width="320">
              <template #default="{ row }">
                <div class="comment-cell">
                  <span v-if="row.parentUsername" class="reply-prefix">回复 @{{ row.parentUsername }}</span>
                  {{ row.commentContent }}
                </div>
              </template>
            </el-table-column>
            <el-table-column label="发布时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button link type="danger" @click="onDeleteComment(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-row">
            <el-pagination
              v-model:current-page="commentQuery.page"
              v-model:page-size="commentQuery.size"
              layout="total, sizes, prev, pager, next"
              :total="state.commentTotal"
              @change="reloadComments"
            />
          </div>
        </el-card>
      </section>

      <section v-show="activeTab === 'categories'" class="category-grid">
        <el-card class="data-card" shadow="never">
          <template #header>
            <div class="card-heading">
              <div>
                <strong>文章分类</strong>
                <span>控制内容的一层归属</span>
              </div>
              <el-button type="primary" plain @click="openSortDialog()">新增分类</el-button>
            </div>
          </template>

          <el-table :data="state.sorts" v-loading="state.loadingCategories">
            <el-table-column label="名称" min-width="150">
              <template #default="{ row }">
                <div class="title-cell">
                  <strong>{{ row.sortName }}</strong>
                  <span>{{ row.sortDescription || "暂无描述" }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="countOfSort" label="文章" width="70" />
            <el-table-column prop="priority" label="排序" width="70" />
            <el-table-column label="操作" width="130">
              <template #default="{ row }">
                <el-button link @click="openSortDialog(row)">编辑</el-button>
                <el-button link type="danger" @click="onDeleteSort(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card class="data-card" shadow="never">
          <template #header>
            <div class="card-heading">
              <div>
                <strong>文章标签</strong>
                <span>每个标签都归属到一个分类</span>
              </div>
              <el-button type="primary" plain @click="openLabelDialog()">新增标签</el-button>
            </div>
          </template>

          <el-table :data="state.labels" v-loading="state.loadingCategories">
            <el-table-column label="标签" min-width="150">
              <template #default="{ row }">
                <div class="title-cell">
                  <strong>{{ row.labelName }}</strong>
                  <span>{{ row.labelDescription || "暂无描述" }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="所属分类" width="120">
              <template #default="{ row }">{{ sortName(row.sortId) }}</template>
            </el-table-column>
            <el-table-column prop="countOfLabel" label="文章" width="70" />
            <el-table-column label="操作" width="130">
              <template #default="{ row }">
                <el-button link @click="openLabelDialog(row)">编辑</el-button>
                <el-button link type="danger" @click="onDeleteLabel(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </section>

      <section v-show="activeTab === 'photos'" class="panel-stack">
        <el-card class="data-card" shadow="never">
          <template #header>
            <div class="card-heading">
              <div>
                <strong>照片墙管理</strong>
                <span>前台只可浏览、评论、点赞；上传操作仅在后台执行</span>
              </div>
            </div>
          </template>

          <div class="photo-upload-panel">
            <el-upload
              class="upload-box"
              drag
              action="#"
              :auto-upload="false"
              :show-file-list="true"
              :limit="1"
              :on-change="onPhotoFileChange"
              :on-remove="onPhotoFileRemove"
            >
              <div class="upload-dropzone">
                <strong>点击或拖拽图片到这里</strong>
                <span>支持单张上传，实际入库走后台接口</span>
              </div>
            </el-upload>
            <el-input
              v-model="photoUpload.description"
              type="textarea"
              :rows="3"
              maxlength="200"
              show-word-limit
              placeholder="输入这张照片的说明文案"
            />
            <div class="upload-actions">
              <el-button @click="resetPhotoUpload">清空</el-button>
              <el-button type="primary" :loading="uploadingPhoto" @click="submitPhotoUpload">
                上传到照片墙
              </el-button>
            </div>
          </div>

          <div class="toolbar">
            <el-input
              v-model="photoQuery.search"
              clearable
              placeholder="搜索照片描述或上传者"
              class="search-input"
              @keyup.enter="reloadPhotos"
            />
            <el-select v-model="photoQuery.auditStatus" clearable placeholder="审核状态">
              <el-option label="待审核" value="PENDING" />
              <el-option label="已通过" value="APPROVED" />
              <el-option label="已拒绝" value="REJECTED" />
            </el-select>
            <el-button type="primary" @click="reloadPhotos">查询</el-button>
            <el-button @click="resetPhotoQuery">重置</el-button>
          </div>

          <el-table :data="state.photos" v-loading="state.loadingPhotos" row-key="id">
            <el-table-column prop="id" label="ID" width="76" />
            <el-table-column label="照片" min-width="260">
              <template #default="{ row }">
                <div class="photo-preview">
                  <img :src="row.photoUrl" :alt="row.photoName || 'photo'" />
                  <div class="photo-preview-copy">
                    <strong>{{ row.photoName || "未命名照片" }}</strong>
                    <span>{{ row.photoDescription || "暂无描述" }}</span>
                    <span>{{ row.username || "未知用户" }} · {{ formatTime(row.createTime) }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="审核状态" width="140">
              <template #default="{ row }">
                <el-tag :type="photoAuditTag(row.auditStatus)">{{ photoAuditText(row.auditStatus) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="前台可见" width="110">
              <template #default="{ row }">
                <el-tag :type="row.visibleStatus ? 'success' : 'info'">
                  {{ row.visibleStatus ? "显示中" : "已隐藏" }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="审核操作" width="220">
              <template #default="{ row }">
                <div class="photo-audit-actions">
                  <el-button size="small" @click="onPhotoAudit(row, 'PENDING', false)">待审核</el-button>
                  <el-button size="small" type="success" @click="onPhotoAudit(row, 'APPROVED', true)">通过</el-button>
                  <el-button size="small" type="danger" @click="onPhotoAudit(row, 'REJECTED', false)">拒绝</el-button>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button link type="danger" @click="onDeletePhoto(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-row">
            <el-pagination
              v-model:current-page="photoQuery.page"
              v-model:page-size="photoQuery.size"
              layout="total, sizes, prev, pager, next"
              :total="state.photoTotal"
              @change="reloadPhotos"
            />
          </div>
        </el-card>
      </section>

      <MusicManagement v-show="activeTab === 'music'" />
      <PetConfigManagement v-show="activeTab === 'pets'" />
      <GameManagement v-show="activeTab === 'games'" />
      <ShopManagement v-show="activeTab === 'shop'" />
      <VerificationDeliveryManagement v-show="activeTab === 'verification'" />
      <OAuthProviderManagement v-show="activeTab === 'oauth'" />

      <section v-show="activeTab === 'users'" class="panel-stack">
        <el-card class="data-card" shadow="never">
          <div class="toolbar">
            <el-input
              v-model="userQuery.search"
              clearable
              placeholder="搜索用户名、邮箱或手机号"
              class="search-input"
              @keyup.enter="reloadUsers"
            />
            <el-button type="primary" @click="reloadUsers">查询</el-button>
            <el-button @click="resetUserQuery">重置</el-button>
          </div>

          <el-table :data="state.users" v-loading="state.loadingUsers" row-key="id">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="username" label="用户名" min-width="150" />
            <el-table-column prop="email" label="邮箱" min-width="220" />
            <el-table-column prop="phoneNumber" label="手机号" width="150" />
            <el-table-column label="角色" width="120">
              <template #default="{ row }">
                <el-select :model-value="row.userType" @change="value => onUserTypeChange(row, value)">
                  <el-option label="普通用户" :value="0" />
                  <el-option label="管理员" :value="1" />
                  <el-option label="站长" :value="2" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="等级" width="110">
              <template #default="{ row }">
                <el-select :model-value="row.userLevel" @change="value => onUserLevelChange(row, value)">
                  <el-option v-for="level in levelOptions" :key="level" :label="`Lv.${level}`" :value="level" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="启用" width="90">
              <template #default="{ row }">
                <el-switch :model-value="row.userStatus" @change="value => onUserStatusChange(row, value)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="250" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openUserDialog(row)">编辑资料</el-button>
                <el-button link type="warning" @click="onUpdateUserPassword(row)">修改密码</el-button>
                <el-button link type="danger" @click="onResetUserPassword(row)">重置密码</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-row">
            <el-pagination
              v-model:current-page="userQuery.page"
              v-model:page-size="userQuery.size"
              layout="total, sizes, prev, pager, next"
              :total="state.userTotal"
              @change="reloadUsers"
            />
          </div>
        </el-card>
      </section>
    </main>
  </div>

  <el-dialog v-model="userDialog.visible" title="编辑用户资料" width="520px">
    <el-form :model="userDialog.form" label-position="top">
      <el-form-item label="用户名">
        <el-input v-model="userDialog.form.username" />
      </el-form-item>
      <el-form-item label="邮箱">
        <el-input v-model="userDialog.form.email" />
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="userDialog.form.phoneNumber" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="userDialog.visible = false">取消</el-button>
      <el-button type="primary" :loading="userDialog.saving" @click="submitUserDialog">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="sortDialog.visible" :title="sortDialog.form.id ? '编辑分类' : '新增分类'" width="520px">
    <el-form :model="sortDialog.form" label-position="top">
      <el-form-item label="分类名称">
        <el-input v-model="sortDialog.form.sortName" />
      </el-form-item>
      <el-form-item label="分类描述">
        <el-input v-model="sortDialog.form.sortDescription" type="textarea" :rows="3" />
      </el-form-item>
      <el-form-item label="分类类型">
        <el-select v-model="sortDialog.form.sortType">
          <el-option label="普通分类" :value="0" />
          <el-option label="导航分类" :value="1" />
        </el-select>
      </el-form-item>
      <el-form-item label="排序值">
        <el-input-number v-model="sortDialog.form.priority" :min="0" :max="999" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="sortDialog.visible = false">取消</el-button>
      <el-button type="primary" :loading="sortDialog.saving" @click="submitSortDialog">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="labelDialog.visible" :title="labelDialog.form.id ? '编辑标签' : '新增标签'" width="520px">
    <el-form :model="labelDialog.form" label-position="top">
      <el-form-item label="所属分类">
        <el-select v-model="labelDialog.form.sortId">
          <el-option v-for="sort in state.sorts" :key="sort.id" :label="sort.sortName" :value="sort.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="标签名称">
        <el-input v-model="labelDialog.form.labelName" />
      </el-form-item>
      <el-form-item label="标签描述">
        <el-input v-model="labelDialog.form.labelDescription" type="textarea" :rows="3" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="labelDialog.visible = false">取消</el-button>
      <el-button type="primary" :loading="labelDialog.saving" @click="submitLabelDialog">保存</el-button>
    </template>
  </el-dialog>

  <el-drawer v-model="articleDrawer.visible" title="编辑文章" size="70%">
    <el-form class="article-form" :model="articleDrawer.form" label-position="top">
      <div class="form-grid">
        <el-form-item label="文章标题">
          <el-input v-model="articleDrawer.form.articleTitle" />
        </el-form-item>
        <el-form-item label="文章封面">
          <el-input v-model="articleDrawer.form.articleCover" placeholder="可填写封面 URL" />
        </el-form-item>
      </div>

      <div class="form-grid">
        <el-form-item label="分类">
          <el-select v-model="articleDrawer.form.sortId" @change="onEditorSortChange">
            <el-option v-for="sort in state.sorts" :key="sort.id" :label="sort.sortName" :value="sort.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="articleDrawer.form.labelId">
            <el-option
              v-for="label in editorLabels"
              :key="label.id"
              :label="label.labelName"
              :value="label.id"
            />
          </el-select>
        </el-form-item>
      </div>

      <div class="form-grid">
        <el-form-item label="可见性">
          <el-select v-model="articleDrawer.form.viewType">
            <el-option label="公开" value="PUBLIC" />
            <el-option label="密码可见" value="PASSWORD" />
            <el-option label="等级可见" value="USER_LEVEL" />
          </el-select>
        </el-form-item>
        <el-form-item label="可见值">
          <el-input
            v-model="articleDrawer.form.viewValue"
            placeholder="公开文章可留空；密码或等级文章请填写值"
          />
        </el-form-item>
      </div>

      <div class="form-grid">
        <el-form-item label="视频地址">
          <el-input v-model="articleDrawer.form.videoUrl" />
        </el-form-item>
        <el-form-item label="提示文案">
          <el-input v-model="articleDrawer.form.tips" />
        </el-form-item>
      </div>

      <div class="switch-row">
        <span>
          <label>允许评论</label>
          <el-switch v-model="articleDrawer.form.commentStatus" />
        </span>
        <span>
          <label>推荐文章</label>
          <el-switch v-model="articleDrawer.form.recommendStatus" />
        </span>
      </div>

      <el-form-item label="Markdown 正文">
        <el-input
          v-model="articleDrawer.form.articleContent"
          type="textarea"
          :rows="20"
          placeholder="请输入 Markdown 内容"
        />
      </el-form-item>
    </el-form>

    <div class="drawer-actions">
      <el-button @click="articleDrawer.visible = false">取消</el-button>
      <el-button type="primary" :loading="articleDrawer.saving" @click="submitArticleEditor">保存文章</el-button>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  adminLogin,
  deleteArticle,
  fetchArticleDetail,
  updateArticle,
  resetUserPassword,
  updateUserPassword,
  updateUserProfile,
  uploadPhotoWall
} from "./api/admin";
import { getAdminToken, setAdminToken } from "./api/http";
import { useAdminData } from "./composables/useAdminData";
import MusicManagement from "./components/MusicManagement.vue";
import PetConfigManagement from "./components/PetConfigManagement.vue";
import GameManagement from "./components/GameManagement.vue";
import ShopManagement from "./components/ShopManagement.vue";
import VerificationDeliveryManagement from "./components/VerificationDeliveryManagement.vue";
import OAuthProviderManagement from "./components/OAuthProviderManagement.vue";

const token = ref(getAdminToken());
const loggingIn = ref(false);
const uploadingPhoto = ref(false);
const activeTab = ref("articles");

const navItems = [
  { name: "articles", label: "文章管理", icon: "文" },
  { name: "comments", label: "评论管理", icon: "评" },
  { name: "categories", label: "分类与标签", icon: "签" },
  { name: "photos", label: "照片墙管理", icon: "图" },
  { name: "music", label: "音乐资源", icon: "乐" },
  { name: "pets", label: "宠物配置", icon: "宠" },
  { name: "games", label: "小游戏管理", icon: "游" },
  { name: "shop", label: "发卡商城", icon: "卡" },
  { name: "verification", label: "验证码服务", icon: "验" },
  { name: "oauth", label: "第三方登录", icon: "联" },
  { name: "users", label: "用户管理", icon: "人" }
];

const loginForm = reactive({
  account: "",
  password: ""
});

const articleQuery = reactive({
  page: 1,
  size: 10,
  search: "",
  sortId: undefined,
  labelId: undefined,
  recommendStatus: undefined
});

const commentQuery = reactive({
  page: 1,
  size: 10,
  source: ""
});

const photoQuery = reactive({
  page: 1,
  size: 10,
  search: "",
  auditStatus: undefined
});

const userQuery = reactive({
  page: 1,
  size: 10,
  search: ""
});

const photoUpload = reactive({
  file: null,
  description: ""
});

const userDialog = reactive({
  visible: false,
  saving: false,
  form: {
    userId: null,
    username: "",
    email: "",
    phoneNumber: ""
  }
});

const sortDialog = reactive({
  visible: false,
  saving: false,
  form: {
    id: null,
    sortName: "",
    sortDescription: "",
    sortType: 0,
    priority: 0
  }
});

const labelDialog = reactive({
  visible: false,
  saving: false,
  form: {
    id: null,
    sortId: undefined,
    labelName: "",
    labelDescription: ""
  }
});

const articleDrawer = reactive({
  visible: false,
  saving: false,
  form: {
    id: null,
    articleTitle: "",
    articleContent: "",
    articleCover: "",
    videoUrl: "",
    tips: "",
    viewType: "PUBLIC",
    viewValue: "",
    commentStatus: true,
    recommendStatus: false,
    sortId: undefined,
    labelId: undefined
  }
});

const levelOptions = Array.from({ length: 10 }, (_, index) => index + 1);

const {
  state,
  loadUsers,
  loadArticles,
  loadComments,
  loadPhotos,
  loadCategories,
  changeUserStatus,
  changeUserType,
  changeUserLevel,
  changeArticleStatus,
  changePhotoAudit,
  removePhoto,
  removeComment,
  saveSort,
  removeSort,
  saveLabel,
  removeLabel
} = useAdminData();

const currentTitle = computed(() => navItems.find(item => item.name === activeTab.value)?.label || "管理后台");
const recommendedCount = computed(() => state.articles.filter(item => item.recommendStatus).length);
const articleFilterLabels = computed(() => {
  if (!articleQuery.sortId) {
    return state.labels;
  }
  return state.labels.filter(label => label.sortId === articleQuery.sortId);
});
const editorLabels = computed(() => {
  if (!articleDrawer.form.sortId) {
    return [];
  }
  return state.labels.filter(label => label.sortId === articleDrawer.form.sortId);
});

watch(activeTab, async (tab) => {
  if (!token.value) {
    return;
  }
  await loadTabData(tab);
});

onMounted(async () => {
  if (!token.value) {
    return;
  }
  await bootstrapAfterLogin();
});

async function bootstrapAfterLogin() {
  await loadCategories();
  await loadTabData(activeTab.value);
}

async function loadTabData(tab) {
  if (tab === "articles") {
    await Promise.all([loadCategories(), reloadArticles()]);
    return;
  }
  if (tab === "comments") {
    await reloadComments();
    return;
  }
  if (tab === "categories") {
    await loadCategories();
    return;
  }
  if (tab === "photos") {
    await reloadPhotos();
    return;
  }
  if (tab === "users") {
    await reloadUsers();
  }
}

async function handleLogin() {
  if (!loginForm.account || !loginForm.password) {
    ElMessage.warning("请输入账号和密码");
    return;
  }
  loggingIn.value = true;
  try {
    const data = await adminLogin(loginForm);
    setAdminToken(data.accessToken);
    token.value = data.accessToken;
    loginForm.password = "";
    await bootstrapAfterLogin();
    ElMessage.success("登录成功");
  } catch (error) {
    ElMessage.error(error.message || "登录失败");
  } finally {
    loggingIn.value = false;
  }
}

function handleLogout() {
  setAdminToken("");
  token.value = "";
  activeTab.value = "articles";
  ElMessage.success("已退出登录");
}

async function reloadArticles() {
  await loadArticles({
    page: articleQuery.page,
    size: articleQuery.size,
    search: articleQuery.search || undefined,
    sortId: articleQuery.sortId,
    labelId: articleQuery.labelId,
    recommendStatus: articleQuery.recommendStatus
  });
}

function resetArticleQuery() {
  articleQuery.page = 1;
  articleQuery.size = 10;
  articleQuery.search = "";
  articleQuery.sortId = undefined;
  articleQuery.labelId = undefined;
  articleQuery.recommendStatus = undefined;
  reloadArticles();
}

function onArticleSortChange() {
  articleQuery.labelId = undefined;
}

async function onArticleStatus(row, payload) {
  try {
    await changeArticleStatus(row.id, payload);
    ElMessage.success("文章状态已更新");
    await reloadArticles();
  } catch (error) {
    ElMessage.error(error.message || "更新失败");
  }
}

async function openArticleEditor(articleId) {
  try {
    const detail = await fetchArticleDetail(articleId);
    articleDrawer.form = {
      id: detail.id,
      articleTitle: detail.articleTitle || "",
      articleContent: detail.articleContent || "",
      articleCover: detail.articleCover || "",
      videoUrl: detail.videoUrl || "",
      tips: detail.tips || "",
      viewType: detail.viewType || "PUBLIC",
      viewValue: "",
      commentStatus: Boolean(detail.commentStatus),
      recommendStatus: Boolean(detail.recommendStatus),
      sortId: detail.sortId,
      labelId: detail.labelId
    };
    articleDrawer.visible = true;
  } catch (error) {
    ElMessage.error(error.message || "加载文章失败");
  }
}

function onEditorSortChange() {
  articleDrawer.form.labelId = undefined;
}

async function submitArticleEditor() {
  if (!articleDrawer.form.id) {
    return;
  }
  articleDrawer.saving = true;
  try {
    await updateArticle(articleDrawer.form.id, { ...articleDrawer.form });
    articleDrawer.visible = false;
    ElMessage.success("文章已保存");
    await reloadArticles();
  } catch (error) {
    ElMessage.error(error.message || "保存失败");
  } finally {
    articleDrawer.saving = false;
  }
}

async function onDeleteArticle(row) {
  try {
    await ElMessageBox.confirm(`确定删除文章《${row.articleTitle}》吗？`, "删除文章", {
      type: "warning"
    });
    await deleteArticle(row.id);
    ElMessage.success("文章已删除");
    await reloadArticles();
  } catch (error) {
    if (error !== "cancel" && error !== "close") {
      ElMessage.error(error.message || "删除失败");
    }
  }
}

async function reloadComments() {
  await loadComments({
    page: commentQuery.page,
    size: commentQuery.size,
    source: commentQuery.source ? Number(commentQuery.source) : undefined,
    commentType: "ARTICLE"
  });
}

function resetCommentQuery() {
  commentQuery.page = 1;
  commentQuery.size = 10;
  commentQuery.source = "";
  reloadComments();
}

async function onDeleteComment(row) {
  try {
    await ElMessageBox.confirm("确定删除这条评论吗？", "删除评论", {
      type: "warning"
    });
    await removeComment(row.id);
    ElMessage.success("评论已删除");
    await reloadComments();
  } catch (error) {
    if (error !== "cancel" && error !== "close") {
      ElMessage.error(error.message || "删除失败");
    }
  }
}

function openSortDialog(sort) {
  sortDialog.form = {
    id: sort?.id || null,
    sortName: sort?.sortName || "",
    sortDescription: sort?.sortDescription || "",
    sortType: sort?.sortType ?? 0,
    priority: sort?.priority ?? 0
  };
  sortDialog.visible = true;
}

async function submitSortDialog() {
  sortDialog.saving = true;
  try {
    await saveSort({ ...sortDialog.form });
    sortDialog.visible = false;
    ElMessage.success("分类已保存");
    await loadCategories();
  } catch (error) {
    ElMessage.error(error.message || "保存失败");
  } finally {
    sortDialog.saving = false;
  }
}

async function onDeleteSort(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.sortName}」吗？`, "删除分类", {
      type: "warning"
    });
    await removeSort(row.id);
    ElMessage.success("分类已删除");
    await loadCategories();
  } catch (error) {
    if (error !== "cancel" && error !== "close") {
      ElMessage.error(error.message || "删除失败");
    }
  }
}

function openLabelDialog(label) {
  labelDialog.form = {
    id: label?.id || null,
    sortId: label?.sortId,
    labelName: label?.labelName || "",
    labelDescription: label?.labelDescription || ""
  };
  labelDialog.visible = true;
}

async function submitLabelDialog() {
  labelDialog.saving = true;
  try {
    await saveLabel({ ...labelDialog.form });
    labelDialog.visible = false;
    ElMessage.success("标签已保存");
    await loadCategories();
  } catch (error) {
    ElMessage.error(error.message || "保存失败");
  } finally {
    labelDialog.saving = false;
  }
}

async function onDeleteLabel(row) {
  try {
    await ElMessageBox.confirm(`确定删除标签「${row.labelName}」吗？`, "删除标签", {
      type: "warning"
    });
    await removeLabel(row.id);
    ElMessage.success("标签已删除");
    await loadCategories();
  } catch (error) {
    if (error !== "cancel" && error !== "close") {
      ElMessage.error(error.message || "删除失败");
    }
  }
}

async function reloadPhotos() {
  await loadPhotos({
    page: photoQuery.page,
    size: photoQuery.size,
    search: photoQuery.search || undefined,
    auditStatus: photoQuery.auditStatus || undefined
  });
}

function resetPhotoQuery() {
  photoQuery.page = 1;
  photoQuery.size = 10;
  photoQuery.search = "";
  photoQuery.auditStatus = undefined;
  reloadPhotos();
}

function onPhotoFileChange(file) {
  photoUpload.file = file.raw || null;
}

function onPhotoFileRemove() {
  photoUpload.file = null;
}

function resetPhotoUpload() {
  photoUpload.file = null;
  photoUpload.description = "";
}

async function submitPhotoUpload() {
  if (!photoUpload.file) {
    ElMessage.warning("请先选择一张图片");
    return;
  }
  uploadingPhoto.value = true;
  try {
    const formData = new FormData();
    formData.append("file", photoUpload.file);
    formData.append("description", photoUpload.description || "");
    await uploadPhotoWall(formData);
    resetPhotoUpload();
    ElMessage.success("照片已上传到后台待审核列表");
    await reloadPhotos();
  } catch (error) {
    ElMessage.error(error.message || "上传失败");
  } finally {
    uploadingPhoto.value = false;
  }
}

async function onPhotoAudit(row, auditStatus, visibleStatus) {
  try {
    await changePhotoAudit(row.id, { auditStatus, visibleStatus });
    ElMessage.success("照片审核状态已更新");
    await reloadPhotos();
  } catch (error) {
    ElMessage.error(error.message || "更新失败");
  }
}

async function onDeletePhoto(row) {
  try {
    await ElMessageBox.confirm("确定删除这张照片吗？", "删除照片", {
      type: "warning"
    });
    await removePhoto(row.id);
    ElMessage.success("照片已删除");
    await reloadPhotos();
  } catch (error) {
    if (error !== "cancel" && error !== "close") {
      ElMessage.error(error.message || "删除失败");
    }
  }
}

async function reloadUsers() {
  await loadUsers({
    page: userQuery.page,
    size: userQuery.size,
    search: userQuery.search || undefined
  });
}

function resetUserQuery() {
  userQuery.page = 1;
  userQuery.size = 10;
  userQuery.search = "";
  reloadUsers();
}

async function onUserStatusChange(row, enabled) {
  try {
    await changeUserStatus(row.id, enabled);
    ElMessage.success("用户状态已更新");
    await reloadUsers();
  } catch (error) {
    ElMessage.error(error.message || "更新失败");
  }
}

async function onUserTypeChange(row, userType) {
  try {
    await changeUserType(row.id, userType);
    ElMessage.success("用户角色已更新");
    await reloadUsers();
  } catch (error) {
    ElMessage.error(error.message || "更新失败");
  }
}

async function onUserLevelChange(row, userLevel) {
  try {
    await changeUserLevel(row.id, userLevel);
    ElMessage.success("用户等级已更新");
    await reloadUsers();
  } catch (error) {
    ElMessage.error(error.message || "更新失败");
  }
}

function openUserDialog(row) {
  userDialog.form = {
    userId: row.id,
    username: row.username || "",
    email: row.email || "",
    phoneNumber: row.phoneNumber || ""
  };
  userDialog.visible = true;
}

async function submitUserDialog() {
  userDialog.saving = true;
  try {
    await updateUserProfile({ ...userDialog.form });
    userDialog.visible = false;
    ElMessage.success("用户资料已保存");
    await reloadUsers();
  } catch (error) {
    ElMessage.error(error.message || "保存失败");
  } finally {
    userDialog.saving = false;
  }
}

async function onUpdateUserPassword(row) {
  try {
    const { value } = await ElMessageBox.prompt(`为用户 ${row.username} 设置新密码`, "修改用户密码", {
      confirmButtonText: "确认修改",
      cancelButtonText: "取消",
      inputType: "password",
      inputPlaceholder: "请输入 6-72 位新密码",
      inputValidator: value => (value?.length >= 6 && value.length <= 72) || "密码长度必须为 6-72 位"
    });
    await updateUserPassword({ userId: row.id, newPassword: value });
    ElMessage.success("密码已修改，该用户需重新登录");
  } catch (error) {
    if (error !== "cancel" && error !== "close") ElMessage.error(error.message || "密码修改失败");
  }
}

async function onResetUserPassword(row) {
  try {
    await ElMessageBox.confirm(`确定把用户 ${row.username} 的密码重置为 123456 吗？该用户当前登录会话将失效。`, "重置用户密码", { type: "warning" });
    await resetUserPassword(row.id);
    ElMessage.success("密码已重置为 123456");
  } catch (error) {
    if (error !== "cancel" && error !== "close") ElMessage.error(error.message || "密码重置失败");
  }
}

function sortName(sortId) {
  return state.sorts.find(item => item.id === sortId)?.sortName || "未分类";
}

function photoAuditText(auditStatus) {
  if (auditStatus === "APPROVED") {
    return "已通过";
  }
  if (auditStatus === "REJECTED") {
    return "已拒绝";
  }
  return "待审核";
}

function photoAuditTag(auditStatus) {
  if (auditStatus === "APPROVED") {
    return "success";
  }
  if (auditStatus === "REJECTED") {
    return "danger";
  }
  return "warning";
}

function formatTime(value) {
  if (!value) {
    return "-";
  }
  return new Date(value).toLocaleString("zh-CN", {
    hour12: false
  });
}
</script>

<style scoped>
:global(body) {
  margin: 0;
  font-family: "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif;
  background:
    radial-gradient(circle at top left, rgba(232, 184, 120, 0.18), transparent 35%),
    linear-gradient(180deg, #f8f4ec 0%, #f3f5f7 100%);
  color: #243b34;
}

.login-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 32px;
  align-items: center;
  padding: 36px;
}

.login-intro,
.login-card,
.data-card {
  background: rgba(255, 255, 255, 0.84);
  backdrop-filter: blur(14px);
}

.login-intro {
  padding: 42px;
  border-radius: 30px;
  border: 1px solid rgba(222, 210, 196, 0.8);
  box-shadow: 0 24px 60px rgba(45, 62, 54, 0.08);
}

.login-card {
  border-radius: 26px;
  border: 1px solid rgba(222, 210, 196, 0.85);
  padding: 12px;
}

.brand-mark {
  width: 72px;
  height: 72px;
  border-radius: 22px;
  display: grid;
  place-items: center;
  font: 700 34px Georgia, serif;
  color: #fff9ef;
  background: linear-gradient(135deg, #c8742c 0%, #285e5a 100%);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.25);
}

.brand-mark.small {
  width: 44px;
  height: 44px;
  font-size: 24px;
  border-radius: 14px;
}

.eyebrow {
  margin: 0 0 10px;
  letter-spacing: 0.22em;
  font-size: 12px;
  color: #c56f3a;
}

.login-intro h1,
.login-card h2,
.topbar h1 {
  margin: 0;
}

.login-intro h1 {
  margin-top: 18px;
  font-size: clamp(34px, 4vw, 54px);
  line-height: 1.08;
}

.intro-copy,
.muted {
  color: #60716c;
  line-height: 1.8;
}

.intro-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 28px;
}

.intro-pills span {
  padding: 8px 14px;
  border-radius: 999px;
  border: 1px solid rgba(197, 111, 58, 0.26);
  background: rgba(255, 248, 240, 0.72);
  color: #8e552f;
}

.full-width {
  width: 100%;
}

.admin-layout {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 240px 1fr;
}

.sidebar {
  display: flex;
  flex-direction: column;
  gap: 28px;
  padding: 24px 18px;
  background: linear-gradient(180deg, #194f48 0%, #143d38 100%);
  color: #eef7f5;
}

.side-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 6px;
}

.side-brand strong,
.side-brand span {
  display: block;
}

.side-brand strong {
  font: 700 19px Georgia, serif;
}

.side-brand span {
  color: rgba(238, 247, 245, 0.8);
  font-size: 13px;
}

.side-nav {
  display: grid;
  gap: 10px;
}

.side-nav button {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: none;
  border-radius: 16px;
  background: transparent;
  color: inherit;
  font-size: 16px;
  cursor: pointer;
  transition: 0.2s ease;
}

.side-nav button:hover,
.side-nav button.active {
  background: rgba(255, 255, 255, 0.12);
}

.nav-icon {
  width: 30px;
  height: 30px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.1);
  font-size: 14px;
}

.side-footer {
  margin-top: auto;
  display: grid;
  gap: 6px;
  padding: 16px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.08);
}

.side-footer span {
  font-size: 12px;
  color: rgba(238, 247, 245, 0.75);
}

.side-footer strong {
  font-size: 13px;
}

.logout-btn {
  margin-top: 8px;
}

.content {
  padding: 28px;
}

.topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 22px;
}

.status-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.74);
  border: 1px solid #ddd7cb;
  color: #5f7168;
}

.status-chip i {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: #50b27c;
}

.panel-stack {
  display: grid;
  gap: 18px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  min-height: 132px;
  padding: 22px;
  border-radius: 22px;
  border: 1px solid #e2ddd4;
  background: rgba(255, 255, 255, 0.74);
  box-shadow: 0 14px 35px rgba(30, 51, 44, 0.05);
}

.metric-card.accent {
  background: linear-gradient(135deg, rgba(197, 111, 58, 0.12), rgba(40, 94, 90, 0.06));
}

.metric-card span {
  font-size: 13px;
}

.metric-card strong {
  display: block;
  margin: 12px 0 7px;
  font: 700 35px Georgia, serif;
}

.metric-card small {
  opacity: 0.72;
}

.data-card {
  border: 1px solid #e1ded3;
  border-radius: 18px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 18px;
}

.toolbar .search-input {
  width: min(320px, 100%);
}

.title-cell {
  display: grid;
  gap: 5px;
}

.title-cell strong {
  color: #243b34;
}

.title-cell span {
  color: #909893;
  font-size: 12px;
}

.label-text {
  margin-left: 8px;
  color: #718078;
  font-size: 12px;
}

.comment-cell {
  line-height: 1.65;
}

.reply-prefix {
  margin-right: 7px;
  color: #c56f3a;
}

.photo-upload-panel {
  display: grid;
  gap: 14px;
  margin-bottom: 20px;
  padding: 18px;
  border-radius: 18px;
  background: #fcfaf6;
  border: 1px dashed #e0c9b6;
}

.upload-box {
  width: 100%;
}

.upload-dropzone {
  display: grid;
  gap: 6px;
  color: #60716c;
}

.upload-dropzone strong {
  color: #243b34;
}

.upload-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.photo-preview {
  display: flex;
  align-items: center;
  gap: 12px;
}

.photo-preview img {
  width: 84px;
  height: 84px;
  object-fit: cover;
  border-radius: 14px;
  background: #f8fafc;
}

.photo-preview-copy {
  display: grid;
  gap: 6px;
}

.photo-preview-copy span {
  color: #909893;
  font-size: 12px;
}

.photo-audit-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.category-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.card-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.card-heading strong,
.card-heading span {
  display: block;
}

.card-heading span {
  margin-top: 4px;
  color: #919995;
  font-size: 12px;
}

.article-form {
  padding: 0 4px 28px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.switch-row {
  display: flex;
  gap: 30px;
  padding: 14px 0 22px;
}

.switch-row span {
  display: flex;
  align-items: center;
  gap: 10px;
}

.drawer-actions {
  position: sticky;
  bottom: 0;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 0;
  background: white;
}

:deep(.el-button--primary) {
  --el-button-bg-color: #c56f3a;
  --el-button-border-color: #c56f3a;
  --el-button-hover-bg-color: #ae5e30;
  --el-button-hover-border-color: #ae5e30;
}

.article-form :deep(textarea) {
  font-family: Consolas, "Microsoft YaHei", monospace;
  line-height: 1.7;
}

@media (max-width: 900px) {
  .admin-layout {
    grid-template-columns: 76px 1fr;
  }

  .sidebar {
    padding: 18px 10px;
  }

  .side-brand > div:last-child,
  .side-nav button span:last-child,
  .side-footer span,
  .side-footer strong {
    display: none;
  }

  .side-brand {
    padding: 0 7px 25px;
  }

  .side-nav button {
    justify-content: center;
    padding: 9px;
  }

  .side-footer {
    padding: 12px 0;
  }

  .logout-btn {
    padding: 8px 4px;
    font-size: 0;
  }

  .logout-btn::after {
    content: "退出";
    font-size: 12px;
  }

  .category-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 680px) {
  .login-shell {
    grid-template-columns: 1fr;
    padding: 28px 18px;
  }

  .login-intro {
    display: none;
  }

  .content {
    padding: 22px 14px 40px;
  }

  .topbar {
    align-items: flex-end;
  }

  .status-chip {
    display: none;
  }

  .metric-grid,
  .form-grid {
    grid-template-columns: 1fr;
  }

  .metric-card {
    min-height: 108px;
  }

  .toolbar > * {
    width: 100% !important;
  }

  .upload-actions {
    justify-content: flex-start;
  }
}
</style>
