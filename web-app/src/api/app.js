import http from "./http";

export function loginByPassword(payload) {
  return http.post("/app/auth/login/password", payload);
}

export function loginByCode(payload) {
  return http.post("/app/auth/login/code", payload);
}

export function registerAccount(payload) {
  return http.post("/app/auth/register", payload);
}

export function sendVerificationCode(payload) {
  return http.post("/app/auth/send-code", payload);
}

export function resetPassword(payload) {
  return http.post("/app/auth/password/reset", payload);
}

export function logout() {
  return http.post("/app/auth/logout");
}

export function fetchMe() {
  return http.get("/app/auth/me");
}

export function updateProfile(payload) {
  return http.put("/app/auth/profile", payload);
}

export function fetchArticles(params) {
  return http.get("/app/articles", { params });
}

export function fetchArticleDetail(id) {
  return http.get(`/app/articles/${id}`);
}

export function fetchSortInfo() {
  return http.get("/app/categories/sort-info");
}

export function fetchPhotos(params) {
  return http.get("/app/photos", { params });
}

export function fetchMyPhotos() {
  return http.get("/app/photos/mine");
}

export function uploadPhoto(formData) {
  return http.post("/app/photos", formData, {
    headers: { "Content-Type": "multipart/form-data" }
  });
}

export function deleteMyPhoto(id) {
  return http.delete(`/app/photos/${id}`);
}

export function fetchComments(params) {
  return http.get("/app/comments", { params });
}

export function createComment(payload) {
  return http.post("/app/comments", payload);
}

export function deleteComment(id) {
  return http.delete(`/app/comments/${id}`);
}

export function toggleArticleLike(id) {
  return http.post(`/app/articles/${id}/like`);
}

export function toggleArticleReaction(id, reactionType) {
  return http.post(`/app/articles/${id}/reactions`, { reactionType });
}

export function toggleCommentLike(id) {
  return http.post(`/app/comments/${id}/like`);
}
