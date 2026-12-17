# VILLO — API Documentation

**Village House Booking System** — REST API reference with request/response formats and test cases.

| | |
|---|---|
| Base URL (local) | `http://localhost:8080` |
| Content-Type | `application/json` (except image upload → `multipart/form-data`) |
| Auth | `Authorization: Bearer <accessToken>` (HS256 JWT) |
| Dates | ISO `yyyy-MM-dd` |
| Money | JSON number with 2 decimals (`BigDecimal` in code, `DECIMAL(10,2)` in DB) |

---

## 1. Authentication

Phone + OTP based. No passwords.

```
POST /api/auth/register    { name, phone, role }   → sends OTP (REGISTER)
POST /api/auth/login       { phone }               → sends OTP (LOGIN)
POST /api/auth/login/verify{ phone, otp }          → { accessToken, user }
GET  /api/auth/me          Bearer token            → current user
```

- **Dev mode:** OTP is returned in the response as `devOtp` (when `OTP_EXPOSE=true`, default dev) and printed in logs. Prod would set `OTP_EXPOSE=false` and use a real SMS sender.
- **JWT claims:** `sub` = user id, `phone`, `role`. Default expiry **1440 min (24 h)**.
- **Roles:** `GUEST`, `HOST`, `ADMIN`. Role is checked with `@PreAuthorize("hasRole('...')")`.

### Seeded test accounts (`data.sql`)

| Phone | Role | Name |
|---|---|---|
| `9876543210` | HOST | Ramesh Patil |
| `9876543211` | HOST | Sunita Devi |
| `9876543212` | GUEST | Aarav Sharma |
| `9876543213` | GUEST | Priya Nair |
| `9876543214` | GUEST | Imran Qureshi |
| `9000000000` | ADMIN | Admin User |

### OTP rules

| Rule | Value |
|---|---|
| Length | 6 digits |
| Validity | 5 minutes |
| Max wrong attempts | 3 (4th call → 429) |
| Resend cooldown | 60 seconds per phone |
| Daily cap | 5 OTPs per phone |
| Storage | BCrypt hash only (`otp_codes.code_hash`) |

---

## 2. Standard error format

Every error (controller errors, validation, security) returns:

```json
{
  "timestamp": "2026-12-16T19:46:02.006389900Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid value for 'id'",
  "path": "/api/properties/abc"
}
```

Validation errors add a `details` map:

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

Security-layer errors (no controller reached) use a compact form:

```json
{ "status": 401, "error": "Unauthorized", "message": "Authentication required" }
```

### Status codes used

