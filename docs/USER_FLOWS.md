# Prometheus Banking Platform — User Flow Specification

> **Version:** 1.0  
> **Last Updated:** 2026-02-14  
> **Purpose:** Authoritative reference for frontend construction, API endpoint sequencing, and QA test scenario design.

---

## Table of Contents

1. [Flow Legend](#1-flow-legend)
2. [UF-01: First-Time Visitor → Landing](#2-uf-01-first-time-visitor--landing)
3. [UF-02: Authentication (Sign In)](#3-uf-02-authentication-sign-in)
4. [UF-03: Auto Account Resolution (Post-Login)](#4-uf-03-auto-account-resolution-post-login)
5. [UF-04: View Dashboard (Home)](#5-uf-04-view-dashboard-home)
6. [UF-05: Deposit Funds](#6-uf-05-deposit-funds)
7. [UF-06: Withdraw Funds](#7-uf-06-withdraw-funds)
8. [UF-07: Transfer Funds](#8-uf-07-transfer-funds)
9. [UF-08: View Transaction History](#9-uf-08-view-transaction-history)
10. [UF-09: View Settings](#10-uf-09-view-settings)
11. [UF-10: Admin Panel Access](#11-uf-10-admin-panel-access)
12. [UF-11: Sign Out (Logout)](#12-uf-11-sign-out-logout)
13. [UF-12: Account Closure](#13-uf-12-account-closure)
14. [UF-13: 404 — Page Not Found](#14-uf-13-404--page-not-found)
15. [UF-14: Token Refresh (Silent)](#15-uf-14-token-refresh-silent)
16. [UF-15: Language & Theme Toggle](#16-uf-15-language--theme-toggle)
17. [Error Catalog](#17-error-catalog)
18. [Screen Inventory](#18-screen-inventory)
19. [API Endpoint Index](#19-api-endpoint-index)

---

## 1. Flow Legend

| Symbol | Meaning |
|--------|---------|
| `[Screen]` | A page/view the user sees |
| `→` | Navigation or transition |
| `API:` | Backend API call is made |
| `✅` | Success path |
| `❌` | Error/failure path |
| `⏳` | Loading/waiting state |
| `🔒` | Requires authentication |
| `👤` | User action (click, type, submit) |
| `🤖` | System/automatic action |
| `🔔` | Toast notification shown |
| `💾` | Data persisted/cached |

---

## 2. UF-01: First-Time Visitor → Landing

**Trigger:** User navigates to the app root (`/`) without an active session.  
**Actor:** Unauthenticated visitor  
**Goal:** See the product landing page and choose to sign in.

```
┌─────────── ENTRY ───────────┐
│ User opens app at any URL   │
└──────────────┬──────────────┘
               │
               ▼
   🤖 ProtectedRoute Guard
   ├── ⏳ auth.isLoading?
   │       → Show spinner overlay (dual-ring animation)
   │
   ├── ❌ auth.error?
   │       → Show "Authentication Error" + error message
   │       → Link: "Back to Home" (href="/")
   │
   └── ❌ !auth.isAuthenticated?
           → Navigate to /welcome (replace)
               │
               ▼
       [Landing Page — /welcome]
       ┌─────────────────────────────────┐
       │  • Animated PROMETHEUS logo     │
       │  • "The Future of Banking"      │
       │  • Feature cards (3):           │
       │    - Military-Grade Security    │
       │    - Lightning Fast             │
       │    - Multi-Currency             │
       │  • "Sign In" CTA button         │
       │  • Language toggle (EN/AR)      │
       │  • Theme toggle (Dark/Light)    │
       │  • Footer: tech stack tagline   │
       └─────────────────────────────────┘
```

**Screens:** `Landing.tsx`  
**API Calls:** None  
**Exit Points:**
- 👤 Click "Sign In" → UF-02 (Authentication)
- 👤 Toggle language → UF-15
- 👤 Toggle theme → UF-15

---

## 3. UF-02: Authentication (Sign In)

**Trigger:** User clicks "Sign In" on the Landing page, or accesses any protected route.  
**Actor:** Unauthenticated user  
**Goal:** Obtain a valid JWT access token via OIDC Authorization Code flow.

```
┌── TRIGGER ──────────────────────────┐
│ 👤 Click "Sign In" on Landing page  │
│    OR                               │
│ 🤖 ProtectedRoute redirects to     │
│    /welcome where user clicks login │
└──────────────┬──────────────────────┘
               │
               ▼
   🤖 auth.signinRedirect()
   ┌──────────────────────────────────┐
   │ OIDC Authorization Code Flow    │
   │                                  │
   │ 1. Browser redirects to Casdoor  │
   │    authority URL (localhost:8000) │
   │                                  │
   │ 2. [Casdoor Login Page]          │
   │    👤 User enters credentials    │
   │    👤 User clicks "Sign In"      │
   │                                  │
   │ 3. Casdoor validates credentials │
   │    ├── ✅ Valid                   │
   │    │   → Redirect to app with    │
   │    │     ?code=xxx&state=yyy      │
   │    │                             │
   │    └── ❌ Invalid                │
   │        → Casdoor shows error     │
   │        → User retries or cancels │
   └──────────────┬───────────────────┘
                  │ ✅ Redirect back
                  ▼
   🤖 OIDC Callback Processing
   ┌──────────────────────────────────┐
   │ 1. oidc-client exchanges code   │
   │    for tokens (access + refresh) │
   │                                  │
   │ 2. onSigninCallback fires:      │
   │    → Remove ?code from URL      │
   │    → window.history.replaceState │
   │                                  │
   │ 3. AuthHandler useEffect fires: │
   │    → setAuthToken(access_token)  │
   │    → axios default header set   │
   │    → registerErrorHandler(toast) │
   │                                  │
   │ 4. auth.isAuthenticated = true   │
   └──────────────┬───────────────────┘
                  │
                  ▼
          → UF-03 (Auto Account Resolution)
          → Then UF-04 (Dashboard)
```

**OIDC Configuration:**

| Parameter | Value |
|-----------|-------|
| Authority | `VITE_AUTH_AUTHORITY` (default: `http://localhost:8000`) |
| Client ID | `VITE_AUTH_CLIENT_ID` (default: `app-built-in`) |
| Redirect URI | `window.location.origin` |
| Response Type | `code` |
| Scopes | `openid profile email offline_access` |
| Silent Renew | `true` (60s before expiry) |

**Screens:** Landing.tsx → Casdoor Login (external) → redirect back  
**API Calls:** OIDC token endpoint (handled by oidc-client library)  
**Error Paths:**
- ❌ Casdoor unavailable → Browser shows connection error
- ❌ Invalid credentials → Casdoor error page, user retries
- ❌ Token exchange fails → `auth.error` set → ProtectedRoute shows error screen

---

## 4. UF-03: Auto Account Resolution (Post-Login)

**Trigger:** User authenticated, `useUserAccount` hook fires.  
**Actor:** Authenticated user (first-time or returning)  
**Goal:** Automatically find or create the user's banking account using their JWT `sub` claim.

```
┌── TRIGGER ────────────────────────────────┐
│ 🤖 useUserAccount hook detects:           │
│    auth.isAuthenticated === true           │
│    ownerId = auth.user.profile.sub         │
│    displayName = auth.user.profile.name    │
└──────────────┬────────────────────────────┘
               │
               ▼
   🤖 React Query: queryKey ['userAccount', ownerId]
   ┌─────────────────────────────────────────┐
   │ bankingApi.getOrCreateAccountForOwner() │
   └──────────────┬──────────────────────────┘
                  │
                  ▼
   API: GET /api/v1/accounts/owner/{ownerId}
   ┌─────────────────────────────────────────┐
   │ Authorization: Bearer {access_token}    │
   └──────────────┬──────────────────────────┘
                  │
        ┌─────────┴─────────┐
        │                   │
        ▼                   ▼
   ✅ 200 OK            ❌ 404 NOT FOUND
   Account exists       No account yet
   Return details       │
        │               ▼
        │        API: POST /api/v1/accounts
        │        Body: {
        │          ownerId: "{sub}",
        │          currency: "USD",
        │          accountType: "CHECKING"
        │        }
        │               │
        │        ┌──────┴──────┐
        │        ▼             ▼
        │   ✅ 201 Created  ❌ Error
        │   Account created Account creation
        │   Return details  failed
        │        │             │
        └───┬────┘             ▼
            │          Show error view:
            │          "Could not retrieve or
            │           create your account"
            │          [Retry] [Sign Out]
            ▼
   💾 React Query caches account data
      staleTime: 10 minutes
      Key: ['userAccount', ownerId]
            │
            ▼
      account.accountId resolved
      → Ready for Dashboard (UF-04)
```

**Screens:** Home.tsx (skeleton loading → full dashboard)  
**API Calls:**
1. `GET /api/v1/accounts/owner/{ownerId}` — Lookup by owner
2. `POST /api/v1/accounts` (conditional) — Create if not found

**Data Flow:**

| Field | Source |
|-------|--------|
| `ownerId` | JWT `sub` claim |
| `displayName` | JWT `name` or `preferred_username` |
| `currency` | Hardcoded `USD` (default) |
| `accountType` | Hardcoded `CHECKING` (default) |

**Error Paths:**
- ❌ API unreachable → React Query retries 2 times, then shows error state
- ❌ 401 Unauthorized → Token expired, interceptor logs error
- ❌ 500+ Server Error → Error state with Retry button

---

## 5. UF-04: View Dashboard (Home)

**Trigger:** Account resolution complete, user lands on `/`.  
**Actor:** Authenticated user with active account  
**Goal:** View balance, recent activity, and access quick actions.

```
┌── ENTRY ──────────────────────────────────┐
│ Account resolved (accountId available)    │
│ Route: /                                  │
└──────────────┬────────────────────────────┘
               │
               ▼
       ⏳ Loading State
       ┌─────────────────────────────────┐
       │  Skeleton placeholders:         │
       │  • Header: name + ID bars       │
       │  • Balance card skeleton        │
       │  • Transaction list skeleton    │
       │  • Action buttons skeleton      │
       └──────────────┬──────────────────┘
                      │ Data loads
                      ▼
       [Dashboard — Home Screen]
       ┌─────────────────────────────────────────────┐
       │                                             │
       │  HEADER                                     │
       │  ┌───────────────────────────────────────┐  │
       │  │ "Good Evening, {firstName}"           │  │
       │  │ ID: {accountId}    ● SYSTEM ONLINE    │  │
       │  │                              [LogOut]  │  │
       │  └───────────────────────────────────────┘  │
       │                                             │
       │  MAIN COL (2/3)          SIDE COL (1/3)     │
       │  ┌───────────────┐    ┌────────────────┐   │
       │  │ BALANCE CARD  │    │ QUICK ACTIONS  │   │
       │  │ $ {balance}   │    │ ┌────────────┐ │   │
       │  │ CHECKING      │    │ │ Transfer → │ │   │
       │  │ ● ACTIVE      │    │ └────────────┘ │   │
       │  └───────────────┘    │ ┌────────────┐ │   │
       │                       │ │ Deposit  ↓ │ │   │
       │  RECENT ACTIVITY      │ └────────────┘ │   │
       │  ┌───────────────┐    │ ┌────────────┐ │   │
       │  │ Transaction 1 │    │ │ Withdraw ↑ │ │   │
       │  │ Transaction 2 │    │ └────────────┘ │   │
       │  │ Transaction 3 │    └────────────────┘   │
       │  │ ...           │                         │
       │  └───────────────┘                         │
       └─────────────────────────────────────────────┘
```

**Data Loaded (parallel):**

| Query Key | API Call | Cached |
|-----------|----------|--------|
| `['userAccount', ownerId]` | Already resolved in UF-03 | 10 min |
| `['banking', 'transactions', accountId, 0]` | `GET /api/v1/accounts/{id}/transactions?page=0&size=20` | 5 min |

**Screens:** Home.tsx  
**API Calls:** `GET /api/v1/accounts/{id}/transactions?page=0&size=20`  
**Exit Points:**
- 👤 Click "Transfer" → UF-07
- 👤 Click "Deposit" → UF-05
- 👤 Click "Withdraw" → UF-06
- 👤 Click "LogOut" → UF-11
- 👤 Sidebar navigation → UF-08, UF-09, UF-10

---

## 6. UF-05: Deposit Funds

**Trigger:** User clicks "Deposit" quick action on Dashboard.  
**Actor:** Authenticated user with ACTIVE account  
**Goal:** Add funds to account balance.

```
┌── TRIGGER ──────────────────────┐
│ 👤 Click "Deposit" on Dashboard │
└──────────────┬──────────────────┘
               │
               ▼
   🤖 setActiveModal('deposit')
   🤖 setFormError('')
               │
               ▼
   [Modal: "Add Funds"]
   ┌─────────────────────────────────────┐
   │  ┌────── Gradient Header ────────┐  │
   │  │ Add Funds                 [X] │  │
   │  └───────────────────────────────┘  │
   │                                     │
   │  ┌─────────────────────────────┐   │
   │  │ Amount*        [         ]  │   │
   │  │ (float label, right-align)  │   │
   │  │ {inline error if invalid}   │   │
   │  └─────────────────────────────┘   │
   │                                     │
   │  ┌─────────────────────────────┐   │
   │  │ Description    [         ]  │   │
   │  │ (Optional)                  │   │
   │  └─────────────────────────────┘   │
   │                                     │
   │  [Cancel]         [Confirm]        │
   └─────────────────────────────────────┘
               │
               ▼
   👤 User enters amount + optional description
   👤 User clicks "Confirm"
               │
               ▼
   🤖 Client-Side Validation
   ├── ❌ Empty amount?
   │       → formError = "Please enter an amount"
   │       → Input highlights red, stays on modal
   │
   ├── ❌ Amount ≤ 0 or NaN?
   │       → formError = "Amount must be greater than zero"
   │       → Input highlights red, stays on modal
   │
   └── ✅ Valid
               │
               ▼
   API: POST /api/v1/accounts/{accountId}/deposit
   Headers: Authorization: Bearer {token}
   Body: {
     "amount": {amount},
     "currency": "{account.currency}",
     "description": "{desc || 'Deposit'}",
     "transactionId": "{auto-generated UUID}"
   }
               │
        ┌──────┴──────┐
        ▼             ▼
   ✅ 200 OK      ❌ Error Response
        │             │
        │             ├── 400: VALIDATION_FAILED
        │             ├── 401: Token expired
        │             ├── 409: ACCOUNT_NOT_ACTIVE
        │             ├── 422: INSUFFICIENT_BALANCE (N/A for deposit)
        │             └── 500: INTERNAL_ERROR
        │             │
        │             ▼
        │        🔔 Toast.error("Operation Failed")
        │           description: error.message
        │           duration: 5000ms
        │
        ▼
   🔔 Toast.success("Deposit Successful")
      description: "$X.XX has been added to your account"
      duration: 4000ms
        │
   🤖 Close modal
   🤖 Clear form fields (amount, description, formError)
   🤖 Invalidate queries:
      • ['banking', 'account', accountId]
      • ['banking', 'transactions', accountId, 0]
      • ['userAccount']
        │
        ▼
   [Dashboard refreshes with new balance]
```

**Screens:** Home.tsx → Modal (inline)  
**API Calls:** `POST /api/v1/accounts/{id}/deposit`  
**Idempotency:** `transactionId` field (auto-generated UUID per request)  
**Rate Limit:** 10 requests / 60 seconds  
**Error Scenarios for QA:**

| # | Scenario | Expected Result |
|---|----------|-----------------|
| 1 | Empty amount, click Confirm | Inline error: "Please enter an amount" |
| 2 | Amount = -5 | Inline error: "Amount must be greater than zero" |
| 3 | Amount = 0 | Inline error: "Amount must be greater than zero" |
| 4 | Amount = 100, valid | Success toast, balance updated |
| 5 | Account is CLOSED | API returns 409, error toast |
| 6 | Network failure | Error toast with connection message |
| 7 | Press Escape | Modal closes, no API call |
| 8 | Click backdrop | Modal closes, no API call |

---

## 7. UF-06: Withdraw Funds

**Trigger:** User clicks "Withdraw" quick action on Dashboard.  
**Actor:** Authenticated user with ACTIVE account  
**Goal:** Remove funds from account balance.

```
┌── TRIGGER ────────────────────────┐
│ 👤 Click "Withdraw" on Dashboard  │
└──────────────┬────────────────────┘
               │
               ▼
   [Modal: "Withdraw Cash"]
   (Same structure as Deposit modal)
   (Button color: neon-pink instead of neon-green)
               │
               ▼
   👤 User enters amount + optional description
   👤 User clicks "Confirm"
               │
               ▼
   🤖 Client-Side Validation (same as UF-05)
               │  ✅ Valid
               ▼
   API: POST /api/v1/accounts/{accountId}/withdraw
   Body: {
     "amount": {amount},
     "currency": "{account.currency}",
     "description": "{desc || 'Withdrawal'}",
     "transactionId": "{auto-generated UUID}"
   }
               │
        ┌──────┴──────┐
        ▼             ▼
   ✅ 200 OK      ❌ Error Response
        │             │
        │             ├── 400: INVALID_AMOUNT
        │             ├── 409: ACCOUNT_NOT_ACTIVE
        │             ├── 422: INSUFFICIENT_BALANCE
        │             │       "Insufficient funds. Balance: $X, Requested: $Y"
        │             ├── 422: SAVINGS MIN BALANCE VIOLATION
        │             │       "SAVINGS accounts require a minimum balance of $100"
        │             └── 500: INTERNAL_ERROR
        │             │
        │             ▼
        │        🔔 Toast.error("Operation Failed")
        │           description: server error message
        │
        ▼
   🔔 Toast.success("Withdrawal Successful")
      description: "$X.XX has been withdrawn from your account"
        │
   🤖 Close modal, clear form, invalidate queries
        │
        ▼
   [Dashboard refreshes with new balance]
```

**Screens:** Home.tsx → Modal (inline)  
**API Calls:** `POST /api/v1/accounts/{id}/withdraw`  
**Business Rules:**
- Balance must be ≥ withdrawal amount
- SAVINGS accounts: resulting balance must stay ≥ $100.00 (minimum balance)

**Error Scenarios for QA:**

| # | Scenario | Expected Result |
|---|----------|-----------------|
| 1 | Withdraw more than balance | API 422: "Insufficient balance" toast |
| 2 | SAVINGS: balance $150, withdraw $60 | API 422: "minimum balance of $100" toast |
| 3 | SAVINGS: balance $500, withdraw $100 | Success (remaining $400 > $100) |
| 4 | CHECKING: withdraw entire balance | Success |
| 5 | Account is FROZEN | API 409: "Account not active" toast |

---

## 8. UF-07: Transfer Funds

**Trigger:** User clicks "Transfer" on Dashboard or navigates to `/transfer`.  
**Actor:** Authenticated user with ACTIVE account  
**Goal:** Send funds from own account to another account.

```
┌── TRIGGER ──────────────────────────┐
│ 👤 Click "Transfer" on Dashboard    │
│    OR navigate to /transfer         │
└──────────────┬──────────────────────┘
               │
               ▼
   ⏳ Account Loading?
   ├── Yes → [PageSkeleton]
   └── No ↓
               │
               ▼
   [Transfer Page — /transfer]
   ┌─────────────────────────────────────────┐
   │  ↗ Initiate Transfer                   │
   │  Available Balance: $X.XX USD           │
   │                                         │
   │  ┌─────────────────────────────────┐   │
   │  │                                 │   │
   │  │  Recipient Account ID*          │   │
   │  │  [________________________ ]    │   │
   │  │  {error: required / bad UUID}   │   │
   │  │                                 │   │
   │  │  Amount*                        │   │
   │  │  [________________________ ]    │   │
   │  │  {error: required / not > 0}    │   │
   │  │                                 │   │
   │  │  Message (Optional)             │   │
   │  │  [________________________ ]    │   │
   │  │                                 │   │
   │  │  ┌──── Error Banner ─────────┐  │   │
   │  │  │ ⚠ {server error message}  │  │   │
   │  │  └───────────────────────────┘  │   │
   │  │                                 │   │
   │  │  [    Confirm Transfer     ]    │   │
   │  │                                 │   │
   │  └─────────────────────────────────┘   │
   └─────────────────────────────────────────┘
               │
               ▼
   👤 User fills: recipient + amount + optional message
   👤 User clicks "Confirm Transfer"
               │
               ▼
   🤖 Client-Side Validation
   ├── ❌ Recipient empty?
   │       → fieldErrors.toAccountId = "Recipient account ID is required"
   │
   ├── ❌ Recipient not UUID format?
   │       → fieldErrors.toAccountId = "Invalid account ID format (UUID required)"
   │
   ├── ❌ Recipient === own accountId?
   │       → fieldErrors.toAccountId = "Cannot transfer to yourself"
   │
   ├── ❌ Amount empty?
   │       → fieldErrors.amount = "Please enter an amount"
   │
   ├── ❌ Amount ≤ 0 or NaN?
   │       → fieldErrors.amount = "Amount must be greater than zero"
   │
   └── ✅ All fields valid
               │
               ▼
   API: POST /api/v1/accounts/transfer
   Body: {
     "fromAccountId": "{accountId}",
     "toAccountId": "{recipientId}",
     "amount": {amount},
     "currency": "{account.currency}",
     "description": "{desc || 'Transfer'}",
     "transactionId": "{auto-generated UUID}"
   }
               │
        ┌──────┴──────┐
        ▼             ▼
   ✅ 200 OK      ❌ Error Response
        │             │
        │             ├── 400: VALIDATION_ERROR
        │             │       "Recipient account not found"
        │             ├── 400: CURRENCY_MISMATCH
        │             │       "Cannot transfer between different currencies"
        │             ├── 409: ACCOUNT_NOT_ACTIVE
        │             ├── 422: INSUFFICIENT_BALANCE
        │             └── 500: INTERNAL_ERROR
        │             │
        │             ▼
        │        Set error state (banner)
        │        🔔 Toast.error("Operation Failed")
        │
        ▼
   🔔 Toast.success("Transfer Successful")
      description: "$X.XX has been sent to {recipientId.substr(0,8)}..."
        │
   🤖 setSuccess(true)
        │
        ▼
   [Success Screen]
   ┌─────────────────────────────────┐
   │     ✅ (animated check icon)    │
   │                                 │
   │     Transfer Complete           │
   │     Redirecting to dashboard... │
   └─────────────────────────────────┘
        │
        ⏳ setTimeout(2000ms)
        │
        ▼
   🤖 navigate('/') → UF-04 (Dashboard)
   🤖 Queries invalidated:
      • ['banking', 'account', fromAccountId]
      • ['banking', 'transactions', fromAccountId, 0]
      • ['userAccount']
```

**Screens:** Transfer.tsx → Success state (inline) → Home.tsx  
**API Calls:** `POST /api/v1/accounts/transfer`  
**Rate Limit:** 5 requests / 60 seconds  
**Error Scenarios for QA:**

| # | Scenario | Expected Result |
|---|----------|-----------------|
| 1 | Empty recipient | Inline error below field |
| 2 | Malformed UUID (`abc123`) | Inline: "Invalid account ID format" |
| 3 | Self-transfer | Inline: "Cannot transfer to yourself" |
| 4 | Empty amount | Inline error below field |
| 5 | Amount exceeds balance | API 422, error banner + toast |
| 6 | Non-existent recipient | API 400, error banner + toast |
| 7 | Currency mismatch | API 400, error banner + toast |
| 8 | Valid transfer | Success screen, redirect after 2s |

---

## 9. UF-08: View Transaction History

**Trigger:** User navigates to `/transactions` via sidebar.  
**Actor:** Authenticated user  
**Goal:** Browse paginated transaction history.

```
┌── TRIGGER ──────────────────────┐
│ 👤 Click "Transactions" sidebar  │
└──────────────┬──────────────────┘
               │
               ▼
   ⏳ Account Loading? → "Loading..." text
               │  Loaded
               ▼
   [Transactions Page — /transactions]
   ┌─────────────────────────────────────┐
   │  Transaction History    Page 1 / N  │
   │                                     │
   │  ┌─────────────────────────────┐   │
   │  │  🟢 Deposit   | +$100.00   │   │
   │  │  🔴 Withdraw  | -$50.00    │   │
   │  │  🔵 Transfer  | -$25.00    │   │
   │  │  ...                        │   │
   │  │                             │   │
   │  │  {or "No transactions yet"} │   │
   │  └─────────────────────────────┘   │
   │                                     │
   │       [←]  [→]  (pagination)       │
   └─────────────────────────────────────┘
```

**Pagination Flow:**
```
   👤 Click [→] (Next Page)
       │
       ▼
   🤖 setPage(page + 1)
       │
       ▼
   API: GET /api/v1/accounts/{accountId}/transactions?page={n}&size=20
       │
       ▼
   ⏳ TransactionTable shows loading state
       │
       ▼
   ✅ Render new page of transactions
   💾 Previous page data kept (keepPreviousData)

   👤 Click [←] (Previous Page)
       → setPage(page - 1)
       → Same flow, back one page

   Button States:
   • [←] disabled when page === 0
   • [→] disabled when page + 1 >= totalPages
   • Both disabled during loading
```

**Screens:** Transactions.tsx  
**API Calls:** `GET /api/v1/accounts/{id}/transactions?page={n}&size=20`  
**Transaction Entry Fields:**

| Field | Description | Example |
|-------|-------------|---------|
| `type` | DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT | "DEPOSIT" |
| `amount` | Formatted money string | "100.00 USD" |
| `description` | User-provided or default | "Salary deposit" |
| `occurredAt` | ISO timestamp | "2026-02-14T12:00:00Z" |
| `transactionId` | UUID | "a1b2c3d4-..." |

---

## 10. UF-09: View Settings

**Trigger:** User navigates to `/settings` via sidebar.  
**Actor:** Authenticated user  
**Goal:** View profile information, account details, and security status.

```
┌── TRIGGER ─────────────────────┐
│ 👤 Click "Settings" in sidebar  │
└──────────────┬─────────────────┘
               │
               ▼
   ⏳ Account Loading? → "Loading..." text
               │  Loaded
               ▼
   [Settings Page — /settings]
   ┌──────────────────────────────────────────┐
   │  Settings                                │
   │                                          │
   │  PROFILE CARD          SECURITY CARDS    │
   │  ┌──────────────┐    ┌──────────────┐   │
   │  │ 👤 {name}    │    │ 🔒 Security  │   │
   │  │ @{username}  │    │ Authenticated│   │
   │  │              │    │ via Casdoor  │   │
   │  │ Email: {...} │    │ [Toggle: ON] │   │
   │  │ AccID: {...} │    └──────────────┘   │
   │  │ Status: ACT  │    ┌──────────────┐   │
   │  │ Currency: USD│    │ 💳 Virtual   │   │
   │  └──────────────┘    │ Cards        │   │
   │                      │ Coming Soon  │   │
   │                      │ (disabled)   │   │
   │                      └──────────────┘   │
   └──────────────────────────────────────────┘
```

**Data Displayed:**

| Field | Source |
|-------|--------|
| Name | `auth.user.profile.name` |
| Username | `auth.user.profile.preferred_username` |
| Email | `auth.user.profile.email` |
| Account ID | `account.accountId` |
| Status | `account.status` (ACTIVE / FROZEN / CLOSED) |
| Currency | `account.currency` (USD / EUR / GBP) |
| Auth Provider | Hardcoded: "Casdoor" |

**Screens:** Settings.tsx  
**API Calls:** None (data from cached `useUserAccount`)  
**Read-Only:** All fields are display-only (no edit functionality yet)

---

## 11. UF-10: Admin Panel Access

**Trigger:** Admin-role user navigates to `/admin` via sidebar.  
**Actor:** Authenticated user with `admin` role  
**Goal:** View system health status and access management tools.

```
┌── TRIGGER ──────────────────────┐
│ 👤 Click "Admin Panel" sidebar   │
│ (Only visible if role=admin)    │
└──────────────┬──────────────────┘
               │
               ▼
   🤖 Role Check (useUserRole)
   ┌───────────────────────────────┐
   │ Role Detection Priority:     │
   │ 1. profile.roles[].name      │
   │ 2. profile.groups[]          │
   │ 3. profile.tag               │
   │ 4. preferred_username=admin  │
   └──────────────┬───────────────┘
                  │
        ┌─────────┴─────────┐
        ▼                   ▼
   ✅ role=admin        ❌ role≠admin
        │                   │
        ▼                   ▼
   [Admin Page]      Navigate('/') replace
                     (silent redirect home)
```

```
   [Admin Dashboard — /admin]
   ┌────────────────────────────────────────┐
   │  Admin Dashboard        [ADMIN ACCESS] │
   │  System overview and management        │
   │                                        │
   │  HEALTH GRID (4 cards):                │
   │  ┌────────┐ ┌────────┐                │
   │  │ System │ │ Postgre│                │
   │  │ Health │ │ SQL    │                │
   │  │ ● OK   │ │ ● OK   │                │
   │  └────────┘ └────────┘                │
   │  ┌────────┐ ┌────────┐                │
   │  │ Redis  │ │ Casdoor│                │
   │  │ ● OK   │ │ ● OK   │                │
   │  └────────┘ └────────┘                │
   │                                        │
   │  QUICK LINKS:                          │
   │  ┌──────────────┐ ┌──────────────┐    │
   │  │ Manage Users │ │ System Health│    │
   │  │ → Casdoor    │ │ → Actuator   │    │
   │  │   Console    │ │   /health    │    │
   │  └──────────────┘ └──────────────┘    │
   └────────────────────────────────────────┘
```

**Screens:** Admin.tsx  
**API Calls:** None (static dashboard with external links)  
**External Links:**
- Casdoor Console: `http://localhost:8000`
- Actuator Health: `http://localhost:8082/actuator/health`

**Access Control:**
- Sidebar link: Only rendered if `useUserRole() === 'admin'`
- Page guard: `<Navigate to="/" replace />` if non-admin

---

## 12. UF-11: Sign Out (Logout)

**Trigger:** User clicks logout button (header or sidebar).  
**Actor:** Authenticated user  
**Goal:** End the session, clear all cached data, redirect to landing.

```
┌── TRIGGER ──────────────────────────────┐
│ 👤 Click LogOut icon (Home header)      │
│    OR                                   │
│ 👤 Click LogOut icon (Sidebar profile)  │
└──────────────┬──────────────────────────┘
               │
               ▼
   🤖 handleLogout() executes:
   ┌─────────────────────────────────────┐
   │ 1. setAuthToken(null)              │
   │    → Remove Authorization header   │
   │    → delete axios default header   │
   │                                     │
   │ 2. queryClient.clear()             │
   │    → Evict ALL React Query cache   │
   │    → Account data, transactions,   │
   │      user account — all purged     │
   │                                     │
   │ 3. auth.signoutRedirect()          │
   │    → OIDC end_session_endpoint     │
   │    → Redirect to Casdoor's logout  │
   │    → Casdoor clears SSO session    │
   │    → Redirect back to app          │
   └──────────────┬─────────────────────┘
                  │
                  ▼
   🤖 ProtectedRoute detects !isAuthenticated
   🤖 Navigate to /welcome (replace)
                  │
                  ▼
   [Landing Page — /welcome]
   (Clean state, no cached data)
```

**Screens:** (any) → Landing.tsx  
**API Calls:** OIDC end_session_endpoint (via oidc-client)  
**Cleanup Actions:**

| Action | Purpose |
|--------|---------|
| `setAuthToken(null)` | Remove Bearer token from API requests |
| `queryClient.clear()` | Purge all cached queries (security) |
| `auth.signoutRedirect()` | End OIDC session at Casdoor |

---

## 13. UF-12: Account Closure

**Trigger:** API-driven (no UI button yet — future feature).  
**Actor:** Account owner or admin (via API / Swagger)  
**Goal:** Permanently close a banking account.

```
┌── TRIGGER ──────────────────────────────────┐
│ Direct API call (Swagger UI or programmatic)│
└──────────────┬──────────────────────────────┘
               │
               ▼
   🤖 Preconditions Check
   ├── ❌ Account balance ≠ 0?
   │       → 409: "Cannot close account with non-zero balance: $X.XX"
   │       → User must withdraw all funds first
   │
   ├── ❌ Account already CLOSED?
   │       → 409: "Account is already closed"
   │
   └── ✅ Balance = 0, Status ≠ CLOSED
               │
               ▼
   API: POST /api/v1/accounts/{accountId}/close
   Body: { "reason": "User requested closure" }
               │
               ▼
   ✅ 204 No Content
   🤖 AccountClosedEvent persisted
   🤖 Balance cache invalidated
   🤖 Account status → CLOSED
               │
               ▼
   Account is permanently closed.
   All subsequent operations will fail with:
   409: ACCOUNT_NOT_ACTIVE
```

**Prerequisites for Closure:**
1. Account status must be ACTIVE (not already CLOSED)
2. Account balance must be exactly $0.00
3. User must withdraw all funds before closing

**Screens:** None (API-only, future: Settings page button)  
**API Calls:** `POST /api/v1/accounts/{id}/close`

---

## 14. UF-13: 404 — Page Not Found

**Trigger:** User navigates to a URL that doesn't match any route.  
**Actor:** Any user (authenticated or not)  
**Goal:** Show a helpful error page with navigation options.

```
┌── TRIGGER ──────────────────────┐
│ User navigates to:              │
│ /nonexistent, /foo/bar, etc.    │
└──────────────┬──────────────────┘
               │
               ▼
   🤖 React Router catch-all: path="*"
               │
               ▼
   [404 Page — Not Found]
   ┌─────────────────────────────────┐
   │                                 │
   │      ┌───────────────────┐     │
   │      │  404 (glitch fx)  │     │
   │      └───────────────────┘     │
   │                                 │
   │   Page Not Found               │
   │   The page you are looking     │
   │   for does not exist or has    │
   │   been moved.                  │
   │                                 │
   │   [← Back]    [🏠 Dashboard]   │
   │                                 │
   └─────────────────────────────────┘
```

**Exit Points:**
- 👤 Click "Back" → `navigate(-1)` (browser history back)
- 👤 Click "Dashboard" → `navigate('/')` → ProtectedRoute → Landing or Home

**Screens:** NotFound.tsx  
**API Calls:** None

---

## 15. UF-14: Token Refresh (Silent)

**Trigger:** Access token approaching expiry (60s before).  
**Actor:** System (automatic)  
**Goal:** Seamlessly refresh the access token without user interruption.

```
┌── TRIGGER ──────────────────────────────────┐
│ 🤖 Access token expires in ≤ 60 seconds    │
│    (automaticSilentRenew: true)             │
└──────────────┬──────────────────────────────┘
               │
               ▼
   🤖 oidc-client initiates silent renew
   ┌──────────────────────────────────┐
   │ 1. Create hidden iframe          │
   │ 2. Redirect to Casdoor           │
   │    /authorize?prompt=none        │
   │ 3. Use refresh_token if present  │
   └──────────────┬───────────────────┘
                  │
        ┌─────────┴─────────┐
        ▼                   ▼
   ✅ New tokens        ❌ Refresh failed
        │                   │
        │                   ▼
        │            auth.error set
        │            User on next interaction
        │            → ProtectedRoute error screen
        │            → Must re-login
        │
        ▼
   🤖 AuthHandler useEffect fires:
      setAuthToken(new_access_token)
      Seamless — user notices nothing
```

**User Impact:** None (completely invisible)  
**Scopes Required:** `offline_access` (for refresh token)

---

## 16. UF-15: Language & Theme Toggle

**Trigger:** User clicks language or theme toggle button.  
**Actor:** Any user (landing or dashboard)  
**Goal:** Switch UI language (EN↔AR) or visual theme (Dark↔Light).

```
   LANGUAGE TOGGLE
   ┌─────────────────────────────────────────┐
   │ 👤 Click language button                │
   │    (Landing: top-right control pill)    │
   │    (Dashboard: sidebar bottom button)   │
   │                                         │
   │ 🤖 i18n.changeLanguage(ar ↔ en)        │
   │ 💾 Saved to localStorage               │
   │ 🤖 All text re-renders immediately     │
   │ 🤖 If 'ar': dir="rtl", flex-row-reverse│
   │ 🤖 If 'en': dir="ltr", normal layout   │
   └─────────────────────────────────────────┘

   THEME TOGGLE
   ┌─────────────────────────────────────────┐
   │ 👤 Click theme button                   │
   │    (Landing: top-right control pill)    │
   │    (Dashboard: sidebar bottom button)   │
   │                                         │
   │ 🤖 toggleTheme()                        │
   │ 🤖 document.documentElement             │
   │    .setAttribute('data-theme', theme)   │
   │ 💾 Saved to localStorage               │
   │ 🤖 CSS variables swap instantly         │
   │    (300ms transition on bg + text)      │
   └─────────────────────────────────────────┘
```

**Persistence:** Both settings saved to `localStorage`, survived across sessions.  
**Detection:** Language auto-detected from `navigator` on first visit.

---

## 17. Error Catalog

Complete list of all error responses the frontend may encounter:

| HTTP | Error Code | Message | Source | UI Handling |
|------|-----------|---------|--------|-------------|
| 400 | `VALIDATION_FAILED` | Field-level messages | `@Valid` annotation | Inline form errors |
| 400 | `VALIDATION_ERROR` | Generic validation | `IllegalArgumentException` | Error banner / toast |
| 400 | `CURRENCY_MISMATCH` | "Cannot operate on different currencies" | Domain model | Error toast |
| 400 | `INVALID_AMOUNT` | Amount-specific message | Domain model | Error toast |
| 401 | — | Token expired or missing | Spring Security | Redirect to login |
| 403 | `ACCESS_DENIED` | "You do not have permission" | `@PreAuthorize` | Error toast |
| 404 | `ACCOUNT_NOT_FOUND` | "Account not found" | Event store | Error state / 404 |
| 409 | `ACCOUNT_NOT_ACTIVE` | "Account is not active" | Domain model | Error toast |
| 409 | `ILLEGAL_STATE` | Various state violation msgs | Domain model | Error toast |
| 409 | `CONCURRENT_MODIFICATION` | "Transaction conflict. Please retry." | Optimistic lock | Error toast |
| 422 | `INSUFFICIENT_BALANCE` | Balance vs requested detail | Domain model | Error toast |
| 429 | — | Rate limit exceeded | `@RateLimit` | Error toast |
| 500 | `INTERNAL_ERROR` | "An unexpected error occurred" | Catch-all | Error toast |

**Global Error Interceptor (axios):**
```
Every non-2xx response → extract message → errorHandler(message) → toast.error()
401 responses → console.error('Unauthorized access')
```

---

## 18. Screen Inventory

| # | Screen | Route | Auth | Component | Responsive |
|---|--------|-------|------|-----------|------------|
| 1 | Landing | `/welcome` | ❌ No | `Landing.tsx` | ✅ Yes |
| 2 | Dashboard (Home) | `/` | 🔒 Yes | `Home.tsx` | ✅ Yes |
| 3 | Transactions | `/transactions` | 🔒 Yes | `Transactions.tsx` | ✅ Yes |
| 4 | Transfer | `/transfer` | 🔒 Yes | `Transfer.tsx` | ✅ Yes |
| 5 | Settings | `/settings` | 🔒 Yes | `Settings.tsx` | ✅ Yes |
| 6 | Admin Panel | `/admin` | 🔒 Admin | `Admin.tsx` | ✅ Yes |
| 7 | 404 Not Found | `*` (catch-all) | ❌ No | `NotFound.tsx` | ✅ Yes |
| 8 | Auth Loading | (overlay) | — | `ProtectedRoute.tsx` | ✅ Yes |
| 9 | Auth Error | (overlay) | — | `ProtectedRoute.tsx` | ✅ Yes |
| 10 | Deposit Modal | (in Home) | 🔒 Yes | `Modal.tsx` + `Home.tsx` | ✅ Yes |
| 11 | Withdraw Modal | (in Home) | 🔒 Yes | `Modal.tsx` + `Home.tsx` | ✅ Yes |

**Layout:** All protected routes (2–6) render inside `DashboardLayout.tsx` which provides:
- Sidebar navigation (desktop)
- Mobile hamburger menu (< `lg` breakpoint)
- Animated page transitions (`framer-motion`)
- Top gradient decoration

---

## 19. API Endpoint Index

All endpoints called by the frontend, in flow order:

| # | Method | Endpoint | Used In | Rate Limit | Auth |
|---|--------|----------|---------|------------|------|
| 1 | `GET` | `/api/v1/accounts/owner/{ownerId}` | UF-03 | — | 🔒 |
| 2 | `POST` | `/api/v1/accounts` | UF-03 (conditional) | 3/min | 🔒 |
| 3 | `GET` | `/api/v1/accounts/{id}` | UF-04 | — | 🔒 |
| 4 | `GET` | `/api/v1/accounts/{id}/transactions?page&size` | UF-04, UF-08 | — | 🔒 |
| 5 | `POST` | `/api/v1/accounts/{id}/deposit` | UF-05 | 10/min | 🔒 |
| 6 | `POST` | `/api/v1/accounts/{id}/withdraw` | UF-06 | 10/min | 🔒 |
| 7 | `POST` | `/api/v1/accounts/transfer` | UF-07 | 5/min | 🔒 |
| 8 | `POST` | `/api/v1/accounts/{id}/close` | UF-12 (API-only) | 3/min | 🔒 |
| 9 | `GET` | `/api/v1/accounts/{id}/balance` | (available) | — | 🔒 |
| 10 | `GET` | `/api/v1/accounts/{id}/balance/at/{ts}` | (available) | — | 🔒 |

**Request Headers (all endpoints):**
```
Content-Type: application/json
Authorization: Bearer {access_token}
```

---

## Appendix A: Complete User Journey Map

```
                              ┌──────────┐
                              │  VISITOR  │
                              └─────┬────┘
                                    │
                                    ▼
                        ┌───────────────────────┐
                        │   /welcome (Landing)  │
                        │   • Theme toggle      │
                        │   • Language toggle    │
                        │   • Sign In CTA       │
                        └──────────┬────────────┘
                                   │ 👤 Sign In
                                   ▼
                        ┌───────────────────────┐
                        │   Casdoor OIDC Login  │
                        │   (External Page)     │
                        └──────────┬────────────┘
                                   │ ✅ Auth success
                                   ▼
                        ┌───────────────────────┐
                        │  Auto Account Resolve │
                        │  GET /owner/{sub}     │
                        │  POST /accounts (new) │
                        └──────────┬────────────┘
                                   │
                     ┌─────────────┼─────────────────────┐
                     │             │                       │
                     ▼             ▼                       ▼
              ┌───────────┐ ┌──────────────┐      ┌───────────┐
              │ Dashboard │ │ Transactions │      │ Transfer  │
              │ (Home /)  │ │ /transactions│      │ /transfer │
              │           │ └──────────────┘      └───────────┘
              │ • Balance │
              │ • Actions │        │                     │
              │ • History │        │ Page N               │ ✅ Success
              └─────┬─────┘        ▼                     ▼
                    │       [Pagination Loop]    [Success → Home]
           ┌───────┤
           ▼       ▼
   ┌─────────┐  ┌──────────┐
   │ Deposit  │  │ Withdraw │
   │ (Modal)  │  │ (Modal)  │
   └────┬─────┘  └────┬─────┘
        │              │
        ▼              ▼
   [Toast → Home]  [Toast → Home]

              ┌───────────┐     ┌───────────┐
              │ Settings  │     │   Admin   │
              │ /settings │     │  /admin   │
              │ (Profile) │     │ (Health)  │
              └───────────┘     └───────────┘

                        ┌───────────────────────┐
                        │      Sign Out         │
                        │  Clear token + cache  │
                        │  OIDC signout         │
                        │  → /welcome           │
                        └───────────────────────┘

                        ┌───────────────────────┐
                        │      404 Page         │
                        │  [Back] [Dashboard]   │
                        └───────────────────────┘
```

---

*This document is generated from the actual source code of the Prometheus Banking Platform. Any discrepancies between this document and the code should be resolved by updating this document.*
