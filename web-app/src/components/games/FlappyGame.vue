<template>
  <div class="game-stage">
    <canvas ref="canvasRef" width="760" height="460" tabindex="0" aria-label="云端飞行，点击或按空格跳跃" @click="act" @keydown.space.prevent="act"></canvas>
    <div v-if="state !== 'playing'" class="overlay">
      <span>{{ state === "over" ? "💫" : "🦊" }}</span>
      <h2>{{ state === "over" ? `本局 ${score} 分` : "准备起飞" }}</h2>
      <p>点击画布或按空格控制跳跃。</p>
      <button type="button" @click.stop="start">{{ state === "over" ? "再玩一次" : "开始游戏" }}</button>
    </div>
    <b v-if="state === 'playing'" class="score">{{ score }}</b>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from "vue";
const props = defineProps({ config: { type: Object, required: true } });
const emit = defineEmits(["finished"]);
const W=760,H=460,X=165;const canvasRef=ref(null);const state=ref("ready");const score=ref(0);
let frame=0,last=0,started=0,bird={y:220,v:0},pipes=[];
const settings=()=>({gravity:props.config.gravity*10,jump:-props.config.jumpStrength*4,speed:props.config.obstacleSpeed*60,gap:props.config.gapSize});
function reset(){bird={y:220,v:0};pipes=[{x:620,c:220,passed:false},{x:940,c:170,passed:false}];score.value=0;draw()}
function start(){cancelAnimationFrame(frame);reset();state.value="playing";started=performance.now();last=started;canvasRef.value?.focus();frame=requestAnimationFrame(loop)}
function act(){if(state.value!=="playing")start();else bird.v=settings().jump}
function loop(time){if(state.value!=="playing")return;const dt=Math.min((time-last)/1000,.034);last=time;const s=settings();bird.v+=s.gravity*dt;bird.y+=bird.v*dt;pipes.forEach(p=>{p.x-=s.speed*dt;if(!p.passed&&p.x+62<X){p.passed=true;score.value++}});if(pipes[0].x< -80){pipes.shift();pipes.push({x:pipes[pipes.length-1].x+320,c:125+Math.random()*210,passed:false})}if(hit(s.gap)){finish();return}draw();frame=requestAnimationFrame(loop)}
function hit(gap){if(bird.y<18||bird.y>H-32)return true;return pipes.some(p=>X+19>p.x&&X-19<p.x+62&&(bird.y-17<p.c-gap/2||bird.y+17>p.c+gap/2))}
function finish(){state.value="over";cancelAnimationFrame(frame);draw();emit("finished",{score:score.value,durationSeconds:Math.max(1,Math.ceil((performance.now()-started)/1000))})}
function draw(){const ctx=canvasRef.value?.getContext("2d");if(!ctx)return;const sky=ctx.createLinearGradient(0,0,0,H);sky.addColorStop(0,"#bde8f4");sky.addColorStop(1,"#fff1d6");ctx.fillStyle=sky;ctx.fillRect(0,0,W,H);ctx.fillStyle="rgba(255,255,255,.72)";[[80,80,90],[350,105,120],[650,65,80]].forEach(([x,y,w])=>{ctx.beginPath();ctx.ellipse(x,y,w,26,0,0,Math.PI*2);ctx.fill()});const gap=settings().gap;pipes.forEach(p=>{const top=p.c-gap/2,bottom=p.c+gap/2;ctx.fillStyle="#5aa78e";ctx.fillRect(p.x,0,62,top);ctx.fillRect(p.x,bottom,62,H-bottom);ctx.fillStyle="#78c0a7";ctx.fillRect(p.x-7,top-18,76,18);ctx.fillRect(p.x-7,bottom,76,18)});ctx.save();ctx.translate(X,bird.y);ctx.rotate(Math.max(-.35,Math.min(.65,bird.v/700)));ctx.font="38px sans-serif";ctx.textAlign="center";ctx.textBaseline="middle";ctx.fillText("🦊",0,0);ctx.restore();ctx.fillStyle="#d8b77d";ctx.fillRect(0,H-18,W,18)}
onMounted(async()=>{await nextTick();reset()});onBeforeUnmount(()=>cancelAnimationFrame(frame));
</script>

<style scoped>
.game-stage{position:relative;overflow:hidden;border-radius:28px;background:#d7eef3}.game-stage canvas{display:block;width:100%;height:auto;aspect-ratio:760/460;outline:none;cursor:pointer}.overlay{position:absolute;inset:0;display:grid;place-content:center;justify-items:center;text-align:center;background:rgba(24,54,63,.18);backdrop-filter:blur(2px)}.overlay span{font-size:58px}.overlay h2{margin:8px 0;color:#173947;font-size:32px}.overlay p{margin:0 0 20px;color:#345866}.overlay button{padding:12px 26px;border:0;border-radius:999px;color:#fff;background:#c66e3a;font:inherit;font-weight:700;cursor:pointer}.score{position:absolute;top:20px;left:50%;transform:translateX(-50%);color:white;font:800 44px Georgia;text-shadow:0 3px 10px rgba(0,0,0,.3)}
</style>
