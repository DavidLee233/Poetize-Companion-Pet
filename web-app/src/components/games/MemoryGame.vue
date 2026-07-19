<template>
  <div class="memory-stage">
    <div class="status"><span>步数 <b>{{ moves }}</b></span><span>配对 <b>{{ matched }}/6</b></span><span>用时 <b>{{ elapsed }}s</b></span></div>
    <div class="cards">
      <button v-for="card in cards" :key="card.id" type="button" :class="{open:card.open||card.matched,matched:card.matched}" :disabled="locked||card.open||card.matched||state!=='playing'" @click="flip(card)"><span>{{ card.open||card.matched?card.icon:"?" }}</span></button>
    </div>
    <div v-if="state !== 'playing'" class="overlay"><span>{{state==='over'?'🎉':'🧠'}}</span><h2>{{state==='over'?`${moves} 步完成配对`:'记忆翻牌'}}</h2><p>记住伙伴的位置，找出全部 6 对卡片。</p><button type="button" @click="start">{{state==='over'?'再玩一次':'开始挑战'}}</button></div>
  </div>
</template>
<script setup>
import{onBeforeUnmount,ref}from"vue";defineProps({config:{type:Object,required:true}});const emit=defineEmits(["finished"]);const icons=["🐱","🦊","🐼","🐰","🐸","🐧"];const state=ref("ready"),cards=ref([]),moves=ref(0),matched=ref(0),elapsed=ref(0),locked=ref(false);let timer=0,started=0,opened=[];
function shuffle(items){return items.sort(()=>Math.random()-.5)}function build(){cards.value=shuffle(icons.flatMap((icon,i)=>[{id:`${i}a`,icon,open:false,matched:false},{id:`${i}b`,icon,open:false,matched:false}]))}
function start(){clearInterval(timer);build();moves.value=0;matched.value=0;elapsed.value=0;opened=[];locked.value=false;state.value="playing";started=Date.now();timer=setInterval(()=>elapsed.value=Math.floor((Date.now()-started)/1000),1000)}
function flip(card){card.open=true;opened.push(card);if(opened.length<2)return;moves.value++;const[a,b]=opened;if(a.icon===b.icon){a.matched=b.matched=true;matched.value++;opened=[];if(matched.value===6)finish()}else{locked.value=true;setTimeout(()=>{a.open=b.open=false;opened=[];locked.value=false},650)}}
function finish(){clearInterval(timer);elapsed.value=Math.max(1,Math.ceil((Date.now()-started)/1000));state.value="over";emit("finished",{score:6,durationSeconds:elapsed.value})}build();onBeforeUnmount(()=>clearInterval(timer));
</script>
<style scoped>
.memory-stage{position:relative;min-height:460px;padding:24px;border-radius:28px;background:linear-gradient(145deg,#fff2d9,#d9f0ea)}.status{display:flex;justify-content:center;gap:12px;margin-bottom:20px}.status span{padding:8px 14px;border-radius:999px;background:rgba(255,255,255,.8);color:#64748b}.status b{color:#c66e3a}.cards{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;max-width:560px;margin:auto}.cards button{aspect-ratio:1;border:0;border-radius:18px;color:white;background:linear-gradient(145deg,#5b8f82,#376b62);font:700 30px sans-serif;cursor:pointer;box-shadow:0 8px 18px rgba(43,86,77,.16);transition:.2s}.cards button.open,.cards button.matched{color:#243b34;background:#fff}.cards button.matched{outline:3px solid #89cbb7}.overlay{position:absolute;inset:0;display:grid;place-content:center;justify-items:center;text-align:center;border-radius:28px;background:rgba(255,255,255,.82);backdrop-filter:blur(5px)}.overlay>span{font-size:58px}.overlay h2{margin:8px}.overlay p{color:#64748b}.overlay button{padding:12px 26px;border:0;border-radius:999px;color:#fff;background:#c66e3a;font:inherit;font-weight:700;cursor:pointer}@media(max-width:600px){.cards{grid-template-columns:repeat(3,1fr)}.memory-stage{min-height:530px}}
</style>