| Code | Meaning | When |
|---|---|---|
| 200 | OK | successful GET / PUT / PATCH |
| 201 | Created | successful POST (property, image, booking, review, register) |
| 204 | No Content | image deleted |
| 400 | Bad Request | validation failed, invalid transition, bad date, invalid file type, malformed JSON, wrong content-type handling |
| 401 | Unauthorized | missing / invalid / expired token, or `POST /api/auth/login` unknown phone? (no — that's 404) |
| 403 | Forbidden | wrong role (`GUEST` on HOST endpoint) or not the owner |
| 404 | Not Found | entity missing or property not ACTIVE (public) |
| 405 | Method Not Allowed | wrong HTTP method on a valid path |
| 409 | Conflict | overlap dates, duplicate phone, duplicate review, DB constraint |
| 415 | Unsupported Media Type | body sent with wrong `Content-Type` |
| 429 | Too Many Requests | OTP cooldown, daily cap, too many wrong OTP attempts |
| 502 | Bad Gateway | Supabase storage unreachable / misconfigured |

---

## 3. Endpoints index

### Public (no token)

| # | Method | Path |
|---|---|---|
| 1 | GET | `/public/health-check` |
| 2 | GET | `/api/properties` |
| 3 | GET | `/api/properties/{id}` |
| 4 | GET | `/api/properties/{id}/reviews` |
| 5 | GET | `/api/properties/{id}/availability` |

### Auth

| # | Method | Path | Auth |
|---|---|---|---|
| 6 | POST | `/api/auth/register` | — |
| 7 | POST | `/api/auth/login` | — |
| 8 | POST | `/api/auth/login/verify` | — |
| 9 | GET | `/api/auth/me` | JWT |

### Host property management (HOST role)

| # | Method | Path |
|---|---|---|
| 10 | POST | `/api/properties` |
| 11 | PUT | `/api/properties/{id}` |
| 12 | PATCH | `/api/properties/{id}/status` |
| 13 | GET | `/api/host/properties` |

### Property images (HOST role + ownership)

| # | Method | Path |
|---|---|---|
| 14 | POST | `/api/properties/{id}/images` |
| 15 | DELETE | `/api/properties/{id}/images/{imageId}` |
| 16 | PATCH | `/api/properties/{id}/images/{imageId}/cover` |

### Bookings (any logged-in user)

| # | Method | Path |
|---|---|---|
| 17 | POST | `/api/bookings` |
| 18 | GET | `/api/bookings/my` |
| 19 | GET | `/api/bookings/{id}` |
| 20 | PATCH | `/api/bookings/{id}/cancel` |
| 21 | GET | `/api/host/bookings` (HOST) |
| 22 | PATCH | `/api/host/bookings/{id}/confirm` (HOST) |

### Reviews

| # | Method | Path | Auth |
|---|---|---|---|
| 23 | POST | `/api/bookings/{id}/review` | JWT (booking guest only) |
| 24 | GET | `/api/reviews/my` | JWT |

### Admin (ADMIN role)

| # | Method | Path |
|---|---|---|
| 25 | GET | `/api/admin/stats` |
| 26 | PATCH | `/api/admin/properties/{id}/approve` |

---

## 4. Public APIs

### 1) GET `/public/health-check`

**Input:** none

**200**
```json
{ "status": "OK", "app": "VILLO", "timestamp": "2026-12-16T19:45:58.703531600Z" }
```

---

### 2) GET `/api/properties`

Active properties list. Optional `city` filter (case-insensitive).

| Param | Type | Required | Example |
|---|---|---|---|
| `city` | query | no | `Guhagar` |

**Input**
```
GET /api/properties?city=guhagar
```

**200** (payload is a JSON array)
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
    "status": "ACTIVE",
    "hostName": "Ramesh Patil",
    "coverImage": "https://picsum.photos/seed/villo-konkan-1/1200/800",
    "avgRating": 5.0,
    "reviewCount": 1,
    "bookedDates": ["2026-12-26", "2026-12-27", "2026-12-28"]
  }
]
```

| Field | Meaning |
|---|---|
| `pool`, `turf` | amenities booleans |
| `status` | property status (always `ACTIVE` here) |
| `bookedDates` | blocked nights between today and next 30 days from `PENDING`/`CONFIRMED` bookings (check-out day is free); `[]` when nothing is booked |
| `avgRating` | rounded to 1 decimal, `null` if no reviews |
| `coverImage` | resolved public URL or `null` |

**Errors:** none for unknown city (returns `[]`).

---

### 3) GET `/api/properties/{id}`

Full detail of an ACTIVE property.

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
  "status": "ACTIVE",
  "createdAt": "2026-12-16T09:27:16",
  "updatedAt": "2026-12-16T09:27:16",
  "host": { "id": 4, "name": "Ramesh Patil", "joinedAt": "2026-12-16T18:09:19" },
  "images": [
    { "id": 1, "url": "https://picsum.photos/seed/villo-konkan-1/1200/800", "sortOrder": 0, "cover": true },
    { "id": 2, "url": "https://picsum.photos/seed/villo-konkan-2/1200/800", "sortOrder": 1, "cover": false }
  ],
  "avgRating": 5.0,
  "reviewCount": 1,
  "bookingStatus": "CONFIRMED",
  "bookedNow": false,
  "reviews": [
    {
      "id": 1,
      "guestName": "Aarav Sharma",
      "rating": 5,
      "comment": "Right on the beach, home-cooked fish thali was excellent.",
      "createdAt": "2026-12-16T18:09:19"
    }
  ]
}
```

| Field | Notes |
|---|---|
| `bookedNow` | `true` when a `CONFIRMED` stay is ongoing today (`checkIn <= today < checkOut`) |
| `bookingStatus` | status of nearest current/upcoming booking, `null` if none |
| `host.phone` | intentionally not exposed |
| `reviews` | all reviews, newest first |

**Errors:** `404` if missing or not ACTIVE; `400` if id not a number.

---

### 4) GET `/api/properties/{id}/reviews`

Paginated reviews (newest first). Page size clamped to 1–50.

| Param | Default | Range |
|---|---|---|
| `page` | 0 | ≥ 0 |
| `size` | 10 | 1–50 |

**Input**
```
GET /api/properties/1/reviews?page=0&size=2
```

