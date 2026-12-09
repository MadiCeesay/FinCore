import 'package:flutter/foundation.dart';
import 'token_store.dart';

/// Holds the member's tokens. The router listens to this to decide which screens are allowed.
class Session extends ChangeNotifier {
  final _storage = TokenStore();

  String? accessToken;
  String? refreshToken;

  /// Short-lived token from OTP verification, used only to create or enter the PIN.
  String? setupToken;
  bool setupHasPin = false;
  String? phone;

  bool ready = false;

  bool get loggedIn => accessToken != null;

  Future<void> load() async {
    accessToken = await _storage.read('access');
    refreshToken = await _storage.read('refresh');
    ready = true;
    notifyListeners();
  }

  void startSetup({required String token, required bool hasPin, required String phone}) {
    setupToken = token;
    setupHasPin = hasPin;
    this.phone = phone;
    notifyListeners();
  }

  Future<void> saveTokens(String access, String refresh) async {
    accessToken = access;
    refreshToken = refresh;
    setupToken = null;
    await _storage.write('access', access);
    await _storage.write('refresh', refresh);
    notifyListeners();
  }

  Future<void> logout() async {
    accessToken = null;
    refreshToken = null;
    setupToken = null;
    await _storage.delete('access');
    await _storage.delete('refresh');
    notifyListeners();
  }
}
