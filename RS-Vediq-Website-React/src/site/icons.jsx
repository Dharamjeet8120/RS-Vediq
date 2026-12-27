/** Line icons used on the website (same drawings the admin panel offers for page blocks). */
const ICONS = {home:'<path d="M3 10l9-6 9 6v10H3z"/><path d="M9 20v-6h6v6"/>',globe:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3.5 3 14.5 0 18M12 3c-3 3.5-3 14.5 0 18"/>',store:'<path d="M4 9h16l-1-5H5zM5 9v11h14V9M10 20v-5h4v5"/>',truck:'<path d="M3 7h11v10H3zM14 10h4l3 3v4h-7"/><circle cx="7" cy="18" r="1.6"/><circle cx="17" cy="18" r="1.6"/>',laptop:'<rect x="3" y="4" width="18" height="13" rx="2"/><path d="M8 21h8M12 17v4"/>',school:'<path d="M3 9l9-5 9 5-9 5z"/><path d="M7 11v5c3 2 7 2 10 0v-5"/>',gift:'<rect x="3" y="8" width="18" height="12" rx="1"/><path d="M12 8v12M3 12h18M12 8c-2-4-6-4-6-1s6 1 6 1 6 2 6-1-4-3-6 1"/>',ship:'<path d="M2 16l20-6-3 8H5z"/><path d="M9 13V6l5 2"/>',shield:'<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/><path d="M8.5 12l2.5 2.5 4.5-5"/>',chart:'<path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/>',tag:'<path d="M20 12l-8 8-9-9V3h8z"/><circle cx="7.5" cy="7.5" r="1.5"/>',chat:'<path d="M21 12a8 8 0 01-11.5 7.2L4 21l1.8-5.5A8 8 0 1121 12z"/>',star:'<path d="M12 3l2.8 5.7 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.2l1-6.2L3 9.6l6.2-.9z"/>',box:'<path d="M3 7l9-4 9 4v10l-9 4-9-4z"/><path d="M3 7l9 4 9-4M12 11v10"/>',leaf:'<path d="M5 19c0-9 6-14 15-14 0 9-5 15-14 15"/><path d="M5 19l7-7"/>',clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>'};

const SOCIAL = {instagram:'<path d="M12 7.3A4.7 4.7 0 1012 16.7 4.7 4.7 0 0012 7.3zm0 7.7a3 3 0 110-6 3 3 0 010 6zm6-7.9a1.1 1.1 0 11-2.2 0 1.1 1.1 0 012.2 0zM21.9 8.2c0-1.6-.5-3-1.6-4.1S17.8 2.6 16.2 2.5c-1.6-.1-6.5-.1-8.2 0-1.6.1-3 .5-4.1 1.6S2.6 6.6 2.5 8.2c-.1 1.6-.1 6.5 0 8.2.1 1.6.5 3 1.6 4.1s2.5 1.5 4.1 1.6c1.6.1 6.5.1 8.2 0 1.6-.1 3-.5 4.1-1.6s1.5-2.5 1.6-4.1c.1-1.7.1-6.5 0-8.2zM19.6 18a3.3 3.3 0 01-1.9 1.9c-1.3.5-4.4.4-5.7.4s-4.5.1-5.7-.4A3.3 3.3 0 014.4 18c-.5-1.3-.4-4.4-.4-5.8s-.1-4.5.4-5.7A3.3 3.3 0 016.3 4.6c1.3-.5 4.4-.4 5.7-.4s4.5-.1 5.7.4a3.3 3.3 0 011.9 1.9c.5 1.3.4 4.4.4 5.7s.1 4.5-.4 5.8z"/>',facebook:'<path d="M14 8.5V6.6c0-.8.5-1 .9-1h2.4V2h-3.3C10.4 2 9.6 4.7 9.6 6.4v2.1H7.4V12h2.2v10H14V12h3l.4-3.5z"/>',linkedin:'<path d="M4.98 3.5a2.5 2.5 0 11-.02 5 2.5 2.5 0 01.02-5zM3 9h4v12H3zM9 9h3.8v1.7h.1c.5-1 1.8-2 3.8-2 4 0 4.8 2.6 4.8 6V21h-4v-5.6c0-1.3 0-3-1.9-3s-2.2 1.5-2.2 2.9V21H9z"/>',youtube:'<path d="M23 7.2a3 3 0 00-2.1-2.1C19 4.6 12 4.6 12 4.6s-7 0-8.9.5A3 3 0 001 7.2 31 31 0 00.6 12 31 31 0 001 16.8a3 3 0 002.1 2.1c1.9.5 8.9.5 8.9.5s7 0 8.9-.5a3 3 0 002.1-2.1 31 31 0 00.4-4.8 31 31 0 00-.4-4.8zM9.7 15V9l5.8 3z"/>'};

const WA_PATH = 'M12 2a10 10 0 00-8.6 15.1L2 22l5-1.3A10 10 0 1012 2zm5.3 14.1c-.2.6-1.3 1.2-1.8 1.2-.5.1-1 .2-3.3-.7-2.8-1.1-4.5-3.9-4.7-4.1-.1-.2-1.1-1.5-1.1-2.8s.7-2 1-2.3c.2-.3.5-.3.7-.3h.5c.2 0 .4 0 .6.5l.8 2c.1.2.1.4 0 .6l-.4.6c-.1.2-.3.3-.1.6.2.3.8 1.3 1.7 2.1 1.2 1 2.1 1.3 2.4 1.5.3.1.5.1.6-.1l.9-1c.2-.3.4-.2.6-.1l1.9.9c.3.1.5.2.5.3.1.1.1.7-.1 1.2z';

/* The drawings are fixed strings written in this file (never user input). */
export function Icon({ name }) {
  if (!ICONS[name]) return null;
  return <svg className="ic" viewBox="0 0 24 24" aria-hidden="true" dangerouslySetInnerHTML={{ __html: ICONS[name] }} />;
}

export const SOCIAL_NAMES = Object.keys(SOCIAL);

export function SocialIcon({ name }) {
  return <svg viewBox="0 0 24 24" aria-hidden="true" dangerouslySetInnerHTML={{ __html: SOCIAL[name] || '' }} />;
}

export function WhatsAppIcon({ size = 26 }) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} aria-hidden="true">
      <path fill="#fff" d={WA_PATH} />
    </svg>
  );
}

export function UserIcon() {
  return (
    <svg viewBox="0 0 24 24" width="15" height="15" aria-hidden="true">
      <circle cx="12" cy="8" r="4" fill="none" stroke="currentColor" strokeWidth="2" />
      <path d="M4 21c.8-4 4-6 8-6s7.2 2 8 6" fill="none" stroke="currentColor" strokeWidth="2" />
    </svg>
  );
}

export function ListIcon() {
  return (
    <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true">
      <path d="M6 3h8l4 4v14H6z" fill="none" stroke="currentColor" strokeWidth="2" />
      <path d="M9 12h6M9 16h6" stroke="currentColor" strokeWidth="2" />
    </svg>
  );
}
