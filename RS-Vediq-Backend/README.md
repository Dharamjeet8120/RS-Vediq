# RS Vediq International — Socks website + Admin panel (React) + Backend (Spring Boot)

```
backend/        Spring Boot 3.5 (Java 21) + MySQL — API, login, database (+ website aur admin ka ready copy)
website/        React 19 + Vite — public website (/, /products, /contact …)
admin-panel/    React 19 + Vite — admin panel (/admin/…)
database/   schema.sql — tables ka structure (reference; backend khud banata hai)
```

**Frontend = React, Backend = Spring Boot + Java.** Frontend sirf API (`/api/...`) se baat karta hai.
`backend/src/main/resources/static` mein React app ka ready (built) copy pehle se rakha hai, isliye sirf backend chalane par bhi
website aur admin dono khul jaate hain. React code badlo to `website` ya `admin-panel` mein `npm run build:backend` chalao — naya copy backend mein aa jaata hai.

## Kya kya admin se badal sakte ho

| Admin menu | Kya hota hai |
|---|---|
| Dashboard | Naye enquiries, 30 din ka chart, sabse zyada maange gaye products |
| Enquiries | Website form se aaye quote requests. Status (New → Contacted → Quoted → Won/Lost), notes, email/WhatsApp/call button, Excel (CSV) export |
| Products | Product cards: photo, description, material, sizes, packing, filters, home page par dikhana (★), on/off, drag se order |
| Product filters | Men / Women / Kids / School / Sports jaise buttons |
| Design catalogue | RSV-101... designs. Ek saath 50 photos upload (code apne aap), group badalna, hide/show, delete, drag se order |
| Website texts | Har page ki heading, paragraph, phone numbers, email, WhatsApp number, logo, banner photos, hero ki 4 photos, SEO |
| Page sections | Cards, steps, lists, tables (Why us, How an order works, Export documents, Markets...) — add / edit / hide / reorder |
| Image library | Saari photos (database mein save hoti hain), upload, delete, link copy |
| Admin users | Aur logins banana — Main admin ya Editor |
| Activity log | Kisne kya badla, kab |

Save karte hi website par turant dikh jaata hai.

### Advanced features (v2)

| Feature | Kahan |
|---|---|
| **Website visitors** — roz kitne log aaye, kaunsa page sabse zyada dekha, kitne % ne enquiry bheji (bina cookies ke) | Dashboard |
| **Follow-up reminders** — har enquiry par "dobara contact karne ki date"; aaj/overdue wale dashboard par | Enquiries → enquiry kholo → Follow-up date |
| **Buyer ko auto thank-you email** (reference number ke saath) | Website texts → Notifications |
| **Product photo gallery** — ek product ki 12 tak photos; website par product popup with "Enquire about this product" + WhatsApp | Products → edit → More photos |
| **Catalogue / price list PDF** download button | Image library mein PDF upload → Website texts → General |
| **Announcement bar** (upar patli strip, jaise trade fair / new collection) | Website texts → General |
| **FAQ** (Contact page) aur **Testimonials** (Home, sirf asli buyers ke) | Page sections |
| **Social links** (Instagram, Facebook, LinkedIn, YouTube) footer mein | Website texts → General |
| **Google Map** office address ka | Website texts → Contact |
| **SEO** — Google title/description, WhatsApp/Facebook share photo, Google business info (JSON-LD), sitemap.xml, robots.txt, Google Analytics 4 | Website texts → SEO |
| **Photo auto-compress** — badi photo upload karo, apne aap 1800px aur halki ho jaati hai | Automatic |
| Design par click → "Enquire →" se form mein design code apne aap aa jaata hai | Website |

### Sales & export features (v3)

