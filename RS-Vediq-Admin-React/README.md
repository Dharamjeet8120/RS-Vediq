# RS Vediq International — Admin panel (React)

Login (+ 2-step code), Dashboard, Enquiries, Buyers, Quotations, Orders, Products, Product filters, Design catalogue,
Website texts (English + हिंदी), Page sections, Image library, News & articles, Admin users, Backup & restore,
Activity log, My account. Sab kuch Spring Boot backend ki API (`/api/admin/…`) se.

## Chalana
```
npm install
npm run dev        → http://localhost:5174/admin/
```
Backend (`../backend`) port 8080 par chalu rakho. Pehla login: `admin@rsvediq.com` / `Admin@12345` (turant badlo).

## Build
| Command | Output |
|---|---|
| `npm run build` | `dist/` — Vercel ke liye (`VITE_API_URL`, `VITE_SITE_URL` set karo, `.env.example` dekho) |
| `npm run build:backend` | Seedha `../backend/src/main/resources/static/admin` mein |

Admin hamesha `/admin/...` address par khulta hai (`/admin/dashboard`, `/admin/enquiries?open=3` …).

## Folder
```
index.html · vite.config.js (base /admin/) · vercel.json
public/img/logo.png
src/lib/              api.js (backend + website address), router.jsx, util.js
src/admin/
  main.jsx            start
  AdminApp.jsx        login, 2-step code, menu, page switch, confirm box, image picker
  ui.jsx              Modal, Drawer, Field, Switch, Button, ImageField, drag-to-reorder …
  icons.jsx · admin.css
  pages/              Dashboard, Enquiries, Sales (Buyers · Quotations · Orders), Products, Filters,
                      Designs, Texts, Sections, Media, Blog, System (Users · Activity · Account · Backup)
```
