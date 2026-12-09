import 'package:flutter_test/flutter_test.dart';
import 'package:woolu/widgets/common.dart';

void main() {
  test('formats dalasi', () {
    expect(dalasi(1000), 'D 1,000.00');
    expect(dalasi(24850.5), 'D 24,850.50');
  });

  test('parses amounts typed by members', () {
    expect(parseAmount('D 1,000.50'), '1000.50');
    expect(parseAmount('0'), isNull);
    expect(parseAmount('abc'), isNull);
  });
}
