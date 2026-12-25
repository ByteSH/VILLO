# VILLO — API Documentation

**Village House Booking System** — REST API reference with request/response formats and test cases.

| | |
|---|---|
| Base URL (local) | `http://localhost:8080` |
| Content-Type | `application/json` (except image upload → `multipart/form-data`) |
| Auth | `Authorization: Bearer <accessToken>` (HS256 JWT) |
| Dates | ISO `yyyy-MM-dd` |
| Money | JSON number with 2 decimals (`BigDecimal` / `DECIMAL(10,2)`) |

Roles: **GUEST** and **HOST** only.

---

## 1. Authentication

Phone + OTP based. Phone is the only identity; no username, email or password.

```
POST /api/auth/register     { name, phone }          → sends OTP (REGISTER); always GUEST
POST /api/auth/login        { phone }                → sends OTP (LOGIN)
POST /api/auth/login/verify { phone, otp }           → { accessToken, user }
GET  /api/auth/me           Bearer token             → current user
```

- **Dev mode:** OTP is returned in `devOtp` (when `OTP_EXPOSE=true`, default dev) and printed in logs.
- **JWT claims:** `sub` = user id, `phone`, `role`. Default expiry **1440 min (24 h)**.
- **Roles:** `GUEST`, `HOST`. Role checked with `@PreAuthorize("hasRole('...')")`.
- **Host accounts:** `HOST` cannot self-register. Hosts are created manually in the DB (or from the future admin app) and log in with the same phone + OTP flow.

### Seeded test accounts (`data.sql`)

| Phone | Role | Name |
|---|---|---|
| `9876543210` | HOST | Ramesh Patil |
| `9876543211` | HOST | Sunita Devi |
| `9876543212` | GUEST | Aarav Sharma |
| `9876543213` | GUEST | Priya Nair |
| `9876543214` | GUEST | Imran Qureshi |

Seeded host accounts are for local dev/testing only; new self-registrations are always `GUEST`.

### OTP rules

| Rule | Value |
|---|---|
| Length / validity | 6 digits / 5 minutes |
| Max wrong attempts | 3 (4th call → 429) |
| Resend cooldown | 60 seconds per phone |
| Daily cap | 5 OTPs per phone |
| Storage | BCrypt hash only (`otp_codes.code_hash`) |

---

## 2. Standard error format

```json
{
  "timestamp": "2026-12-16T19:46:02.006389900Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid value for 'id'",
  "path": "/api/properties/abc"
}
```

Validation errors add `details`:

```json
{
  "timestamp": "2026-12-16T19:46:23.832420200Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": { "phone": "must be a 10-digit Indian mobile number" },
  "path": "/api/auth/register"
}
```

Security-layer errors (before a controller is reached):

```json
{ "status": 401, "error": "Unauthorized", "message": "Authentication required" }
```

### Status codes

| Code | Meaning | When |
|---|---|---|
| 200 | OK | GET / PUT / PATCH success |
| 201 | Created | POST success |
| 204 | No Content | image deleted |
| 400 | Bad Request | validation, bad date, invalid file type, malformed JSON, non-multipart upload |
| 401 | Unauthorized | missing / invalid token |
| 403 | Forbidden | wrong role, not the owner |
| 404 | Not Found | entity missing |
| 405 | Method Not Allowed | wrong HTTP method on a valid path |
| 409 | Conflict | overlapping dates, duplicate phone |
| 415 | Unsupported Media Type | wrong `Content-Type` |
| 429 | Too Many Requests | OTP cooldown, daily cap, too many wrong attempts |
| 502 | Bad Gateway | Supabase storage unavailable |

---

## 3. Endpoints index (21)

### Public

| # | Method | Path |
|---|---|---|
| 1 | GET | `/api/properties` |
| 2 | GET | `/api/properties/{id}` |

### Auth

| # | Method | Path | Auth |
|---|---|---|---|
| 3 | POST | `/api/auth/register` | — |
| 4 | POST | `/api/auth/login` | — |
| 5 | POST | `/api/auth/login/verify` | — |
| 6 | GET | `/api/auth/me` | JWT |

### Host (HOST role)

| # | Method | Path |
|---|---|---|
| 7 | POST | `/api/properties` |
| 8 | PUT | `/api/properties/{id}` |
| 9 | GET | `/api/host/properties` |

### Host browse (HOST role)

