<template>
  <div class="game-center">
    <section class="hero-card">
      <div><p class="eyebrow">COMPANION ARCADE</p><h1>陪伴游戏屋</h1><p>选一款轻松小游戏，与小伙伴一起刷新今日纪录。</p></div>
      <div class="hero-stats"><span>当前游戏<strong>{{ currentConfig?.displayName || "加载中" }}</strong></span><span>个人最佳<strong>{{ personalBest }}</strong></span></div>
    </section>

    <nav class="game-menu" aria-label="小游戏选择">
      <button v-for="game in games" :key="game.gameCode" type="button" :class="{active:game.gameCode===currentCode}" @click="selectGame(game.gameCode)">
        <span>{{ gameIcon(game.gameCode) }}</span><span><strong>{{ game.displayName }}</strong><small>{{ gameShort(game.gameCode) }}</small></span>
      </button>
    </nav>

    <div v-if="currentConfig" class="play-layout">
      <section class="play-card" v-loading="loading">
        <header><div><p class="eyebrow">{{ currentCode }}</p><h2>{{ currentConfig.displayName }}</h2></div><p>{{ currentConfig.description }}</p></header>
        <component :is="currentComponent" :key="`${currentCode}-${roundKey}`" :config="currentConfig" @finished="onFinished" />
      </section>

      <aside class="rank-card">
        <div class="section-heading"><div><p class="eyebrow">LEADERBOARD</p><h2>{{ currentConfig.displayName }}榜</h2></div><el-button text :loading="rankLoading" @click="loadRanks">刷新</el-button></div>
        <ol v-if="leaderboard.length" class="rank-list">
          <li v-for="(item,index) in leaderboard" :key="item.id"><span class="rank-no">{{index+1}}</span><span><strong>{{item.username}}</strong><small>{{item.durationSeconds}} 秒 · {{formatDate(item.createTime)}}</small></span><b>{{item.score}}</b></li>
        </ol>
        <el-empty v-else :image-size="72" description="还没有人留下成绩" />
        <button v-if="!user" class="login-tip" type="button" @click="openLoginDialog">登录后自动保存成绩并参与排行</button>
        <div v-else-if="lastResult" class="result-tip">本局 {{lastResult.score}} 分，成绩已保存。</div>
      </aside>
    </div>
    <el-empty v-else-if="!loading" description="游戏屋暂时休息中" />
  </div>
</template>

<script setup>
import{computed,markRaw,onMounted,ref,watch}from"vue";import{ElMessage}from"element-plus";import{useRoute,useRouter}from"vue-router";import{fetchGameLeaderboard,fetchGames,fetchMyGameScores,submitGameScore}from"../api/app";import{openLoginDialog,user}from"../state/session";import FlappyGame from"../components/games/FlappyGame.vue";import MemoryGame from"../components/games/MemoryGame.vue";import ReactionGame from"../components/games/ReactionGame.vue";import WhackGame from"../components/games/WhackGame.vue";import CatchGame from"../components/games/CatchGame.vue";
const route=useRoute(),router=useRouter();const games=ref([]),loading=ref(true),rankLoading=ref(false),leaderboard=ref([]),myScores=ref([]),lastResult=ref(null),roundKey=ref(0);const componentMap={FLAPPY:markRaw(FlappyGame),MEMORY:markRaw(MemoryGame),REACTION:markRaw(ReactionGame),WHACK:markRaw(WhackGame),CATCH:markRaw(CatchGame)};
const requestedCode=computed(()=>String(route.query.game||"").toUpperCase());const currentCode=computed(()=>games.value.some(g=>g.gameCode===requestedCode.value)?requestedCode.value:(games.value[0]?.gameCode||"FLAPPY"));const currentConfig=computed(()=>games.value.find(g=>g.gameCode===currentCode.value));const currentComponent=computed(()=>componentMap[currentCode.value]||FlappyGame);const personalBest=computed(()=>myScores.value.reduce((best,item)=>Math.max(best,item.score),0));
function gameIcon(code){return({FLAPPY:"🦊",MEMORY:"🧠",REACTION:"⚡",WHACK:"🐹",CATCH:"⭐"})[code]||"🎮"}function gameShort(code){return({FLAPPY:"穿越云柱",MEMORY:"寻找伙伴",REACTION:"测试手速",WHACK:"森林挑战",CATCH:"收集星光"})[code]||"轻松一局"}
async function selectGame(code){lastResult.value=null;roundKey.value++;await router.push({name:"games",query:{game:code}})}
async function loadRanks(){if(!currentCode.value)return;rankLoading.value=true;try{leaderboard.value=await fetchGameLeaderboard(currentCode.value,10)||[]}catch(error){ElMessage.error(error.message||"排行榜加载失败")}finally{rankLoading.value=false}}
async function loadMine(){if(!user.value){myScores.value=[];return}try{myScores.value=await fetchMyGameScores(currentCode.value)||[]}catch{myScores.value=[]}}
async function onFinished(result){lastResult.value=result;if(!user.value)return;try{await submitGameScore({gameCode:currentCode.value,...result});await Promise.all([loadRanks(),loadMine()]);ElMessage.success("本局成绩已保存")}catch(error){ElMessage.error(error.message||"成绩提交失败")}}
function formatDate(value){return value?new Date(value).toLocaleDateString("zh-CN"):""}
watch(currentCode,async()=>{lastResult.value=null;roundKey.value++;await Promise.all([loadRanks(),loadMine()])});watch(user,loadMine);
onMounted(async()=>{try{const order=["FLAPPY","MEMORY","REACTION","WHACK","CATCH"];games.value=(await fetchGames()||[]).sort((a,b)=>order.indexOf(a.gameCode)-order.indexOf(b.gameCode));await Promise.all([loadRanks(),loadMine()])}catch(error){ElMessage.error(error.message||"游戏中心加载失败")}finally{loading.value=false}});
</script>

