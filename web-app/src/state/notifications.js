import { ref } from "vue";
import { fetchNotificationUnreadCount } from "../api/app";

export const notificationUnreadCount = ref(0);

export async function refreshNotificationUnreadCount() {
  try {
    const data = await fetchNotificationUnreadCount();
    notificationUnreadCount.value = data?.count || 0;
  } catch {
    notificationUnreadCount.value = 0;
  }
}

export function clearNotificationCount() {
  notificationUnreadCount.value = 0;
}
