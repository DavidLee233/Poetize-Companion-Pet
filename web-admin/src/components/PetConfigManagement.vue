<template>
  <section class="panel-stack">
    <el-card class="data-card" shadow="never">
      <template #header><div><strong>宠物形态配置</strong><p>控制主站可领养的形态、展示名称和排序。</p></div></template>
      <el-table :data="configs" v-loading="loading" row-key="speciesCode">
        <el-table-column label="形态" width="150"><template #default="{row}"><span class="species-name"><b>{{ emoji(row.speciesCode) }}</b>{{ row.speciesCode }}</span></template></el-table-column>
        <el-table-column label="展示名称" min-width="180"><template #default="{row}"><el-input v-model="row.displayName" maxlength="64" /></template></el-table-column>
        <el-table-column label="说明" min-width="280"><template #default="{row}"><el-input v-model="row.description" maxlength="255" /></template></el-table-column>
        <el-table-column label="档位" width="130"><template #default="{row}"><el-select v-model="row.unlockTier" @change="value=>onTierChange(row,value)"><el-option label="低级" value="BASIC"/><el-option label="中级" value="INTERMEDIATE"/><el-option label="高级" value="ADVANCED"/><el-option label="付费级" value="PREMIUM"/></el-select></template></el-table-column>
        <el-table-column label="所需综合积分" width="150"><template #default="{row}"><el-input-number v-model="row.requiredScore" :min="0" :disabled="row.membershipOnly" controls-position="right" /></template></el-table-column>
        <el-table-column label="会员专属" width="100"><template #default="{row}"><el-switch v-model="row.membershipOnly" @change="value=>onMembershipOnlyChange(row,value)" /></template></el-table-column>
        <el-table-column label="排序" width="120"><template #default="{row}"><el-input-number v-model="row.sortOrder" controls-position="right" /></template></el-table-column>
        <el-table-column label="启用" width="90"><template #default="{row}"><el-switch v-model="row.enabled" /></template></el-table-column>
        <el-table-column label="操作" width="100"><template #default="{row}"><el-button link type="primary" :loading="savingCode === row.speciesCode" @click="save(row)">保存</el-button></template></el-table-column>
      </el-table>
    </el-card>
  </section>
</template>

<script setup>
import { ElMessage } from "element-plus";
import { onMounted, ref } from "vue";
import { fetchPetSpeciesConfigs, updatePetSpeciesConfig } from "../api/admin";
const configs=ref([]);const loading=ref(false);const savingCode=ref("");
async function load(){loading.value=true;try{configs.value=(await fetchPetSpeciesConfigs())||[]}catch(error){ElMessage.error(error.message||"宠物配置加载失败")}finally{loading.value=false}}
async function save(row){savingCode.value=row.speciesCode;try{await updatePetSpeciesConfig(row.speciesCode,{displayName:row.displayName,description:row.description||"",enabled:row.enabled,sortOrder:row.sortOrder,unlockTier:row.unlockTier,requiredScore:row.requiredScore||0,membershipOnly:row.membershipOnly});ElMessage.success("宠物配置已保存")}catch(error){ElMessage.error(error.message||"保存失败")}finally{savingCode.value=""}}
function onMembershipOnlyChange(row,value){if(value){row.unlockTier="PREMIUM";row.requiredScore=0}}
function onTierChange(row,value){row.membershipOnly=value==="PREMIUM";if(row.membershipOnly)row.requiredScore=0}
function emoji(code){return({CAT:"🐱",BUNNY:"🐰",FOX:"🦊",SLIME:"☁️",OWL:"🦉",DRAGON:"🐲",PHOENIX:"🔥",UNICORN:"🦄",CELESTIAL_KOI:"🐟"})[code]||"🐾"}onMounted(load);
</script>

<style scoped>.panel-stack{display:grid;gap:18px}.data-card{border:1px solid #e1ded3;border-radius:18px;background:rgba(255,255,255,.84)}p{margin:5px 0 0;color:#919995;font-size:12px}.species-name{display:flex;align-items:center;gap:10px}.species-name b{font-size:26px}</style>
