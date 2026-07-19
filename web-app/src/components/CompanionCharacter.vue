<template>
  <div ref="dockRef" class="companion-dock" :class="{ compact: !expanded, dragging, 'dock-left': dockNearLeft, 'dock-near-top': dockNearTop }" :style="dockStyle">
    <transition name="bubble">
      <div v-if="message" class="speech-bubble">{{ message }}</div>
    </transition>

    <transition name="panel">
      <div v-if="expanded" class="companion-actions" aria-label="陪伴角色功能">
        <button type="button" @click="handleMusic">
          <span>{{ isPlaying ? "Ⅱ" : "▶" }}</span>{{ isPlaying ? "暂停" : "播放" }}
        </button>
        <button type="button" @click="toggleLyricsAndSpeak"><span>词</span>{{ lyricsVisible ? "收起歌词" : "显示歌词" }}</button>
        <button type="button" @click="changeCreature"><span>换</span>切换形态</button>
        <button type="button" @click="tease"><span>逗</span>调戏一下</button>
      </div>
    </transition>

    <button
      type="button"
      class="creature-button"
      :class="[`creature-${creature.key}`, { bouncing }]"
      :aria-label="`${creature.name}陪伴角色，左键互动或按住拖动，右键展开功能`"
      @pointerdown="startDrag"
      @pointermove="moveDrag"
      @pointerup="finishDrag"
      @pointercancel="cancelDrag"
      @contextmenu.prevent="togglePanel"
    >
      <span class="creature-shadow"></span>
      <span class="creature-tail"></span>
      <span class="wing wing-left"></span><span class="wing wing-right"></span>
      <span class="creature-body">
        <span class="ear ear-left"></span><span class="ear ear-right"></span>
        <span class="antenna"></span>
        <span class="crest"></span>
        <span class="face">
          <span class="eye eye-left"></span><span class="eye eye-right"></span>
          <span class="nose"></span><span class="mouth"></span>
          <span class="cheek cheek-left"></span><span class="cheek cheek-right"></span>
          <span class="whisker whisker-left"></span><span class="whisker whisker-right"></span>
        </span>
        <span class="belly"></span>
        <span class="paw paw-left"></span><span class="paw paw-right"></span>
      </span>
      <span v-if="isPlaying" class="music-note note-one">♪</span>
      <span v-if="isPlaying" class="music-note note-two">♫</span>
    </button>
    <span class="creature-name">{{ creature.name }}</span>
  </div>

  <transition name="lyrics">
    <div v-if="lyricsVisible" class="global-lyrics" aria-live="polite">
      <span class="lyric-track">{{ currentTrack ? `${currentTrack.title} · ${currentTrack.artist}` : "陪伴曲库" }}</span>
      <strong>{{ currentLyricLine }}</strong>
    </div>
  </transition>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { useMusicPlayer } from "../state/music";

const creatures = [
  { key: "cat", name: "橘子猫" },
  { key: "bunny", name: "垂耳兔" },
  { key: "fox", name: "小赤狐" },
  { key: "slime", name: "云朵团子" },
  { key: "owl", name: "星夜猫头鹰" },
  { key: "dragon", name: "翡翠幼龙" },
  { key: "phoenix", name: "曜金凤凰" },
  { key: "unicorn", name: "月光独角兽" },
  { key: "celestial-koi", name: "星河锦鲤" },
  { key: "panda", name: "竹露熊猫" },
  { key: "axolotl", name: "樱花六角龙" },
  { key: "capybara", name: "暖阳水豚" }
];
const savedCreatureIndex = Number.parseInt(localStorage.getItem("companion-creature") || "0", 10);
const creatureIndex = ref(Number.isInteger(savedCreatureIndex) && savedCreatureIndex >= 0
  ? savedCreatureIndex % creatures.length
  : 0);
