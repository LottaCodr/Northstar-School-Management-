// Thin API client: bearer-token auth, JSON errors matching the backend's
// ApiError contract, and a network-failure signal the UI uses to enter demo mode.

const SESSION_KEY = 'northstar.session';

export class ApiError extends Error {
  constructor(status, message, { fields = {}, network = false } = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
    this.network = network;
  }
}

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY));
  } catch {
    return null;
  }
}

export function saveSession(session) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY);
}

// --- API availability broadcast (drives the "demo mode" banner) ---
const listeners = new Set();
let apiDown = false;
export function isApiDown() {
  return apiDown;
}
export function onApiModeChange(fn) {
  listeners.add(fn);
  return () => listeners.delete(fn);
}
function setApiDown(value) {
  if (apiDown === value) return;
  apiDown = value;
  listeners.forEach((fn) => fn(value));
}

export async function apiFetch(path, { method = 'GET', body } = {}) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const session = getSession();
  if (session?.token) headers.Authorization = `Bearer ${session.token}`;

  let response;
  try {
    response = await fetch(path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    setApiDown(true);
    throw new ApiError(0, 'Cannot reach the API — showing sample data', { network: true });
  }
  setApiDown(false);

  if (response.status === 204) return null;
  const text = await response.text();
  let data = null;
  try {
    if (text) data = JSON.parse(text);
  } catch {
    // Non-JSON body — leave data as null.
  }
  if (!response.ok) {
    if (response.status === 401) clearSession();
    throw new ApiError(response.status, data?.message || `Request failed (${response.status})`, { fields: data?.fields });
  }
  return data;
}

export async function apiLogin(username, password) {
  const result = await apiFetch('/api/v1/auth/login', { method: 'POST', body: { username, password } });
  return {
    token: result.token,
    username: result.username,
    displayName: result.displayName,
    role: result.role,
    demo: false,
  };
}

/** Offline session used when the API is unreachable — full access against sample data. */
export function demoSession(username = 'demo') {
  return { token: null, username, displayName: 'Demo User', role: 'ADMIN', demo: true };
}
