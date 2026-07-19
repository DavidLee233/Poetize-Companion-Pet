<template>
  <section class="panel-stack">
    <el-card class="data-card" shadow="never">
      <template #header>
        <div class="card-heading">
          <div>
            <strong>上传音乐</strong>
            <span>音频会保存到 NAS 上传卷，封面可选</span>
          </div>
        </div>
      </template>

      <el-form :model="uploadForm" label-position="top" class="upload-form">
        <div class="form-grid">
          <el-form-item label="歌曲名称"><el-input v-model="uploadForm.title" maxlength="128" /></el-form-item>
          <el-form-item label="歌手"><el-input v-model="uploadForm.artist" maxlength="128" /></el-form-item>
          <el-form-item label="专辑"><el-input v-model="uploadForm.album" maxlength="128" /></el-form-item>
          <el-form-item label="歌词（支持 LRC 时间标签）" class="lyrics-field"><el-input v-model="uploadForm.lyrics" type="textarea" :rows="5" maxlength="20000" show-word-limit placeholder="例如：[00:12.50]第一句歌词" /></el-form-item>
          <el-form-item label="时长（秒，可选）"><el-input-number v-model="uploadForm.durationSeconds" :min="0" :max="86400" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="uploadForm.sortOrder" /></el-form-item>
        </div>
        <div class="file-grid">
          <el-upload action="#" :auto-upload="false" :limit="1" :on-change="file => audioFile = file.raw" :on-remove="() => audioFile = null">
            <el-button>选择音频</el-button>
            <template #tip><div class="el-upload__tip">MP3 / WAV / OGG / M4A / AAC / FLAC，最大 100MB</div></template>
          </el-upload>
          <el-upload action="#" accept="image/*" :auto-upload="false" :limit="1" :on-change="file => coverFile = file.raw" :on-remove="() => coverFile = null">
            <el-button>选择封面（可选）</el-button>
            <template #tip><div class="el-upload__tip">JPG / PNG / GIF / WEBP，最大 10MB</div></template>
          </el-upload>
        </div>
        <div class="upload-actions">
          <el-button type="primary" :loading="uploading" @click="submitUpload">上传并启用</el-button>
        </div>
      </el-form>
    </el-card>

    <el-card class="data-card" shadow="never">
      <div class="toolbar">
        <el-input v-model="query.search" clearable placeholder="搜索歌曲、歌手或专辑" class="search-input" @keyup.enter="loadTracks(1)" />
        <el-button type="primary" @click="loadTracks(1)">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="tracks" v-loading="loading" row-key="id">
        <el-table-column label="歌曲" min-width="280">
          <template #default="{ row }">
            <div class="track-preview">
              <img v-if="row.coverUrl" :src="row.coverUrl" :alt="row.title" />
              <span v-else class="cover-fallback">♫</span>
              <div><strong>{{ row.title }}</strong><span>{{ row.artist }} · {{ row.album || "未填写专辑" }}</span></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="音频" min-width="210">
          <template #default="{ row }"><audio :src="row.audioUrl" controls preload="none"></audio></template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? "已启用" : "已停用" }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.enabled ? 'warning' : 'success'" @click="toggleEnabled(row)">{{ row.enabled ? "停用" : "启用" }}</el-button>
            <el-button link type="danger" @click="removeTrack(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" layout="total, sizes, prev, pager, next" :total="total" @change="loadTracks" />
      </div>
    </el-card>

    <el-dialog v-model="editDialog.visible" title="编辑音乐信息" width="560px">
      <el-form :model="editDialog.form" label-position="top">
        <el-form-item label="歌曲名称"><el-input v-model="editDialog.form.title" maxlength="128" /></el-form-item>
        <el-form-item label="歌手"><el-input v-model="editDialog.form.artist" maxlength="128" /></el-form-item>
        <el-form-item label="专辑"><el-input v-model="editDialog.form.album" maxlength="128" /></el-form-item>
        <el-form-item label="歌词（支持 LRC 时间标签）"><el-input v-model="editDialog.form.lyrics" type="textarea" :rows="8" maxlength="20000" show-word-limit /></el-form-item>
        <div class="form-grid">
          <el-form-item label="时长（秒）"><el-input-number v-model="editDialog.form.durationSeconds" :min="0" :max="86400" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="editDialog.form.sortOrder" /></el-form-item>
        </div>
        <el-form-item label="前台启用"><el-switch v-model="editDialog.form.enabled" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editDialog.visible = false">取消</el-button><el-button type="primary" :loading="editDialog.saving" @click="saveEdit">保存</el-button></template>
    </el-dialog>
  </section>
</template>

<script setup>
import { ElMessage, ElMessageBox } from "element-plus";
import { onMounted, reactive, ref } from "vue";
import { deleteMusicTrack, fetchMusicTracks, updateMusicTrack, uploadMusicTrack } from "../api/admin";