<style scoped>
.game-center{display:grid;gap:24px}.hero-card,.play-card,.rank-card{border-radius:28px;background:rgba(255,255,255,.92);box-shadow:0 24px 60px rgba(88,98,122,.1)}.hero-card{display:flex;justify-content:space-between;align-items:center;padding:32px 40px}.eyebrow{margin:0 0 8px;color:#b45309;letter-spacing:.18em;font-size:12px}.hero-card h1,.play-card h2,.rank-card h2{margin:0;color:#17243a}.hero-card>div>p:last-child{color:#64748b}.hero-stats{display:flex;gap:14px}.hero-stats span{min-width:125px;padding:14px;border-radius:18px;text-align:center;color:#64748b;background:#fff7ed}.hero-stats strong{display:block;margin-top:5px;color:#c66e3a;font-size:20px}.game-menu{display:grid;grid-template-columns:repeat(5,1fr);gap:12px}.game-menu button{display:flex;align-items:center;gap:11px;padding:16px;border:1px solid rgba(211,192,172,.7);border-radius:20px;text-align:left;background:rgba(255,255,255,.78);cursor:pointer;transition:.2s}.game-menu button:hover{transform:translateY(-2px)}.game-menu button.active{border-color:#c66e3a;background:#fff4e8;box-shadow:0 12px 28px rgba(198,110,58,.14)}.game-menu button>span:first-child{font-size:30px}.game-menu strong,.game-menu small{display:block}.game-menu small{margin-top:3px;color:#94a3b8}.play-layout{display:grid;grid-template-columns:minmax(0,1fr) 330px;gap:24px}.play-card{overflow:hidden}.play-card>header{display:flex;justify-content:space-between;align-items:end;gap:24px;padding:24px 28px 18px}.play-card>header>p{max-width:430px;margin:0;color:#64748b;text-align:right}.rank-card{padding:26px}.section-heading{display:flex;align-items:center;justify-content:space-between}.rank-list{display:grid;gap:10px;padding:0;margin:22px 0;list-style:none}.rank-list li{display:grid;grid-template-columns:34px 1fr auto;align-items:center;gap:10px;padding:12px;border-radius:15px;background:#f8faf9}.rank-no{display:grid;place-items:center;width:28px;height:28px;border-radius:10px;color:#fff;background:#5a8f80}.rank-list li:first-child .rank-no{background:#dc9838}.rank-list strong,.rank-list small{display:block}.rank-list small{margin-top:3px;color:#94a3b8;font-size:11px}.rank-list b{color:#c66e3a;font-size:22px}.login-tip,.result-tip{width:100%;padding:12px;border:0;border-radius:12px;color:#80583d;background:#fff7ed;font:inherit;font-size:13px}.login-tip{cursor:pointer}.result-tip{text-align:center;color:#2f685a;background:#eaf7f1}@media(max-width:1100px){.game-menu{grid-template-columns:repeat(3,1fr)}}@media(max-width:900px){.play-layout{grid-template-columns:1fr}}@media(max-width:680px){.hero-card,.play-card>header{align-items:flex-start;flex-direction:column;padding:24px}.hero-stats{width:100%;display:grid;grid-template-columns:1fr 1fr}.game-menu{grid-template-columns:repeat(2,1fr)}.game-menu button{padding:12px}.play-card>header>p{text-align:left}.rank-card{padding:22px}}
</style>