const creature = computed(() => creatures[creatureIndex.value]);
const expanded = ref(false);
const message = ref("");
const bouncing = ref(false);
const dockRef = ref(null);
const dockPosition = ref(null);
const dragging = ref(false);
const dragState = { active: false, pointerId: null, startX: 0, startY: 0, originX: 0, originY: 0 };
const dockStyle = computed(() => dockPosition.value ? { left: `${dockPosition.value.x}px`, top: `${dockPosition.value.y}px`, right: "auto", bottom: "auto" } : undefined);
const dockNearLeft = computed(() => dockPosition.value && dockPosition.value.x < 285);
const dockNearTop = computed(() => dockPosition.value && dockPosition.value.y < 190);
let messageTimer;
let idleTimer;
const creatureChangeHandler = event => {
  const index = creatures.findIndex(item => item.key === event.detail?.key);
  if (index >= 0) {
    creatureIndex.value = index;
  }
};

const quotes = [
  "人生海海，先睡一觉再说。",
  "你只管努力，剩下的交给时间。",
  "心有山海，静而不争。",
  "生活偶尔皱眉，也要记得微笑。",
  "今天的风很温柔，你也要开心呀。",
  "与其等风来，不如追风去。",
  "别赶路，去感受路。",
  "允许一切发生，然后继续前行。",
  "你摸得这么认真，是不是想收养我？",
  "再点一下，我可要收零食啦！"
];

const {
  currentTrack,
  isPlaying,
  lyricsVisible,
  currentLyricLine,
  loadMusicTracks,
  togglePlayback,
  toggleLyrics
} = useMusicPlayer();

function togglePanel() {
  expanded.value = !expanded.value;
  speak(expanded.value ? "功能菜单打开啦，选一个吧。" : "功能菜单收好啦～");
}

function handleMusic() {
  if (!currentTrack.value) {
    speak("曲库还是空的，请先让管理员上传一首歌吧。", 4200);
    return;
  }
  const wasPlaying = isPlaying.value;
  togglePlayback();
  speak(wasPlaying ? "先暂停一下，陪你安静一会儿。" : `一起听《${currentTrack.value.title}》吧！`);
}

function toggleLyricsAndSpeak() {
  toggleLyrics();
  speak(lyricsVisible.value ? "歌词已经放在页面下方啦。" : "歌词先收起来，不挡住你看内容。" );
}

function changeCreature() {
  creatureIndex.value = (creatureIndex.value + 1) % creatures.length;
  localStorage.setItem("companion-creature", String(creatureIndex.value));
  bouncing.value = true;
  setTimeout(() => { bouncing.value = false; }, 650);
  speak(`变身完成！现在我是${creature.value.name}。`);
}

function tease() {
  bouncing.value = true;
  setTimeout(() => { bouncing.value = false; }, 650);
  speak(quotes[Math.floor(Math.random() * quotes.length)], 5200);
}

function startDrag(event) {
  if (event.button !== 0) return;
  const rect = dockRef.value?.getBoundingClientRect();
  if (!rect) return;
  event.preventDefault();
  event.currentTarget.setPointerCapture(event.pointerId);
  dragState.active = true;
  dragState.pointerId = event.pointerId;
  dragState.startX = event.clientX;
  dragState.startY = event.clientY;
  dragState.originX = rect.left;
  dragState.originY = rect.top;
  dragging.value = false;
}

function moveDrag(event) {
  if (!dragState.active || event.pointerId !== dragState.pointerId) return;
  const dx = event.clientX - dragState.startX;
  const dy = event.clientY - dragState.startY;
  if (!dragging.value && Math.hypot(dx, dy) < 6) return;
  dragging.value = true;
  expanded.value = false;
  dockPosition.value = clampPosition(dragState.originX + dx, dragState.originY + dy);
  sessionStorage.setItem("companion-session-position", JSON.stringify(dockPosition.value));
}

function finishDrag(event) {
  if (!dragState.active || event.pointerId !== dragState.pointerId) return;
  event.currentTarget.releasePointerCapture?.(event.pointerId);
  const moved = dragging.value;
  dragState.active = false;
  dragState.pointerId = null;
  if (moved && dockPosition.value) {
    sessionStorage.setItem("companion-session-position", JSON.stringify(dockPosition.value));
    speak("新位置记住啦，本次浏览期间我会待在这里。", 4200);
  } else {
    tease();
  }
  window.setTimeout(() => { dragging.value = false; }, 0);
}

