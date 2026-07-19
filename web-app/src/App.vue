<template>
  <el-config-provider namespace="el">
    <div class="app-shell">
      <header class="topbar">
        <RouterLink class="brand" :to="{ name: 'home' }">
          <span class="brand-mark" aria-hidden="true">
            <span class="brand-orbit orbit-one"></span>
            <span class="brand-orbit orbit-two"></span>
            <span class="brand-core">P</span>
          </span>
          <div class="brand-copy">
            <strong>Poetize Companion</strong>
            <span>Community · Pet · Mood</span>
          </div>
        </RouterLink>

        <div class="topbar-actions">
          <RouterLink class="nav-link nav-articles" :to="{ name: 'home' }">
            <span class="nav-icon" aria-hidden="true">✒️</span><span>文章广场</span>
          </RouterLink>
          <RouterLink class="nav-link nav-photos" :to="{ name: 'photo-wall' }">
            <span class="nav-icon" aria-hidden="true">📷</span><span>照片墙</span>
          </RouterLink>
          <RouterLink class="nav-link nav-music" :to="{ name: 'music' }">
            <span class="nav-icon" aria-hidden="true">♫</span><span>音乐</span>
          </RouterLink>
          <RouterLink class="nav-link nav-pet" :to="{ name: 'pet' }">
            <span class="nav-icon" aria-hidden="true">🐾</span><span>宠物</span>
          </RouterLink>
          <el-dropdown trigger="click" @command="handleGameCommand">
            <button :class="['nav-link', 'nav-games', 'game-nav-trigger', { active: route.name === 'games' }]" type="button">
              <span class="nav-icon" aria-hidden="true">🎮</span><span>小游戏</span><span class="nav-arrow">⌄</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="FLAPPY">🦊 云端飞行</el-dropdown-item>
                <el-dropdown-item command="MEMORY">🧠 记忆翻牌</el-dropdown-item>
                <el-dropdown-item command="REACTION">⚡ 反应挑战</el-dropdown-item>
                <el-dropdown-item command="WHACK">🐹 森林打地鼠</el-dropdown-item>
                <el-dropdown-item command="CATCH">⭐ 接住星星</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <RouterLink class="nav-link nav-shop" :to="{ name: 'shop' }">
            <span class="nav-icon" aria-hidden="true">🛍️</span><span>发卡商城</span>
          </RouterLink>
          <el-button v-if="!user" type="primary" round @click="openLoginDialog">登录体验</el-button>
          <el-dropdown v-else trigger="click" @command="handleUserCommand">
            <button class="user-panel" type="button">
              <span class="user-avatar"><img :src="resolveAvatar(user)" alt="用户头像" /></span>
              <span class="user-meta">
                <strong>{{ user.username }}</strong>
                <span>已登录，点击展开</span>
              </span>
              <span class="chevron">▾</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="settings">个人设置</el-dropdown-item>
                <el-dropdown-item command="notifications">
                  <el-badge :value="notificationUnreadCount" :hidden="notificationUnreadCount === 0" :max="99">互动消息</el-badge>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="page-shell">
        <RouterView />
      </main>
      <footer class="site-footer">
        <span>Copyright © 2024-2026 小李pet 版权所有</span>
        <a href="https://beian.miit.gov.cn/" target="_blank" rel="noopener noreferrer">甘ICP备2024034859</a>
      </footer>
      <LoginDialog />
      <CompanionCharacter />
    </div>
  </el-config-provider>
</template>

