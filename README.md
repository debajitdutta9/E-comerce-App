# SHOPNEST

SHOPNEST is a responsive, database-backed multi-category e-commerce demo built
with React, TypeScript, Vite, Spring Boot, Java 25 LTS, MySQL, and Docker
Compose.

## Start the complete application

Prerequisites: Docker Desktop with the Compose plugin.

```powershell
Copy-Item .env.example .env
docker compose up --build
```

Open:

- Storefront: <http://localhost:3000>
- REST API health: <http://localhost:8080/api/health>
- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

The first start applies Flyway migrations and seeds the database. The seed is
idempotent; existing database contents are retained. Uploaded product images
are stored in the `shopnest_uploads` volume.

Stop the services with `docker compose down`. To erase the local demo database
and uploaded files, run `docker compose down --volumes`.

## Demo accounts

| Role | Email | Password |
| --- | --- | --- |
| Admin | `admin@shopnest.com` | `Admin@123` |
| Customer | `customer@shopnest.com` | `Customer@123` |

The login page displays these demo credentials. Change them before any shared
or internet-accessible deployment.

## Included demo data and features

- 12 categories, 31 brands, and 120 products with descriptions, pricing,
  variants, specifications, stock, and product images.
- 35 accounts (30 customers and 5 staff/admin users), 50 sample orders,
  40 reviews, 15 coupons, and 10 promotional banners.
- Product search, category/brand/price/rating/stock filters, sorting, details,
  product reviews, and responsive storefront routes.
- JWT sign-in/registration, role-based access, saved addresses, password
  changes, persistent customer carts and wishlists, coupon calculation,
  checkout, order history, order cancellation, and demo shipment states.
- Staff workspace for analytics, products and inventory, categories, brands,
  orders, customers, coupons, banners, and image uploads.
- COD and clearly labelled UPI/card/net-banking simulations. No card details
  are requested or stored.

## Run frontend and backend separately

Start MySQL first, for example with `docker compose up -d mysql`, then use
separate terminals:

```powershell
Set-Location frontend
npm ci
npm run dev
```

```powershell
Set-Location backend
mvn spring-boot:run
```

The Vite development server is at <http://localhost:5173> and proxies API
requests to `http://localhost:8080`. Local backend defaults are defined in
`backend/src/main/resources/application.yml`.

## Configuration and deployment

`.env.example` contains local-only values. Set a unique `JWT_SECRET` of at
least 32 UTF-8 bytes, strong MySQL passwords, and suitable port values for any
shared environment. Do not use the example credentials or default secrets in
production. Use HTTPS behind a reverse proxy and back up both MySQL and the
uploaded-media volume.

This repository is a functional demo, not a payment-provider or email-service
integration. Forgot-password email delivery, real payment processing, tax
jurisdiction rules, and production deployment hardening require external
service and operational configuration.

## Quality checks

```powershell
Set-Location frontend
npm ci
npm test
npm run build
```

```powershell
Set-Location backend
mvn test
```

