<template>
  <div class="pet-view">
    <section v-if="!user" class="login-prompt">
      <div class="prompt-creatures">🐱 · 🦊 · ☁️</div>
      <h1>领养你的陪伴宠物</h1>
      <p>登录后可以保存宠物名字、成长状态和每日互动记录。</p>
      <el-button type="primary" size="large" @click="openLoginDialog">登录并领养</el-button>
    </section>

    <template v-else>
      <section class="pet-dashboard" v-loading="loading">
        <div class="pet-stage" :class="`species-${pet?.speciesCode?.toLowerCase() || 'cat'}`">
          <div class="stage-glow"></div>
          <div class="pet-emoji">{{ speciesEmoji(pet?.speciesCode) }}</div>
          <span class="pet-level">Lv.{{ pet?.level || 1 }}</span>
        </div>

        <div class="pet-summary">
          <p class="eyebrow">MY COMPANION</p>
          <h1>{{ pet?.petName || "小伙伴" }}</h1>
          <p>{{ currentSpecies?.description || "它正在等你一起度过今天。" }}</p>

          <div class="status-grid">
            <div v-for="item in statusItems" :key="item.key" class="status-item">
              <div><span>{{ item.label }}</span><strong>{{ pet?.[item.key] || 0 }}</strong></div>
              <el-progress :percentage="pet?.[item.key] || 0" :show-text="false" :color="item.color" />
            </div>
          </div>

          <div class="experience-row">
            <span>成长经验</span>
            <strong>{{ pet?.experience || 0 }} / {{ (pet?.level || 1) * 100 }}</strong>
          </div>
        </div>
      </section>

      <section class="interaction-card">
        <div class="section-heading"><div><p class="eyebrow">DAILY MOMENTS</p><h2>陪它做点什么</h2></div><el-button type="success" plain :loading="interacting" @click="dailyCare">每日照料</el-button></div>
        <div class="interaction-grid">
          <button v-for="action in actions" :key="action.type" type="button" :disabled="interacting" @click="interact(action.type)">
            <span>{{ action.icon }}</span><strong>{{ action.label }}</strong><small>{{ action.tip }}</small>
          </button>
        </div>
        <transition name="message"><p v-if="interactionMessage" class="interaction-message">{{ interactionMessage }}</p></transition>
      </section>

      <section class="settings-card">
        <div class="adoption-copy">
          <p class="eyebrow">PET ADOPTION</p><h2>宠物图鉴与领养</h2>
          <p>综合积分取五款小游戏各自的历史最高分之和，兑换不会扣除或清空任何成绩。</p>
          <div class="score-summary"><span>小游戏综合积分</span><strong>{{ catalog.totalGameScore }}</strong></div>
          <el-tag :type="catalog.member ? 'success' : 'info'" effect="dark">{{ catalog.member ? "会员：全部宠物已解锁" : "基础伙伴" }}</el-tag>
        </div>
        <el-form :model="form" label-position="top" class="pet-form">
          <el-form-item label="宠物名字"><el-input v-model="form.petName" maxlength="32" show-word-limit /></el-form-item>
          <el-form-item label="宠物形态">
            <div class="species-options">
              <article v-for="species in speciesList" :key="species.speciesCode" class="species-card" :class="[{selected:form.speciesCode===species.speciesCode,locked:!species.unlocked},`tier-${species.unlockTier.toLowerCase()}`]" @click="selectSpecies(species)">
                <div class="species-card-top"><span class="species-icon">{{ speciesEmoji(species.speciesCode) }}</span><el-tag size="small" :type="tierType(species.unlockTier)">{{ tierName(species.unlockTier) }}</el-tag></div>
                <strong>{{ species.displayName }}</strong><p>{{ species.description }}</p>
                <div class="unlock-line"><span>{{ species.unlocked ? "✓" : "🔒" }} {{ species.unlockHint }}</span></div>
                <el-progress v-if="!species.unlocked && !species.membershipOnly" :percentage="scoreProgress(species)" :show-text="false" />
                <el-button v-if="species.redeemable" size="small" type="warning" :loading="redeemingCode===species.speciesCode" @click.stop="redeem(species)">积分兑换</el-button>
                <el-button v-else-if="species.membershipOnly && !species.unlocked" size="small" type="primary" disabled>会员专属</el-button>
              </article>
            </div>
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="saveProfile">保存宠物资料</el-button>
        </el-form>
      </section>
    </template>
  </div>
</template>

<script setup>
import { ElMessage } from "element-plus";
import { computed, onMounted, reactive, ref, watch } from "vue";
import { claimPetDailyCare, fetchMyPet, fetchPetSpecies, interactWithPet, redeemPetSpecies, updateMyPet } from "../api/app";
import { initializeSession, openLoginDialog, user } from "../state/session";

