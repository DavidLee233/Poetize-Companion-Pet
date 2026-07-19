import { createRouter, createWebHistory } from "vue-router";
import HomeView from "../views/HomeView.vue";
import ArticleDetailView from "../views/ArticleDetailView.vue";
import ProfileSettingsView from "../views/ProfileSettingsView.vue";
import PhotoWallView from "../views/PhotoWallView.vue";
import MusicView from "../views/MusicView.vue";
import PetView from "../views/PetView.vue";
import GameView from "../views/GameView.vue";
import NotificationView from "../views/NotificationView.vue";
import ShopView from "../views/ShopView.vue";

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/",
      name: "home",
      component: HomeView
    },
    {
      path: "/articles/:id",
      name: "article-detail",
      component: ArticleDetailView,
      props: true
    },
    {
      path: "/photos",
      name: "photo-wall",
      component: PhotoWallView
    },
    {
      path: "/music",
      name: "music",
      component: MusicView
    },
    {
      path: "/pet",
      name: "pet",
      component: PetView
    },
    {
      path: "/games",
      name: "games",
      component: GameView
    },
    {
      path: "/shop",
      name: "shop",
      component: ShopView
    },
    {
      path: "/settings/profile",
      name: "profile-settings",
      component: ProfileSettingsView
    },
    {
      path: "/settings/notifications",
      name: "notifications",
      component: NotificationView
    }
  ],
  scrollBehavior() {
    return { top: 0 };
  }
});

export default router;
