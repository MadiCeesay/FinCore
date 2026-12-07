import 'package:flutter/material.dart';

import '../theme.dart';

/// The Woolu mark: a "W" made of two waves on a rounded square, with a leaf dot.
class WooluLogo extends StatelessWidget {
  const WooluLogo({super.key, this.size = 48, this.onGreen = false});
  final double size;
  final bool onGreen;
  @override
  Widget build(BuildContext context) => CustomPaint(size: Size.square(size), painter: _LogoPainter(onGreen));
}

class _LogoPainter extends CustomPainter {
  _LogoPainter(this.onGreen);
  final bool onGreen;

  @override
  void paint(Canvas canvas, Size size) {
    final s = size.width / 48;
    final box = RRect.fromRectAndRadius(Rect.fromLTWH(2 * s, 2 * s, 44 * s, 44 * s), Radius.circular(14 * s));
    canvas.drawRRect(box, Paint()..color = onGreen ? Colors.white : WooluColors.green);
    final path = Path()
      ..moveTo(10 * s, 18 * s)
      ..lineTo(15 * s, 32 * s)
      ..lineTo(20 * s, 22 * s)
      ..lineTo(24 * s, 32 * s)
      ..lineTo(28 * s, 22 * s)
      ..lineTo(33 * s, 32 * s)
      ..lineTo(38 * s, 18 * s);
    canvas.drawPath(
      path,
      Paint()
        ..color = onGreen ? WooluColors.green : Colors.white
        ..style = PaintingStyle.stroke
        ..strokeWidth = 3.2 * s
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
    canvas.drawCircle(Offset(37 * s, 12 * s), 3 * s, Paint()..color = WooluColors.leaf);
  }

  @override
  bool shouldRepaint(covariant _LogoPainter old) => old.onGreen != onGreen;
}
