# RS Vediq International — Website (React)

Public website: Home, Products (+ design catalogue), Wholesale India, Export, OEM, About, News, Contact, Buyer account.
Saara content Spring Boot backend ki API (`/api/public/site`) se aata hai aur admin panel se badalta hai.

## Chalana
```
npm install
npm run dev        → http://localhost:5173
```
Backend (`../backend`) port 8080 par chalu rakho — `/api`, `/media`, `/quote`, `/track` calls wahan jaati hain.

## Build
| Command | Output |
|---|---|
| `npm run build` | `dist/` — Vercel / Netlify ke liye (`VITE_API_URL` set karo, `.env.example` dekho) |
| `npm run build:backend` | Seedha `../backend/src/main/resources/static` mein |

## Folder
```
index.html            page
public/img/           64 photos + logo
vercel.json           /products/…, /blog/… links ke liye
src/lib/              api.js (backend), router.jsx (page links), util.js
src/site/
  main.jsx · App.jsx  start, pages ka switch, title / SEO, Google Analytics
  SiteContext.jsx     shared data: content, Hindi, buyer login, enquiry list
  fallback.json       built-in content (server so raha ho tab bhi website dikhe)
  i18n.js · icons.jsx · site.css
  components/         Header, Footer, product window, enquiry list, buyer login
  pages/              Home, Products, InfoPages (Wholesale/Export/OEM/About), Contact, Blog, Account
```
Addresses: `/` `/products` `/products/<name>` `/wholesale` `/export` `/oem` `/about` `/contact` `/blog` `/blog/<name>` `/account`
