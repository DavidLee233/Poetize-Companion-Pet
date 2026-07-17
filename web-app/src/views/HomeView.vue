<template>
  <div class="home-view">
    <header class="hero-card">
      <div class="hero-copy">
        <p class="eyebrow">Companion Web</p>
        <h1>陪伴型社区前台</h1>
        <p class="description">
          这里已经接入真实文章、分类、评论和登录能力。点击任意文章会进入独立详情页，后续照片墙、音乐和宠物模块会继续在这一套站点体验上展开。
        </p>
      </div>

      <div class="hero-stats">
        <div v-for="item in stats" :key="item.title" class="stat-item">
          <strong>{{ item.title }}</strong>
          <span>{{ item.value }}</span>
        </div>
      </div>
    </header>

    <section class="content-grid">
      <el-card shadow="hover">
        <template #header>
          <div class="header-row">
            <span>文章列表</span>
            <div class="header-actions">
              <el-tag type="info">共 {{ articlePage.total }} 篇</el-tag>
              <el-button size="small" @click="loadArticles(articlePage.page)">刷新</el-button>
            </div>
          </div>
        </template>

        <el-table :data="articles" v-loading="loadingArticles" row-key="id">
          <el-table-column label="标题" min-width="320">
            <template #default="{ row }">
              <button class="article-link" @click="goArticle(row.id)">
                {{ row.articleTitle }}
              </button>
            </template>
          </el-table-column>
          <el-table-column prop="username" label="作者" width="120" />
          <el-table-column prop="sortName" label="分类" width="150" show-overflow-tooltip />
          <el-table-column prop="labelName" label="标签" width="150" show-overflow-tooltip />
          <el-table-column prop="viewCount" label="浏览" width="90" />
          <el-table-column prop="commentCount" label="评论" width="90" />
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="goArticle(row.id)">阅读全文</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="articlePage.page"
            v-model:page-size="articlePage.size"
            background
            layout="total, sizes, prev, pager, next, jumper"
            :page-sizes="[8, 12, 20, 40]"
            :total="articlePage.total"
            @current-change="loadArticles"
            @size-change="handlePageSizeChange"
          />
        </div>
      </el-card>

      <el-card shadow="hover">
        <template #header>
          <div class="header-row">
            <span>分类与标签</span>
            <el-tag type="warning">{{ sortInfo.length }} 个分类</el-tag>
          </div>
        </template>

        <div class="sort-list">
          <div v-for="sort in sortInfo" :key="sort.id" class="sort-item">
            <strong>{{ sort.sortName }}</strong>
            <p>{{ sort.sortDescription || "这个分类暂时还没有补充介绍。" }}</p>
            <div class="tag-row">
              <el-tag v-for="label in sort.labels || []" :key="label.id" effect="plain">
                {{ label.labelName }}
              </el-tag>
            </div>
          </div>
        </div>
      </el-card>
    </section>
  </div>
</template>

<script setup>
import { ElMessage } from "element-plus";
import { computed, onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { fetchArticles, fetchSortInfo } from "../api/app";

const router = useRouter();
const articles = ref([]);
const sortInfo = ref([]);
const loadingArticles = ref(false);

const articlePage = reactive({
  page: 1,
  size: 12,
  total: 0
});

const stats = computed(() => [
  { title: "前端栈", value: "Vue 3 + Element Plus" },
  { title: "文章总数", value: `${articlePage.total} 篇` },
  { title: "当前页文章", value: `${articles.value.length} 篇` },
  { title: "分类数量", value: `${sortInfo.value.length} 个` }
]);

async function loadArticles(page = articlePage.page) {
  loadingArticles.value = true;
  articlePage.page = page;
  try {
    const data = await fetchArticles({
      page: articlePage.page,
      size: articlePage.size
    });
    articles.value = data.records;
    articlePage.total = data.total;
  } catch (error) {
    ElMessage.error(error.message || "文章列表加载失败");
  } finally {
    loadingArticles.value = false;
  }
}

async function loadSorts() {
  try {
    sortInfo.value = await fetchSortInfo();
  } catch (error) {
    ElMessage.error(error.message || "分类信息加载失败");
  }
}

function handlePageSizeChange(size) {
  articlePage.size = size;
  loadArticles(1);
}

function goArticle(id) {
  router.push({ name: "article-detail", params: { id } });
}

onMounted(async () => {
  await Promise.all([loadArticles(1), loadSorts()]);
});
</script>

<style scoped>
.home-view {
  display: grid;
  gap: 24px;
}

.hero-card {
  padding: 36px;
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 24px 60px rgba(88, 98, 122, 0.12);
}

.hero-copy {
  max-width: 860px;
}

.eyebrow {
  margin: 0 0 12px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: #b45309;
}

h1 {
  margin: 0;
  font-size: clamp(34px, 5vw, 56px);
  line-height: 1.05;
}

.description {
  margin: 18px 0 0;
  font-size: 18px;
  line-height: 1.75;
  color: #475569;
}

.hero-stats {
  display: grid;
  gap: 16px;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  margin-top: 28px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 18px;
  border-radius: 20px;
  background: #fffdf9;
  border: 1px solid rgba(180, 83, 9, 0.12);
}

.content-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: minmax(0, 1.8fr) minmax(320px, 1fr);
}

.header-row,
.header-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.sort-list {
  display: grid;
  gap: 14px;
}

.sort-item {
  padding: 16px;
  border-radius: 18px;
  background: #fffaf4;
  border: 1px solid rgba(180, 83, 9, 0.1);
}

.sort-item p {
  margin: 8px 0 12px;
  color: #6b7280;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.article-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: #0f172a;
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.article-link:hover {
  color: #2563eb;
}

@media (max-width: 980px) {
  .content-grid {
    grid-template-columns: 1fr;
  }

  .pagination-wrap {
    justify-content: flex-start;
    overflow-x: auto;
  }
}
</style>
