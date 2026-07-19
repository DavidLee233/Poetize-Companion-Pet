import { computed, ref } from "vue";
import { fetchMusicTracks } from "../api/app";

const tracks = ref([]);
const currentIndex = ref(0);
const loading = ref(false);
const loaded = ref(false);
const isPlaying = ref(false);
const currentTime = ref(0);
const duration = ref(0);
const volume = ref(Number(localStorage.getItem("companion-music-volume") || 0.75));
const lyricsVisible = ref(localStorage.getItem("companion-lyrics-visible") === "true");
const playbackError = ref("");
const audio = typeof Audio === "undefined" ? null : new Audio();

const currentTrack = computed(() => tracks.value[currentIndex.value] || null);
const lyricLines = computed(() => parseLyrics(currentTrack.value?.lyrics || ""));
const currentLyricLine = computed(() => {
  const lines = lyricLines.value;
  if (!lines.length) return "这首歌还没有歌词";
  let active = { text: "♪" };
  for (const line of lines) {
    if (line.time > currentTime.value) break;
    active = line;
  }
  return active.text;
});

if (audio) {
  audio.preload = "metadata";
  audio.volume = volume.value;
  audio.addEventListener("play", () => { isPlaying.value = true; playbackError.value = ""; });
  audio.addEventListener("pause", () => { isPlaying.value = false; });
  audio.addEventListener("timeupdate", () => { currentTime.value = audio.currentTime || 0; });
  audio.addEventListener("loadedmetadata", () => {
    duration.value = Number.isFinite(audio.duration) ? audio.duration : currentTrack.value?.durationSeconds || 0;
  });
  audio.addEventListener("ended", () => { playNext(); });
  audio.addEventListener("error", () => {
    if (currentTrack.value) playbackError.value = `《${currentTrack.value.title}》加载失败`;
  });
}

export function useMusicPlayer() {
  return {
    tracks,
    currentIndex,
    loading,
    isPlaying,
    currentTime,
    duration,
    volume,
    currentTrack,
    currentLyricLine,
    lyricLines,
    lyricsVisible,
    playbackError,
    loadMusicTracks,
    selectTrack,
    togglePlayback,
    playPrevious,
    playNext,
    seekTo,
    setVolume,
    toggleLyrics
  };
}

async function loadMusicTracks(force = false) {
  if (loaded.value && !force) return tracks.value;
  loading.value = true;
  const previousId = currentTrack.value?.id;
  try {
    tracks.value = (await fetchMusicTracks()) || [];
    const retainedIndex = tracks.value.findIndex(track => track.id === previousId);
    currentIndex.value = retainedIndex >= 0 ? retainedIndex : 0;
    loaded.value = true;
    syncAudioSource(false);
    return tracks.value;
  } finally {
    loading.value = false;
  }
}

async function selectTrack(index, autoplay = false) {
  if (index < 0 || index >= tracks.value.length) return;
  const changed = currentIndex.value !== index;
  currentIndex.value = index;
  if (changed || !audio?.src) syncAudioSource(true);
  if (autoplay) await playCurrent();
}

async function playCurrent() {
  if (!audio || !currentTrack.value) return;
  if (!audio.src) syncAudioSource(true);
  try {
    await audio.play();
  } catch (error) {
    if (error?.name !== "AbortError") playbackError.value = "当前音频无法播放，请检查资源文件";
  }
}

function togglePlayback() {
  if (!currentTrack.value) return;
  if (isPlaying.value) audio?.pause();
  else playCurrent();
}

async function playPrevious() {
  if (!tracks.value.length) return;
  await selectTrack((currentIndex.value - 1 + tracks.value.length) % tracks.value.length, true);
}

async function playNext() {
  if (!tracks.value.length) return;
  await selectTrack((currentIndex.value + 1) % tracks.value.length, true);
}

function seekTo(seconds) {
  if (!audio) return;
  const next = Math.max(0, Math.min(Number(seconds) || 0, duration.value || 0));
  audio.currentTime = next;
  currentTime.value = next;
}

function setVolume(value) {
  volume.value = Math.max(0, Math.min(1, Number(value)));
  if (audio) audio.volume = volume.value;
  localStorage.setItem("companion-music-volume", String(volume.value));
}

function toggleLyrics() {
  lyricsVisible.value = !lyricsVisible.value;
  localStorage.setItem("companion-lyrics-visible", String(lyricsVisible.value));
}

function syncAudioSource(resetTime) {
  if (!audio) return;
  const track = currentTrack.value;
  if (!track) {
    audio.removeAttribute("src");
    audio.load();
    currentTime.value = 0;
    duration.value = 0;
    return;
  }
  const targetUrl = new URL(track.audioUrl, window.location.origin).href;
  if (audio.src !== targetUrl) {
    audio.src = track.audioUrl;
    audio.load();
  }
  if (resetTime) currentTime.value = 0;
  duration.value = track.durationSeconds || 0;
}

function parseLyrics(rawLyrics) {
  const source = rawLyrics.trim();
  if (!source) return [];
  const parsed = [];
  for (const [index, rawLine] of source.split(/\r?\n/).entries()) {
    const text = rawLine.replace(/\[[0-9]{1,2}:[0-9]{2}(?:\.[0-9]{1,3})?\]/g, "").trim();
    const timestamps = [...rawLine.matchAll(/\[([0-9]{1,2}):([0-9]{2})(?:\.([0-9]{1,3}))?\]/g)];
    if (timestamps.length) {
      for (const match of timestamps) {
        const fraction = Number(`0.${match[3] || 0}`);
        parsed.push({ time: Number(match[1]) * 60 + Number(match[2]) + fraction, text: text || "♪" });
      }
    } else if (text) {
      parsed.push({ time: index * 5, text });
    }
  }
  return parsed.sort((a, b) => a.time - b.time);
}
