-- ============================================================================
-- RS Vediq International — MySQL 8 database (reference)
--
-- You do NOT need to run this file. The backend creates and updates these
-- tables automatically on start (spring.jpa.hibernate.ddl-auto=update) and
-- fills them with the website's content, products, designs and photos.
-- Use it to understand the structure, or to create the tables by hand.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS rsvediq CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE rsvediq;

-- Admin panel logins
CREATE TABLE IF NOT EXISTS admin_users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,              -- BCrypt, never plain text
  role          VARCHAR(20)  NOT NULL,              -- SUPER_ADMIN | EDITOR
  active        BIT          NOT NULL DEFAULT 1,
  last_login_at DATETIME(6)  NULL,
  token_version INT          NOT NULL DEFAULT 0,    -- bumped to log out old sessions
  totp_secret   VARCHAR(64)  NULL,                 -- 2-step login (authenticator app)
  totp_enabled  BIT          NOT NULL DEFAULT 0,
  created_at    DATETIME(6)  NOT NULL,
  updated_at    DATETIME(6)  NOT NULL
);

-- Image library (photos and PDF catalogues stored inside the database)
CREATE TABLE IF NOT EXISTS media (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  file_name    VARCHAR(150) NOT NULL,
  content_type VARCHAR(60)  NOT NULL,
  size_bytes   BIGINT       NOT NULL,
  alt_text     VARCHAR(200) NULL,
  data         LONGBLOB     NOT NULL,
  created_at   DATETIME(6)  NOT NULL,
  updated_at   DATETIME(6)  NOT NULL
);

-- Product filters (Men, Women, Kids, School, Sports)
CREATE TABLE IF NOT EXISTS categories (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  name       VARCHAR(60) NOT NULL,
  slug       VARCHAR(80) NOT NULL UNIQUE,
  sort_order INT         NOT NULL,
  active     BIT         NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL
);

CREATE TABLE IF NOT EXISTS products (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(120)  NOT NULL,
  slug        VARCHAR(140)  NOT NULL UNIQUE,
  description VARCHAR(1000) NULL,
  material    VARCHAR(200)  NULL,
  sizes       VARCHAR(200)  NULL,
  packing     VARCHAR(200)  NULL,
  image_url   VARCHAR(500)  NULL,
  image_fit   BIT           NOT NULL,   -- 1 = show whole photo
  featured    BIT           NOT NULL,   -- 1 = shown on home page
  sort_order  INT           NOT NULL,
  active      BIT           NOT NULL,
  price_inr      DECIMAL(12,2) NULL,             -- wholesale price, only approved buyers see it
  price_usd      DECIMAL(12,2) NULL,
  price_unit     VARCHAR(30)   NULL,             -- pair / dozen / pack
  moq            VARCHAR(100)  NULL,             -- minimum order, e.g. "1,200 pairs"
  name_hi        VARCHAR(160)  NULL,             -- Hindi name
  description_hi VARCHAR(1500) NULL,             -- Hindi description
  created_at  DATETIME(6)   NOT NULL,
  updated_at  DATETIME(6)   NOT NULL
);

