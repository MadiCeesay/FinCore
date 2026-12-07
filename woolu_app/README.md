# Woolu app (Flutter)

The Woolu member app: sign up with phone, OTP and PIN; home with balance and services; send money,
add money (Wave/QMoney/Afrimoney), payments, airtime, bank, save, loans, osusu, exchange rates,
activity, insights, scan to pay and profile. It talks to the Woolu API in `FinCore-fixed/java-backend`.

## First-time setup (Windows)

1. Install the Flutter SDK (https://docs.flutter.dev/get-started/install/windows) and Google Chrome.
2. In this folder, add the platform folders and download packages:

   ```bash
   cd woolu_app
   flutter create . --platforms=web,android,ios --org gm.woolu --project-name woolu
   flutter pub get
   ```

   `flutter create .` only adds missing files; it does not touch `lib/`.

3. Start the backend (in another terminal):

   ```bash
   cd FinCore-fixed
   docker compose up --build
   ```

## Run it

**On your PC, in Chrome**

```bash
flutter run -d chrome --dart-define=API_URL=http://localhost:8080
```

Log in with `770 1234`, code `123456`, PIN `2580` (demo member Awa). Press `r` to reload after code changes.

**On your iPhone, over Wi-Fi** (PC and iPhone on the same Wi-Fi)

1. Find your PC's IP address: run `ipconfig` and look for "IPv4 Address", e.g. `192.168.1.20`.
2. Run:

   ```bash
   flutter run -d web-server --web-hostname 0.0.0.0 --web-port 8081 --dart-define=API_URL=http://192.168.1.20:8080
   ```

3. On the iPhone, open Safari at `http://192.168.1.20:8081`.
4. If it doesn't load, allow ports 8080 and 8081 through Windows Defender Firewall (private networks).

**Share a link** (anyone, anywhere): `flutter build web --dart-define=API_URL=https://<your-deployed-api>`
and deploy `build/web` to Vercel or Firebase Hosting. The API must be deployed too (e.g. Render).

## Notes

- The web build keeps login tokens in browser storage (Safari blocks secure storage on plain http).
  The phone builds use the secure keychain/keystore.
- Scan to pay: type the shop number for now (demo shop `48213`). Camera scanning is added with the
  native build (`mobile_scanner`); the QR holds `woolu:merchant:CODE`.
- Real iPhone install: build with Codemagic and install through TestFlight (needs an Apple Developer account).
