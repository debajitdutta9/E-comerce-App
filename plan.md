# Implementation Plan: SHOPNEST E-Commerce Platform

**Date**: 2026-12-27 | **Spec**: Client requirements in the task prompt

## Summary

Extend the existing React/TypeScript + Spring Boot + MySQL application into a
responsive, seeded e-commerce demo. Keep the current stack, add a layered
backend and REST API, provide database-backed catalog and customer/admin
workflows, and connect routed customer and admin screens to those APIs.

## Technical Context

**Language/Version**: Java 25 LTS; TypeScript 5.8; Node 22 in the frontend image
**Primary Dependencies**: Spring Boot 3.5.3, Spring Data JPA, Spring Security,
React 19, Vite, React Router 7, Redux Toolkit, Tailwind CSS 4, MySQL 8.4
**Storage**: MySQL with versioned Flyway migrations; persistent Compose volume
**Testing**: Maven/JUnit/MockMvc; frontend TypeScript/Vite production build;
API and browser flow verification where runtime tooling is available
**Target Platform**: Docker Compose demo, responsive browser clients
**Performance Goals**: Paginated/searchable catalog; no requirement to invent
production scale targets for this demo
**Constraints**: Preserve existing stack and health endpoint. Never collect
real payment credentials. Keep secrets in environment variables. Seed demo
records in the database, not as a substitute frontend catalog.

## Constitution Check

No repository constitution file was found. The plan passes the constraints
stated in the client brief: preserve the stack, use layered APIs, validate
inputs, enforce roles, persist orders, label payment simulations, and avoid
committing production secrets. Re-check after implementation.

## Applied Guidelines

This is a feature expansion, not a framework migration; no top-level
transformation guideline applies. Use the repository's existing Spring Boot,
React, TypeScript, Redux, and Docker conventions. Payment integrations remain
explicit simulations and must not accept or persist real card credentials.

## Implementation Steps

### Phase 1: Foundational backend

#### Step 1.1: Database and API foundation
- **Requirements**: REQ-001, REQ-008, REQ-009, REQ-011
- **Description**: Add Spring Security, Flyway, JWT, and OpenAPI dependencies;
  define normalized migrations, shared validation/error handling, and
  environment-driven configuration while retaining `/api/health`.

#### Step 1.2: Identity and authorization
- **Requirements**: REQ-006, REQ-008, REQ-010
- **Description**: Implement password hashing, registration/login/JWT,
  customer/admin roles, authorization rules, seeded demo credentials, and
  profile/address operations.

### Phase 2: Catalog and demo data

#### Step 2.1: Catalog domain and seed
- **Requirements**: REQ-002, REQ-003, REQ-009
- **Description**: Implement category, brand, product, image, variant, review,
  coupon, and banner persistence; idempotently seed the requested minimum
  counts with realistic descriptions, prices, stock, options, and image URLs.

#### Step 2.2: Catalog APIs
- **Requirements**: REQ-003, REQ-004, REQ-008
- **Description**: Add paginated product listing, text search, category/brand/
  price/rating/availability filters, sorting, product details, related items,
  reviews, categories, and banners.

### Phase 3: Customer shopping

#### Step 3.1: Cart, wishlist, and coupons
- **Requirements**: REQ-005, REQ-006, REQ-008, REQ-009
- **Description**: Persist customer carts and wishlists; validate stock and
  coupon eligibility; calculate subtotal, discount, shipping, tax, and total.

#### Step 3.2: Checkout and order lifecycle
- **Requirements**: REQ-005, REQ-006, REQ-008, REQ-009
- **Description**: Implement address/shipping selection, simulated COD/UPI/
  card/net-banking payments without card data, transactional order creation,
  order history/tracking, and demo cancellation/refund states.

#### Step 3.3: Reviews and account management
- **Requirements**: REQ-006, REQ-008
- **Description**: Implement profile/password/address management, customer
  review submission, and persisted account flows.

### Phase 4: Administration

#### Step 4.1: Admin APIs
- **Requirements**: REQ-007, REQ-008, REQ-009
- **Description**: Add role-protected product/category/brand/stock, order,
  customer, coupon, banner, and analytics operations with validation and
  pagination.

### Phase 5: Responsive application UI

#### Step 5.1: Routing, API client, and shared UI
- **Requirements**: REQ-001, REQ-003, REQ-006
- **Description**: Add typed API/state integration, customer/admin routes,
  navigation, loading/error/empty states, accessible forms, notifications,
  responsive layouts, and protected route handling.

#### Step 5.2: Customer storefront and shopping flows
- **Requirements**: REQ-003, REQ-004, REQ-005, REQ-006
- **Description**: Build home, search/catalog, product detail, cart, checkout,
  login/register, account/order history, wishlist, and review experiences;
  connect every visible action to an API or a clearly labelled demo behavior.

