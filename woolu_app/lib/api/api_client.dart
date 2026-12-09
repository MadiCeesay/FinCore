import 'package:dio/dio.dart';
import 'package:uuid/uuid.dart';

import '../config.dart';
import '../state/session.dart';

/// An error the app can show to the member as-is.
class ApiException implements Exception {
  ApiException(this.code, this.message);
  final String code;
  final String message;
  @override
  String toString() => message;
}

/// Talks to the Woolu API. Adds the access token, refreshes it once on 401, and turns errors into ApiException.
class ApiClient {
  ApiClient(this.session) {
    _dio = Dio(BaseOptions(
      baseUrl: '${Config.apiUrl}/api/v1',
      connectTimeout: const Duration(seconds: 15),
      receiveTimeout: const Duration(seconds: 30),
      contentType: 'application/json',
    ));
    _dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) {
        final override = options.extra['token'] as String?;
        final token = override ?? session.accessToken;
        if (token != null) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
      onError: (error, handler) async {
        final retried = error.requestOptions.extra['retried'] == true;
        final usedOverride = error.requestOptions.extra['token'] != null;
        if (error.response?.statusCode == 401 && !retried && !usedOverride && session.refreshToken != null) {
          if (await _refresh()) {
            final options = error.requestOptions..extra['retried'] = true;
            options.headers['Authorization'] = 'Bearer ${session.accessToken}';
            try {
              handler.resolve(await _dio.fetch(options));
              return;
            } on DioException catch (e) {
              handler.next(e);
              return;
            }
          }
          await session.logout();
        }
        handler.next(error);
      },
    ));
  }

  final Session session;
  late final Dio _dio;
  static const _uuid = Uuid();

  /// A fresh key for one money action. Keep it while retrying the same action.
  static String newIdempotencyKey() => _uuid.v4();

  Future<dynamic> get(String path, {Map<String, dynamic>? query}) =>
      _send(() => _dio.get(path, queryParameters: query));

  Future<dynamic> post(String path, {Object? data, String? idempotencyKey, String? token}) => _send(() => _dio.post(
        path,
        data: data,
        options: Options(
          headers: idempotencyKey == null ? null : {'Idempotency-Key': idempotencyKey},
          extra: token == null ? null : {'token': token},
        ),
      ));

  Future<dynamic> _send(Future<Response<dynamic>> Function() call) async {
    try {
      final response = await call();
      return response.data;
    } on DioException catch (e) {
      final data = e.response?.data;
      if (data is Map && data['message'] != null) {
        throw ApiException('${data['code'] ?? 'ERROR'}', '${data['message']}');
      }
      if (e.type == DioExceptionType.connectionError || e.type == DioExceptionType.connectionTimeout) {
        throw ApiException('OFFLINE', "Can't reach Woolu. Check your connection.");
      }
      throw ApiException('ERROR', 'Something went wrong. Please try again.');
    }
  }

  Future<bool> _refresh() async {
    try {
      final plain = Dio(BaseOptions(baseUrl: '${Config.apiUrl}/api/v1'));
      final response = await plain.post('/auth/refresh',
          options: Options(headers: {'Authorization': 'Bearer ${session.refreshToken}'}));
      await session.saveTokens(response.data['accessToken'], response.data['refreshToken']);
      return true;
    } catch (_) {
      return false;
    }
  }
}
