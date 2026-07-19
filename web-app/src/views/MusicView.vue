<template>
  <div class="music-view">
    <section class="player-card">
      <div class="cover-shell">
        <img v-if="currentTrack?.coverUrl" :src="currentTrack.coverUrl" :alt="currentTrack.title" />
        <div v-else class="cover-placeholder">♫</div>
        <span :class="['disc-dot', { playing: isPlaying }]" aria-hidden="true"></span>
      </div>

      <div class="player-main">
        <p class="eyebrow">NOW PLAYING</p>
        <h1>{{ currentTrack?.title || "选一首歌，让此刻慢下来" }}</h1>
        <p class="track-meta">
          {{ currentTrack ? `${currentTrack.artist}${currentTrack.album ? ` · ${currentTrack.album}` : ''}` : "音乐会从后台曲库来到这里" }}
        </p>

        <div class="progress-row">
          <span>{{ formatDuration(currentTime) }}</span>
          <input
            type="range"
            min="0"
            :max="duration || 0"
            step="0.1"
            :value="currentTime"
            :disabled="!currentTrack"
            aria-label="播放进度"
            @input="seekTo($event.target.value)"
          />
          <span>{{ formatDuration(duration) }}</span>
        </div>

        <div class="control-row">
          <button type="button" class="round-btn secondary" :disabled="!tracks.length" @click="playPrevious">上一首</button>
          <button type="button" class="play-btn" :disabled="!currentTrack" @click="togglePlayback">
            {{ isPlaying ? "暂停" : "播放" }}
          </button>
          <button type="button" class="round-btn secondary" :disabled="!tracks.length" @click="playNext">下一首</button>
          <label class="volume-control">
            音量
            <input :value="volume" type="range" min="0" max="1" step="0.05" @input="setVolume($event.target.value)" />
          </label>
        </div>
      </div>

    </section>

    <section class="playlist-card">
      <div class="section-heading">
        <div>
          <p class="eyebrow">PLAYLIST</p>
          <h2>陪伴曲库</h2>
        </div>
        <el-button text :loading="loading" @click="loadTracks(true)">刷新</el-button>
      </div>

      <el-empty v-if="!loading && !tracks.length" description="曲库暂时还是空的" />
      <div v-else class="track-list" v-loading="loading">
        <button
          v-for="(track, index) in tracks"
          :key="track.id"
          type="button"
          :class="['track-row', { active: currentTrack?.id === track.id }]"
          @click="selectTrack(index, true)"
        >
          <span class="track-index">{{ String(index + 1).padStart(2, "0") }}</span>
          <span class="mini-cover">
            <img v-if="track.coverUrl" :src="track.coverUrl" :alt="track.title" />
            <span v-else>♫</span>
          </span>
          <span class="track-copy">
            <strong>{{ track.title }}</strong>
            <small>{{ track.artist }}{{ track.album ? ` · ${track.album}` : "" }}</small>
          </span>
          <span class="track-duration">{{ formatDuration(track.durationSeconds) }}</span>
          <span class="track-state">{{ currentTrack?.id === track.id && isPlaying ? "播放中" : "播放" }}</span>
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ElMessage } from "element-plus";
import { onMounted, watch } from "vue";
import { useMusicPlayer } from "../state/music";

const {
  tracks,
  loading,
  isPlaying,
  currentTime,
  duration,
  volume,
  currentTrack,
  playbackError,
  loadMusicTracks,
  selectTrack,
  togglePlayback,
  playPrevious,
  playNext,
  seekTo,
  setVolume
} = useMusicPlayer();

async function loadTracks(force = false) {
  try {
    await loadMusicTracks(force);
  } catch (error) {
    ElMessage.error(error.message || "音乐列表加载失败");
  }
}

function formatDuration(seconds) {
  const value = Number.isFinite(Number(seconds)) ? Math.max(0, Math.floor(Number(seconds))) : 0;
  return `${Math.floor(value / 60)}:${String(value % 60).padStart(2, "0")}`;
}

watch(playbackError, value => { if (value) ElMessage.error(value); });
onMounted(() => loadTracks(false));
</script>

