/// Where the Woolu API runs. Override at run time:
///   flutter run -d chrome --dart-define=API_URL=http://localhost:8080
///   (on your iPhone over Wi-Fi use your PC's IP, e.g. http://192.168.1.20:8080)
class Config {
  static const apiUrl = String.fromEnvironment('API_URL', defaultValue: 'http://localhost:8080');
}