function cancelDrag() {
  dragState.active = false;
  dragState.pointerId = null;
  dragging.value = false;
}

function clampPosition(x, y) {
  const rect = dockRef.value?.getBoundingClientRect();
  const width = rect?.width || 142;
  const height = rect?.height || 166;
  return {
    x: Math.round(Math.max(8, Math.min(window.innerWidth - width - 8, x))),
    y: Math.round(Math.max(8, Math.min(window.innerHeight - height - 8, y)))
  };
}

function restoreSessionPosition() {
  try {
    const saved = JSON.parse(sessionStorage.getItem("companion-session-position") || "null");
    if (Number.isFinite(saved?.x) && Number.isFinite(saved?.y)) dockPosition.value = clampPosition(saved.x, saved.y);
  } catch { sessionStorage.removeItem("companion-session-position"); }
}

function keepDockInViewport() {
  if (!dockPosition.value) return;
  dockPosition.value = clampPosition(dockPosition.value.x, dockPosition.value.y);
  sessionStorage.setItem("companion-session-position", JSON.stringify(dockPosition.value));
}

function speak(text, timeout = 4000) {
  clearTimeout(messageTimer);
  message.value = text;
  messageTimer = setTimeout(() => { message.value = ""; }, timeout);
}

onMounted(async () => {
  restoreSessionPosition();
  try { await loadMusicTracks(); } catch { speak("曲库暂时连接不上，我先陪你待一会儿。", 5000); }
  const hour = new Date().getHours();
  speak(hour < 6 ? "夜深了，别忘了让眼睛休息一下。" : hour < 12 ? "早上好，今天也要元气满满！" : hour < 18 ? "午后好，忙碌之余记得喝水。" : "晚上好，今天过得怎么样？", 5200);
  idleTimer = setInterval(() => speak(quotes[Math.floor(Math.random() * quotes.length)], 5000), 30000);
  window.addEventListener("companion-creature-change", creatureChangeHandler);
  window.addEventListener("resize", keepDockInViewport);
  window.addEventListener("pointermove", moveDrag);
  window.addEventListener("pointerup", finishDrag);
  window.addEventListener("pointercancel", cancelDrag);
});

onBeforeUnmount(() => { clearTimeout(messageTimer); clearInterval(idleTimer); window.removeEventListener("companion-creature-change", creatureChangeHandler); window.removeEventListener("resize", keepDockInViewport); window.removeEventListener("pointermove", moveDrag); window.removeEventListener("pointerup", finishDrag); window.removeEventListener("pointercancel", cancelDrag); });
</script>