| Feature | Kahan / kaise |
|---|---|
| **Quotation PDF** — enquiry se ek click mein quotation (items, rate, GST, discount, freight, INR/USD/EUR…), number QT-2026-0001. Buyer ko link bhejo (WhatsApp/email) — wo use print karke PDF bana sakta hai aur **online Accept** kar sakta hai | Enquiries → enquiry kholo → **Create quotation**, ya Sales → Quotations |
| **Buyer login + price list** — buyer website par register karta hai, aap approve karte ho, phir use products par **wholesale rate, MOQ** dikhta hai. Baaki logon ko sirf "Log in for wholesale price" | Products → edit → Wholesale price; Sales → Buyers → Approve |
| **Sample request** — buyer designs chunkar "Request samples" bhejta hai; admin mein alag "Sample requests" tab | Website + Enquiries |
| **Enquiry list (cart)** — design par **+** dabao, kai designs + quantity ek saath bhejo; admin mein enquiry ke andar poori list dikhti hai | Website (design catalogue, product popup) |
| **Hindi + English** — website par हिंदी button; sab Hindi texts admin se badlo (har text ke neeche "हिंदी" box) | Website texts → Language → Hindi ON; har tab mein हिंदी box; Page sections; Products |
| **News / Blog** — articles photo ke saath, apna link `/blog/naam`, Google sitemap mein | Website → News & articles |
| **Product ka apna link** — `/products/bamboo-socks` share karo, seedha wahi product khulta hai (WhatsApp/Google preview ke saath) | Product popup → "Copy link" |
| **Design search + colour filter** — design no. ya rang (navy, black…) se dhoondo | Website (design catalogue). Colour chips designs ke "Colours" field se bante hain |
| **Buyers CRM** — har enquiry wala buyer apne aap list mein; tags, notes, uski saari enquiries/quotations/orders ek jagah, CSV export | Sales → Buyers |
| **Order tracking** — order status (Sample → Production → Packed → Dispatched → Delivered), transporter, LR/BL no.; buyer ko tracking link | Sales → Orders (accepted quotation se "Create order") |
| **Backup / restore** — poori website ek .json file mein download; main admin restore kar sakta hai | Admin → Backup & restore |
| **2-step login (OTP)** — password + mobile app (Google Authenticator) ka 6-digit code | My account → 2-step login |

**Quotation par company details** (GST, IEC, bank details, default terms) → Website texts → **Documents** tab mein bharein.

**Buyer ka "My account"** (website par): uski quotations, orders (tracking link ke saath), enquiries aur company details.

## 1. Apne computer par chalana

1. MySQL 8 install karo (ya XAMPP/WAMP ka MySQL). User `root`, password `root` na ho to
   `backend/src/main/resources/application.properties` mein badal do (ya env variables do).
2. `backend` folder mein:
   ```
   mvn spring-boot:run        (ya IntelliJ / Eclipse mein project kholkar RsvediqApplication run karo)
   ```
   Database `rsvediq` apne aap ban jaata hai, saari tables aur saara content + 64 photos pehli baar mein bhar jaate hain.
3. Kholo:
   - Website: http://localhost:8080
   - Admin:   http://localhost:8080/admin
   - Login: `admin@rsvediq.com` / `Admin@12345` → **login ke baad My account se password zaroor badlo**

### React website / admin par kaam karna (development)

Node.js 20+ chahiye. Backend (port 8080) chalu rakho, phir:
```
cd website        →  npm install  →  npm run dev   →  http://localhost:5173
cd admin-panel    →  npm install  →  npm run dev   →  http://localhost:5174/admin/
```
Code save karte hi browser apne aap update hota hai. `/api` calls apne aap backend (8080) ko jaati hain.

| Command (dono projects mein) | Kaam |
|---|---|
| `npm run dev` | Development server |
| `npm run build` | `dist/` mein production build (Vercel ke liye) |
| `npm run build:backend` | Build seedha backend ke `static` folder mein (ek hi server se chalana ho to) |

## 2. Live karna (Render + TiDB, jaisa Vanaushadhi mein kiya tha)

