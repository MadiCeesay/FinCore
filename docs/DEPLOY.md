# Putting Woolu online (demo)

Two free services:

| Part | Where | Address |
|---|---|---|
| API + database | Render (Blueprint in `render.yaml`) | `https://woolu-api.onrender.com` (or similar) |
| Flutter web app | GitHub Pages (`.github/workflows/deploy-web.yml`) | `https://madiceesay.github.io/FinCore/` |

This is a **demo** deployment. It runs the `dev` profile: the SMS code is always `123456`, payments and bills are sandboxed, and demo members are loaded. Don't put real money or real customer data in it.

## 1. Merge the work into `main`
GitHub → Pull requests → #1 → **Merge pull request**. Both deployments build from `main`.

## 2. Backend on Render
1. Sign in at render.com with GitHub.
2. **New → Blueprint**, pick the FinCore repo, click **Apply**.
3. Wait for `woolu-api` to go live (first build ~10–15 min).
4. Copy its address and check `<address>/actuator/health` shows `{"status":"UP"}`.

Free-tier notes: the API sleeps after 15 minutes without use, and the first request after that takes about a minute. Render's free database expires after 30 days; create a new one or upgrade before then.

## 3. App on GitHub Pages
1. Repo **Settings → Pages → Source: GitHub Actions**.
2. Repo **Settings → Secrets and variables → Actions → Variables → New repository variable**: `API_URL` = the Render address (no trailing slash).
3. **Actions → Deploy web app → Run workflow**. About 5 minutes.
4. Open `https://madiceesay.github.io/FinCore/` on any phone or computer.

Steps 1 and 3 need admin rights on the repo.

## Demo logins
- Awa: `770 1234`, code `123456`, PIN `2580`
- Lamin: `990 5566`, same code and PIN
- Demo shop QR: `docs/demo-shop-qr.png` (shop number 48213)
