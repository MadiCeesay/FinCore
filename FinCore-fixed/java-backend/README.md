# Woolu API

Spring Boot backend for the Woolu member app: sign-up with phone + OTP + PIN, accounts across
institutions, transfers, mobile money deposits, bill payments, loans and indicative exchange rates.

## Run locally (Docker)

```bash
cd FinCore-fixed
docker compose up --build
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- Dev profile: every OTP is `123456`; demo members are created:
  - Awa Jallow `+220 770 1234`, PIN `2580` (savings, osusu, loan)
  - Lamin Sanneh `+220 990 5566`, PIN `2580`
  - Fatou Ceesay `+220 700 5511`, PIN `2580` (osusu member, next payout)
  - Demo shop for scan to pay: code `48213` (Bakoteh Mini Market)

## Run the tests (no Java needed on your PC)

```bash
cd FinCore-fixed/java-backend
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-17 mvn -B test
```

On Windows PowerShell use `-v "${PWD}:/app"`.

## API at a glance (all under /api/v1)

| Screen | Endpoint |
| --- | --- |
| Phone + OTP | `POST /auth/otp/request`, `POST /auth/otp/verify` → `setupToken` |
| Create PIN / log in | `POST /auth/pin` or `POST /auth/pin/login` (Bearer setupToken) → access + refresh tokens |
| Refresh | `POST /auth/refresh` (Bearer refreshToken) |
| Home | `GET /accounts`, `GET /me` |
| Send money | `GET /recipients/lookup?phone=`, `POST /transfers` |
| Add money | `POST /deposits/mobile-money`, `GET /deposits/{reference}` |
| Pay bills | `GET /bills/billers`, `POST /bills/payments` |
| Loan | `GET /loans/{loanAccountId}`, `POST /loans/{loanAccountId}/repayments` |
| Activity | `GET /transactions?direction=IN|OUT&page=0&size=20` |
| Exchange | `GET /fx/rates` (indicative only) |
| Save | `GET /goals`, `POST /goals`, `POST /goals/{id}/deposits`, `POST /goals/{id}/withdrawals` |
| Osusu | `GET /osusu`, `GET /osusu/{institutionId}` (contributions: `POST /deposits/mobile-money` into the osusu account) |
| Insights | `GET /insights?month=2026-11` |
| Bank | `GET /banks/partners`, `GET /banks/links`, `POST /banks/links` (pending until a bank partner is connected) |
| Scan to pay | `GET /merchants/{code}`, `POST /merchants/{code}/payments` (QR holds `woolu:merchant:CODE`) |

Every request that moves money needs an `Idempotency-Key` header (a new UUID per action; reuse it
only when retrying the same action) and the member's PIN in the body.

## How money is kept correct

- **Row locks**: balances change only after `SELECT … FOR UPDATE` on the accounts, locked in id order.
- **Double-entry ledger**: every movement writes balanced debit/credit lines in the same transaction.
- **Idempotency**: a retried request returns the first result instead of moving money twice.
- **No negative balances**: checked in code and by a database constraint.
- Amounts are `NUMERIC(19,2)` / `BigDecimal`, never floating point.

## Environment variables

| Variable | Required | Meaning |
| --- | --- | --- |
| `DB_URL` | yes | JDBC URL, e.g. `jdbc:postgresql://host:5432/woolu` |
| `DB_USERNAME`, `DB_PASSWORD` | yes | Database credentials |
| `JWT_SECRET` | yes | Random string, 32+ characters |
| `SPRING_PROFILES_ACTIVE` | no | `dev` for demos (fixed OTP, demo data). Leave empty in production |
| `OTP_DEV_MODE` | no | `true` = OTP is always 123456 (never in production) |
| `SEED_DEMO_DATA` | no | `true` = create demo members |
| `CROSS_INSTITUTION_TRANSFERS` | no | `true` to allow transfers between institutions (needs a settlement partner in production) |
| `PAYMENTS_SANDBOX_AUTO_COMPLETE` | no | `true` = deposits complete instantly without a real provider |
| `PAYMENTS_WEBHOOK_SECRET` | for real payments | HMAC secret for provider webhooks |
| `CORS_ALLOWED_ORIGINS` | no | Comma-separated origins for the web dashboard |
| `PORT` | no | HTTP port (Render sets this) |

## Not done yet

- Real SMS provider (`LoggingSmsSender` only logs in dev).
- Real Modem Pay adapter (`SandboxMobileMoneyGateway` stands in; implement `MobileMoneyGateway`).
- Real biller aggregator (bill payments are sandbox).
- Live FX rate source (`woolu.fx.rates` is empty).
- Auto-save scheduler for goals (settings are stored; nothing runs them yet).
- Osusu payout execution and group management endpoints.
- Staff web dashboard endpoints (registering members, teller deposits, loan approval).