1. GitHub par `backend` folder push karo.
2. TiDB Cloud mein nayi database banao: `CREATE DATABASE rsvediq;`
3. Render → New Web Service → repo choose karo → Root Directory: `backend` → Runtime: **Docker**.
4. Environment mein **Add from .env** karke `backend/.env.example` ki lines apni values ke saath paste karo:
   `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`,
   `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `APP_JWT_SECRET`, `APP_CORS_ALLOWED_ORIGINS`.
5. Deploy. Logs mein `Started RsvediqApplication` aaye to:
   - Website: `https://<aapka-service>.onrender.com`
   - Admin:   `https://<aapka-service>.onrender.com/admin`

**Free server soye nahi** — cron-job.org par har 10 minute ka job: `https://<aapka-service>.onrender.com/api/health`

## 3. Website aur admin alag se Vercel par (optional)

Backend khud hi website + admin dikhata hai. Alag lagana ho to har ek ka apna Vercel project:

| | Website | Admin |
|---|---|---|
| Root Directory | `website` | `admin-panel` |
| Framework | Vite | Vite |
| Environment Variables | `VITE_API_URL` = Render address | `VITE_API_URL` = Render address, `VITE_SITE_URL` = website ka domain |
| Domain (example) | `rsvediqinternational.com` | `admin.rsvediqinternational.com` (khulega `/admin/dashboard` par) |

Dono domain Render ke `APP_CORS_ALLOWED_ORIGINS` mein daalo. `vercel.json` dono mein pehle se hai, isliye
`/products/...`, `/blog/...` aur `/admin/...` links refresh karne par bhi khulte hain.
(Google ke liye product/article ka photo-preview sabse achha backend wale address par aata hai.)

Server band ho tab bhi website khulti hai (andar ka purana content dikhata hai), aur form
"email / WhatsApp se bhejo" option de deta hai.

## 4. Enquiry aane par email (optional)

Render env mein: `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME=aapka@gmail.com`,
`MAIL_PASSWORD=<Gmail App Password>`. Phir Admin → Website texts → Notifications mein email daalo.

## Security

- Passwords BCrypt mein, login JWT token se (12 ghante), 5 galat try par 15 minute lock
- Password badalne / admin off karne par purane logins band
- Enquiry form par spam protection (hidden field + har IP se 10 min mein max 5)
- Sirf asli image / PDF files upload hoti hain (file ke andar ke bytes check hote hain, max 5 MB)
- Website ke links sirf `#page` ya `https://` ho sakte hain (koi script link nahi)
- Database password / JWT secret code mein nahi — sirf environment variables mein
- Main admin hi admin users bana / hata sakta hai; aakhri main admin hataya nahi ja sakta
- **2-step login** (authenticator app). Phone kho gaya? Main admin aapka naya password set kare — usse 2-step bhi band ho jaata hai
- Buyer passwords bhi BCrypt; buyer ko sirf apni details dikhti hain (aapke internal notes/tags kabhi nahi)
- Quotation / tracking links mein lamba random code — koi guess nahi kar sakta
- Backup restore sirf main admin; restore buyers/enquiries/orders ko kabhi nahi chhoota

## API (developers ke liye)

Public: `GET /api/public/site` (poori website ek call mein), `POST /api/public/enquiries`, `POST /api/public/track?page=`, `GET /api/public/posts/{slug}`, `GET /quote/{token}`, `POST /api/public/quotes/{token}/accept`, `GET /track/{token}`, `GET /products/{slug}`, `GET /blog/{slug}`, `GET /media/{id}/{name}`, `GET /api/health`, `/sitemap.xml`, `/robots.txt`
Buyer (Bearer buyer token): `POST /api/buyer/register`, `POST /api/buyer/login`, `GET|PUT /api/buyer/me`, `GET /api/buyer/prices`, `GET /api/buyer/documents`
Admin (Bearer token): `/api/auth/*` (incl. `/login/verify`, `/2fa/setup|enable|disable`), `/api/admin/{dashboard, enquiries, products, categories, design-groups, designs, content, settings, media, users, activity, buyers, quotations, orders, posts, backup}`