**200**
```json
{
  "content": [
    {
      "id": 1,
      "propertyId": 1,
      "propertyTitle": "Konkan Village House",
      "bookingId": 1,
      "guestId": 6,
      "guestName": "Aarav Sharma",
      "rating": 5,
      "comment": "Right on the beach, home-cooked fish thali was excellent.",
      "createdAt": "2026-12-16T18:09:19"
    }
  ],
  "page": { "size": 2, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

**Errors:** `404` if property missing / not ACTIVE.

---

### 5) GET `/api/properties/{id}/availability`

Date-overlap check + price quote. Overlap checked against `PENDING` + `CONFIRMED` bookings only; ranges are half-open `[checkIn, checkOut)` — the check-out day is free for the next check-in.

| Param | Required | Format |
|---|---|---|
| `checkIn` | yes | `yyyy-MM-dd` |
| `checkOut` | yes | `yyyy-MM-dd` |

**Input**
```
GET /api/properties/1/availability?checkIn=2026-12-20&checkOut=2026-12-22
```

**200**
```json
{
  "available": true,
  "checkIn": "2026-12-20",
  "checkOut": "2026-12-22",
  "nights": 2,
  "pricePerNight": 1800.00,
  "totalAmount": 3600.00
}
```

**Errors**

| Input | Status | Message |
|---|---|---|
| `checkIn` in past | 400 | `checkIn cannot be in the past` |
| `checkOut <= checkIn` | 400 | `checkOut must be after checkIn` |
| param missing | 400 | `Missing required parameter 'checkOut'` |
| bad date format | 400 | `Invalid value for 'checkIn'` |
| property missing / not ACTIVE | 404 | `Property not found: 999` |

---

## 5. Auth APIs

### 6) POST `/api/auth/register`

Creates a `GUEST` or `HOST` account and sends a REGISTER OTP. `ADMIN` cannot self-register.

**Request**
```json
{ "name": "Test User", "phone": "9000000001", "role": "GUEST" }
```

| Field | Validation |
|---|---|
| `name` | not blank, ≤ 100 chars |
| `phone` | `^[6-9]\d{9}$` (10-digit Indian mobile), unique |
| `role` | `GUEST` or `HOST` (required) |

**201**
```json
{ "message": "OTP sent successfully", "expiresInSeconds": 300, "devOtp": "168708" }
```
`devOtp` is present only when `OTP_EXPOSE=true` (dev).

**Errors**

| Case | Status | Message |
|---|---|---|
| invalid phone | 400 | validation `details.phone` |
| role ADMIN | 400 | `ADMIN role cannot be self-registered` |
| phone already registered | 409 | `Phone already registered. Please login instead.` |
| OTP cooldown active | 429 | `Please wait 60 seconds before requesting another OTP` |

---

### 7) POST `/api/auth/login`

Sends a LOGIN OTP for an existing phone.

**Request**
```json
{ "phone": "9876543212" }
```

**200**
```json
{ "message": "OTP sent successfully", "expiresInSeconds": 300, "devOtp": "570571" }
```

**Errors**

| Case | Status | Message |
|---|---|---|
| phone not registered | 404 | `No account found for this phone. Please register first.` |
| cooldown / daily cap | 429 | `Please wait 60 seconds ...` / `Daily OTP limit reached. Try again tomorrow.` |

---

### 8) POST `/api/auth/login/verify`

Verifies the latest unused OTP and returns a JWT.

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
    "id": 124, "name": "Test User", "email": null,
    "phone": "9000000001", "role": "GUEST", "createdAt": "2026-12-16T20:13:26.784771"
  }
}
```

**Errors**

| Case | Status | Message |
|---|---|---|
| wrong OTP | 400 | `Invalid OTP` (increments attempts) |
| no active OTP | 400 | `No active OTP for this phone. Request a new OTP.` |
| OTP expired (>5 min) | 400 | `OTP expired. Request a new OTP.` |
| attempts exhausted | 429 | `Too many wrong attempts. Request a new OTP.` |
| bad otp format | 400 | validation `details.otp` |

---

### 9) GET `/api/auth/me`

**Header:** `Authorization: Bearer <token>`

**200**
```json
{ "id": 6, "name": "Aarav Sharma", "email": "guest1@villo.test", "phone": "9876543212", "role": "GUEST", "createdAt": "2026-12-16T18:09:19" }
```

**Errors:** `401` without / invalid token.

---

## 6. Host property APIs (role HOST)