| # | Method | Path |
|---|---|---|
| 10 | GET | `/api/host/properties-all` |
| 11 | GET | `/api/host/properties-all/{id}` |

### Images (HOST + ownership)

| # | Method | Path |
|---|---|---|
| 12 | POST | `/api/properties/{id}/images` |
| 13 | DELETE | `/api/properties/{id}/images/{imageId}` |
| 14 | PATCH | `/api/properties/{id}/images/{imageId}/cover` |

### Bookings

| # | Method | Path | Auth |
|---|---|---|---|
| 15 | POST | `/api/bookings` | JWT |
| 16 | GET | `/api/bookings/my` | JWT |
| 17 | GET | `/api/bookings/{id}` | JWT |
| 18 | PATCH | `/api/bookings/{id}/cancel` | JWT |
| 19 | GET | `/api/host/bookings` | HOST |
| 20 | PATCH | `/api/host/bookings/{id}/confirm` | HOST |

### Queries

| # | Method | Path | Auth |
|---|---|---|---|
| 21 | POST | `/api/queries` | JWT |

---

## 4. Public APIs

### 1) GET `/api/properties`

Properties list. Optional `city` filter (case-insensitive).
`bookedDates` = blocked nights from **today to next 30 days** (`PENDING`/`CONFIRMED` bookings only; check-out day is free).

| Param | Type | Required | Example |
|---|---|---|---|
| `city` | query | no | `Guhagar` |

**200**
```json
[
  {
    "id": 1,
    "title": "Konkan Village House",
    "city": "Guhagar",
    "district": "Ratnagiri",
    "state": "Maharashtra",
    "pricePerNight": 1800.00,
    "maxGuests": 6,
    "pool": false,
    "turf": true,
    "coverImage": "https://picsum.photos/seed/villo-konkan-1/1200/800",
    "bookedDates": ["2026-12-26", "2026-12-27", "2026-12-28"]
  }
]
```

| Field | Meaning |
|---|---|
| `pool`, `turf` | amenities booleans |
| `coverImage` | resolved public URL or `null` |
| `bookedDates` | sorted blocked dates, `[]` when nothing booked in next 30 days |

---

### 2) GET `/api/properties/{id}`

Full detail. `bookedDates` = blocked nights from **today to next 3 months (90 days)**.

**Input**
```
GET /api/properties/1
```

**200**
```json
{
  "id": 1,
  "title": "Konkan Village House",
  "description": "Sea-facing traditional village house with an open courtyard and home-cooked meals.",
  "address": "Near Guhagar Beach, Tal. Guhagar",
  "city": "Guhagar",
  "district": "Ratnagiri",
  "state": "Maharashtra",
  "pricePerNight": 1800.00,
  "maxGuests": 6,
  "bedrooms": 2,
  "bathrooms": 2,
  "pool": false,
  "turf": true,
  "createdAt": "2026-12-16T09:27:16",
  "updatedAt": "2026-12-16T09:27:16",
  "images": [
    { "id": 1, "url": "https://picsum.photos/seed/villo-konkan-1/1200/800", "sortOrder": 0, "cover": true },
    { "id": 2, "url": "https://picsum.photos/seed/villo-konkan-2/1200/800", "sortOrder": 1, "cover": false }
  ],
  "bookedDates": ["2026-12-26", "2026-12-27", "2026-12-28"]
}
```

**Errors:** `404 Property not found: 999`; `400 Invalid value for 'id'`.

---

## 5. Auth APIs

### 3) POST `/api/auth/register`

Creates a `GUEST` account and sends a REGISTER OTP. `HOST` self-registration is disabled; hosts are created manually in the DB / from the admin app and log in with the same phone + OTP flow.

**Request**
```json
{ "name": "Test User", "phone": "9000000001" }
```

| Field | Validation |
|---|---|
| `name` | not blank, ≤ 100 |
| `phone` | `^[6-9]\d{9}$`, unique |

**201**
```json
{ "message": "OTP sent successfully", "expiresInSeconds": 300, "devOtp": "168708" }
```

**Errors**

| Case | Status | Message |
|---|---|---|
| invalid phone | 400 | validation `details.phone` |
| phone already registered | 409 | `Phone already registered. Please login instead.` |
| OTP cooldown / daily cap | 429 | `Please wait 60 seconds ...` / `Daily OTP limit reached. Try again tomorrow.` |

---

### 4) POST `/api/auth/login`