<script setup>
import { ElMessage } from "element-plus";
import { onBeforeUnmount, onMounted, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import LoginDialog from "./components/LoginDialog.vue";
import CompanionCharacter from "./components/CompanionCharacter.vue";
import { initializeSession, logoutSession, openLoginDialog, user } from "./state/session";
import { clearNotificationCount, notificationUnreadCount, refreshNotificationUnreadCount } from "./state/notifications";
import { resolveAvatar } from "./utils/avatar";

const router = useRouter();
const route = useRoute();

let notificationTimer;
onMounted(async () => {
  await initializeSession();
  await startNotificationPolling(user.value);
});

async function startNotificationPolling(value) {
  window.clearInterval(notificationTimer);
  if (value) {
    await refreshNotificationUnreadCount();
    notificationTimer = window.setInterval(refreshNotificationUnreadCount, 30000);
  } else {
    clearNotificationCount();
  }
}

watch(user, startNotificationPolling);

onBeforeUnmount(() => window.clearInterval(notificationTimer));

async function handleUserCommand(command) {
  if (command === "settings") {
    await router.push({ name: "profile-settings" });
    return;
  }
  if (command === "notifications") {
    await router.push({ name: "notifications" });
    return;
  }
  if (command !== "logout") return;
  try {
    await logoutSession();
    await router.push({ name: "home" });
    ElMessage.success("已退出登录");
  } catch (error) {
    ElMessage.error(error.message || "退出登录失败");
  }
}

async function handleGameCommand(game) {
  await router.push({ name: "games", query: { game } });
}
</script>

<style scoped>
:global(body) {
  margin: 0;
  color: #1f2937;
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
  background: radial-gradient(circle at top left, rgba(255, 208, 173, 0.65), transparent 35%),
    linear-gradient(135deg, #fff7ef 0%, #f5fbff 100%);
}

:global(*) {
  box-sizing: border-box;
}

.app-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 24px 0;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 16px;
  padding: 10px 14px 10px 10px;
  border: 1px solid rgba(194, 106, 24, 0.1);
  border-radius: 24px;
  color: inherit;
  text-decoration: none;
  background: rgba(255, 255, 255, 0.6);
  box-shadow: 0 18px 40px rgba(148, 163, 184, 0.12);
  backdrop-filter: blur(14px);
}

.brand-mark {
  position: relative;
  width: 56px;
  height: 56px;
  display: grid;
  place-items: center;
  overflow: hidden;
  border-radius: 18px;
  background: radial-gradient(circle at 30% 30%, rgba(255, 244, 214, 0.95), transparent 42%),
    linear-gradient(135deg, #ffb86b, #ff8f5a 45%, #4f7cff);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.4), 0 14px 28px rgba(79, 124, 255, 0.2);
}

.brand-orbit {
  position: absolute;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 999px;
}

.orbit-one {
  width: 38px;
  height: 38px;
  transform: rotate(18deg);
}

.orbit-two {
  width: 48px;
  height: 24px;
  transform: rotate(-24deg);
}

.brand-core {
  position: relative;
  z-index: 1;
  color: #fffdf8;
  font-size: 22px;
  font-weight: 800;
  text-shadow: 0 4px 12px rgba(0, 0, 0, 0.18);
}

.brand-copy strong,
.brand-copy span,
.user-meta strong,
.user-meta span {
  display: block;
}

.brand-copy strong {
  font: 700 22px Georgia, "Microsoft YaHei", serif;
}

.brand-copy span,
.user-meta span {
  margin-top: 4px;
  color: #64748b;
  font-size: 13px;
}

.topbar-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 9px;
}

.nav-link {
  --nav-color: #c56f3a;
  --nav-soft: #fff3e8;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 42px;
  padding: 6px 11px 6px 7px;
  border: 1px solid transparent;
  border-radius: 16px;
  color: #475569;
  text-decoration: none;
  white-space: nowrap;
  transition: transform .2s ease, color .2s ease, background .2s ease, box-shadow .2s ease, border-color .2s ease;
}

.nav-link:hover,
.nav-link.router-link-active,
.nav-link.active {
  transform: translateY(-2px);
  border-color: color-mix(in srgb, var(--nav-color) 24%, transparent);
  color: var(--nav-color);
  background: var(--nav-soft);
  box-shadow: 0 10px 22px color-mix(in srgb, var(--nav-color) 14%, transparent);
}

.nav-icon {
  width: 29px;
  height: 29px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  overflow: hidden;
  border-radius: 10px;
  color: #fff;
  background: linear-gradient(145deg, color-mix(in srgb, var(--nav-color) 72%, #fff), var(--nav-color));
  box-shadow: inset 0 1px 0 rgba(255,255,255,.42), 0 5px 10px color-mix(in srgb, var(--nav-color) 20%, transparent);
  font-size: 15px;
  font-weight: 800;
  transition: transform .25s ease;
}

.nav-link:hover .nav-icon,
.nav-link.router-link-active .nav-icon,
.nav-link.active .nav-icon {
  transform: rotate(-7deg) scale(1.08);
}

.nav-articles { --nav-color: #c66e3a; --nav-soft: #fff2e7; }
.nav-photos { --nav-color: #d75f79; --nav-soft: #fff0f4; }
.nav-music { --nav-color: #7758c8; --nav-soft: #f3efff; }
.nav-pet { --nav-color: #2f8b73; --nav-soft: #eaf8f3; }
.nav-games { --nav-color: #277ea4; --nav-soft: #eaf7fc; }
.nav-shop { --nav-color: #b7791f; --nav-soft: #fff8df; }
.nav-arrow {
  margin-left: -3px;
  color: color-mix(in srgb, var(--nav-color) 70%, #94a3b8);
  font-size: 12px;
}

.game-nav-trigger {
  border: 1px solid transparent;
  background: transparent;
  font: inherit;
  cursor: pointer;
}

.user-panel {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px 8px 8px;
  border: 1px solid rgba(194, 106, 24, 0.12);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow: 0 14px 30px rgba(148, 163, 184, 0.12);
  cursor: pointer;
}

.user-avatar {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  color: #fff;
  font-weight: 800;
  background: linear-gradient(135deg, #f59e0b, #fb7185);
  overflow: hidden;
}

.user-avatar img { width: 100%; height: 100%; display: block; object-fit: cover; }

.user-meta {
  text-align: left;
}

.user-meta strong {
  font-size: 14px;
}

.chevron {
  color: #94a3b8;
}

.page-shell {
  flex: 1;
  padding: 24px;
}

.site-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 12px 20px 22px;
  color: #64748b;
  font-size: 14px;
  line-height: 1.6;
  text-align: center;
}

.site-footer a {
  color: #3b82f6;
  font-weight: 600;
  text-decoration: none;
}

.site-footer a:hover { color: #c56f3a; text-decoration: underline; }

:deep(.el-button--primary) {
  --el-button-bg-color: #c56f3a;
  --el-button-border-color: #c56f3a;
  --el-button-hover-bg-color: #ae5e30;
  --el-button-hover-border-color: #ae5e30;
}

@media (max-width: 1480px) and (min-width: 761px) {
  .topbar { align-items: flex-start; }
  .brand-copy span { display: none; }
  .nav-link { padding-right: 7px; }
  .nav-link > span:nth-child(2),
  .nav-arrow { display: none; }
}

@media (max-width: 760px) {
  .topbar {
    align-items: flex-start;
    padding: 14px 14px 0;
  }

  .brand {
    gap: 10px;
    padding-right: 10px;
  }

  .brand-mark {
    width: 46px;
    height: 46px;
  }

  .brand-copy strong {
    font-size: 17px;
  }

  .brand-copy span,
  .nav-link,
  .user-meta {
    display: none;
  }

  .page-shell {
    padding: 14px;
  }

  .site-footer { padding: 10px 14px 18px; font-size: 12px; }
}
</style>