All require `Authorization: Bearer <HOST token>`. `401` no token, `403` if token role is not HOST.

### Common request body — `PropertyCreateRequest`

Used by #10 (create) and #11 (update).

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

Status is **never** accepted from the client — create always starts as `DRAFT`. `hostId` comes from the token.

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
  "status": "DRAFT",
  "coverImage": null,
  "createdAt": "2026-12-16T18:22:54.980991",
  "updatedAt": "2026-12-16T18:22:55.000000"
}
```

---

### 10) POST `/api/properties`

Creates a property owned by the token's host. Always `DRAFT`.

**Input:** `PropertyCreateRequest`

**201:** `HostPropertyResponse` with `"status": "DRAFT"`

**Errors**

| Case | Status |
|---|---|
| no token | 401 |
| token role is GUEST | 403 `You do not have permission to perform this action` |
| validation failed | 400 with `details` |

---

### 11) PUT `/api/properties/{id}`

Full update of editable fields (status untouched).

**Input:** `PropertyCreateRequest`

**200:** updated `HostPropertyResponse`

**Errors**

| Case | Status | Message |
|---|---|---|
| property missing | 404 | `Property not found: 999999` |
| not owner | 403 | `You can only manage your own properties` |
| validation | 400 | `Validation failed` + details |

---

### 12) PATCH `/api/properties/{id}/status`

**Request**
```json
{ "status": "ACTIVE" }
```

**Allowed transitions**

```
DRAFT    → ACTIVE | INACTIVE
ACTIVE   → INACTIVE
INACTIVE → ACTIVE
```
Same-status, `→ DRAFT`, everything else → `400 Invalid status transition: X -> Y`.

**200:** `HostPropertyResponse` with new status

**Errors**

| Case | Status | Message |
|---|---|---|
| not owner | 403 | `You can only manage your own properties` |
| bad transition | 400 | `Invalid status transition: ACTIVE -> DRAFT` |
| invalid enum value | 400 | `Malformed request body` |
| missing field | 400 | `Validation failed` details.status `must not be null` |
| GUEST token | 403 | `You do not have permission to perform this action` |

---

### 13) GET `/api/host/properties`

All properties of the logged-in host, **DRAFT included**, newest first.

**200:** `[ HostPropertyResponse, ... ]`

---

## 7. Property image APIs (role HOST + ownership)

### 14) POST `/api/properties/{id}/images`

`multipart/form-data`, field name **`file`**.

| Rule | Value |
|---|---|
| Allowed types | `image/jpeg`, `image/png`, `image/webp` |
| Max size | 5 MB (Spring multipart limit) |
| Max images / property | 10 |
| Storage | Supabase bucket, key `properties/{id}/{uuid}.{ext}` |
| Response `url` | `{SUPABASE_URL}/storage/v1/object/public/{bucket}/{key}` |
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
| no token | 401 | — |
| GUEST token | 403 | `You do not have permission to perform this action` |
| other host's property | 403 | `You can only manage your own properties` |
| not multipart | 400 | `Request must be multipart/form-data with a 'file' field` |
| file field missing | 400 | `Missing multipart field 'file'` |
| wrong type | 400 | `Unsupported file type. Allowed: JPEG, PNG, WEBP` |
| > 5MB | 400 | `File is too large. Maximum size is 5MB.` |
| > 10 images | 400 | `Maximum 10 images per property` |
| Supabase down / not configured | 502 | `Image storage is not available right now. Please try again.` |

---

### 15) DELETE `/api/properties/{id}/images/{imageId}`

Deletes DB row + stored object. If it was the cover, the first remaining image becomes cover.

**204** — empty body

**Errors:** `404 Image not found: 11` (also on second delete), `403` not owner.

---

### 16) PATCH `/api/properties/{id}/images/{imageId}/cover`

Makes this the single cover image (all others `cover=false`).

**200**
```json
{
  "id": 12,
  "url": "https://<project>.supabase.co/storage/v1/object/public/VILLO_PROPERTY_IMAGE/properties/6/306a9031-75ae-47d0-bbff-0c280b0734cd.png",
  "sortOrder": 1,
  "cover": true
}
```

**Errors:** `404 Image not found: {imageId}`, `403` not owner.

---

## 8. Booking APIs

### 17) POST `/api/bookings` (any logged-in user)

**Request**
```json
{ "propertyId": 1, "checkIn": "2026-12-22", "checkOut": "2026-12-24", "guests": 2 }
```

| Field | Validation |
|---|---|
| `propertyId` | not null |
| `checkIn` | not null, today or future |
| `checkOut` | not null, today or future |
| `guests` | not null, ≥ 1 |

**Rules**
- Property must exist and be `ACTIVE`
- Cannot book your own property
- `checkOut > checkIn`
- `guests <= property.maxGuests`
- No overlap with `PENDING`/`CONFIRMED` bookings of that property
- `totalAmount = pricePerNight × nights` (computed on server)
- Starts as `PENDING`
- Concurrency: property row is locked (`SELECT ... FOR UPDATE`) inside the transaction, so two simultaneous requests cannot both succeed for the same dates.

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
| not ACTIVE | 400 | `Property is not available for booking` |
| own property | 400 | `You cannot book your own property` |
| checkOut ≤ checkIn | 400 | `checkOut must be after checkIn` |
| guests > capacity | 400 | `Guests exceed maximum capacity (6)` |
| dates taken | 409 | `Selected dates are not available` |

---

### 18) GET `/api/bookings/my`

Bookings made by the logged-in user, newest first.

**200:** array of `BookingResponse` (same shape as #17).

---

### 19) GET `/api/bookings/{id}`

Visible only to the booking's guest, the property's host, or an `ADMIN`.

**200:** `BookingResponse`

**Errors:** `404 Booking not found: 999999`, `403 You do not have access to this booking`.

---

### 20) PATCH `/api/bookings/{id}/cancel`

Guest cancels own `PENDING`/`CONFIRMED` booking, before check-in day.

**200:** `BookingResponse` with `"status": "CANCELLED"`

**Errors**

| Case | Status | Message |
|---|---|---|
| not the guest | 403 | `You can only cancel your own bookings` |
| already CANCELLED / COMPLETED | 400 | `Only PENDING or CONFIRMED bookings can be cancelled` |
| stay already started (`checkIn <= today`) | 400 | `Stay has already started; cancellation is not allowed` |

---

### 21) GET `/api/host/bookings` (HOST)

All bookings on properties owned by the logged-in host, newest first.

**200:** array of `BookingResponse` — `403` for non-HOST.

---

### 22) PATCH `/api/host/bookings/{id}/confirm` (HOST)

Host decision on a `PENDING` booking.

**Request (confirm)**
```json
{ "status": "CONFIRMED" }
```

**Request (reject)**
```json
{ "status": "CANCELLED" }
```

**200:** `BookingResponse` with new status

**Errors**

| Case | Status | Message |
|---|---|---|
| not owner of the property | 403 | `You can only manage bookings for your own properties` |
| status not CONFIRMED/CANCELLED | 400 | `Host can only CONFIRMED or CANCELLED (reject) a booking` |
| booking not PENDING | 400 | `Only PENDING bookings can be confirmed or rejected` |

### Booking status flow

```
              host confirm                daily job after check-out