**Request**
```json
{ "phone": "9876543212" }
```

**200**
```json
{ "message": "OTP sent successfully", "expiresInSeconds": 300, "devOtp": "570571" }
```

**Errors:** `404 No account found for this phone. Please register first.`; `429` cooldown.

---

### 5) POST `/api/auth/login/verify`

**Request**
```json
{ "phone": "9000000001", "otp": "168708" }
```

**200**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 86400,
  "user": {
    "id": 124, "name": "Test User",
    "phone": "9000000001", "role": "GUEST", "createdAt": "2026-12-16T20:13:26.784771"
  }
}
```

**Errors**

| Case | Status | Message |
|---|---|---|
| wrong OTP | 400 | `Invalid OTP` (increments attempts) |
| no active OTP | 400 | `No active OTP for this phone. Request a new OTP.` |
| OTP expired | 400 | `OTP expired. Request a new OTP.` |
| attempts exhausted | 429 | `Too many wrong attempts. Request a new OTP.` |
| bad format | 400 | validation `details.otp` |

---

### 6) GET `/api/auth/me`

**200**
```json
{ "id": 6, "name": "Aarav Sharma", "phone": "9876543212", "role": "GUEST", "createdAt": "2026-12-16T18:09:19" }
```

**Errors:** `401` without / invalid token.

---

## 6. Host property APIs (role HOST)

All require `Authorization: Bearer <HOST token>` → `401` no token, `403` non-HOST.

### Common request body — `PropertyCreateRequest`

Used by #7 (create) and #8 (update).

```json
{
  "title": "Test Host Property",
  "description": "Created via API test",
  "city": "Pune",
  "district": "Pune",
  "state": "Maharashtra",
  "address": "Baner Road",
  "pricePerNight": 2000.00,
  "maxGuests": 4,
  "bedrooms": 2,
  "bathrooms": 1,
  "pool": false,
  "turf": true
}
```

| Field | Validation |
|---|---|
| `title` | not blank, ≤ 150 |
| `description` | not blank, ≤ 2000 |
| `city`, `district`, `state` | not blank, ≤ 100 |
| `address` | not blank, ≤ 255 |
| `pricePerNight` | not null, ≥ 0 |
| `maxGuests` | not null, ≥ 1 |
| `bedrooms`, `bathrooms` | optional, ≥ 0 |
| `pool`, `turf` | not null |

`hostId` always comes from the token.

### Common response — `HostPropertyResponse`

```json
{
  "id": 6,
  "title": "Test Host Property",
  "description": "Created via API test",
  "city": "Pune",
  "district": "Pune",
  "state": "Maharashtra",
  "address": "Baner Road",
  "pricePerNight": 2000.00,
  "maxGuests": 4,
  "bedrooms": 2,
  "bathrooms": 1,
  "pool": false,
  "turf": true,
  "coverImage": null,
  "createdAt": "2026-12-16T18:22:54.980991",
  "updatedAt": "2026-12-16T18:22:55.000000"
}
```

---

### 7) POST `/api/properties`

**Input:** `PropertyCreateRequest` → **201** `HostPropertyResponse`

**Errors:** `401` no token; `403` GUEST; `400` validation with `details`.

---

### 8) PUT `/api/properties/{id}`

**Input:** `PropertyCreateRequest` → **200** updated `HostPropertyResponse`

**Errors:** `404 Property not found: 999999`; `403 You can only manage your own properties`; `400` validation.

---

### 9) GET `/api/host/properties`

All properties of the logged-in host, newest first. **200:** `[ HostPropertyResponse, ... ]`

---

### 10) GET `/api/host/properties-all` (HOST)

Host-only browse list: **all** properties (not only own), newest first, with the property's host details. No request params/body.

**200**
```json
[
  {
    "id": 1,
    "title": "Konkan Village House",
    "city": "Guhagar",
    "district": "Ratnagiri",
    "state": "Maharashtra",
    "address": "Near Guhagar Beach, Tal. Guhagar",
    "pricePerNight": 1800.00,
    "maxGuests": 6,
    "bedrooms": 2,
    "bathrooms": 2,
    "pool": false,
    "turf": true,
    "coverImage": "https://picsum.photos/seed/villo-konkan-1/1200/800",
    "createdAt": "2026-12-16T09:27:16",
    "updatedAt": "2026-12-16T09:27:16",
    "host": {
      "id": 4,
      "name": "Ramesh Patil",
      "phone": "9876543210",
      "joinedAt": "2026-12-16T12:39:19"
    }
  }
]
```

**Errors:** `401` no/invalid token; `403` GUEST. Returns `[]` when there are no properties.

---

### 11) GET `/api/host/properties-all/{id}` (HOST)

Host-only full detail of any property by id, including host details, images and booked dates (next 90 days).

**200**
```json
{
  "id": 1,
  "title": "Konkan Village House",
  "description": "Sea-facing traditional village house with an open courtyard and home-cooked Konkani meals.",
  "address": "Near Guhagar Beach, Tal. Guhagar",
  "city": "Guhagar",
  "district": "Ratnagiri",
  "state": "Maharashtra",
  "pricePerNight": 1800.00,
  "maxGuests": 6,
  "bedrooms": 2,
  "bathrooms": 2,
  "pool": false,
  "turf": true,
  "host": {
    "id": 4,
    "name": "Ramesh Patil",
    "phone": "9876543210",
    "joinedAt": "2026-12-16T12:39:19"
  },
  "images": [
    { "id": 1, "url": "https://picsum.photos/seed/villo-konkan-1/1200/800", "sortOrder": 0, "cover": true },
    { "id": 2, "url": "https://picsum.photos/seed/villo-konkan-2/1200/800", "sortOrder": 1, "cover": false }
  ],
  "bookedDates": ["2026-12-26", "2026-12-27", "2026-12-28"],
  "createdAt": "2026-12-16T09:27:16",
  "updatedAt": "2026-12-16T09:27:16"
}
```

**Errors:** `401` no/invalid token; `403` GUEST; `404 Property not found: 999999`; `400 Invalid value for 'id'`.

---

## 7. Property image APIs (role HOST + ownership)

### 12) POST `/api/properties/{id}/images`

`multipart/form-data`, field name **`file`**.

| Rule | Value |
|---|---|
| Allowed types | `image/jpeg`, `image/png`, `image/webp` |
| Max size | 5 MB |
| Max images / property | 10 |
| Storage | Supabase bucket, key `properties/{id}/{uuid}.{ext}` |
| First image | automatically `cover: true` |

**Curl**
```bash
curl -X POST http://localhost:8080/api/properties/6/images \
  -H "Authorization: Bearer <HOST_TOKEN>" \
  -F "file=@photo.png;type=image/png"
