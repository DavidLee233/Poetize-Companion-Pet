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

export function updateUserPassword(payload) {
  return http.put("/admin/users/password", payload);
}

export function resetUserPassword(userId) {
  return http.put(`/admin/users/${userId}/password/reset`);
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

export function fetchPhotoWall(params) {
  return http.get("/admin/photos", { params });
}

export function uploadPhotoWall(formData) {
  return http.post("/admin/photos", formData, {
    headers: { "Content-Type": "multipart/form-data" }
  });
}

export function updatePhotoAudit(id, payload) {
  return http.put(`/admin/photos/${id}/audit`, payload);
}

export function deletePhotoWall(id) {
  return http.delete(`/admin/photos/${id}`);
}

export function fetchMusicTracks(params) {
  return http.get("/admin/music", { params });
}

export function uploadMusicTrack(formData) {
  return http.post("/admin/music", formData, {
    headers: { "Content-Type": "multipart/form-data" }
  });
}

export function updateMusicTrack(id, payload) {
  return http.put(`/admin/music/${id}`, payload);
}

export function deleteMusicTrack(id) {
  return http.delete(`/admin/music/${id}`);
}

export function fetchPetSpeciesConfigs() {
  return http.get("/admin/pets/species");
}

export function updatePetSpeciesConfig(code, payload) {
  return http.put(`/admin/pets/species/${code}`, payload);
}

export function fetchGameConfigs() {
  return http.get("/admin/games");
}

export function updateGameConfig(code, payload) {
  return http.put(`/admin/games/${code}`, payload);
}

export function fetchGameScores(params) {
  return http.get("/admin/games/scores", { params });
}

export function deleteGameScore(id) {
  return http.delete(`/admin/games/scores/${id}`);
}

export function fetchShopDashboard() {
  return http.get("/admin/shop/dashboard");
}

export function fetchShopResource(resource, params) {
  return http.get(`/admin/shop/${resource}`, { params });
}

export function createShopResource(resource, payload) {
  return http.post(`/admin/shop/${resource}`, payload);
}

export function updateShopResource(resource, id, payload) {
  return http.put(`/admin/shop/${resource}/${id}`, payload);
}

export function deleteShopResource(resource, id) {
  return http.delete(`/admin/shop/${resource}/${id}`);
}

export function importShopCards(payload) {
  return http.post("/admin/shop/cards/import", payload);
}

export function uploadShopImage(formData) {
  return http.post("/admin/shop/assets/images", formData, { headers: { "Content-Type": "multipart/form-data" } });
}

export function fetchVerificationDeliveryConfig() {
  return http.get("/admin/verification-delivery");
}

export function updateVerificationDeliveryConfig(payload) {
  return http.put("/admin/verification-delivery", payload);
}

export function testVerificationDelivery(payload) {
  return http.post("/admin/verification-delivery/test", payload);
}

export function fetchOAuthProviderConfigs() {
  return http.get("/admin/oauth-providers");
}

export function updateOAuthProviderConfig(provider, payload) {
  return http.put(`/admin/oauth-providers/${provider.toLowerCase().replaceAll("_", "-")}`, payload);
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
