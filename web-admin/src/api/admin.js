import http from "./http";

export function adminLogin(payload) {
  return http.post("/admin/auth/login", payload);
}

export function fetchUsers(params) {
  return http.get("/admin/users", { params });
}

export function updateUserStatus(payload) {
  return http.put("/admin/users/status", payload);
}

export function updateUserType(payload) {
  return http.put("/admin/users/type", payload);
}

export function updateUserLevel(payload) {
  return http.put("/admin/users/level", payload);
}

export function updateUserProfile(payload) {
  return http.put("/admin/users/profile", payload);
}

export function fetchUserArticles(params) {
  return http.get("/admin/articles/user", { params });
}

export function fetchBossArticles(params) {
  return http.get("/admin/articles/boss", { params });
}

export function fetchArticleDetail(id) {
  return http.get(`/admin/articles/${id}`);
}

export function updateArticle(id, payload) {
  return http.put(`/admin/articles/${id}`, payload);
}

export function deleteArticle(id) {
  return http.delete(`/admin/articles/${id}`);
}

export function updateOwnArticleStatus(id, payload) {
  return http.put(`/admin/articles/${id}/self-status`, payload);
}

export function updateBossArticleStatus(id, payload) {
  return http.put(`/admin/articles/${id}/status`, payload);
}

export function fetchUserComments(params) {
  return http.get("/admin/comments/user", { params });
}

export function fetchBossComments(params) {
  return http.get("/admin/comments/boss", { params });
}

export function deleteUserComment(id) {
  return http.delete(`/admin/comments/user/${id}`);
}

export function deleteBossComment(id) {
  return http.delete(`/admin/comments/boss/${id}`);
}

export function fetchCategoryBundle() {
  return http.get("/admin/categories/bundle");
}

export function createSort(payload) {
  return http.post("/admin/categories/sorts", payload);
}

export function updateSort(id, payload) {
  return http.put(`/admin/categories/sorts/${id}`, payload);
}

export function deleteSort(id) {
  return http.delete(`/admin/categories/sorts/${id}`);
}

export function createLabel(payload) {
  return http.post("/admin/categories/labels", payload);
}

export function updateLabel(id, payload) {
  return http.put(`/admin/categories/labels/${id}`, payload);
}

export function deleteLabel(id) {
  return http.delete(`/admin/categories/labels/${id}`);
}