const pet = ref(null);
const speciesList = ref([]);
const loading = ref(false);
const saving = ref(false);
const interacting = ref(false);
const redeemingCode = ref("");
const interactionMessage = ref("");
const form = reactive({ petName: "", speciesCode: "CAT" });
const catalog = reactive({ totalGameScore: 0, member: false });
const statusItems = [
  { key: "mood", label: "心情", color: "#e58b54" },
  { key: "hunger", label: "饱腹", color: "#72b89d" },
  { key: "energy", label: "精力", color: "#638fc6" }
];
const actions = [
  { type: "PET", icon: "🤲", label: "抚摸", tip: "心情 +8" },
  { type: "FEED", icon: "🥣", label: "喂食", tip: "饱腹 +20" },
  { type: "PLAY", icon: "🧶", label: "玩耍", tip: "心情 +15" },
  { type: "REST", icon: "🌙", label: "休息", tip: "精力 +25" }
];
const currentSpecies = computed(() => speciesList.value.find(item => item.speciesCode === pet.value?.speciesCode));

async function loadPet() {
  if (!user.value) return;
  loading.value = true;
  try {
    pet.value = await fetchMyPet();
    syncForm();
    syncFloatingCreature(pet.value.speciesCode);
  } catch (error) { ElMessage.error(error.message || "宠物状态加载失败"); }
  finally { loading.value = false; }
}

async function loadSpecies() {
  try {
    const data = await fetchPetSpecies();
    speciesList.value = data?.species || [];
    catalog.totalGameScore = data?.totalGameScore || 0;
    catalog.member = Boolean(data?.member);
  } catch (error) { ElMessage.error(error.message || "宠物形态加载失败"); }
}

function syncForm() { form.petName = pet.value?.petName || "小伙伴"; form.speciesCode = pet.value?.speciesCode || "CAT"; }

async function interact(type) {
  interacting.value = true;
  try { const result = await interactWithPet(type); pet.value = result.profile; interactionMessage.value = `${result.message} 经验 +${result.experienceGained}`; }
  catch (error) { ElMessage.error(error.message || "互动失败"); }
  finally { interacting.value = false; }
}

async function dailyCare() {
  interacting.value = true;
  try { const result = await claimPetDailyCare(); pet.value = result.profile; interactionMessage.value = `${result.message} 经验 +${result.experienceGained}`; }
  catch (error) { ElMessage.warning(error.message || "每日照料失败"); }
  finally { interacting.value = false; }
}

async function saveProfile() {
  if (!form.petName.trim()) { ElMessage.warning("请给宠物取一个名字"); return; }
  saving.value = true;
  try { pet.value = await updateMyPet({ petName: form.petName.trim(), speciesCode: form.speciesCode }); syncFloatingCreature(form.speciesCode); ElMessage.success("宠物资料已保存"); }
  catch (error) { ElMessage.error(error.message || "保存失败"); }
  finally { saving.value = false; }
}

function selectSpecies(species) {
  if (species.unlocked) form.speciesCode = species.speciesCode;
  else if (species.redeemable) ElMessage.info("点击卡片中的“积分兑换”即可永久解锁，积分不会减少");
  else ElMessage.info(species.unlockHint);
}

async function redeem(species) {
  redeemingCode.value = species.speciesCode;
  try {
    await redeemPetSpecies(species.speciesCode);
    await loadSpecies();
    form.speciesCode = species.speciesCode;
    ElMessage.success(`${species.displayName}已永久解锁，综合积分没有扣除`);
  } catch (error) { ElMessage.error(error.message || "宠物兑换失败"); }
  finally { redeemingCode.value = ""; }
}

function scoreProgress(species) { return Math.min(100, Math.round(catalog.totalGameScore / Math.max(1, species.requiredScore) * 100)); }
function tierName(tier) { return ({ BASIC:"低级", INTERMEDIATE:"中级", ADVANCED:"高级", PREMIUM:"付费级" })[tier] || tier; }
function tierType(tier) { return ({ BASIC:"info", INTERMEDIATE:"success", ADVANCED:"warning", PREMIUM:"danger" })[tier] || "info"; }

function syncFloatingCreature(code) {
  const codes = ["CAT","BUNNY","FOX","SLIME","OWL","DRAGON","PHOENIX","UNICORN","CELESTIAL_KOI"];
  const indexMap = Object.fromEntries(codes.map((item,index)=>[item,index]));
  const keyMap = Object.fromEntries(codes.map(item=>[item,item.toLowerCase().replaceAll("_","-")]));
  if (indexMap[code] == null) return;
  localStorage.setItem("companion-creature", String(indexMap[code]));
  window.dispatchEvent(new CustomEvent("companion-creature-change", { detail: { key: keyMap[code] } }));
}

function speciesEmoji(code) { return ({ CAT:"🐱",BUNNY:"🐰",FOX:"🦊",SLIME:"☁️",OWL:"🦉",DRAGON:"🐲",PHOENIX:"🔥",UNICORN:"🦄",CELESTIAL_KOI:"🐟" })[code] || "🐾"; }