```

**201**
```json
{
  "id": 11,
  "url": "https://<project>.supabase.co/storage/v1/object/public/VILLO_PROPERTY_IMAGE/properties/6/f81bae5e-e48b-4d8a-81af-96a3f0d1a173.png",
  "sortOrder": 0,
  "cover": true
}
```

**Errors**

| Case | Status | Message |
|---|---|---|
| no token / GUEST / other host | 401 / 403 / 403 | `You do not have permission...` / `You can only manage your own properties` |
| not multipart | 400 | `Request must be multipart/form-data with a 'file' field` |
| file missing | 400 | `Missing multipart field 'file'` |
| wrong type | 400 | `Unsupported file type. Allowed: JPEG, PNG, WEBP` |
| > 5MB | 400 | `File is too large. Maximum size is 5MB.` |
| > 10 images | 400 | `Maximum 10 images per property` |
| storage failure | 502 | `Image storage is not available right now. Please try again.` |

---

### 13) DELETE `/api/properties/{id}/images/{imageId}`

Deletes DB row + stored object; if it was the cover, the first remaining image becomes cover.

**204** — empty body. **Errors:** `404 Image not found: 11`, `403`.

---

### 14) PATCH `/api/properties/{id}/images/{imageId}/cover`

Makes this the single cover image.

**200**
```json
{
  "id": 12,
  "url": "https://<project>.supabase.co/storage/v1/object/public/VILLO_PROPERTY_IMAGE/properties/6/306a9031-75ae-47d0-bbff-0c280b0734cd.png",
  "sortOrder": 1,
  "cover": true
}
```

**Errors:** `404 Image not found: {imageId}`, `403`.

---

## 8. Booking APIs

### 15) POST `/api/bookings` (any logged-in user)

**Request**
```json
{ "propertyId": 1, "checkIn": "2026-12-22", "checkOut": "2026-12-24", "guests": 2 }
```

| Field | Validation |
|---|---|
| `propertyId` | not null |
| `checkIn`, `checkOut` | not null, today or future |
| `guests` | not null, ≥ 1 |

**Rules:** cannot book own property; `checkOut > checkIn`; `guests <= maxGuests`; no overlap with `PENDING`/`CONFIRMED`; `totalAmount = pricePerNight × nights` server-side; starts `PENDING`; property row locked (`FOR UPDATE`) so concurrent requests can't double-book.

**201**
```json
{
  "id": 17,
  "propertyId": 1,
  "propertyTitle": "Konkan Village House",
  "guestId": 6,
  "guestName": "Aarav Sharma",
  "checkIn": "2026-12-22",
  "checkOut": "2026-12-24",
  "guests": 2,
  "totalAmount": 3600.00,
  "status": "PENDING",
  "createdAt": "2026-12-17T00:45:27.669418"
}
```

**Errors**

| Case | Status | Message |
|---|---|---|
| no token | 401 | — |
| property missing | 404 | `Property not found: 99999` |
| own property | 400 | `You cannot book your own property` |
| checkOut ≤ checkIn | 400 | `checkOut must be after checkIn` |
| guests > capacity | 400 | `Guests exceed maximum capacity (6)` |
| dates taken | 409 | `Selected dates are not available` |

---

### 16) GET `/api/bookings/my`

**200:** array of `BookingResponse` (same shape as #15).

---

### 17) GET `/api/bookings/{id}`

Visible only to the booking's guest or the property's host.

**200:** `BookingResponse` · **Errors:** `404 Booking not found: 999999`, `403 You do not have access to this booking`.

---

### 18) PATCH `/api/bookings/{id}/cancel`

Guest cancels own `PENDING`/`CONFIRMED` booking before check-in day.

**200:** `BookingResponse` with `"status": "CANCELLED"`

**Errors:** `403 You can only cancel your own bookings`; `400 Only PENDING or CONFIRMED bookings can be cancelled`; `400 Stay has already started; cancellation is not allowed`.

---

### 19) GET `/api/host/bookings` (HOST)

All bookings on properties owned by the logged-in host, newest first. **200:** `[ BookingResponse ]` · `403` non-HOST.

---

### 20) PATCH `/api/host/bookings/{id}/confirm` (HOST)

**Request (confirm)** `{ "status": "CONFIRMED" }` · **Request (reject)** `{ "status": "CANCELLED" }`

**200:** `BookingResponse` with new status

**Errors:** `403 You can only manage bookings for your own properties`; `400 Host can only CONFIRMED or CANCELLED (reject) a booking`; `400 Only PENDING bookings can be confirmed or rejected`.

### Booking status flow

```
              host confirm                daily job after check-out
