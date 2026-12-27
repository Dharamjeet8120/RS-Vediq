/**
 * Everything the website shares between pages:
 * content from the admin panel, language, buyer login, enquiry list and messages.
 */
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { request, mediaUrl } from '../lib/api';
import { storage, lines, slugify } from '../lib/util';
import { DICT } from './i18n';
import FALLBACK from './fallback.json';

const SiteCtx = createContext(null);
export const useSite = () => useContext(SiteCtx);

const CART_KEY = 'rsv_cart', BUYER_KEY = 'rsv_buyer', LANG_KEY = 'rsv_lang';

export function SiteProvider({ children }) {
  // ---------------- content (built-in copy first, then the live one from the server)
  const [site, setSite] = useState(FALLBACK);
  const [live, setLive] = useState(false);
  useEffect(() => {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), 45000); // a sleeping free server can take ~40 s
    request('GET', '/api/public/site', { signal: ctrl.signal })
      .then(d => {
        setSite(d);
        setLive(true);
      })
      .catch(e => console.info('Showing built-in content (server not reachable):', e.message))
      .finally(() => clearTimeout(timer));
    return () => ctrl.abort();
  }, []);

  // ---------------- language
  const [lang, setLangState] = useState(() => storage.get(LANG_KEY, 'en'));
  const hindiOn = (site.settings || {})['i18n.hindi_enabled'] === 'true';
  const isHi = hindiOn && lang === 'hi';
  const setLang = l => {
    setLangState(l);
    storage.set(LANG_KEY, l);
  };
  const t = useCallback(text => (isHi && DICT[text]) || text, [isHi]);
  useEffect(() => {
    document.documentElement.lang = isHi ? 'hi' : 'en';
  }, [isHi]);

  const settings = useMemo(() => {
    const en = site.settings || {};
    if (!isHi) return en;
    const hi = Object.fromEntries(Object.entries(site.settingsHi || {}).filter(([, x]) => x && String(x).trim()));
    return { ...en, ...hi };
  }, [site, isHi]);
  const s = useCallback(key => String(settings[key] ?? '').trim(), [settings]);

  const sec = useCallback(
    key => (site.sections?.[key] || []).map(i => (isHi ? { ...i, title: i.titleHi || i.title, body: i.bodyHi || i.body } : i)),
    [site, isHi]
  );

  const products = useMemo(
    () =>
      (site.products || []).map(p => ({
        name: (isHi && p.nameHi) || p.name,
        en: p.name,
        slug: p.slug || slugify(p.name),
        hasPrice: !!p.hasPrice,
        img: p.imageUrl,
        gallery: p.gallery || [],
        wide: !!p.imageFit,
        home: !!p.featured,
        filters: p.categories || [],
        desc: (isHi && p.descriptionHi) || p.description,
        material: p.material,
        sizes: p.sizes,
        packing: p.packing
      })),
    [site, isHi]
  );
  const filters = useMemo(
    () => ['All', ...(site.categories || []).map(c => c.name).filter(n => products.some(p => p.filters.includes(n)))],
    [site, products]
  );
  const designs = useMemo(() => {
    const out = [];
    (site.designGroups || []).forEach(g => (g.designs || []).forEach(d => out.push({ group: g.name, img: d.imageUrl, code: d.code, title: d.title, colours: d.colours })));
    return out;
  }, [site]);
  const groups = useMemo(() => (site.designGroups || []).filter(g => (g.designs || []).length).map(g => g.name), [site]);
  const posts = Array.isArray(site.posts) ? site.posts : [];

  // contact details used in many places
  const whatsapp = (s('contact.whatsapp') || '918130014332').replace(/\D/g, '');
  const email = s('contact.email') || 'rsvediq2020@gmail.com';
  const phones = lines(settings['contact.phones']);

  // ---------------- messages
  const [toastMsg, setToastMsg] = useState('');
  const toastTimer = useRef();
  const toast = useCallback(m => {
    setToastMsg(m);
    clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToastMsg(''), 2600);
  }, []);

  // ---------------- buyer login (token kept in this browser only)
  const [buyer, setBuyer] = useState(() => storage.get(BUYER_KEY, null));
  const [prices, setPrices] = useState(null);
  const [authOpen, setAuthOpen] = useState(false);
  const buyerRef = useRef(buyer);
  buyerRef.current = buyer;

  const logout = useCallback(
    (silent = false) => {
      setBuyer(null);
      setPrices(null);
      storage.set(BUYER_KEY, null);
      if (!silent) toast('Logged out');
    },
    [toast]
  );
  /** Calls to /api/buyer/... with the buyer's token. */
  const buyerApi = useCallback(
    async (method, path, body) => {
      const b = buyerRef.current;
      try {
        return await request(method, path, { body, token: b && b.token });
      } catch (e) {
        if (e.status === 401 && b && !/login|register/.test(path)) logout(true);
        throw e;
      }
    },
    [logout]
  );
  const saveBuyer = useCallback(b => {
    setBuyer(b);
    storage.set(BUYER_KEY, b);
  }, []);
  useEffect(() => {
    if (!buyer) return setPrices(null);
    buyerApi('GET', '/api/buyer/prices').then(setPrices, () => setPrices(null));
  }, [buyer?.token]); // eslint-disable-line react-hooks/exhaustive-deps

  // ---------------- enquiry list ("cart")
  const [cart, setCart] = useState(() => storage.get(CART_KEY, []));
  const [kind, setKind] = useState('QUOTE');
  const [cartOpen, setCartOpen] = useState(false);
  const [bump, setBump] = useState(0);
  useEffect(() => storage.set(CART_KEY, cart), [cart]);
  useEffect(() => {
    const onStorage = e => e.key === CART_KEY && setCart(storage.get(CART_KEY, []));
    window.addEventListener('storage', onStorage);
    return () => window.removeEventListener('storage', onStorage);
  }, []);
  const inCart = useCallback(code => cart.some(x => x.code === code), [cart]);
  const addToCart = useCallback(
    item => {
      if (!item?.code) return;
      if (cart.some(x => x.code === item.code)) return toast('Already in your enquiry list');
      setCart(c => [...c, { code: item.code, name: item.name || '', img: item.img || '', qty: '' }].slice(0, 100));
      setBump(n => n + 1);
      toast(t('Added to your enquiry list'));
    },
    [cart, toast, t]
  );
  const removeFromCart = useCallback(code => setCart(c => c.filter(x => x.code !== code)), []);
  const setQty = useCallback((code, qty) => setCart(c => c.map(x => (x.code === code ? { ...x, qty } : x))), []);
  const clearCart = useCallback(() => {
    setCart([]);
    setKind('QUOTE');
  }, []);

  const value = {
    site, live, settings, s, sec, products, filters, designs, groups, posts,
    whatsapp, email, phones, media: mediaUrl,
    lang, setLang, hindiOn, isHi, t,
    toast, toastMsg,
    buyer, saveBuyer, logout, buyerApi, prices, authOpen, setAuthOpen,
    cart, inCart, addToCart, removeFromCart, setQty, clearCart, kind, setKind, cartOpen, setCartOpen, bump
  };
  return <SiteCtx.Provider value={value}>{children}</SiteCtx.Provider>;
}