<style scoped>
.companion-dock { position: fixed; right: 22px; bottom: 30px; z-index: 90; display: grid; justify-items: end; pointer-events: none; user-select:none; }
.speech-bubble { position: absolute; right: 18px; bottom: 166px; width: min(270px, calc(100vw - 42px)); padding: 13px 16px; border: 1px solid rgba(198,110,58,.2); border-radius: 18px 18px 5px; color: #3f4d4a; background: rgba(255,255,255,.96); box-shadow: 0 14px 32px rgba(51,65,85,.16); line-height: 1.6; pointer-events: auto; }
.companion-actions { position: absolute; right: 132px; bottom: 20px; width: 128px; display: grid; gap: 7px; padding: 10px; border-radius: 18px; background: rgba(255,255,255,.94); box-shadow: 0 15px 34px rgba(51,65,85,.16); pointer-events: auto; }
.dock-left .companion-actions { left:132px; right:auto; }
.dock-left .speech-bubble { left:18px; right:auto; border-radius:18px 18px 18px 5px; }
.dock-near-top .speech-bubble { top:150px; bottom:auto; }
.companion-actions button { display: flex; align-items: center; gap: 8px; padding: 8px 10px; border: 0; border-radius: 11px; color: #465852; background: transparent; cursor: pointer; font: inherit; font-size: 12px; text-align: left; }
.companion-actions button:hover { background: #fff3e7; color: #a95727; }
.companion-actions button:disabled { opacity: .45; cursor: not-allowed; }
.companion-actions span { width: 22px; height: 22px; display: grid; place-items: center; border-radius: 8px; color: white; background: #c66e3a; }
.creature-button { position: relative; width: 142px; height: 142px; padding: 0; border: 0; background: transparent; cursor: grab; pointer-events: auto; touch-action:none; filter: drop-shadow(0 14px 16px rgba(39,57,52,.2)); }
.dragging .creature-button { cursor:grabbing; filter:drop-shadow(0 18px 20px rgba(39,57,52,.27)); }
.creature-shadow { position: absolute; left: 24px; right: 12px; bottom: 6px; height: 22px; border-radius: 50%; background: rgba(49,64,60,.17); filter: blur(5px); }
.creature-body { position: absolute; left: 27px; bottom: 16px; width: 96px; height: 100px; border-radius: 48% 48% 42% 42%; background: linear-gradient(145deg,#ffc176,#e9803d); box-shadow: inset 10px 8px 18px rgba(255,255,255,.24); }
.ear { position: absolute; top: -18px; width: 39px; height: 48px; background: inherit; clip-path: polygon(50% 0,100% 100%,0 82%); }
.ear::after { content:""; position:absolute; inset:11px 10px 7px; background:#f6a08a; clip-path:inherit; opacity:.75; }
.ear-left { left: 5px; transform: rotate(-12deg); }.ear-right { right: 5px; transform: rotate(12deg); }
.face { position: absolute; inset: 29px 15px 20px; border-radius: 45%; background: rgba(255,248,224,.72); }
.eye { position:absolute; top:20px; width:9px; height:13px; border-radius:50%; background:#253d3b; }.eye-left{left:17px}.eye-right{right:17px}
.nose { position:absolute; left:50%; top:36px; width:9px; height:7px; border-radius:50% 50% 60% 60%; background:#9e533d; transform:translateX(-50%); }
.mouth { position:absolute; left:50%; top:43px; width:17px; height:9px; border-bottom:2px solid #8a4b3b; border-radius:50%; transform:translateX(-50%); }
.whisker { position:absolute; top:43px; width:25px; height:1px; background:#9a6956; }.whisker-left{left:-16px;transform:rotate(8deg)}.whisker-right{right:-16px;transform:rotate(-8deg)}
.paw { position:absolute; bottom:-5px; width:31px; height:24px; border-radius:50%; background:#ffe6b6; }.paw-left{left:13px}.paw-right{right:13px}
.creature-tail { position:absolute; right:3px; bottom:30px; width:65px; height:62px; border:14px solid #e9803d; border-left-color:transparent; border-radius:50%; transform:rotate(-22deg); }
.antenna,.crest,.wing,.belly,.cheek { display:none; }.creature-name { justify-self:center; margin-right:10px; margin-top:-4px; padding:4px 10px; border-radius:999px; color:#7d5a45; background:rgba(255,255,255,.86); font-size:11px; pointer-events:none; }
.creature-fox .creature-body { background:linear-gradient(145deg,#ff9f5c,#d75b31); }.creature-fox .creature-tail{width:72px;height:78px;border-width:18px;border-color:#d75b31;border-left-color:transparent}.creature-fox .face{background:rgba(255,238,213,.88)}
.creature-slime .creature-body { height:82px; bottom:18px; border-radius:52% 52% 38% 38%; background:linear-gradient(145deg,#9be5dc,#4ea7aa); }.creature-slime .ear,.creature-slime .creature-tail,.creature-slime .whisker{display:none}.creature-slime .antenna{display:block;position:absolute;left:44px;top:-22px;width:10px;height:28px;border-radius:8px;background:#65bbb8}.creature-slime .antenna::after{content:"";position:absolute;left:-5px;top:-7px;width:19px;height:19px;border-radius:50%;background:#ffd873}.creature-slime .face{inset:20px 15px 15px;background:rgba(236,255,250,.58)}
.creature-bunny .creature-body{background:linear-gradient(145deg,#fff0e8,#d9a99f)}.creature-bunny .ear{top:-40px;height:72px;border-radius:70% 70% 15% 15%;clip-path:none}.creature-bunny .creature-tail{right:8px;bottom:24px;width:27px;height:27px;border:0;background:#fff5ef}
.creature-owl .creature-body{height:90px;background:linear-gradient(145deg,#c99d69,#79563c)}.creature-owl .ear{top:-8px;height:30px}.creature-owl .creature-tail,.creature-owl .whisker{display:none}.creature-owl .face{inset:22px 10px 17px;background:rgba(255,238,190,.8)}.creature-owl .eye{width:17px;height:17px;top:15px}
.creature-dragon .creature-body{background:linear-gradient(145deg,#77c994,#28765b)}.creature-dragon .creature-tail{right:-2px;bottom:25px;width:76px;height:54px;border-width:12px;border-color:#28765b;border-left-color:transparent}.creature-dragon .ear{height:34px}.creature-dragon .face{background:rgba(218,255,222,.72)}.creature-dragon .wing{display:block;position:absolute;bottom:54px;width:44px;height:48px;background:#4a9a75;clip-path:polygon(0 100%,25% 18%,53% 62%,100% 0,84% 100%)}.creature-dragon .wing-left{left:12px;transform:rotate(-18deg)}.creature-dragon .wing-right{right:5px;transform:scaleX(-1) rotate(-18deg)}
.creature-phoenix .creature-body{background:linear-gradient(145deg,#ffd35f,#dc4d31)}.creature-phoenix .creature-tail{right:-5px;bottom:17px;width:80px;height:92px;border-width:17px;border-color:#ed6833;border-left-color:transparent}.creature-phoenix .ear{display:none}.creature-phoenix .face{background:rgba(255,243,190,.8)}.creature-phoenix .crest{display:block;position:absolute;left:32px;top:-24px;width:38px;height:33px;background:#f4ab2f;clip-path:polygon(0 100%,12% 10%,42% 62%,58% 0,72% 62%,100% 18%,92% 100%)}.creature-phoenix .wing{display:block;position:absolute;bottom:45px;width:46px;height:57px;background:linear-gradient(#ffb631,#df5630);border-radius:80% 12% 75% 20%}.creature-phoenix .wing-left{left:13px;transform:rotate(-25deg)}.creature-phoenix .wing-right{right:4px;transform:scaleX(-1) rotate(-25deg)}
.creature-unicorn .creature-body{background:linear-gradient(145deg,#f5e9ff,#9d8ad8)}.creature-unicorn .creature-tail{border-color:#9d8ad8;border-left-color:transparent}.creature-unicorn .antenna{display:block;left:43px;top:-33px;width:12px;height:38px;clip-path:polygon(50% 0,100% 100%,0 100%);background:#f4c956}.creature-unicorn .face{background:rgba(255,248,255,.8)}
.creature-celestial-koi .creature-body{height:76px;bottom:25px;border-radius:55% 45% 48% 52%;background:linear-gradient(145deg,#71d7e3,#526fc5)}.creature-celestial-koi .ear,.creature-celestial-koi .paw,.creature-celestial-koi .whisker{display:none}.creature-celestial-koi .creature-tail{right:3px;bottom:41px;width:42px;height:45px;border-width:12px;border-color:#637dcb;border-left-color:transparent}.creature-celestial-koi .face{inset:15px 18px 10px;background:rgba(224,250,255,.55)}
.creature-panda .creature-body{background:linear-gradient(145deg,#fffdf7,#d9dedc)}.creature-panda .ear{top:-9px;width:34px;height:34px;border-radius:50%;clip-path:none;background:#263b39}.creature-panda .ear::after,.creature-panda .creature-tail,.creature-panda .whisker{display:none}.creature-panda .face{inset:24px 13px 19px;background:#fffdf5}.creature-panda .eye{width:19px;height:25px;top:14px;background:#263b39;transform:rotate(16deg)}.creature-panda .eye-right{transform:rotate(-16deg)}.creature-panda .eye::after{content:"";position:absolute;left:6px;top:6px;width:7px;height:9px;border-radius:50%;background:#fff}.creature-panda .paw{background:#263b39}.creature-panda .belly{display:block;position:absolute;left:29px;bottom:10px;width:39px;height:29px;border-radius:50%;background:#fffaf0}
.creature-axolotl .creature-body{height:82px;bottom:20px;border-radius:48% 48% 38% 38%;background:linear-gradient(145deg,#ffc4dc,#e88caf)}.creature-axolotl .ear{top:2px;width:29px;height:50px;background:#d45f92;clip-path:polygon(50% 35%,100% 0,78% 45%,100% 72%,58% 63%,50% 100%,42% 63%,0 72%,22% 45%,0 0)}.creature-axolotl .ear::after,.creature-axolotl .creature-tail,.creature-axolotl .whisker{display:none}.creature-axolotl .face{inset:15px 13px 12px;background:rgba(255,235,244,.76)}.creature-axolotl .cheek{display:block;position:absolute;top:38px;width:13px;height:7px;border-radius:50%;background:#ed7da6;opacity:.7}.creature-axolotl .cheek-left{left:8px}.creature-axolotl .cheek-right{right:8px}.creature-axolotl .paw{background:#ffd5e4}
.creature-capybara .creature-body{height:86px;bottom:18px;border-radius:46% 46% 38% 38%;background:linear-gradient(145deg,#c99b6e,#8a6042)}.creature-capybara .ear{top:-4px;width:25px;height:25px;border-radius:50%;clip-path:none;background:#8a6042}.creature-capybara .ear::after,.creature-capybara .creature-tail,.creature-capybara .whisker{display:none}.creature-capybara .face{inset:17px 12px 15px;border-radius:42%;background:rgba(211,172,128,.78)}.creature-capybara .nose{top:32px;width:18px;height:12px;background:#514037}.creature-capybara .mouth{top:43px}.creature-capybara .paw{background:#b6845d}.creature-capybara .belly{display:block;position:absolute;left:27px;bottom:8px;width:43px;height:27px;border-radius:50%;background:rgba(232,199,155,.55)}
.music-note { position:absolute; color:#c66e3a; font-weight:800; animation:noteFloat 1.8s ease-in-out infinite; }.note-one{right:12px;top:18px}.note-two{right:0;top:42px;animation-delay:.6s}
.global-lyrics { position:fixed; left:50%; bottom:18px; z-index:80; width:min(650px,calc(100vw - 360px)); display:grid; gap:4px; padding:10px 22px; border:1px solid rgba(255,255,255,.65); border-radius:18px; color:white; background:rgba(28,45,47,.82); box-shadow:0 14px 36px rgba(15,23,42,.2); backdrop-filter:blur(14px); text-align:center; transform:translateX(-50%); }
.global-lyrics .lyric-track { color:#efc6a5;font-size:11px;letter-spacing:.08em}.global-lyrics strong{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-size:16px}
.bouncing .creature-body { animation:bounce .65s ease; }.bubble-enter-active,.bubble-leave-active,.panel-enter-active,.panel-leave-active,.lyrics-enter-active,.lyrics-leave-active{transition:.25s ease}.bubble-enter-from,.bubble-leave-to{opacity:0;transform:translateY(8px)}.panel-enter-from,.panel-leave-to{opacity:0;transform:translateX(10px)}.lyrics-enter-from,.lyrics-leave-to{opacity:0;transform:translate(-50%,12px)}
@keyframes bounce{35%{transform:translateY(-18px) rotate(-4deg)}65%{transform:translateY(-8px) rotate(4deg)}}@keyframes noteFloat{50%{transform:translateY(-10px);opacity:.5}}
@media(max-width:760px){.companion-dock{right:8px;bottom:12px;transform:scale(.82);transform-origin:bottom right}.global-lyrics{left:12px;right:12px;bottom:10px;width:auto;transform:none;padding-right:120px;text-align:left}.lyrics-enter-from,.lyrics-leave-to{transform:translateY(12px)}.companion-actions{right:118px}}
</style>