const tracks = ref([]);
const total = ref(0);
const loading = ref(false);
const uploading = ref(false);
const audioFile = ref(null);
const coverFile = ref(null);
const query = reactive({ page: 1, size: 10, search: "" });
const uploadForm = reactive({ title: "", artist: "", album: "", lyrics: "", durationSeconds: undefined, sortOrder: 0 });
const editDialog = reactive({ visible: false, saving: false, id: null, form: {} });

async function loadTracks(page = query.page) {
  loading.value = true;
  query.page = page;
  try {
    const data = await fetchMusicTracks({ page: query.page, size: query.size, search: query.search || undefined });
    tracks.value = data.records || [];
    total.value = data.total || 0;
  } catch (error) {
    ElMessage.error(error.message || "音乐资源加载失败");
  } finally { loading.value = false; }
}

function resetQuery() { query.search = ""; query.page = 1; loadTracks(1); }

async function submitUpload() {
  if (!uploadForm.title.trim() || !uploadForm.artist.trim() || !audioFile.value) {
    ElMessage.warning("请填写歌曲名称和歌手，并选择音频文件");
    return;
  }
  uploading.value = true;
  try {
    const data = new FormData();
    data.append("audioFile", audioFile.value);
    if (coverFile.value) data.append("coverFile", coverFile.value);
    data.append("title", uploadForm.title.trim());
    data.append("artist", uploadForm.artist.trim());
    data.append("album", uploadForm.album.trim());
    data.append("lyrics", uploadForm.lyrics.trim());
    if (uploadForm.durationSeconds != null) data.append("durationSeconds", uploadForm.durationSeconds);
    data.append("sortOrder", uploadForm.sortOrder || 0);
    await uploadMusicTrack(data);
    Object.assign(uploadForm, { title: "", artist: "", album: "", lyrics: "", durationSeconds: undefined, sortOrder: 0 });
    audioFile.value = null;
    coverFile.value = null;
    ElMessage.success("音乐已上传并启用");
    await loadTracks(1);
  } catch (error) { ElMessage.error(error.message || "音乐上传失败"); }
  finally { uploading.value = false; }
}

function openEdit(row) {
  editDialog.id = row.id;
  editDialog.form = { title: row.title, artist: row.artist, album: row.album || "", lyrics: row.lyrics || "", durationSeconds: row.durationSeconds, sortOrder: row.sortOrder, enabled: row.enabled };
  editDialog.visible = true;
}

async function saveEdit() {
  editDialog.saving = true;
  try { await updateMusicTrack(editDialog.id, editDialog.form); editDialog.visible = false; ElMessage.success("音乐信息已保存"); await loadTracks(); }
  catch (error) { ElMessage.error(error.message || "保存失败"); }
  finally { editDialog.saving = false; }
}

async function toggleEnabled(row) {
  try { await updateMusicTrack(row.id, { title: row.title, artist: row.artist, album: row.album || "", lyrics: row.lyrics || "", durationSeconds: row.durationSeconds, sortOrder: row.sortOrder, enabled: !row.enabled }); await loadTracks(); }
  catch (error) { ElMessage.error(error.message || "状态更新失败"); }
}

async function removeTrack(row) {
  try { await ElMessageBox.confirm(`确定删除《${row.title}》及其音频文件吗？`, "删除音乐", { type: "warning" }); await deleteMusicTrack(row.id); ElMessage.success("音乐已删除"); await loadTracks(); }
  catch (error) { if (error !== "cancel" && error !== "close") ElMessage.error(error.message || "删除失败"); }
}

onMounted(() => loadTracks(1));
</script>

<style scoped>
.panel-stack { display: grid; gap: 18px; }
.data-card { border: 1px solid #e1ded3; border-radius: 18px; background: rgba(255,255,255,.84); }
.card-heading strong, .card-heading span { display: block; }
.card-heading span { margin-top: 5px; color: #919995; font-size: 12px; }
.form-grid, .file-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 16px; }
.lyrics-field { grid-column: 1 / -1; }
.file-grid { margin-bottom: 18px; }
.upload-actions { display: flex; justify-content: flex-end; }
.toolbar { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 18px; }
.search-input { width: min(320px,100%); }
.track-preview { display: flex; align-items: center; gap: 12px; }
.track-preview img, .cover-fallback { width: 52px; height: 52px; flex: 0 0 52px; border-radius: 13px; }
.track-preview img { object-fit: cover; }
.cover-fallback { display: grid; place-items: center; color: white; background: linear-gradient(135deg,#d48a52,#315f64); }
.track-preview strong, .track-preview span { display: block; }
.track-preview span { margin-top: 5px; color: #8b9691; font-size: 12px; }
audio { width: 200px; height: 34px; }
.pagination-row { display: flex; justify-content: flex-end; margin-top: 20px; }
@media (max-width: 680px) { .form-grid, .file-grid { grid-template-columns: 1fr; } .toolbar > * { width: 100% !important; } }
</style>
