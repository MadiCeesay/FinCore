import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Phones keep tokens in the secure keychain/keystore.
/// The web build uses browser storage instead: Safari blocks secure storage on plain http
/// (e.g. http://192.168.x.x during testing). Use the phone app for real accounts.
class TokenStore {
  static const _secure = FlutterSecureStorage();

  Future<String?> read(String key) async {
    if (kIsWeb) return (await SharedPreferences.getInstance()).getString('woolu_$key');
    return _secure.read(key: key);
  }

  Future<void> write(String key, String value) async {
    if (kIsWeb) {
      await (await SharedPreferences.getInstance()).setString('woolu_$key', value);
    } else {
      await _secure.write(key: key, value: value);
    }
  }

  Future<void> delete(String key) async {
    if (kIsWeb) {
      await (await SharedPreferences.getInstance()).remove('woolu_$key');
    } else {
      await _secure.delete(key: key);
    }
  }
}
