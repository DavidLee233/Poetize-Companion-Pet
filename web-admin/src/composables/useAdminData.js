import { reactive } from "vue";
import {
  createLabel,
  createSort,
  deleteBossComment,
  deleteLabel,
  deletePhotoWall,
  deleteSort,
  fetchBossArticles,
  fetchBossComments,
  fetchCategoryBundle,
  fetchPhotoWall,
  fetchUsers,
  updateBossArticleStatus,
  updateLabel,
  updatePhotoAudit,
  updateSort,
  updateUserLevel,
  updateUserStatus,
  updateUserType
} from "../api/admin";

export function useAdminData() {
  const state = reactive({
    users: [],
    userTotal: 0,
    articles: [],
    articleTotal: 0,
    comments: [],
    commentTotal: 0,
    photos: [],
    photoTotal: 0,
    sorts: [],
    labels: [],
    loadingUsers: false,
    loadingArticles: false,
    loadingComments: false,
    loadingPhotos: false,
    loadingCategories: false
  });

  async function loadUsers(params = { page: 1, size: 10 }) {
    state.loadingUsers = true;
    try {
      const data = await fetchUsers(params);
      state.users = data.records;
      state.userTotal = data.total;
    } finally {
      state.loadingUsers = false;
    }
  }

  async function loadArticles(params = { page: 1, size: 10 }) {
    state.loadingArticles = true;
    try {
      const data = await fetchBossArticles(params);
      state.articles = data.records;
      state.articleTotal = data.total;
    } finally {
      state.loadingArticles = false;
    }
  }

  async function loadComments(params = { page: 1, size: 10, commentType: "ARTICLE" }) {
    state.loadingComments = true;
    try {
      const data = await fetchBossComments(params);
      state.comments = data.records;
      state.commentTotal = data.total;
    } finally {
      state.loadingComments = false;
    }
  }

  async function loadPhotos(params = { page: 1, size: 12 }) {
    state.loadingPhotos = true;
    try {
      const data = await fetchPhotoWall(params);
      state.photos = data.records;
      state.photoTotal = data.total;
    } finally {
      state.loadingPhotos = false;
    }
  }

  async function loadCategories() {
    state.loadingCategories = true;
    try {
      const data = await fetchCategoryBundle();
      state.sorts = data.sorts;
      state.labels = data.labels;
    } finally {
      state.loadingCategories = false;
    }
  }

  async function changeUserStatus(userId, enabled) {
    await updateUserStatus({ userId, enabled });
  }

  async function changeUserType(userId, userType) {
    await updateUserType({ userId, userType });
  }

  async function changeUserLevel(userId, userLevel) {
    await updateUserLevel({ userId, userLevel });
  }

  async function changeArticleStatus(id, payload) {
    await updateBossArticleStatus(id, payload);
  }

  async function changePhotoAudit(id, payload) {
    await updatePhotoAudit(id, payload);
  }

  async function removePhoto(id) {
    await deletePhotoWall(id);
  }

  async function removeComment(id) {
    await deleteBossComment(id);
  }

  async function saveSort(sort) {
    if (sort.id) {
      const { id, ...payload } = sort;
      await updateSort(id, payload);
      return;
    }
    await createSort(sort);
  }

  async function removeSort(id) {
    await deleteSort(id);
  }

  async function saveLabel(label) {
    if (label.id) {
      const { id, ...payload } = label;
      await updateLabel(id, payload);
      return;
    }
    await createLabel(label);
  }

  async function removeLabel(id) {
    await deleteLabel(id);
  }

  return {
    state,
    loadUsers,
    loadArticles,
    loadComments,
    loadPhotos,
    loadCategories,
    changeUserStatus,
    changeUserType,
    changeUserLevel,
    changeArticleStatus,
    changePhotoAudit,
    removePhoto,
    removeComment,
    saveSort,
    removeSort,
    saveLabel,
    removeLabel
  };
}