PENDING ─────────────────────► CONFIRMED ──────────────────────────► COMPLETED
   │                               │
   ├── host reject (CANCELLED)     └── guest cancel ──► CANCELLED
   └── guest cancel ──► CANCELLED
```

`COMPLETED` is set by `BookingCompletionScheduler` (`cron 0 0 1 * * *`) for `CONFIRMED` bookings whose `checkOut <= today`.

---

## 9. Query API

### 21) POST `/api/queries` (any logged-in user)

Raises a query for the logged-in user. Phone is taken from the JWT; `queryType` defaults to `CONTACT_SUPPORT` if the body is omitted or blank.

**Request (optional)**
```json
{ "queryType": "CONTACT_SUPPORT" }
```

**201**
```json
{
  "id": 1,
  "phone": "9876543212",
  "queryType": "CONTACT_SUPPORT",
  "createdAt": "2026-12-24T12:00:00"
}
```

**Errors:** `401` without / invalid token; `400` if `queryType` longer than 50 characters.

---

## 10. Test cases

```bash
BASE=http://localhost:8080
```

### TC-01 — Get tokens

```bash
# 1. send OTP
curl -s -X POST $BASE/api/auth/login -H "Content-Type: application/json" -d '{"phone":"9876543212"}'
# → 200 {"message":"OTP sent successfully","expiresInSeconds":300,"devOtp":"123456"}

# 2. verify OTP
curl -s -X POST $BASE/api/auth/login/verify -H "Content-Type: application/json" \
  -d '{"phone":"9876543212","otp":"123456"}'
