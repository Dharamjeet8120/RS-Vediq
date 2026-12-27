import { useEffect, useRef } from 'react';
import { useSite } from './SiteContext';
import { useLocation, navigate, match } from '../lib/router';
import { trackVisit } from '../lib/api';
import { Announcement, Topbar, Header, CtaBand, Footer, Floating } from './components/Layout';
import { CartDrawer, AuthModal, ProductModal } from './components/Dialogs';
import Home from './pages/Home';
import Products from './pages/Products';
import { Wholesale, Export, Oem, About } from './pages/InfoPages';
import Contact from './pages/Contact';
import { BlogList, BlogPost } from './pages/Blog';
import Account from './pages/Account';

const PAGES = {
  '/': Home, '/products': Products, '/wholesale': Wholesale, '/export': Export, '/oem': Oem, '/about': About,
  '/contact': Contact, '/blog': BlogList, '/account': Account
};

export default function App() {
  const { s, products, live } = useSite();
  const { path, full } = useLocation();

  // Old one-page links (#products, #contact …) still work
  useEffect(() => {
    const h = window.location.hash.slice(1);
    if (h && path === '/') navigate(h === 'home' ? '/' : '/' + h.replace(/^product\//, 'products/'), { replace: true });
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const productMatch = match('/products/:slug', path);
  const postMatch = match('/blog/:slug', path);
  const section = productMatch ? '/products' : '/' + (path.split('/')[1] || '');
  const Page = PAGES[section] || Home;
  const product = productMatch ? products.find(p => p.slug === productMatch.slug) : null;

  // Back to the top on a new page (not when only the product window opens / closes)
  const lastSection = useRef(section);
  useEffect(() => {
    if (lastSection.current !== section || !productMatch) window.scrollTo(0, 0);
    lastSection.current = section;
    trackVisit(postMatch ? 'blog/' + postMatch.slug : section.slice(1) || 'home');
  }, [full]); // eslint-disable-line react-hooks/exhaustive-deps

  // Page title + Google description from the admin panel
  useEffect(() => {
    if (postMatch) return; // the article sets its own title
    const base = s('seo.title') || 'RS Vediq International – Socks Manufacturer, Wholesale & Export';
    document.title = product ? product.name + ' – ' + (s('company.name') || 'RS Vediq International') : base;
    const d = s('seo.description');
    if (d) document.querySelector('meta[name="description"]')?.setAttribute('content', d);
  }, [s, product, path]); // eslint-disable-line react-hooks/exhaustive-deps

  // Google Analytics, only when an ID is set in the admin panel
  useEffect(() => {
    const ga = s('seo.ga_id');
    if (!live || !/^G-[A-Z0-9]{4,20}$/.test(ga) || window.gtag) return;
    const sc = document.createElement('script');
    sc.async = true;
    sc.src = 'https://www.googletagmanager.com/gtag/js?id=' + ga;
    document.head.append(sc);
    window.dataLayer = window.dataLayer || [];
    window.gtag = function () { window.dataLayer.push(arguments); }; // eslint-disable-line prefer-rest-params
    window.gtag('js', new Date());
    window.gtag('config', ga);
  }, [live, s]);

  const openProduct = slug => navigate('/products/' + slug);
  const closeProduct = () => navigate('/products', { replace: true });

  return (
    <>
      <Announcement />
      <Topbar />
      <Header />
      <main>
        <section className="page on" key={section}>
          {postMatch ? <BlogPost slug={postMatch.slug} /> : <Page openProduct={openProduct} />}
        </section>
      </main>
      <ProductModal product={product} onClose={closeProduct} />
      <CtaBand />
      <Floating />
      <CartDrawer />
      <AuthModal />
      <Footer />
    </>
  );
}
