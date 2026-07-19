<template>
  <div class="reaction-stage" :class="phase" @click="tap">
    <div class="reaction-copy">
      <span>{{ icon }}</span><h2>{{ title }}</h2><p>{{ message }}</p>
      <button v-if="phase==='ready'||phase==='over'" type="button" @click.stop="start">{{phase==='over'?'再测一次':'开始测试'}}</button>
    </div>
    <div class="rounds"><i v-for="n in 5" :key="n" :class="{done:n<=results.length}"></i></div>
  </div>
</template>
<script setup>
import{computed,onBeforeUnmount,ref}from"vue";const props=defineProps({config:{type:Object,required:true}});const emit=defineEmits(["finished"]);const phase=ref("ready"),round=ref(0),results=ref([]),lastMs=ref(0);let timeout=0,signalAt=0,started=0;
const icon=computed(()=>({ready:"⚡",waiting:"⏳",signal:"🟢",result:"✨",early:"🙈",over:"🏁"})[phase.value]);const title=computed(()=>phase.value==='signal'?'现在点击！':phase.value==='waiting'?'等待绿色信号':phase.value==='over'?`平均 ${average()} ms`:phase.value==='early'?'点早了':phase.value==='result'?`${lastMs.value} ms`:'反应挑战');const message=computed(()=>phase.value==='over'?`完成 5 轮，获得 ${score()} 分。`:phase.value==='result'?'准备进入下一轮。':phase.value==='early'?'这一轮重新来，耐心等信号。':'点击绿色区域，灰色等待时不要操作。');
function start(){clearTimeout(timeout);phase.value="waiting";round.value=1;results.value=[];started=Date.now();schedule()}
function schedule(){phase.value="waiting";const delay=800+Math.random()*(700+props.config.gravity*20);timeout=setTimeout(()=>{phase.value="signal";signalAt=performance.now()},delay)}
function tap(){if(phase.value==='waiting'){clearTimeout(timeout);phase.value="early";timeout=setTimeout(schedule,800);return}if(phase.value!=='signal')return;lastMs.value=Math.round(performance.now()-signalAt);results.value.push(lastMs.value);phase.value="result";if(results.value.length===5){timeout=setTimeout(finish,550)}else{round.value++;timeout=setTimeout(schedule,700)}}
function average(){return results.value.length?Math.round(results.value.reduce((a,b)=>a+b,0)/results.value.length):0}function score(){return Math.max(1,Math.min(10,Math.round(12-average()/80)))}function finish(){phase.value="over";emit("finished",{score:score(),durationSeconds:Math.max(1,Math.ceil((Date.now()-started)/1000))})}onBeforeUnmount(()=>clearTimeout(timeout));
</script>
<style scoped>
.reaction-stage{position:relative;min-height:460px;display:grid;place-items:center;border-radius:28px;text-align:center;cursor:pointer;transition:.25s;background:#e8edf0}.reaction-stage.signal{background:#9ee6bd}.reaction-stage.early{background:#ffd6cf}.reaction-stage.result{background:#dcefff}.reaction-copy>span{font-size:72px}.reaction-copy h2{margin:12px 0 8px;color:#183b42;font-size:34px}.reaction-copy p{color:#5f7478}.reaction-copy button{margin-top:12px;padding:12px 26px;border:0;border-radius:999px;color:#fff;background:#c66e3a;font:inherit;font-weight:700;cursor:pointer}.rounds{position:absolute;bottom:28px;display:flex;gap:10px}.rounds i{width:12px;height:12px;border-radius:50%;background:rgba(37,64,68,.2)}.rounds i.done{background:#c66e3a}
</style>
