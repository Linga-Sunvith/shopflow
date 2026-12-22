# API contract

Base: /api/v1. JSON. Authorization: Bearer <access token>. The token expires after 1 hour. All routes except login require a valid token. Roles below are checked by the server.

| Method | Route | Role | Request |
|---|---|---|---|
| POST | /auth/login | public | email, password |
| GET | /auth/me | authenticated | none |
| GET | /products | authenticated | none |
| POST | /products | ADMIN | sku, name, category, price, reorderLevel, active |
| PUT | /products/{id} | ADMIN | same fields; cannot edit stock directly |
| POST | /inventory/adjustments | ADMIN / STAFF | operationId UUID, productId UUID, delta signed integer, kind enum, reason |
| GET | /inventory/movements?page=0&size=30 | authenticated | max size 100 |
| GET | /dashboard | ADMIN | none |
| GET | /users | ADMIN | none |
| POST | /users | ADMIN | email, displayName, password (12+ characters and ≤72 UTF-8 bytes), role ADMIN/STAFF |

Product representation:
```json
{"id":"uuid","sku":"GRO-104","name":"Basmati Rice 1kg","category":"Grocery","price":120.00,"stockQuantity":50,"reorderLevel":10,"active":true,"version":0,"updatedAt":"2026-12-22T10:00:00Z"}
```
Create products at quantity zero; initial supplier delivery is a RESTOCK. An archived product stays in the catalog/history but cannot be adjusted. Update with active=true to restore.

Adjustment example:
```json
{
 "operationId":"9d112ed3-cc2e-4f8a-a8ef-b4a261074342",
 "productId":"4abe2c01-8d4b-4faf-81b1-da7a81ccbcaa",
 "delta":-2,
 "kind":"SALE",
 "reason":"Counter sale"
}
```
Response: {movement: {...}, product: {...}, replayed: false}. Movement includes operationId, productId, productName, sku, actor, delta, kind, reason, quantityAfter, createdAt. Replaying the identical request with the same account and UUID returns replayed:true; the product reflects current confirmed stock and the movement retains the original quantityAfter.

Status codes: 200, 201, 400 invalid input, 401 authentication failure, 403 permission failure, 404 missing product, 409 conflict/insufficient stock. Request fields must satisfy Bean Validation. Error body for handled app errors: {"message":"..."}, optionally "fields" for validation. Framework security responses may have an empty body. API lists all products for the bounded single-store catalog; pagination/search server-side would be needed for very large catalogs.
