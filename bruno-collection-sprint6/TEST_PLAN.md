# Cafeteria Order System API - Test Plan (Sprint 6 / test-branch)

> **This collection lives in the backend repo (`bruno-collection-sprint6/`) on the local-only `test-branch`.**
> It is a copy of the previous 58-endpoint collection (kept unchanged outside the repo) extended with
> Sprint 6 endpoints from PRs #75, #76, #77 (selective) and #78, fake-merged onto `main`.
> Migrations applied by this branch on an existing DB: `V14` (recipe_based), `V15` (order_id),
> `V16` (item image/description — PR #76's migration renamed V14→V16, contents unchanged).
> See "Teardown" at the bottom before running against a shared DB.

This plan covers the REST endpoints exposed by the backend and the negative cases worth exercising manually in Bruno. The collection asserts successful status codes only; negative cases are run by changing the request body, path ID, query value, or token described below.

## Bruno setup (read first — avoids `getaddrinfo ENOTFOUND {{baseurl}}`)

1. Start PostgreSQL and the backend (`http://localhost:8080`) from `test-branch`.
2. Open this collection in Bruno and **select environment `local`** (top-right environment dropdown) before sending any request. If no environment is selected, `{{baseUrl}}` is unresolved and Bruno reports `getaddrinfo ENOTFOUND {{baseurl}}`. As a safety net, root `collection.bru` also defines `baseUrl` + seeded credentials/IDs as fallback collection variables (environment values win when `local` is selected).
3. Run the three role logins first, in this order: `api-auth/admin/login`, `api-auth/employee/login`, `api-auth/customer/login`. The default customer (`customer1@gmail.com` / `Password1!`) is the account created by `api-auth/register.bru` — run Register once first if Customer Login returns 401 (e.g. the previous demo customer was soft-deleted); registering recreates it. Each login's post-response script saves its token into `adminAccessToken` / `employeeAccessToken` / `customerAccessToken` (and the generic `accessToken`) for the current Bruno session. Token variables in `environments/local.bru` are intentionally left empty (previous values expired) — they are populated at runtime by those scripts, **not** persisted back to the file automatically.
4. Access tokens expire after 1 hour: on any `401`, re-run the matching role login. Refresh requests need Bruno's cookie jar enabled and must run immediately after that role's login (all roles share the refresh-cookie path on localhost).
5. All requests use exactly `{{baseUrl}}` (camelCase) — do not rename it to `baseurl`.

## Prerequisites

- PostgreSQL is running and the backend is running at `http://localhost:8080`.
- The Bruno environment `local` is selected.
- The seeded admin account exists: `admin.seed@admin.com` / `Admin@123`.
- The seeded roles `ADMIN`, `EMPLOYEE`, and `CUSTOMER` exist.
- Bruno's cookie jar is enabled. It stores the HttpOnly `refreshToken` cookie set by the role-specific Login requests; the `refreshToken` environment value is only a manual fallback.
- Existing rows are available for any ID you do not create during the run.

## Environment variables

| Variable | Purpose |
|---|---|
| `baseUrl` | Backend root URL, default `http://localhost:8080` |
| `accessToken` | Active-account alias, updated by every role Login/Refresh |
| `adminAccessToken` | Saved by Admin Login and Admin Refresh |
| `customerAccessToken` | Saved by Customer Login and Customer Refresh |
| `employeeAccessToken` | Saved by Employee Login and Employee Refresh |
| `refreshToken` | Optional manual cookie value |
| `loginEmail` / `loginPassword` | Credentials for the generic active-account Login request |
| `adminEmail` / `adminPassword` | Admin Login credentials |
| `customerEmail` / `customerPassword` | Customer Login credentials |
| `employeeEmail` / `employeePassword` | Employee Login credentials |
| `userId` | Person ID for `/api/users/{id}` |
| `employeeId` | Employee ID for admin/assignment routes |
| `customerId` | Customer ID for admin customer routes |
| `cafeteriaId` | Cafeteria ID for path/body/query values |
| `itemId` | Catalog item ID |
| `stockId` | Cafeteria stock row ID |
| `orderId` | Order ID |
| `receiptId` | Receipt ID |
| `roleId` / `roleName` | Role lookup values |
| `orderStatus` | Optional employee order filter: `PENDING`, `ACCEPTED`, `COMPLETED`, `CANCELLED` |

## Token switching

Each role has its own access-token variable:

- `api-auth/admin/login.bru` and `admin/refresh.bru` update `adminAccessToken`.
- `api-auth/customer/login.bru` and `customer/refresh.bru` update `customerAccessToken`.
- `api-auth/employee/login.bru` and `employee/refresh.bru` update `employeeAccessToken`.
- Every role Login/Refresh also updates `accessToken`, the active-account alias used by `api-auth/me.bru`, `api-auth/logout.bru`, `api-users/me/**`, and `api-users/change-password.bru`.
- Admin-protected folders use `adminAccessToken`, customer folders use `customerAccessToken`, and employee folders use `employeeAccessToken`.

Log in once per role, then run that role's folders without re-login. Refresh has one caveat: all accounts share the same refresh-cookie name and path on localhost, so Bruno's cookie jar contains only the most recent Login cookie. Run a role's Refresh immediately after that role logs in, or set the `Cookie` header manually from a saved `refreshToken`.

## Recommended execution order

### 1. Admin authentication and reference data

1. `api-auth/admin/login.bru` with the seeded admin credentials.
2. `api-auth/me.bru`.
3. `api-roles/get-all-roles.bru`; copy a role into `roleId` and `roleName`.
4. `api-roles/get-role-by-name.bru`.
5. `api-roles/get-role-by-id.bru`.
6. `api-users/admin/get-all-users.bru`.

### 2. Admin setup

1. `api-admin/cafeterias/create-cafeteria.bru`; set `cafeteriaId` from `cafeteriaId` in the response.
2. `api-admin/cafeterias/get-all-cafeterias.bru` and `get-cafeteria-by-id.bru`.
3. `api-admin/items/create-item.bru`; set `itemId` from `itemId` in the response.
4. `api-admin/items/get-all-items.bru` and `get-item-by-id.bru`.
5. `api-admin/employees/create-employee.bru` with the new cafeteria ID; set `employeeId`.
6. `api-admin/employees/get-all-employees.bru` and `get-employee-by-id.bru`.
7. `api-auth/register.bru` to create a customer; copy `personId` into `customerId`.
8. `api-admin/customers/get-all-customers.bru` and `get-customer-by-id.bru`.
9. Optional: `api-employees/get-all-employees.bru` and `api-employees/reassign-cafeteria.bru`.

### 3. Employee inventory setup

1. Run `api-auth/employee/login.bru` for the employee account.
2. `api-employee/cafeteria/get-my-cafeteria.bru`.
3. `api-employee/catalog-items/get-catalog-items.bru` and `get-catalog-item-by-id.bru`.
4. `api-employee/inventory/add-item-to-stock.bru`; set `stockId` from the response.
5. `api-employee/inventory/replenish-stock.bru`.
6. `api-employee/inventory/get-inventory.bru`, `get-available-items.bru`, and `history/get-stock-history.bru`.

### 4. Customer ordering

1. Run `api-auth/customer/login.bru` for the customer account.
2. `api-customer/cafeterias/get-cafeterias.bru`.
3. `api-customer/cafeterias/get-menu.bru`.
4. `api-orders/create-order.bru`; set `orderId` from `orderId` in the response.
5. `api-orders/get-my-orders.bru` and `get-order-details.bru`.
6. Keep this order pending for the employee flow. Create a separate order for cancellation tests.

### 5. Employee order processing

1. Run `api-auth/employee/login.bru` again if the employee token is stale.
2. `api-employee/orders/get-orders.bru` with `orderStatus=PENDING`.
3. `api-employee/orders/get-order-details.bru`.
4. `api-employee/orders/accept-order.bru`.
5. `api-employee/orders/confirm-payment.bru`; copy `receipt.receiptId` into `receiptId`.
6. `api-employee/receipts/get-employee-receipts.bru`.
7. Use a separate pending order to test `cancel-order.bru`.

### 6. Customer receipt checks

1. Run `api-auth/customer/login.bru` again if the customer token is stale.
2. `api-customer/receipts/get-my-receipts.bru`.
3. `api-customer/receipts/get-receipt-by-id.bru`.

### 7. Profile and admin user management

1. `api-users/me/get-my-profile.bru`.
2. `api-users/me/update-my-profile.bru`.
3. `api-users/change-password.bru` only with a disposable account, then update its password variable and `loginPassword`.
4. `api-users/admin/get-user-by-id.bru`, `edit-user.bru`, and `delete-user.bru` while using an admin token.

### 8. Cleanup and logout

1. Delete disposable resources as admin if desired: stock/order data first, then employee, customer, item, cafeteria.
2. Run the matching role Logout last because it revokes that session: `api-auth/admin/logout.bru`, `api-auth/customer/logout.bru`, or `api-auth/employee/logout.bru`.
3. Log in again before further testing.

## Negative cases

| Area | Case | Expected |
|---|---|---|
| Security | Protected request with no token | 401 |
| Security | Protected request with malformed, invalid, or expired token | 401 |
| Security | Customer token on an admin or employee route | 403 |
| Security | Employee token on an admin or customer route | 403 |
| Register | Duplicate email | 409 |
| Register | Invalid full name, phone, email domain, or weak password | 400 |
| Login | Wrong password | 401 |
| Login | Blank email or password shorter than 8 characters | 400 |
| Refresh | No `refreshToken` cookie | 400 |
| Refresh | Invalid or expired refresh token | 401 |
| Logout | No bearer token | 401 |
| Users | `PUT /api/users/me` with invalid name or phone | 400 |
| Users | Change password with wrong current password | 400 |
| Users | New and confirm password do not match | 400 |
| Users | New password equals current password | 400 |
| Users | Get unknown user ID as admin | 404 |
| Users | Delete the admin account | 403 |
| Roles | Unknown role name or ID | 404 |
| Cafeterias | Invalid cafeteria name or phone | 400 |
| Cafeterias | Duplicate cafeteria name or phone | 409 |
| Cafeterias | Unknown cafeteria ID | 404 |
| Items | Blank/short name, price below `0.01`, above `999.99`, or more than 2 decimals | 400 |
| Items | Duplicate active item name | 400 |
| Items | Unknown item ID | 404 |
| Admin employees | Duplicate employee email | 409 |
| Admin employees | Invalid or unknown cafeteria assignment | 400 for null, 404 for unknown cafeteria, 409 for an already-current assignment |
| Admin customers | Unknown customer ID | 404 |
| Assignment | `cafeteriaId` missing, null, or zero | 400 |
| Inventory | Add stock with missing item/quantity, quantity 0, or quantity above 10000 | 400 |
| Inventory | Quantity sent as `1.5` or `"2"` instead of a JSON integer | 400 |
| Inventory | Add an item already stocked in this cafeteria | 409 |
| Inventory | Replenish unknown stock ID | 404 |
| Inventory | Replenish another cafeteria's stock row | 403 |
| Inventory | Replenish an item removed from the catalog | 400 |
| Orders | Create order with an empty `items` array | 400 |
| Orders | Create order with unknown cafeteria or item ID | 404 |
| Orders | Create order with quantity zero or a non-integer quantity | 400 |
| Orders | Create order with insufficient stock | 400, code `INSUFFICIENT_STOCK` |
| Orders | Cancel an order that is already accepted/completed/cancelled | 409 |
| Employee orders | Accept an order that is not pending | 409 |
| Employee orders | Confirm payment before accepting the order | 409 |
| Employee orders | Confirm payment twice | 409 |
| Employee orders | Send `cafeteriaId` that does not match the employee token | 403 |
| Receipts | Unknown receipt ID | 404 |
| General | Malformed JSON body | 400 |

## Response sanity checks

- Login: `accessToken`, `tokenType`, `personId`, `fullName`, `email`, `roleName`.
- User: `personId`, `fullName`, `email`, `phone`, `roleName`.
- Employee: `id`, `fullName`, `email`, `phone`, `roleName`, `cafeteriaId`, `cafeteriaName`.
- Order: `orderId`, `cafeteriaId`, `cafeteriaName`, `status`, `totalAmount`, `createdAt`, `items`.
- Receipt: `receiptId`, `receiptNumber`, `orderId`, `cafeteriaName`, `items`, `totalAmount`, `paymentMethod`, `paymentDateTime`.
- Application error: `message`, optional `errors`, optional `code`.
- Spring Security 401: `status`, `error`, `message`.

## Sprint 6 additions (PRs #75–#78 on test-branch)

New env vars: `ingredientId`, `optionalIngredientId`, `recipeItemId`, `recipeOrderId`, `otherCafeteriaId`.

Execution order mirrors Sprint 6 Task 09 (Definition of Done) — run after sections 1–3 above:

1. **Admin ingredients:** `api-admin/ingredients/create-ingredient.bru` (sets `ingredientId`, base `KG`, central stock 10), `create-optional-ingredient.bru` (sets `optionalIngredientId`), `update-ingredient.bru`, `get-all-ingredients.bru`.
2. **Employee transfers:** employee login, then `api-employee/ingredients/pull-ingredient.bru` (2 KG central→cafeteria) and `pull-optional-ingredient.bru` (1 KG). Negatives: `pull-ingredient-insufficient.bru` (999999 → 400, nothing changes), `pull-ingredient-other-cafeteria.bru` (→ 403), `get-central-ingredients.bru` (200 from PR #80 `GET /api/employee/ingredients`).
3. **Item recipe:** `api-admin/items/create-item-with-recipe.bru` (sets `recipeItemId`; includes `imageUrl`/`description` from PR #76 and a recipe: required 200 G chicken, optional 10 G cheese), `update-item-recipe.bru`, `create-item-invalid-recipe.bru` (unknown ingredient → 400). Also stock the recipe item into the cafeteria via the existing employee inventory flow (`api-employee/inventory/add-item-to-stock.bru`) so it is offered on the menu.
4. **Menu:** `api-customer/cafeterias/get-menu.bru` — items carry `ingredients[]` (`removable`, `available`), `imageUrl`, `description`, and **no** stock quantities.
5. **Order with customization:** `api-orders/create-order-remove-optional-ingredient.bru` (sets `recipeOrderId`; price unchanged), then `get-order-with-removed-ingredients.bru` (item shows 1 removed ingredient). Negatives: `create-order-remove-required-ingredient.bru` (→ 400), `create-order-insufficient-ingredients.bru` (→ 409 `INSUFFICIENT_STOCK`).
6. **Employee processing:** accept → confirm payment (existing `api-employee/orders/*` requests); verify `removedIngredients` in order details and in the receipt (existing receipt requests). Cancel a separate pending recipe order and confirm only actually-deducted quantities return; cancelling twice → 409.
7. **Linked-delete blocks:** `api-admin/ingredients/delete-ingredient-in-use.bru` (→ 409) and `api-employee/ingredients/delete-linked-cafeteria-ingredient.bru` (→ 409).
8. **Audit (read-only):** `api-admin/ingredients/get-ingredient-history.bru`, `api-employee/ingredients/get-cafeteria-ingredient-history.bru` — movements expose `movementType` (`CENTRAL_ADJUSTMENT`/`TRANSFER_OUT`/`TRANSFER_IN`/`ORDER_DEDUCTION`), `previousQuantity`/`newQuantity`, `performedByUserId`. A failed order/pull must add **no** movement.
9. **Cleanup (destructive, last):** `api-admin/ingredients/soft-delete-ingredient.bru` + `restore-ingredient.bru` (optional ingredient), and only on disposable data `api-admin/cafeterias/delete-cafeteria-with-pending-order.bru` (PR #78: pending orders cancelled first → 204).

### Sprint 6 negative cases

| Area | Case | Expected |
|---|---|---|
| Admin ingredients | Delete ingredient used by an active recipe | 409 naming the items |
| Admin ingredients | Change `baseUnit` after a recipe/movement uses it | 409 |
| Recipe | Unknown / inactive / duplicate ingredient, incompatible unit, non-positive quantity | 400 |
| Transfer | Quantity above central stock | 400, both balances unchanged |
| Transfer | Other cafeteria's id in path | 403 |
| Employee delete | Ingredient linked to an offered item in that cafeteria | 409 |
| Order | Remove a required ingredient | 400 |
| Order | Remove an ingredient not in the recipe | 400 |
| Order | Insufficient ingredient stock | 409 `INSUFFICIENT_STOCK` |
| Order | Cancel twice | 409 |
| Menu | Recipe item with a missing required ingredient | `available=false` |
| Cafeteria delete | Pending orders present | Orders auto-cancelled, stock restored, cafeteria soft-deleted (204); ACCEPTED orders present → 409, nothing changes |
| Cafeteria pause (V18) | Order while paused / pause+resume | `POST .../pause` sets `pausedAt` (idempotent, WRITE lock); new order at paused cafeteria → 409; existing orders unaffected; `POST .../resume` clears it and ordering works again; delete while paused follows the hybrid policy above |
| Delete customer | Customer has ACCEPTED orders / only PENDING | ACCEPTED → 409, nothing changes (complete payment first); PENDING only → auto-cancelled with stock restored, then customer soft-deleted (204) |
| Delete employee | Last employee + ACCEPTED orders in cafeteria | → 409 (assign another employee or complete the accepted orders first); non-last employee, or last employee with only PENDING → 204 (accepted orders are cafeteria-scoped and remain completable by the remaining/new employee) |

### Known gaps discovered on test-branch (edit before real merges)

1. **Employee central ingredient list — resolved by PR #80:** `GET /api/employee/ingredients` returns active central ingredients (no price field). The transfer screen must use this path, not the admin list.
2. **Audit contract — adapters added on test-branch:** `GET /api/admin/ingredient-stock-updates` and `GET /api/employee/cafeterias/{cafeteriaId}/ingredient-stock-updates` with filters `cafeteriaId`/`ingredientId`/`movementType`/`from`/`to` (canonical param: `movementType`), alongside the existing `/history` endpoints. Response fields stay backend names (`movementId/movementType/previousQuantity/newQuantity/updatedAt`) — FE #29 already maps these and filters client-side; either path works.
3. **Order-cancel restore movement — added on test-branch:** successful ingredient restore on cancellation records `ORDER_CANCEL_RESTORE` per ingredient in the same transaction; failed cancellations record nothing.
4. **Availability rule differs from Task 03 text:** menu marks a recipe item available when only a *removable* ingredient is missing (`available || removable`); Task 03 requires **all** ingredients sufficient for one unit. PR #77's `ItemAvailabilityService` (taken selectively into test-branch, not wired into the menu) implements the strict rule — team decision needed.
5. **Cafeteria delete policy — HYBRID (adopted):** cafeteria row WRITE lock first (PR #80, blocks new orders during delete so a high order rate cannot starve deletion); ACCEPTED orders → 409 nothing changes; PENDING orders auto-cancelled in the same transaction with strict stock/ingredient restore (PR #78 intent, without its cap/swallow); COMPLETED/CANCELLED never block. Direct customer/employee cancels keep strict restore (overflow → 409, rollback).
6. **ERD updates pending** (Task 00): `order_items.recipe_based`, `ingredient_stock_updates.order_id`, `items.image_url/description`. Column renames in V17: `ingredients.unit_price → buy_price` (JSON field `buyPrice` everywhere for ingredients — order item `unitPrice` is a different field and stays), and `employee_id → performed_by_user_id` in both movement tables (JPA field stays `employee`).
7. **No CI on any PR** — local `./gradlew test` on PostgreSQL is the gate (103 tests pass on test-branch at time of writing).

## Teardown (restore the existing DB to main / V13)

> Run only with the backend stopped. Deleting `flyway_schema_history` rows alone is **not** enough:
> the V14–V16 migrations are not idempotent, so re-running them would fail on existing columns.
> Script: `TEARDOWN_test-branch.sql` in this folder (drops the V15 index/constraint, drops the
> V14/V15/V16 columns with `IF EXISTS`, then deletes their `flyway_schema_history` rows, then
> removes Sprint 6 test data if still present). Afterwards start `main` and confirm it boots clean.
> A full pre-test backup (`pg_dump`) was taken before applying migrations on the test machine.

## Notes

- Role-specific Login and Refresh requests write access tokens automatically. The generic Login/Refresh requests only update the active `accessToken`.
- Refreshing requires the cookie from the most recent Login; if the cookie jar is unavailable, add a `Cookie` header manually using `refreshToken`.
- Deletes are soft deletes. Run delete requests last and update IDs afterwards.
- `change-password.bru` mutates the selected account. Prefer a disposable customer account.