#### Step 5.3: Admin dashboard
- **Requirements**: REQ-007, REQ-008
- **Description**: Build analytics, product/order/customer/marketing/inventory
  views with functional search, forms, filters, confirmations, and role checks.

### Phase 6: Verification and delivery

#### Step 6.1: End-to-end validation and documentation
- **Requirements**: REQ-011, REQ-012, REQ-013
- **Description**: Run backend tests, frontend build, Compose startup, seed
  verification, critical customer/admin API and browser journeys; document
  routes, demo accounts, environment settings, payment simulation, and limits.

## Project Structure

```text
backend/src/main/java/com/shopnest/api/
  common/       shared errors, validation, API response
  security/     JWT, password encoding, authorization
  auth/         identity and account APIs
  catalog/      products, categories, brands, reviews, banners
  commerce/     carts, wishlists, coupons, checkout, orders, payments
  admin/        management and analytics APIs
backend/src/main/resources/db/migration/
frontend/src/
  App.tsx       customer, account, checkout, and admin routes/screens
  api.ts        typed customer and admin API client
  *Slice.ts     Redux auth, cart, and wishlist state
  styles.css    responsive application styles
```

## Testing Strategy

- **appType**: Mixed SPA + REST API
- **Critical user journeys**: browse/search/filter catalog; inspect product and
  review; register/login and persist cart/wishlist; apply coupon and create a
  simulated-payment order; administer product/order and verify role denial.
- **primaryValidationStack**: Maven/JUnit/MockMvc, frontend production build,
  Docker Compose, and browser verification when available.
- **fallbackMatrix**:
  - `infra-tier`: MySQL 8.4 in Docker Compose → local MySQL; prerequisite:
    Docker Desktop/Engine.
  - `browser-tier`: browser automation → API/HTTP checks plus responsive CSS
    and production build; prerequisite: browser tooling.
- **Environment requirements**: Java 25, Maven, Node 22/npm, Docker Compose,
  MySQL for local backend runs, and browser tooling for UI journeys.
- **knownGaps**: Without Docker, MySQL-backed runtime/seed flows cannot be
  fully verified; without browser automation, responsive interaction coverage
  is reduced.
- **Test data strategy**: deterministic idempotent database seed; isolate
  mutable test data and avoid real payment information.
- **Acceptance criteria**: requested seed minima exist; API authorization and
  validations pass; core shopping/order and admin paths work; no real card data
  is accepted; Compose starts and frontend/API health checks pass.
- **Validation review expectations**: confirm seed counts, API response/status
  contracts, transaction/stock behavior, authorization boundaries, UI
  responsiveness, and absence of secrets.

## Requirement Mapping

| REQ ID | Description | Plan Items | Implementation Evidence |
|--------|-------------|------------|------------------------|
| REQ-001 | Preserve and extend the established stack | 1.1, 5.1 | `backend/pom.xml`, `frontend/src/main.tsx`, `frontend/src/App.tsx` |
| REQ-002 | Seed minimum realistic demo data | 2.1 | `backend/src/main/java/com/shopnest/api/catalog/` seed component |
| REQ-003 | Build populated homepage and catalog discovery | 2.2, 5.2 | catalog APIs and `frontend/src/App.tsx` |
| REQ-004 | Product listing, filters, detail, reviews, related items | 2.2, 5.2 | catalog controllers/services and `frontend/src/App.tsx` |
| REQ-005 | Persist cart, coupons, checkout, and orders | 3.1, 3.2, 5.2 | commerce services and `frontend/src/cartSlice.ts`, `frontend/src/App.tsx` |
| REQ-006 | Customer identity, profile, addresses, and history | 1.2, 3.2, 3.3, 5.2 | auth/account APIs and `frontend/src/authSlice.ts`, `frontend/src/App.tsx` |
| REQ-007 | Functional role-protected admin dashboard | 4.1, 5.3 | `backend/src/main/java/com/shopnest/api/admin/` and `frontend/src/App.tsx` |
| REQ-008 | Secure layered REST APIs and validation | 1.1, 1.2, 2.2, 3.1, 3.2, 4.1 | controller/service/repository/security packages |
| REQ-009 | Normalized relational schema and persistence | 1.1, 2.1, 3.1, 3.2, 4.1 | Flyway migration scripts and JPA entities |
| REQ-010 | Seed and display demo credentials safely | 1.2, 5.2 | seed configuration and login page |
| REQ-011 | Docker, environment configuration, and setup docs | 1.1, 6.1 | Compose, Dockerfiles, `.env.example`, README |
| REQ-012 | Validate APIs, UI, authorization, and core journeys | 6.1 | backend tests, build, and runtime evidence |
| REQ-013 | Maintain responsive, polished UX and clear states | 5.1, 5.2, 5.3 | shared responsive components and routes |

## Task Breakdown