-- Extra product photos (shown in the product window on the website)
CREATE TABLE IF NOT EXISTS product_images (
  product_id BIGINT       NOT NULL,
  position   INT          NOT NULL,
  image_url  VARCHAR(500) NULL,
  PRIMARY KEY (product_id, position),
  CONSTRAINT fk_pi_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE TABLE IF NOT EXISTS product_categories (
  product_id  BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  PRIMARY KEY (product_id, category_id),
  CONSTRAINT fk_pc_product  FOREIGN KEY (product_id)  REFERENCES products (id),
  CONSTRAINT fk_pc_category FOREIGN KEY (category_id) REFERENCES categories (id)
);

-- Design catalogue
CREATE TABLE IF NOT EXISTS design_groups (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  name       VARCHAR(80)  NOT NULL,
  slug       VARCHAR(100) NOT NULL UNIQUE,
  sort_order INT          NOT NULL,
  active     BIT          NOT NULL,
  created_at DATETIME(6)  NOT NULL,
  updated_at DATETIME(6)  NOT NULL
);

CREATE TABLE IF NOT EXISTS designs (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  code       VARCHAR(30)  NOT NULL UNIQUE,     -- e.g. RSV-105
  group_id   BIGINT       NOT NULL,
  image_url  VARCHAR(500) NOT NULL,
  title      VARCHAR(150) NULL,
  colours    VARCHAR(200) NULL,
  sort_order INT          NOT NULL,
  active     BIT          NOT NULL,
  created_at DATETIME(6)  NOT NULL,
  updated_at DATETIME(6)  NOT NULL,
  CONSTRAINT fk_design_group FOREIGN KEY (group_id) REFERENCES design_groups (id)
);

-- Repeating page blocks (cards, steps, lists, tables)
CREATE TABLE IF NOT EXISTS content_items (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  section    VARCHAR(40)   NOT NULL,   -- HOME_WHY, EXPORT_DOCS, OEM_STEPS ...
  title      VARCHAR(200)  NOT NULL,
  body       VARCHAR(2000) NULL,
  icon       VARCHAR(40)   NULL,
  link_label VARCHAR(80)   NULL,
  link_url   VARCHAR(300)  NULL,
  sort_order INT           NOT NULL,
  active     BIT           NOT NULL,
  title_hi    VARCHAR(300)  NULL,               -- Hindi text
  body_hi     VARCHAR(3000) NULL,
  created_at DATETIME(6)   NOT NULL,
  updated_at DATETIME(6)   NOT NULL,
  INDEX idx_content_section (section, sort_order)
);

-- Every editable website text / setting
CREATE TABLE IF NOT EXISTS site_settings (
  setting_key    VARCHAR(80)  PRIMARY KEY,   -- e.g. home.title, contact.phones
  setting_value  TEXT         NULL,
  group_name     VARCHAR(40)  NOT NULL,      -- General, Home, Products ...
  label          VARCHAR(120) NOT NULL,
  input_type     VARCHAR(20)  NOT NULL,      -- TEXT, TEXTAREA, LINES, IMAGE, IMAGES, EMAIL, BOOLEAN
  help           VARCHAR(300) NULL,
  sort_order     INT          NOT NULL,
  public_visible BIT          NOT NULL,      -- 0 = admin only (e.g. notify.email)
  updated_at     DATETIME(6)  NULL
);

-- Quote requests from the website
CREATE TABLE IF NOT EXISTS enquiries (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  name         VARCHAR(120)  NOT NULL,
  company      VARCHAR(150)  NULL,
  email        VARCHAR(150)  NULL,
  phone        VARCHAR(30)   NULL,
  location     VARCHAR(150)  NULL,
  inquiry_type VARCHAR(60)   NULL,
  product      VARCHAR(150)  NULL,
  quantity     VARCHAR(60)   NULL,
  message      VARCHAR(4000) NULL,
  status       VARCHAR(20)   NOT NULL,   -- NEW, CONTACTED, QUOTED, WON, LOST, SPAM
  admin_notes  VARCHAR(4000) NULL,
  follow_up_date DATE        NULL,         -- when to call the buyer again
  kind         VARCHAR(10)   NULL,     -- QUOTE or SAMPLE
  items        TEXT          NULL,     -- JSON list of designs from the enquiry list [{code,name,qty}]
  buyer_id     BIGINT        NULL,     -- linked buyer (CRM)
  source_ip    VARCHAR(64)   NULL,
  user_agent   VARCHAR(300)  NULL,
  setting_value_hi TEXT     NULL,                 -- Hindi text (language switch)
  created_at   DATETIME(6)   NOT NULL,
  updated_at   DATETIME(6)   NOT NULL,
  INDEX idx_enquiry_status (status),
  INDEX idx_enquiry_created (created_at),
  INDEX idx_enquiry_follow_up (follow_up_date)
);

-- Website visits per day and page (no cookies, no IP addresses)
CREATE TABLE IF NOT EXISTS page_stats (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  stat_day DATE        NOT NULL,
  page     VARCHAR(40) NOT NULL,
  views    BIGINT      NOT NULL,
  UNIQUE KEY uk_page_stats_day_page (stat_day, page)
);

-- Who changed what in the admin panel
CREATE TABLE IF NOT EXISTS activity_log (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  admin_email VARCHAR(150) NULL,
  action      VARCHAR(30)  NOT NULL,
  entity_type VARCHAR(40)  NOT NULL,
  entity_id   VARCHAR(60)  NULL,
  details     VARCHAR(500) NULL,
  created_at  DATETIME(6)  NOT NULL,
  INDEX idx_activity_created (created_at)
);

-- ============================================================================
-- v3: buyers (CRM + website login), quotations, orders, news
-- ============================================================================

-- Every buyer: from website enquiries (LEAD) or website registration (PENDING -> APPROVED)
CREATE TABLE IF NOT EXISTS buyers (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(120)  NOT NULL,
  company       VARCHAR(150)  NULL,
  email         VARCHAR(150)  NOT NULL UNIQUE,
  phone         VARCHAR(30)   NULL,
  location      VARCHAR(150)  NULL,
  gst_number    VARCHAR(30)   NULL,
  address       VARCHAR(500)  NULL,
  password_hash VARCHAR(100)  NULL,               -- BCrypt; NULL = no website login
  status        VARCHAR(20)   NOT NULL,           -- PENDING | APPROVED | LEAD | BLOCKED
  tags          VARCHAR(200)  NULL,
  notes         VARCHAR(4000) NULL,               -- internal, buyer never sees it
  last_login_at DATETIME(6)   NULL,
  token_version INT           NOT NULL DEFAULT 0,
  created_at    DATETIME(6)   NOT NULL,
  updated_at    DATETIME(6)   NOT NULL
);

-- Price offers (QT-2026-0001). The buyer opens /quote/<public_token>, prints it as PDF and can accept it.
CREATE TABLE IF NOT EXISTS quotations (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  number         VARCHAR(30)   NULL UNIQUE,
  buyer_id       BIGINT        NULL,
  enquiry_id     BIGINT        NULL,
  buyer_name     VARCHAR(120)  NOT NULL,
  buyer_company  VARCHAR(150)  NULL,
  buyer_email    VARCHAR(150)  NULL,
  buyer_phone    VARCHAR(30)   NULL,
  buyer_address  VARCHAR(500)  NULL,
  currency       VARCHAR(3)    NOT NULL,          -- INR, USD, EUR, GBP, AED
  items          TEXT          NULL,              -- JSON [{code,description,qty,unit,rate}]
  discount_pct   DECIMAL(5,2)  NULL,
  tax_pct        DECIMAL(5,2)  NULL,
  shipping       DECIMAL(14,2) NULL,
  subtotal       DECIMAL(14,2) NULL,
  total          DECIMAL(14,2) NULL,
  price_terms    VARCHAR(40)   NULL,              -- Ex-works, FOB, CIF ...
  terms          VARCHAR(4000) NULL,
  valid_until    DATE          NULL,
  status         VARCHAR(20)   NOT NULL,          -- DRAFT | SENT | ACCEPTED | REJECTED | EXPIRED
  public_token   VARCHAR(40)   NOT NULL UNIQUE,
  accepted_at    DATETIME(6)   NULL,
  created_at     DATETIME(6)   NOT NULL,
  updated_at     DATETIME(6)   NOT NULL,
  INDEX idx_quotation_email (buyer_email)
);

-- Orders (SO-2026-0001). The buyer follows them on /track/<public_token>.
CREATE TABLE IF NOT EXISTS sales_orders (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  number            VARCHAR(30)   NULL UNIQUE,
  buyer_id          BIGINT        NULL,
  quotation_id      BIGINT        NULL,
  buyer_name        VARCHAR(120)  NOT NULL,
  buyer_company     VARCHAR(150)  NULL,
  buyer_email       VARCHAR(150)  NULL,
  buyer_phone       VARCHAR(30)   NULL,
  ship_to           VARCHAR(500)  NULL,
  items             TEXT          NULL,
  currency          VARCHAR(3)    NOT NULL,
  amount            DECIMAL(14,2) NULL,
  amount_paid       DECIMAL(14,2) NULL,
  status            VARCHAR(20)   NOT NULL,       -- SAMPLE, CONFIRMED, IN_PRODUCTION, QUALITY_CHECK, PACKED, DISPATCHED, DELIVERED, CANCELLED
  order_date        DATE          NULL,
  expected_dispatch DATE          NULL,
  dispatched_on     DATE          NULL,
  transporter       VARCHAR(120)  NULL,
  tracking_number   VARCHAR(80)   NULL,
  tracking_url      VARCHAR(300)  NULL,
  buyer_note        VARCHAR(1000) NULL,           -- shown on the tracking page
  notes             VARCHAR(4000) NULL,           -- internal
  history           TEXT          NULL,           -- JSON status timeline
  public_token      VARCHAR(40)   NOT NULL UNIQUE,
  created_at        DATETIME(6)   NOT NULL,
  updated_at        DATETIME(6)   NOT NULL,
  INDEX idx_order_email (buyer_email),
  INDEX idx_order_status (status)
);

-- News & articles (/blog/<slug>)
CREATE TABLE IF NOT EXISTS posts (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  title        VARCHAR(200) NOT NULL,
  slug         VARCHAR(200) NOT NULL UNIQUE,
  excerpt      VARCHAR(500) NULL,
  body         MEDIUMTEXT   NULL,                 -- simple Markdown
  cover_image  VARCHAR(500) NULL,
  published    BIT          NOT NULL,
  published_at DATETIME(6)  NULL,
  created_at   DATETIME(6)  NOT NULL,
  updated_at   DATETIME(6)  NOT NULL
);
