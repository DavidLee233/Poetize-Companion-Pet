<template>
  <section class="panel-stack">
    <el-card class="data-card" shadow="never">
      <template #header>
        <div><strong>玩法配置</strong><p>参数由后端下发到主站，修改后下一局生效。</p></div>
      </template>
      <el-table :data="configs" v-loading="configLoading" row-key="gameCode">
        <el-table-column label="游戏" min-width="210">
          <template #default="{ row }"><div class="game-name"><span>{{ gameIcon(row.gameCode) }}</span><div><b>{{ row.displayName }}</b><small>{{ row.gameCode }}</small></div></div></template>
        </el-table-column>
        <el-table-column label="名称" min-width="160"><template #default="{ row }"><el-input v-model="row.displayName" maxlength="64" /></template></el-table-column>
        <el-table-column label="说明" min-width="260"><template #default="{ row }"><el-input v-model="row.description" maxlength="255" /></template></el-table-column>
        <el-table-column label="重力" width="105"><template #default="{ row }"><el-input-number v-model="row.gravity" :min="10" :max="100" controls-position="right" /></template></el-table-column>
        <el-table-column label="跳跃" width="105"><template #default="{ row }"><el-input-number v-model="row.jumpStrength" :min="30" :max="160" controls-position="right" /></template></el-table-column>
        <el-table-column label="速度" width="105"><template #default="{ row }"><el-input-number v-model="row.obstacleSpeed" :min="1" :max="10" controls-position="right" /></template></el-table-column>
        <el-table-column label="间隙" width="105"><template #default="{ row }"><el-input-number v-model="row.gapSize" :min="100" :max="260" controls-position="right" /></template></el-table-column>
        <el-table-column label="启用" width="80"><template #default="{ row }"><el-switch v-model="row.enabled" /></template></el-table-column>
        <el-table-column label="操作" width="90" fixed="right"><template #default="{ row }"><el-button link type="primary" :loading="savingCode === row.gameCode" @click="saveConfig(row)">保存</el-button></template></el-table-column>
      </el-table>
    </el-card>

    <el-card class="data-card" shadow="never">
      <template #header><div><strong>游戏成绩</strong><p>查看排行榜记录，并清理异常成绩。</p></div></template>
      <div class="toolbar">
        <el-input v-model="query.search" clearable placeholder="搜索用户名" class="search-input" @keyup.enter="reloadScores" />
        <el-select v-model="query.gameCode" clearable placeholder="全部游戏" style="width:160px">
          <el-option v-for="item in configs" :key="item.gameCode" :label="item.displayName" :value="item.gameCode" />
        </el-select>
        <el-button type="primary" @click="reloadScores">查询</el-button>
      </div>
      <el-table :data="scores" v-loading="scoreLoading" row-key="id">
        <el-table-column prop="id" label="ID" width="75" />
        <el-table-column prop="username" label="用户" min-width="140" />
        <el-table-column prop="gameCode" label="游戏" width="120" />
        <el-table-column prop="score" label="得分" width="100" sortable />
        <el-table-column label="时长" width="110"><template #default="{ row }">{{ row.durationSeconds }} 秒</template></el-table-column>
        <el-table-column label="时间" min-width="180"><template #default="{ row }">{{ formatTime(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="90"><template #default="{ row }"><el-button link type="danger" @click="removeScore(row)">删除</el-button></template></el-table-column>
      </el-table>
      <div class="pagination-row"><el-pagination v-model:current-page="query.page" v-model:page-size="query.size" layout="total, sizes, prev, pager, next" :total="total" @change="loadScores" /></div>
    </el-card>
  </section>
</template>

<script setup>
import { ElMessage, ElMessageBox } from "element-plus";
import { onMounted, reactive, ref } from "vue";
import { deleteGameScore, fetchGameConfigs, fetchGameScores, updateGameConfig } from "../api/admin";

const configs = ref([]);
const scores = ref([]);
const total = ref(0);
const configLoading = ref(false);
const scoreLoading = ref(false);
const savingCode = ref("");
const query = reactive({ page: 1, size: 10, gameCode: "", search: "" });

async function loadConfigs() {
  configLoading.value = true;
  try { configs.value = await fetchGameConfigs() || []; }
  catch (error) { ElMessage.error(error.message || "游戏配置加载失败"); }
  finally { configLoading.value = false; }
}

async function saveConfig(row) {
  savingCode.value = row.gameCode;
  try {
    await updateGameConfig(row.gameCode, { displayName: row.displayName, description: row.description || "", enabled: row.enabled, gravity: row.gravity, jumpStrength: row.jumpStrength, obstacleSpeed: row.obstacleSpeed, gapSize: row.gapSize });
    ElMessage.success("玩法配置已保存");
  } catch (error) { ElMessage.error(error.message || "保存失败"); }
  finally { savingCode.value = ""; }
}

async function loadScores() {
  scoreLoading.value = true;
  try {
    const data = await fetchGameScores({ page: query.page, size: query.size, gameCode: query.gameCode || undefined, search: query.search || undefined });
    scores.value = data?.records || [];
    total.value = data?.total || 0;
  } catch (error) { ElMessage.error(error.message || "成绩加载失败"); }
  finally { scoreLoading.value = false; }
}

function reloadScores() { query.page = 1; loadScores(); }
async function removeScore(row) {
  try {
    await ElMessageBox.confirm(`确定删除 ${row.username} 的 ${row.score} 分记录吗？`, "删除成绩", { type: "warning" });
    await deleteGameScore(row.id);
    ElMessage.success("成绩已删除");
    await loadScores();
  } catch (error) { if (error !== "cancel" && error !== "close") ElMessage.error(error.message || "删除失败"); }
}
function formatTime(value) { return value ? new Date(value).toLocaleString("zh-CN", { hour12: false }) : "-"; }
function gameIcon(code) { return ({ FLAPPY: "🦊", MEMORY: "🧠", REACTION: "⚡", WHACK: "🐹", CATCH: "⭐" })[code] || "🎮"; }
onMounted(async () => { await loadConfigs(); await loadScores(); });
</script>

<style scoped>
.panel-stack{display:grid;gap:18px}.data-card{border:1px solid #e1ded3;border-radius:18px;background:rgba(255,255,255,.84)}p{margin:5px 0 0;color:#919995;font-size:12px}.game-name{display:flex;align-items:center;gap:10px}.game-name>span{font-size:28px}.game-name b,.game-name small{display:block}.game-name small{margin-top:3px;color:#94a3b8}.toolbar{display:flex;flex-wrap:wrap;gap:10px;margin-bottom:18px}.search-input{width:min(320px,100%)}.pagination-row{display:flex;justify-content:flex-end;margin-top:20px}
</style>