watch(user, async value => {
  if (value) await Promise.all([loadSpecies(), loadPet()]);
  else { pet.value = null; await loadSpecies(); }
});
onMounted(async () => { await initializeSession(); await loadSpecies(); await loadPet(); });
</script>

<style scoped>
.pet-view{display:grid;gap:24px}.login-prompt,.pet-dashboard,.interaction-card,.settings-card{padding:clamp(24px,4vw,48px);border-radius:28px;background:rgba(255,255,255,.92);box-shadow:0 24px 60px rgba(88,98,122,.1)}.login-prompt{text-align:center}.prompt-creatures{font-size:54px}.login-prompt h1{margin:18px 0 10px;color:#17243a}.login-prompt p{margin-bottom:24px;color:#64748b}.pet-dashboard{display:grid;grid-template-columns:minmax(240px,360px) 1fr;gap:clamp(30px,6vw,80px);align-items:center}.pet-stage{position:relative;min-height:330px;display:grid;place-items:center;overflow:hidden;border-radius:30px;background:linear-gradient(145deg,#fff1df,#d8eef0)}.stage-glow{position:absolute;width:220px;height:220px;border-radius:50%;background:rgba(255,255,255,.68);filter:blur(6px)}.pet-emoji{position:relative;font-size:140px;filter:drop-shadow(0 20px 12px rgba(57,72,69,.18));animation:float 3s ease-in-out infinite}.pet-level{position:absolute;right:18px;top:18px;padding:7px 12px;border-radius:999px;color:white;background:#c66e3a}.species-fox,.species-phoenix{background:linear-gradient(145deg,#fff0dd,#f7cab0)}.species-slime,.species-celestial_koi{background:linear-gradient(145deg,#ebfffa,#c7e9ee)}.species-unicorn{background:linear-gradient(145deg,#faf0ff,#d8dcff)}.eyebrow{margin:0 0 9px;color:#b45309;letter-spacing:.18em;font-size:12px}.pet-summary h1,.section-heading h2,.settings-card h2{margin:0;color:#17243a}.pet-summary>p:not(.eyebrow),.settings-card p{color:#64748b;line-height:1.7}.status-grid{display:grid;gap:16px;margin-top:28px}.status-item>div,.experience-row{display:flex;justify-content:space-between;align-items:center}.status-item>div{margin-bottom:7px;color:#64748b}.experience-row{margin-top:22px;padding:14px 18px;border-radius:15px;background:#fff7ed;color:#80583d}.section-heading{display:flex;justify-content:space-between;align-items:center}.interaction-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin-top:24px}.interaction-grid button{display:grid;justify-items:center;gap:7px;padding:22px 12px;border:1px solid #ede0d3;border-radius:20px;color:#3b4c48;background:#fffaf5;cursor:pointer;font:inherit}.interaction-grid button:hover{transform:translateY(-3px);box-shadow:0 12px 24px rgba(80,68,54,.09)}.interaction-grid button span{font-size:34px}.interaction-grid button small{color:#94a3b8}.interaction-message{margin:20px 0 0;padding:14px 18px;border-radius:14px;color:#2f685a;background:#eaf7f1}.settings-card{display:grid;grid-template-columns:minmax(230px,.55fr) minmax(0,1.45fr);gap:40px}.pet-form{min-width:0}.score-summary{display:flex;justify-content:space-between;align-items:center;margin:20px 0 12px;padding:14px 16px;border-radius:15px;color:#684425;background:#fff4e6}.score-summary strong{font-size:24px}.species-options{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;width:100%}.species-card{position:relative;display:flex;flex-direction:column;min-height:190px;padding:15px;border:1px solid #e7ded4;border-radius:18px;background:#fffdf9;cursor:pointer;transition:.2s}.species-card:hover{transform:translateY(-2px);box-shadow:0 10px 24px rgba(46,61,57,.08)}.species-card.selected{border-color:#c56f3a;box-shadow:0 0 0 2px rgba(197,111,58,.14)}.species-card.locked{background:#f8f8f7}.species-card-top{display:flex;align-items:center;justify-content:space-between}.species-icon{font-size:37px}.species-card>strong{margin-top:7px;color:#263b37}.species-card>p{flex:1;margin:5px 0;font-size:12px;line-height:1.45}.unlock-line{margin:7px 0;color:#7b6f66;font-size:11px}.species-card .el-button{margin-top:9px}.tier-premium{background:linear-gradient(145deg,#fff9ed,#f6ecff)}.message-enter-active,.message-leave-active{transition:.2s}.message-enter-from,.message-leave-to{opacity:0;transform:translateY(6px)}@keyframes float{50%{transform:translateY(-12px)}}@media(max-width:980px){.settings-card{grid-template-columns:1fr}.species-options{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:760px){.pet-dashboard,.settings-card{grid-template-columns:1fr}.pet-stage{min-height:270px}.interaction-grid{grid-template-columns:repeat(2,1fr)}.section-heading{align-items:flex-start;gap:14px}.pet-emoji{font-size:110px}}@media(max-width:520px){.species-options{grid-template-columns:1fr}}
</style>