<style scoped>
.music-view { display: grid; gap: 24px; }
.player-card, .playlist-card { border-radius: 28px; background: rgba(255,255,255,.92); box-shadow: 0 24px 60px rgba(88,98,122,.1); }
.player-card { display: grid; grid-template-columns: minmax(240px, 360px) 1fr; gap: clamp(28px, 6vw, 72px); align-items: center; padding: clamp(28px, 5vw, 64px); overflow: hidden; }
.cover-shell { position: relative; aspect-ratio: 1; border-radius: 32px; overflow: hidden; background: linear-gradient(135deg,#f7c48b,#c66e3a 48%,#315f64); box-shadow: 0 30px 55px rgba(99,64,44,.23); }
.cover-shell img { width: 100%; height: 100%; object-fit: cover; }
.cover-placeholder { width: 100%; height: 100%; display: grid; place-items: center; color: rgba(255,255,255,.9); font: 700 clamp(70px,10vw,130px) Georgia,serif; }
.disc-dot { position: absolute; inset: 50% auto auto 50%; width: 44px; height: 44px; border: 12px solid rgba(255,255,255,.78); border-radius: 50%; background: #294d51; transform: translate(-50%,-50%); }
.disc-dot.playing { animation: pulse 1.4s ease-in-out infinite; }
.eyebrow { margin: 0 0 10px; color: #b45309; letter-spacing: .2em; font-size: 12px; }
.player-main h1 { margin: 0; color: #13233a; font-size: clamp(32px,5vw,60px); line-height: 1.12; }
.track-meta { margin: 14px 0 30px; color: #64748b; font-size: 17px; }
.progress-row { display: grid; grid-template-columns: 42px 1fr 42px; gap: 12px; align-items: center; color: #8190a6; font-size: 12px; }
input[type="range"] { width: 100%; accent-color: #c66e3a; }
.control-row { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; margin-top: 24px; }
.play-btn, .round-btn { border: 0; border-radius: 999px; cursor: pointer; font: inherit; }
.play-btn { min-width: 116px; padding: 15px 26px; color: white; background: linear-gradient(135deg,#c66e3a,#de925f); box-shadow: 0 14px 26px rgba(198,110,58,.24); }
.round-btn { padding: 12px 18px; color: #3e5961; background: #edf3f3; }
.play-btn:disabled, .round-btn:disabled { opacity: .45; cursor: not-allowed; }
.volume-control { display: flex; align-items: center; gap: 8px; margin-left: auto; color: #64748b; font-size: 13px; }
.volume-control input { width: 100px; }
.playlist-card { padding: 28px 30px; }
.section-heading { display: flex; justify-content: space-between; align-items: center; }
.section-heading h2 { margin: 0; color: #13233a; }
.track-list { display: grid; gap: 10px; margin-top: 22px; }
.track-row { display: grid; grid-template-columns: 42px 54px minmax(0,1fr) 64px 72px; gap: 14px; align-items: center; width: 100%; padding: 12px 16px; border: 1px solid transparent; border-radius: 18px; color: #334155; background: transparent; cursor: pointer; text-align: left; transition: .2s ease; }
.track-row:hover, .track-row.active { border-color: rgba(198,110,58,.2); background: #fff8f1; transform: translateY(-1px); }
.track-index, .track-duration { color: #94a3b8; font-size: 13px; }
.mini-cover { width: 54px; height: 54px; display: grid; place-items: center; overflow: hidden; border-radius: 14px; color: white; background: linear-gradient(135deg,#e8ad74,#466f75); }
.mini-cover img { width: 100%; height: 100%; object-fit: cover; }
.track-copy { min-width: 0; display: grid; gap: 5px; }
.track-copy strong, .track-copy small { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.track-copy small { color: #8190a6; }
.track-state { color: #b45309; font-size: 13px; text-align: right; }
@keyframes pulse { 50% { box-shadow: 0 0 0 12px rgba(255,255,255,.15); } }
@media (max-width: 760px) { .player-card { grid-template-columns: 1fr; padding: 22px 18px; } .cover-shell { max-width: 320px; width: 100%; margin: auto; } .volume-control { width: 100%; margin-left: 0; } .playlist-card { padding: 22px 14px; } .track-row { grid-template-columns: 34px 48px minmax(0,1fr) 58px; padding: 10px 8px; } .track-state { display: none; } }
</style>
