/**
 * Talking to the Spring Boot backend.
 * VITE_API_URL = backend address, e.g. https://rsvediq-backend.onrender.com
 * Leave it empty when the backend serves this frontend itself (same address).
 */
export const API = String(import.meta.env.VITE_API_URL || '').replace(/\/+$/, '');

/**
 * Website address, used by the admin panel for "View website" links.
 * VITE_SITE_URL = e.g. https://rsvediqinternational.com — empty = same address as the admin.
 */
export const SITE = String(import.meta.env.VITE_SITE_URL || '').replace(/\/+$/, '');
export const siteUrl = path => SITE + path;

/** Photos uploaded in the admin panel live on the backend (/media/...). */
export const mediaUrl = u => (!u ? '' : u.startsWith('/media/') ? API + u : u);

/** Full address of a backend page, e.g. /quote/abc → https://backend/quote/abc */
export const backendUrl = path => (API || window.location.origin) + path;

export class ApiError extends Error {
  constructor(message, status, fields) {
    super(message);
    this.status = status;
    this.fields = fields || {};
  }
}

/**
 * fetch() wrapper: JSON in, JSON out, friendly errors.
 * options: { body, token, raw, signal }
 */
export async function request(method, path, { body, token, raw = false, signal } = {}) {
  const headers = {};
  if (token) headers.Authorization = 'Bearer ' + token;
  let payload;
  if (body instanceof FormData) payload = body;
  else if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  let res;
  try {
    res = await fetch(API + path, { method, headers, body: payload, signal });
  } catch (e) {
    if (e && e.name === 'AbortError') throw e;
    throw new ApiError('Cannot reach the server. Check your internet, or wait a minute if the server is waking up.', 0);
  }
  if (raw && res.ok) return res;
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new ApiError((data && data.message) || `Request failed (${res.status})`, res.status, data && data.fields);
  return data;
}

/** Page-visit counter for the admin dashboard (no cookies, nothing personal). */
export function trackVisit(page) {
  try {
    const u = API + '/api/public/track?page=' + encodeURIComponent(page);
    if (navigator.sendBeacon) navigator.sendBeacon(u);
    else fetch(u, { method: 'POST', keepalive: true });
  } catch {
    /* counting is optional */
  }
}