PENDING ─────────────────────► CONFIRMED ──────────────────────────► COMPLETED
   │                               │
   ├── host reject (CANCELLED)     └── guest cancel ──► CANCELLED
   └── guest cancel ──► CANCELLED
```

`COMPLETED` is set by `BookingCompletionScheduler` (cron `0 0 1 * * *`, override with `app.booking.complete-cron`) for `CONFIRMED` bookings whose `checkOut <= today`. Reviews unlock only after `COMPLETED`.

---

## 9. Review APIs

### 23) POST `/api/bookings/{id}/review`

Guest reviews their own `COMPLETED` booking — exactly once.

**Request**
```json
{ "rating": 4, "comment": "Great stay, clean rooms and tasty home food." }
```

| Field | Validation |
|---|---|
| `rating` | not null, 1–5 |
| `comment` | optional, ≤ 1000 |

**201**
```json
{
  "id": 221,
  "propertyId": 1,
  "propertyTitle": "Konkan Village House",
  "bookingId": 20,
  "guestId": 6,
  "guestName": "Aarav Sharma",
  "rating": 4,
  "comment": "Great stay, clean rooms and tasty home food.",
  "createdAt": "2026-12-17T00:58:51.06935"
}
```

**Errors**

| Case | Status | Message |
|---|---|---|
| no token | 401 | — |
| booking missing | 404 | `Booking not found: 999999` |
| not the booking's guest | 403 | `You can only review your own bookings` |
| booking not COMPLETED | 400 | `Only COMPLETED bookings can be reviewed` |
| rating out of range | 400 | `Validation failed` details.rating |
| already reviewed | 409 | `This booking already has a review` |

---

### 24) GET `/api/reviews/my`

Reviews written by the logged-in user, newest first.

**200:** array of `ReviewResponse` (same shape as #23).

**Errors:** `401` without token.

---

## 10. Admin APIs (role ADMIN)

### 25) GET `/api/admin/stats`

**200**
```json
{
  "totalUsers": 10,
  "totalHosts": 3,
  "totalGuests": 6,
  "totalProperties": 6,
  "activeProperties": 6,
  "draftProperties": 0,
  "inactiveProperties": 0,
  "totalBookings": 17,
  "pendingBookings": 2,
  "confirmedBookings": 4,
  "completedBookings": 11,
  "cancelledBookings": 0,
  "totalReviews": 11,
  "avgRating": 4.5
}
```

**Errors:** `401` no token, `403` non-ADMIN.

---

### 26) PATCH `/api/admin/properties/{id}/approve`

Admin moderation: sets a property `ACTIVE`. Idempotent if already `ACTIVE`.

**200:** `HostPropertyResponse` with `"status": "ACTIVE"`

**Errors:** `404 Property not found: 999999`, `403` non-ADMIN.

---

## 11. Test cases

Base variables for all curl examples:

```bash
BASE=http://localhost:8080
```

### TC-01 — Get tokens (do once per test run)

```bash
# 1. send OTP
curl -s -X POST $BASE/api/auth/login -H "Content-Type: application/json" \
  -d '{"phone":"9876543212"}'
