<template>
  <div class="home-view">
    <header class="hero-card">
      <div class="search-copy">
        <p class="eyebrow">ARTICLE DISCOVERY</p>
        <h1>寻找感兴趣的文章</h1>
        <p class="description">输入标题、作者或正文关键词，从社区文章中快速查找。</p>
      </div>
      <div class="search-row">
        <el-input v-model="searchKeyword" size="large" clearable placeholder="搜索文章标题、作者或内容" @keyup.enter="searchArticles" @clear="searchArticles">
          <template #prepend>🔎</template>
        </el-input>
        <el-button type="primary" size="large" :loading="loadingArticles" @click="searchArticles">搜索文章</el-button>
      </div>
      <div v-if="activeSearch" class="search-result-tip">
        <span>正在显示“{{ activeSearch }}”的搜索结果，共 {{ articlePage.total }} 篇</span>
        <el-button link type="primary" @click="clearSearch">清除搜索</el-button>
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
import { onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { fetchArticles, fetchSortInfo } from "../api/app";

const router = useRouter();
const articles = ref([]);
const sortInfo = ref([]);
const loadingArticles = ref(false);
const searchKeyword = ref("");
const activeSearch = ref("");
const articlePage = reactive({
  page: 1,
  size: 12,
  total: 0
});

async function loadArticles(page = articlePage.page) {
  loadingArticles.value = true;
  articlePage.page = page;
  try {
    const data = await fetchArticles({
      page: articlePage.page,
      size: articlePage.size,
      search: activeSearch.value || undefined
    });
    articles.value = data.records;
    articlePage.total = data.total;
  } catch (error) {
    ElMessage.error(error.message || "文章列表加载失败");
  } finally {
    loadingArticles.value = false;
  }
}

function searchArticles() {
  activeSearch.value = searchKeyword.value.trim();
  loadArticles(1);
}

function clearSearch() {
  searchKeyword.value = "";
  activeSearch.value = "";
  loadArticles(1);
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
  padding: 30px 36px;
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 24px 60px rgba(88, 98, 122, 0.12);
}

.search-copy { max-width: 820px; }

.eyebrow {
  margin: 0 0 12px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: #b45309;
}

h1 {
  margin: 0;
  font-size: clamp(28px, 4vw, 44px);
  line-height: 1.05;
}

.description {
  margin: 12px 0 0;
  font-size: 16px;
  line-height: 1.75;
  color: #475569;
}

.search-row { display: grid; grid-template-columns: minmax(260px,1fr) auto; gap: 12px; margin-top: 24px; }
.search-result-tip { display: flex; align-items: center; justify-content: space-between; gap: 14px; margin-top: 14px; padding: 10px 14px; border-radius: 12px; color: #7c4a2d; background: #fff7ed; }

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

  .search-row { grid-template-columns: 1fr auto; }

}

@media (max-width: 560px) { .hero-card { padding: 24px 20px; }.search-row { grid-template-columns: 1fr; } }
</style>
