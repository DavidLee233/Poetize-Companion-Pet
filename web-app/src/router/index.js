import { createRouter, createWebHistory } from "vue-router";
import HomeView from "../views/HomeView.vue";
import ArticleDetailView from "../views/ArticleDetailView.vue";
import ProfileSettingsView from "../views/ProfileSettingsView.vue";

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
      path: "/settings/profile",
      name: "profile-settings",
      component: ProfileSettingsView
    }
  ],
  scrollBehavior() {
    return { top: 0 };
  }
});

export default router;
