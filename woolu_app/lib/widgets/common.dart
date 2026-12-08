import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../api/api_client.dart';
import '../theme.dart';

final _money = NumberFormat('#,##0.00', 'en');
String dalasi(num amount) => 'D ${_money.format(amount)}';

/// Cleans "D 1,000.50" into "1000.50" for the API. Returns null if it isn't a positive amount.
String? parseAmount(String text) {
  final cleaned = text.replaceAll(RegExp(r'[^0-9.]'), '');
  final value = double.tryParse(cleaned);
  if (value == null || value <= 0) return null;
  return cleaned;
}

void showError(BuildContext context, Object error) {
  final message = error is ApiException ? error.message : 'Something went wrong. Please try again.';
  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
}

class WCard extends StatelessWidget {
  const WCard({super.key, required this.child, this.padding = const EdgeInsets.all(16)});
  final Widget child;
  final EdgeInsets padding;
  @override
  Widget build(BuildContext context) => Container(
        width: double.infinity,
        padding: padding,
        decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(20)),
        child: child,
      );
}

/// The glossy green card used for balances.
class GreenCard extends StatelessWidget {
  const GreenCard({super.key, required this.child});
  final Widget child;
  @override
  Widget build(BuildContext context) => Container(
        width: double.infinity,
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(24),
          boxShadow: [BoxShadow(color: WooluColors.green.withOpacity(0.25), blurRadius: 18, offset: const Offset(0, 8))],
        ),
        child: ClipRRect(
          borderRadius: BorderRadius.circular(24),
          child: Stack(children: [
            // Card colour.
            Positioned.fill(child: DecoratedBox(decoration: BoxDecoration(gradient: WooluColors.cardGradient))),
            // Soft sun-like glow in the top-right corner, clipped to the card's rounded edge.
            Positioned.fill(
              child: DecoratedBox(
                decoration: BoxDecoration(
                  gradient: RadialGradient(
                    center: const Alignment(0.95, -1.1),
                    radius: 0.9,
                    colors: [Colors.white.withOpacity(0.30), Colors.white.withOpacity(0.08), Colors.white.withOpacity(0)],
                    stops: const [0, 0.45, 1],
                  ),
                ),
              ),
            ),
            Padding(
              padding: const EdgeInsets.all(20),
              child: DefaultTextStyle.merge(style: const TextStyle(color: Colors.white), child: child),
            ),
          ]),
        ),
      );
}

class SectionTitle extends StatelessWidget {
  const SectionTitle(this.text, {super.key, this.trailing});
  final String text;
  final Widget? trailing;
  @override
  Widget build(BuildContext context) => Row(children: [
        Expanded(child: Text(text, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w800))),
        if (trailing != null) trailing!,
      ]);
}

class IconBubble extends StatelessWidget {
  const IconBubble(this.icon, {super.key, this.size = 48, this.background = WooluColors.greenTint, this.color = WooluColors.green});
  final IconData icon;
  final double size;
  final Color background;
  final Color color;
  @override
  Widget build(BuildContext context) => Container(
        width: size,
        height: size,
        decoration: BoxDecoration(color: background, shape: BoxShape.circle),
        child: Icon(icon, color: color, size: size * 0.46),
      );
}

class TxnTile extends StatelessWidget {
  const TxnTile({super.key, required this.title, required this.subtitle, required this.amount, required this.incoming, this.icon});
  final String title;
  final String subtitle;
  final num amount;
  final bool incoming;
  final IconData? icon;
  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 10),
        child: Row(children: [
          IconBubble(icon ?? (incoming ? Icons.south : Icons.north_east),
              size: 40,
              background: incoming ? WooluColors.greenTint : const Color(0xFFF1F3F1),
              color: incoming ? WooluColors.green : WooluColors.muted),
          const SizedBox(width: 12),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(title, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 14), overflow: TextOverflow.ellipsis),
              Text(subtitle, style: const TextStyle(color: WooluColors.muted, fontSize: 12)),
            ]),
          ),
          Text('${incoming ? '+' : '−'}${dalasi(amount)}',
              style: TextStyle(fontWeight: FontWeight.w800, color: incoming ? WooluColors.greenDark : WooluColors.ink)),
        ]),
      );
}

/// Asks for the 4-digit PIN before a payment. Returns null if the member cancels.
Future<String?> askPin(BuildContext context, {String title = 'Enter your PIN'}) {
  final controller = TextEditingController();
  return showModalBottomSheet<String>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (context) => Padding(
      padding: EdgeInsets.fromLTRB(24, 0, 24, MediaQuery.of(context).viewInsets.bottom + 24),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        Text(title, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w800)),
        const SizedBox(height: 16),
        TextField(
          controller: controller,
          autofocus: true,
          obscureText: true,
          keyboardType: TextInputType.number,
          maxLength: 4,
          textAlign: TextAlign.center,
          style: const TextStyle(fontSize: 28, letterSpacing: 16, fontWeight: FontWeight.w800),
          decoration: const InputDecoration(counterText: '', hintText: '••••'),
          onSubmitted: (v) => Navigator.pop(context, v),
        ),
        const SizedBox(height: 16),
        FilledButton(onPressed: () => Navigator.pop(context, controller.text), child: const Text('Confirm')),
      ]),
    ),
  );
}

/// Loads data and shows a spinner, an error with retry, or the content.
class Loader<T> extends StatefulWidget {
  const Loader({super.key, required this.load, required this.builder});
  final Future<T> Function() load;
  final Widget Function(BuildContext context, T data, Future<void> Function() reload) builder;
  @override
  State<Loader<T>> createState() => _LoaderState<T>();
}

class _LoaderState<T> extends State<Loader<T>> {
  late Future<T> _future;

  @override
  void initState() {
    super.initState();
    _future = widget.load();
  }

  Future<void> _reload() async {
    final next = widget.load();
    setState(() => _future = next);
    try {
      await next;
    } catch (_) {
      // The FutureBuilder shows the error.
    }
  }

  @override
  Widget build(BuildContext context) => FutureBuilder<T>(
        future: _future,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) {
            final message = snap.error is ApiException ? (snap.error as ApiException).message : 'Could not load';
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(mainAxisSize: MainAxisSize.min, children: [
                  Text(message, textAlign: TextAlign.center),
                  const SizedBox(height: 12),
                  OutlinedButton(onPressed: _reload, child: const Text('Try again')),
                ]),
              ),
            );
          }
          return widget.builder(context, snap.data as T, _reload);
        },
      );
}
