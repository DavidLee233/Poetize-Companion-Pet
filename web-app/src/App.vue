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
          <RouterLink class="nav-link" :to="{ name: 'home' }">文章广场</RouterLink>
          <RouterLink class="nav-link" :to="{ name: 'profile-settings' }">个人设置</RouterLink>
          <el-button v-if="!user" type="primary" round @click="openLoginDialog">登录体验</el-button>
          <el-dropdown v-else trigger="click" @command="handleUserCommand">
            <button class="user-panel" type="button">
              <span class="user-avatar">{{ user.username?.slice(0, 1) }}</span>
              <span class="user-meta">
                <strong>{{ user.username }}</strong>
                <span>已登录，点击展开</span>
              </span>
              <span class="chevron">▾</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="settings">个人设置</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="page-shell">
        <RouterView />
      </main>
      <LoginDialog />
    </div>
  </el-config-provider>
</template>

<script setup>
import { ElMessage } from "element-plus";
import { onMounted } from "vue";
import { useRouter } from "vue-router";
import LoginDialog from "./components/LoginDialog.vue";
import { initializeSession, logoutSession, openLoginDialog, user } from "./state/session";

const router = useRouter();

onMounted(initializeSession);

async function handleUserCommand(command) {
  if (command === "settings") {
    await router.push({ name: "profile-settings" });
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
  gap: 14px;
}

.nav-link {
  color: #475569;
  text-decoration: none;
}

.nav-link:hover {
  color: #c56f3a;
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
}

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
  padding: 24px;
}

:deep(.el-button--primary) {
  --el-button-bg-color: #c56f3a;
  --el-button-border-color: #c56f3a;
  --el-button-hover-bg-color: #ae5e30;
  --el-button-hover-border-color: #ae5e30;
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
}
</style>