# → 200 {"accessToken":"eyJ...","tokenType":"Bearer","expiresInSeconds":86400,"user":{...}}
```

Repeat for a HOST (`9876543210`) and another HOST (`9876543211`).

### TC-02 — Public endpoints

| # | Request | Expected |
|---|---|---|
| 1 | `GET /api/properties` | 200 array with `pool`, `turf`, `coverImage`, `bookedDates[]` (no `hostName`) |
| 2 | `GET /api/properties?city=guhagar` | 200 case-insensitive filter |
| 3 | `GET /api/properties/1` | 200 `images[]`, `bookedDates[]` (next 3 months); no `host` object |
| 4 | `GET /api/properties/999999` | 404 `Property not found: 999999` |
| 5 | `GET /api/properties/abc` | 400 `Invalid value for 'id'` |
| 6 | `GET /api/properties/1/availability` | 404 (endpoint removed) |
| 7 | `GET /api/properties/1/reviews` | 404 (endpoint removed) |
| 8 | `GET /public/health-check` | 401 (endpoint removed) |

### TC-03 — Auth edge cases

| # | Request | Expected |
|---|---|---|
| 1 | `GET /api/auth/me` no token | 401 `{"status":401,"error":"Unauthorized","message":"Authentication required"}` |
| 2 | `GET /api/auth/me` with token | 200 user JSON |
| 3 | `POST /api/auth/register` duplicate phone | 409 `Phone already registered. Please login instead.` |
| 4 | `POST /api/auth/register` `phone:"123"` | 400 `Validation failed` `details.phone:"must be a 10-digit Indian mobile number"` |
| 5 | `POST /api/auth/register` `{name, phone, role:"HOST"}` | 201, account still created as `GUEST` (role field ignored) |
| 6 | `POST /api/auth/login` unknown phone | 404 `No account found for this phone. Please register first.` |
| 7 | OTP request inside 60s cooldown | 429 `Please wait 60 seconds before requesting another OTP` |
| 8 | `login/verify` wrong OTP | 400 `Invalid OTP` |
| 9 | 4th wrong OTP attempt | 429 `Too many wrong attempts. Request a new OTP.` |

### TC-04 — Host property lifecycle

| # | Request | Expected |
|---|---|---|
| 1 | `POST /api/properties` no token | 401 |
| 2 | `POST /api/properties` GUEST token | 403 `You do not have permission to perform this action` |
| 3 | `POST /api/properties` HOST token + valid body | 201 `HostPropertyResponse` (no status field) |
| 4 | `GET /api/host/properties` HOST | 200 includes the new property |
| 5 | `GET /api/host/properties` GUEST | 403 |
| 6 | `PUT /api/properties/{id}` owner | 200 updated fields |
| 7 | `PUT /api/properties/{id}` other host | 403 `You can only manage your own properties` |
| 8 | `PUT /api/properties/999999` | 404 `Property not found: 999999` |
| 9 | `PATCH /api/properties/{id}/status` | 404 (endpoint removed) |

### TC-05 — Image upload

```bash
printf 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==' | base64 -d > test.png
```

| # | Request | Expected |
|---|---|---|
| 1 | upload png as owner HOST | 201 `{id, url, sortOrder:0, cover:true}` |
| 2 | upload 2nd png | 201 `cover:false`, `sortOrder:1` |
| 3 | `GET <url>` | 200 `Content-Type: image/png` |
| 4 | `PATCH .../images/{imageId}/cover` | 200 `cover:true` (others false) |
| 5 | upload as GUEST / other HOST | 403 / 403 `You can only manage your own properties` |
| 6 | upload `text/plain` | 400 `Unsupported file type. Allowed: JPEG, PNG, WEBP` |
| 7 | upload without `file` field | 400 `Missing multipart field 'file'` |
| 8 | POST JSON to images endpoint | 400 `Request must be multipart/form-data with a 'file' field` |
| 9 | `DELETE .../images/{imageId}` | 204; repeating → 404 `Image not found: {id}` |

### TC-06 — Booking flow

| # | Request | Expected |
|---|---|---|
| 1 | `POST /api/bookings` no token | 401 |
| 2 | HOST books own property | 400 `You cannot book your own property` |
| 3 | property 99999 | 404 `Property not found: 99999` |
| 4 | `checkOut` before `checkIn` | 400 `checkOut must be after checkIn` |
| 5 | `guests: 99` | 400 `Guests exceed maximum capacity (6)` |
| 6 | valid booking as GUEST | 201 `status:"PENDING"`, `totalAmount = nights × price` |
| 7 | same dates again | 409 `Selected dates are not available` |
| 8 | overlapping dates | 409 |
| 9 | `GET /api/bookings/my` guest | 200 array |
| 10 | `GET /api/bookings/{id}` guest / owner host / other host | 200 / 200 / 403 `You do not have access to this booking` |
| 11 | `GET /api/host/bookings` host / guest | 200 / 403 |
| 12 | `PATCH /api/host/bookings/{id}/confirm` other host | 403 |
| 13 | confirm `{"status":"COMPLETED"}` | 400 `Host can only CONFIRMED or CANCELLED (reject) a booking` |
| 14 | confirm `{"status":"CONFIRMED"}` owner host | 200 `status:"CONFIRMED"` |
| 15 | confirm again | 400 `Only PENDING bookings can be confirmed or rejected` |
| 16 | `PATCH /api/bookings/{id}/cancel` host | 403 `You can only cancel your own bookings` |
| 17 | `PATCH /api/bookings/{id}/cancel` guest | 200 `status:"CANCELLED"` |
| 18 | cancel again | 400 `Only PENDING or CONFIRMED bookings can be cancelled` |
| 19 | `POST /api/bookings` same dates after cancel | 201 (dates free again) |

### TC-07 — Generic error handling

| Request | Expected |
|---|---|
| `DELETE /api/auth/login` | 405 `Method 'DELETE' is not supported for this endpoint` |
| `POST /api/auth/login` with `Content-Type: text/plain` | 415 `Content-Type is not supported` |
| `POST /api/auth/login` body `{bad json` | 400 `Malformed request body` |
| unknown path without token | 401 |

### TC-08 — Query API

| # | Request | Expected |
|---|---|---|
| 1 | `POST /api/queries` no token | 401 `Authentication required` |
| 2 | `POST /api/queries` with JWT, no body | 201 `queryType:"CONTACT_SUPPORT"`, `phone` = token phone |
| 3 | `POST /api/queries` with `{"queryType":"CONTACT_SUPPORT"}` | 201 `queryType:"CONTACT_SUPPORT"` |
| 4 | `POST /api/queries` with blank `queryType` | 201 defaults to `CONTACT_SUPPORT` |
| 5 | `POST /api/queries` with `queryType` > 50 chars | 400 `Validation failed` `details.queryType` |

### TC-09 — Host browse APIs

| # | Request | Expected |
|---|---|---|
| 1 | `GET /api/host/properties-all` no token | 401 |
| 2 | `GET /api/host/properties-all` GUEST token | 403 |
| 3 | `GET /api/host/properties-all` HOST token | 200 array of all properties; each has `host{id,name,phone,joinedAt}` and `coverImage` |
| 4 | `GET /api/host/properties-all/1` HOST token | 200 full detail with `host`, `images[]`, `bookedDates[]` (next 90 days) |
| 5 | `GET /api/host/properties-all/1` GUEST token | 403 |
| 6 | `GET /api/host/properties-all/999999` HOST token | 404 `Property not found: 999999` |

---

## 11. Data model reference

```
users            (id, name, phone unique NOT NULL, role, created_at)
properties       (id, host_id FK, title, description, city, district, state, address,
                  price_per_night DECIMAL(10,2), max_guests, bedrooms, bathrooms,
                  pool, turf, created_at, updated_at)
property_images  (id, property_id FK, image_key, sort_order, is_cover)
bookings         (id, property_id FK, guest_id FK, check_in, check_out, guests,
                  total_amount DECIMAL(10,2), status, created_at)
otp_codes        (id, phone, code_hash, purpose, attempts, expires_at, used_at, created_at)
user_queries     (id, phone, query_type, created_at)
```

Enums: `Role{GUEST,HOST}`, `BookingStatus{PENDING,CONFIRMED,CANCELLED,COMPLETED}`, `OtpPurpose{LOGIN,REGISTER}`.

---

## 12. Environment variables

| Var | Purpose |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASS` | MySQL connection |
| `APP_PORT` | HTTP port (default 8080) |
| `LOG_PATH` | log directory (default `logs`) |
| `JWT_SECRET` | HS256 key, ≥ 32 chars |
| `JWT_EXPIRY_MINUTES` | token lifetime (default 1440) |
| `OTP_EXPOSE` | `true` in dev → `devOtp` in response; `false` in prod |
| `SUPABASE_URL`, `SUPABASE_SERVICE_KEY`, `SUPABASE_BUCKET` | image storage |