### Phase 1: Setup and foundational backend

- [x] T001 [Plan:1.1] Add Spring Security, JWT, Flyway, and OpenAPI dependencies and environment-backed application settings in `backend/pom.xml` and `backend/src/main/resources/application.yml`.
- [x] T002 [Plan:1.1] Create versioned normalized MySQL schema migrations in `backend/src/main/resources/db/migration/`.
- [x] T003 [Plan:1.1] Add shared DTO validation and consistent exception responses under `backend/src/main/java/com/shopnest/api/common/`.
- [x] T004 [Plan:1.2] Implement user, role, address, authentication service/controller, JWT filter, and role authorization under `backend/src/main/java/com/shopnest/api/security/` and `backend/src/main/java/com/shopnest/api/auth/`.
- [x] T005 [Plan:1.2] Add deterministic first-run account seed for 30 customers and 5 staff/admin users in `backend/src/main/java/com/shopnest/api/`.

### Phase 2: Database-backed catalog and seed

- [x] T006 [Plan:2.1] Implement category, brand, product, image, variant, review, coupon, and banner entities/repositories in `backend/src/main/java/com/shopnest/api/catalog/`.
- [x] T007 [Plan:2.1] Seed 12 categories, 20 brands, 100 products, 40 reviews, 15 coupons, and 10 banners idempotently in the backend catalog seed component.
- [x] T008 [Plan:2.1,2.2] Implement paginated catalog, search, filters, sorting, detail, category, banner, review, and related-product service/controller in `backend/src/main/java/com/shopnest/api/catalog/`.

### Phase 3: Customer commerce

- [x] T009 [Plan:3.1] Implement persistent cart/wishlist entities and APIs, stock checks, and coupon/price calculation in `backend/src/main/java/com/shopnest/api/commerce/`.
- [x] T010 [Plan:3.2] Implement checkout, transactional order/item creation, inventory updates, simulated payment records, order tracking/cancellation, and 50 seeded sample orders in `backend/src/main/java/com/shopnest/api/commerce/`.
- [x] T011 [Plan:3.3] Implement authenticated profile, address, password-change, and product-review operations in `backend/src/main/java/com/shopnest/api/auth/` and `backend/src/main/java/com/shopnest/api/catalog/`.

### Phase 4: Admin capabilities

- [x] T012 [Plan:4.1] Implement role-protected product, inventory, category, brand, order, customer, coupon, banner, and analytics APIs under `backend/src/main/java/com/shopnest/api/admin/`. Categories support create/edit/visibility controls; brands support create/edit. Deletion is intentionally omitted to preserve referenced catalog data.

### Phase 5: Frontend application

- [x] T013 [Plan:5.1] Add typed API client, Redux slices, route layout, protected routes, notifications, and shared loading/error/empty/form UI in `frontend/src/api.ts`, `frontend/src/store.ts`, and `frontend/src/App.tsx`.
- [x] T014 [US1] [Plan:5.2] Build responsive storefront, search suggestions, category/product listing, filters, sort, product detail, reviews, and recently viewed behavior in `frontend/src/App.tsx` and `frontend/src/styles.css`.
- [x] T015 [US2] [Plan:5.2] Build persisted cart/wishlist, coupon calculation display, checkout, simulated payment selection, and order confirmation using `frontend/src/cartSlice.ts`, `frontend/src/wishlistSlice.ts`, `frontend/src/api.ts`, and `frontend/src/App.tsx`.
- [x] T016 [US3] [Plan:1.2,5.2] Build registration/login, demo credentials display, profile, addresses, order history/tracking, password change, and logout in `frontend/src/authSlice.ts`, `frontend/src/api.ts`, and `frontend/src/App.tsx`.
- [x] T017 [US4] [Plan:5.3] Build responsive admin analytics, product/order/customer/marketing/inventory management screens using `frontend/src/api.ts`, `frontend/src/App.tsx`, and `frontend/src/styles.css`.

### Phase 6: Verification and delivery

- [ ] T018 [Plan:6.1] Add focused service/controller integration tests for auth, catalog, seed counts, cart/checkout, stock, and admin permissions under `backend/src/test/java/com/shopnest/api/`. Only health and customer/admin access-control tests are present; commerce/catalog/admin integration coverage remains incomplete.
- [x] T019 [Plan:6.1] Update `docker-compose.yml`, `.env.example`, `README.md`, and OpenAPI documentation for setup, demo accounts, routes, and payment simulation.
- [ ] T020 [Plan:6.1] Backend clean tests (2), frontend tests (3), frontend production build, runtime-plan HTTP probe, Compose config, and live read-only API smoke checks pass. The running Docker stack predates the latest address/security/dependency changes; a rebuild was denied, so deployment and updated-stack API verification remain pending. Browser journeys were not run per the selected HTTP-only validation path.
