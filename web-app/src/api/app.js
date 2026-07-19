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

export function fetchOAuthProviders() {
  return http.get("/app/auth/oauth/providers");
}

export function startOAuthLogin(provider) {
  return http.post(`/app/auth/oauth/${provider.toLowerCase().replaceAll("_", "-")}/start`);
}

export function fetchOAuthResult(state) {
  return http.get("/app/auth/oauth/result", { params: { state } });
}

export function completeOAuthRegistration(payload) {
  return http.post("/app/auth/oauth/register", payload);
}

export function changePassword(payload) {
  return http.put("/app/auth/password", payload);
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

export function uploadProfileAvatar(file) {
  const formData = new FormData();
  formData.append("file", file);
  return http.post("/app/auth/profile/avatar", formData);
}

export function fetchMembershipPlans() {
  return http.get("/app/memberships/plans");
}

export function fetchMyMembership() {
  return http.get("/app/memberships/me");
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

export function fetchPhoto(id) {
  return http.get(`/app/photos/${id}`);
}

export function fetchMusicTracks() {
  return http.get("/app/music/tracks");
}

export function fetchShopStorefront() {
  return http.get("/app/shop/storefront");
}

export function createShopOrder(payload) {
  return http.post("/app/shop/orders", payload);
}

export function queryShopOrder(params) {
  return http.get("/app/shop/orders/query", { params });
}

export function fetchMyShopOrders() {
  return http.get("/app/shop/orders/mine");
}

export function fetchShopAccount() {
  return http.get("/app/shop/account");
}

export function requestShopCash(payload) {
  return http.post("/app/shop/account/cash", payload);
}

export function fetchPetSpecies() {
  return http.get("/app/pets/species");
}

export function redeemPetSpecies(code) {
  return http.post(`/app/pets/species/${code}/redeem`);
}

export function fetchMyPet() {
  return http.get("/app/pets/me");
}

export function updateMyPet(payload) {
  return http.put("/app/pets/me", payload);
}

export function interactWithPet(interactionType) {
  return http.post("/app/pets/me/interactions", { interactionType });
}

export function claimPetDailyCare() {
  return http.post("/app/pets/me/daily-care");
}

export function fetchGames() {
  return http.get("/app/games");
}

export function fetchGameLeaderboard(gameCode = "FLAPPY", size = 10) {
  return http.get("/app/games/leaderboard", { params: { gameCode, size } });
}

export function fetchMyGameScores(gameCode = "FLAPPY") {
  return http.get("/app/games/me/scores", { params: { gameCode } });
}

export function submitGameScore(payload) {
  return http.post("/app/games/scores", payload);
}

export function fetchNotifications(params) {
  return http.get("/app/notifications", { params });
}

export function fetchNotificationUnreadCount() {
  return http.get("/app/notifications/unread-count");
}

export function markNotificationRead(id) {
  return http.put(`/app/notifications/${id}/read`);
}

export function markAllNotificationsRead() {
  return http.put("/app/notifications/read-all");
}

export function togglePhotoLike(id) {
  return http.post(`/app/photos/${id}/like`);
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
