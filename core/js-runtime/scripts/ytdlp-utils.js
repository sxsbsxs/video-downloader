/**
 * JS Runtime utils for yt-dlp PoToken generation
 */
export const generatePoToken = (seed) => {
  return btoa(seed + Date.now());
};
