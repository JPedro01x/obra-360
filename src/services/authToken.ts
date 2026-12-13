const ACCESS_TOKEN_KEY = 'obra360_access_token';

export function getAccessToken(): string | null {
  try {
    const remembered = localStorage.getItem(ACCESS_TOKEN_KEY);
    if (remembered) return remembered;
  } catch {
    // Storage can be unavailable in private browsing; session storage may still work.
  }
  try {
    return sessionStorage.getItem(ACCESS_TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setAccessToken(token: string, remember: boolean): void {
  clearAccessToken();
  try {
    if (remember) localStorage.setItem(ACCESS_TOKEN_KEY, token);
    else sessionStorage.setItem(ACCESS_TOKEN_KEY, token);
  } catch {
    try {
      sessionStorage.setItem(ACCESS_TOKEN_KEY, token);
    } catch {
      // The next API request will show an authentication error if storage is unavailable.
    }
  }
}

export function clearAccessToken(): void {
  try { localStorage.removeItem(ACCESS_TOKEN_KEY); } catch { /* Storage may be unavailable. */ }
  try { sessionStorage.removeItem(ACCESS_TOKEN_KEY); } catch { /* Storage may be unavailable. */ }
}
