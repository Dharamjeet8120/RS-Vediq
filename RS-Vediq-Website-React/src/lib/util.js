/** Small helpers shared by the website and the admin panel. */

export const storage = {
  get(key, fallback) {
    try {
      const v = JSON.parse(localStorage.getItem(key));
      return v ?? fallback;
    } catch {
      return fallback;
    }
  },
  set(key, value) {
    try {
      if (value == null) localStorage.removeItem(key);
      else localStorage.setItem(key, JSON.stringify(value));
    } catch {
      /* private mode */
    }
  }
};

export const esc = v =>
  String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);

export const slugify = s =>
  String(s || '')
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .toLowerCase()
    .replace(/&/g, ' and ')
    .replace(/['’]/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '');

export const lines = v =>
  String(v || '')
    .split('\n')
    .map(x => x.trim())
    .filter(Boolean);

/** Links typed in the admin panel: only "#page", "/page" or https://… are allowed. */
export function safeLink(u) {
  const v = String(u || '').trim();
  if (/^#[\w-]*$/.test(v)) return v === '#home' || v === '#' ? '/' : '/' + v.slice(1).replace(/^product\//, 'products/');
  if (/^\/[\w\-/]*$/.test(v)) return v;
  if (/^https?:\/\/[^\s"'<>]+$/.test(v)) return v;
  return '';
}

export const isExternal = u => /^https?:\/\//.test(u || '');

/**
 * Very small Markdown → HTML for news articles.
 * Everything is escaped first, so the result is safe to insert.
 */
export function markdownToHtml(src, mediaUrl = u => u) {
  const inline = t =>
    esc(t)
      .replace(/\*\*(.+?)\*\*/g, '<b>$1</b>')
      .replace(/\*(.+?)\*/g, '<i>$1</i>')
      .replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+|#[\w/-]*|\/[\w/-]*)\)/g, (m, text, url) => {
        const href = url.startsWith('#') ? safeLink(url) || '#' : url;
        const ext = /^https?:/.test(url) ? ' target="_blank" rel="noopener"' : '';
        return `<a href="${href}"${ext}>${text}</a>`;
      });
  const out = [];
  let list = null;
  String(src || '')
    .split('\n')
    .forEach(line => {
      const l = line.trimEnd();
      if (/^\s*[-*] /.test(l)) {
        (list = list || []).push(`<li>${inline(l.replace(/^\s*[-*] /, ''))}</li>`);
        return;
      }
      if (list) {
        out.push(`<ul>${list.join('')}</ul>`);
        list = null;
      }
      const im = l.match(/^!\[([^\]]*)\]\(([^)\s]+)\)$/);
      if (im) out.push(`<img src="${esc(mediaUrl(im[2]))}" alt="${esc(im[1])}" loading="lazy">`);
      else if (/^### /.test(l)) out.push(`<h4>${inline(l.slice(4))}</h4>`);
      else if (/^## /.test(l)) out.push(`<h3>${inline(l.slice(3))}</h3>`);
      else if (l.trim()) out.push(`<p>${inline(l)}</p>`);
    });
  if (list) out.push(`<ul>${list.join('')}</ul>`);
  return out.join('');
}