# → 200 {"message":"OTP sent successfully","expiresInSeconds":300,"devOtp":"123456"}

# 2. verify OTP
curl -s -X POST $BASE/api/auth/login/verify -H "Content-Type: application/json" \
  -d '{"phone":"9876543212","otp":"123456"}'
# → 200 {"accessToken":"eyJ...","tokenType":"Bearer","expiresInSeconds":86400,"user":{...}}
```

Repeat for a HOST (`9876543210`) and ADMIN (`9000000000`).

```bash
GUEST_TOKEN=... HOST_TOKEN=... HOST2_TOKEN=... ADMIN_TOKEN=...
```

### TC-02 — Public endpoints

| # | Request | Expected status | Expected body (key fields) |
|---|---|---|---|
| 1 | `GET /public/health-check` | 200 | `status:"OK"`, `app:"VILLO"` |
| 2 | `GET /api/properties` | 200 | array, each has `id,title,city,pricePerNight,pool,turf,coverImage,avgRating,reviewCount,bookedDates[]` |
| 3 | `GET /api/properties?city=guhagar` | 200 | case-insensitive filter |
| 4 | `GET /api/properties/1` | 200 | `host`, `images[]` (2), `reviews[]` (1), `bookingStatus`, `bookedNow` |
| 5 | `GET /api/properties/999999` | 404 | `message:"Property not found: 999999"` |
| 6 | `GET /api/properties/abc` | 400 | `message:"Invalid value for 'id'"` |
| 7 | `GET /api/properties/1/reviews?page=0&size=2` | 200 | `content[]`, `page:{size:2,number:0,totalElements,totalPages}` |
| 8 | `GET /api/properties/1/availability?checkIn=<today+5>&checkOut=<today+7>` | 200 | `available:true`, `nights:2`, `totalAmount = price*2` |
| 9 | `GET /api/properties/1/availability?checkIn=2020-01-01&checkOut=2020-01-03` | 400 | `checkIn cannot be in the past` |
| 10 | `GET /api/properties/1/availability?checkIn=<d+8>&checkOut=<d+6>` | 400 | `checkOut must be after checkIn` |
| 11 | `GET /api/properties/1/availability?checkIn=<d+5>` (no checkOut) | 400 | `Missing required parameter 'checkOut'` |

### TC-03 — Auth edge cases

| # | Request | Expected |
|---|---|---|
| 1 | `GET /api/auth/me` no token | 401 `{"status":401,"error":"Unauthorized","message":"Authentication required"}` |
| 2 | `GET /api/auth/me` with guest token | 200 user JSON |
| 3 | `POST /api/auth/register` duplicate phone | 409 `Phone already registered. Please login instead.` |
| 4 | `POST /api/auth/register` `role:"ADMIN"` | 400 `ADMIN role cannot be self-registered` |
| 5 | `POST /api/auth/register` `phone:"123"` | 400 `Validation failed`, `details.phone:"must be a 10-digit Indian mobile number"` |
| 6 | `POST /api/auth/login` unknown phone `9111111111` | 404 `No account found for this phone. Please register first.` |
| 7 | `POST /api/auth/login` right after another OTP on same phone | 429 `Please wait 60 seconds before requesting another OTP` |
| 8 | `POST /api/auth/login/verify` wrong OTP `000000` | 400 `Invalid OTP` |
| 9 | 4th wrong OTP attempt | 429 `Too many wrong attempts. Request a new OTP.` |

### TC-04 — Host property lifecycle

| # | Request | Expected |
|---|---|---|
| 1 | `POST /api/properties` no token | 401 |
| 2 | `POST /api/properties` with GUEST token | 403 `You do not have permission to perform this action` |
| 3 | `POST /api/properties` with HOST token + valid body | 201, `status:"DRAFT"`, `id` assigned |
| 4 | `GET /api/host/properties` HOST | 200, includes the new DRAFT |
| 5 | `GET /api/host/properties` GUEST | 403 |
| 6 | `PUT /api/properties/{id}` owner | 200, fields updated, `status` unchanged |
| 7 | `PUT /api/properties/{id}` other host | 403 `You can only manage your own properties` |
| 8 | `PUT /api/properties/999999` owner | 404 `Property not found: 999999` |
| 9 | `PATCH /api/properties/{id}/status {"status":"ACTIVE"}` owner | 200 `status:"ACTIVE"` |
| 10 | `PATCH /api/properties/{id}/status {"status":"DRAFT"}` (from ACTIVE) | 400 `Invalid status transition: ACTIVE -> DRAFT` |
| 11 | `PATCH /api/properties/{id}/status {"status":"ACTIVE"}` (already ACTIVE) | 400 `Invalid status transition: ACTIVE -> ACTIVE` |
| 12 | `PATCH /api/properties/{id}/status {"status":"WHATEVER"}` | 400 `Malformed request body` |
| 13 | `PATCH /api/properties/{id}/status {}` | 400 `Validation failed`, `details.status:"must not be null"` |
| 14 | `GET /api/properties` after ACTIVE | new property appears in public list |
| 15 | `PATCH .../status {"status":"INACTIVE"}` | 200; property disappears from public list |

### TC-05 — Image upload

```bash
# 1x1 PNG (base64)
printf 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==' | base64 -d > test.png
```

| # | Request | Expected |
|---|---|---|
| 1 | upload png as owner HOST | 201 `{id, url:"https://<project>.supabase.co/storage/...", sortOrder:0, cover:true}` |
| 2 | upload 2nd png | 201 `cover:false`, `sortOrder:1` |
| 3 | `GET <url>` from response | 200, `Content-Type: image/png` |
| 4 | `PATCH .../images/{imageId}/cover` | 200, that image `cover:true` (others false) |
| 5 | upload as GUEST | 403 |
| 6 | upload as other HOST | 403 `You can only manage your own properties` |
| 7 | upload `text/plain` file | 400 `Unsupported file type. Allowed: JPEG, PNG, WEBP` |
| 8 | upload without `file` field | 400 `Missing multipart field 'file'` |
| 9 | POST JSON to images endpoint | 400 `Request must be multipart/form-data with a 'file' field` |
| 10 | `DELETE .../images/{imageId}` | 204; URL now returns 400 (object gone); repeating → 404 `Image not found: {id}` |

### TC-06 — Booking flow

| # | Request | Expected |
|---|---|---|
| 1 | `POST /api/bookings` no token | 401 |
| 2 | HOST books own property | 400 `You cannot book your own property` |
| 3 | `propertyId: 99999` | 404 `Property not found: 99999` |
| 4 | `checkOut` before `checkIn` | 400 `checkOut must be after checkIn` |
| 5 | `guests: 99` on maxGuests 6 | 400 `Guests exceed maximum capacity (6)` |
| 6 | valid dates, GUEST token | 201 `status:"PENDING"`, `totalAmount = nights × price` |
| 7 | same dates again | 409 `Selected dates are not available` |
| 8 | shifted overlapping dates | 409 |
| 9 | booking on a DRAFT property | 400 `Property is not available for booking` |
| 10 | `GET /api/bookings/my` guest | 200 array |
| 11 | `GET /api/bookings/{id}` guest / owner host / other host | 200 / 200 / 403 `You do not have access to this booking` |
| 12 | `GET /api/host/bookings` host / guest | 200 / 403 |
| 13 | `PATCH /api/host/bookings/{id}/confirm` other host | 403 |
| 14 | `PATCH .../confirm {"status":"COMPLETED"}` | 400 `Host can only CONFIRMED or CANCELLED (reject) a booking` |
| 15 | `PATCH .../confirm {"status":"CONFIRMED"}` owner host | 200 `status:"CONFIRMED"` |
| 16 | confirm again | 400 `Only PENDING bookings can be confirmed or rejected` |
| 17 | `PATCH /api/bookings/{id}/cancel` host | 403 `You can only cancel your own bookings` |
| 18 | `PATCH /api/bookings/{id}/cancel` guest | 200 `status:"CANCELLED"` |
| 19 | cancel again | 400 `Only PENDING or CONFIRMED bookings can be cancelled` |
| 20 | `POST /api/bookings` same dates after cancel | 201 (dates free again) |

### TC-07 — Review flow

| # | Request | Expected |
|---|---|---|
| 1 | review PENDING booking | 400 `Only COMPLETED bookings can be reviewed` |
| 2 | review CONFIRMED booking | 400 same |
| 3 | mark booking COMPLETED (daily job or SQL for testing) | — |
| 4 | review as host (not guest) | 403 `You can only review your own bookings` |
| 5 | `rating: 9` | 400 `Validation failed`, `details.rating:"must be less than or equal to 5"` |
| 6 | booking 999999 | 404 `Booking not found: 999999` |
| 7 | valid body `{rating:4, comment:"..."}` guest | 201 `ReviewResponse` |
| 8 | same booking again | 409 `This booking already has a review` |
| 9 | `GET /api/reviews/my` guest | 200 array includes the new review with `propertyTitle` |
| 10 | no token | 401 |

### TC-08 — Admin

| # | Request | Expected |
|---|---|---|
| 1 | `GET /api/admin/stats` ADMIN | 200 `AdminStatsResponse` |
| 2 | `GET /api/admin/stats` GUEST / no token | 403 / 401 |
| 3 | create DRAFT property as host, then `PATCH /api/admin/properties/{id}/approve` as GUEST | 403 |
| 4 | same as ADMIN | 200 `status:"ACTIVE"` |
| 5 | approve again | 200 (idempotent) |
| 6 | approve 999999 | 404 `Property not found: 999999` |
| 7 | `GET /api/properties` | approved property now in public list |

### TC-09 — Generic error handling

| Request | Expected |
|---|---|
| `POST /public/health-check` | 405 `Method 'POST' is not supported for this endpoint` |
| `POST /api/auth/login` body with `Content-Type: text/plain` | 415 `Content-Type is not supported` |
| `POST /api/auth/login` body `{bad json` | 400 `Malformed request body` |
| unknown path (without token) | 401 (security runs before routing) |

---

## 12. Data model reference

```
users               (id, name, email NULL unique, password_hash NULL, phone unique NOT NULL, role, created_at)
properties          (id, host_id FK, title, description, city, district, state, address,
                     price_per_night DECIMAL(10,2), max_guests, bedrooms, bathrooms,
                     pool, turf, status, created_at, updated_at)
property_images     (id, property_id FK, image_key, sort_order, is_cover)
bookings            (id, property_id FK, guest_id FK, check_in, check_out, guests,
                     total_amount DECIMAL(10,2), status, created_at)
reviews             (id, booking_id FK UNIQUE, property_id FK, guest_id FK, rating 1–5, comment, created_at)
otp_codes           (id, phone, code_hash, purpose ENUM('LOGIN','REGISTER'), attempts, expires_at, used_at, created_at)
```

Enums: `Role{GUEST,HOST,ADMIN}`, `PropertyStatus{DRAFT,ACTIVE,INACTIVE}`, `BookingStatus{PENDING,CONFIRMED,CANCELLED,COMPLETED}`, `OtpPurpose{LOGIN,REGISTER}`.

---

## 13. Environment variables (reference)

| Var | Purpose |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASS` | MySQL connection |
| `APP_PORT` | HTTP port (default 8080) |
| `LOG_PATH` | log directory (default `logs`) |
| `JWT_SECRET` | HS256 key, ≥ 32 chars |
| `JWT_EXPIRY_MINUTES` | token lifetime (default 1440) |
| `OTP_EXPOSE` | `true` in dev → `devOtp` in response; `false` in prod |
| `SUPABASE_URL`, `SUPABASE_SERVICE_KEY`, `SUPABASE_BUCKET` | image storage |
