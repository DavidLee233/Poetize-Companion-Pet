const DEFAULT_AVATARS = Array.from({ length: 6 }, (_, index) => `/avatars/default-${index + 1}.svg`);

function avatarIndex(user) {
  const source = String(user?.id ?? user?.username ?? "companion");
  let hash = 0;
  for (const character of source) hash = (hash * 31 + character.codePointAt(0)) | 0;
  return Math.abs(hash) % DEFAULT_AVATARS.length;
}

export function defaultAvatarFor(user) {
  return DEFAULT_AVATARS[avatarIndex(user)];
}

export function resolveAvatar(user) {
  return user?.avatar?.trim() || defaultAvatarFor(user);
}
