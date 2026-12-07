import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

/// Pay a shop by its number. (Camera scanning will be added with the native app build;
/// the QR holds "woolu:merchant:CODE", the same code typed here.)
class ScanScreen extends StatefulWidget {
  const ScanScreen({super.key});
  @override
  State<ScanScreen> createState() => _ScanScreenState();
}

class _ScanScreenState extends State<ScanScreen> {
  final _code = TextEditingController();
  final _amount = TextEditingController();
  Map<String, dynamic>? _shop;
  Account? _from;
  bool _busy = false;
  String _key = ApiClient.newIdempotencyKey();

  Future<void> _find() async {
    final code = _code.text.replaceFirst('woolu:merchant:', '').trim();
    if (code.isEmpty) return;
    try {
      final shop = await context.read<ApiClient>().get('/merchants/$code') as Map<String, dynamic>;
      final accounts = AccountsOverview.fromJson(await context.read<ApiClient>().get('/accounts'));
      setState(() {
        _shop = shop;
        _from = accounts.savings.firstOrNull;
      });
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  Future<void> _pay() async {
    final amount = parseAmount(_amount.text);
    if (_shop == null || _from == null || amount == null) return;
    final pin = await askPin(context, title: 'Pay ${_shop!['name']} D $amount?');
    if (pin == null || !mounted) return;
    setState(() => _busy = true);
    try {
      final res = await context.read<ApiClient>().post('/merchants/${_shop!['code']}/payments',
          idempotencyKey: _key, data: {'fromAccountId': _from!.id, 'amount': amount, 'pin': pin});
      if (!mounted) return;
      _key = ApiClient.newIdempotencyKey();
      await showReceipt(context, title: 'Paid', amount: res['amount'], lines: {
        'Shop': '${res['recipientName']}',
        'New balance': dalasi(res['newBalance']),
        'Reference': '${res['reference']}',
      });
      if (mounted) Navigator.of(context).maybePop();
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Scan to pay')),
        body: ListView(padding: const EdgeInsets.all(20), children: [
          Container(
            height: 220,
            decoration: BoxDecoration(color: const Color(0xFF0B140D), borderRadius: BorderRadius.circular(24)),
            child: const Column(mainAxisAlignment: MainAxisAlignment.center, children: [
              Icon(Icons.qr_code_scanner, color: WooluColors.leaf, size: 72),
              SizedBox(height: 12),
              Text('Camera scanning comes with the phone app.\nFor now, type the shop number below.',
                  textAlign: TextAlign.center, style: TextStyle(color: Color(0xFFD7F2D7))),
            ]),
          ),
          const SizedBox(height: 16),
          TextField(
            controller: _code,
            keyboardType: TextInputType.number,
            decoration: InputDecoration(
              labelText: 'Shop number',
              hintText: 'e.g. 48213',
              suffixIcon: IconButton(onPressed: _find, icon: const Icon(Icons.search), tooltip: 'Find shop'),
            ),
            onSubmitted: (_) => _find(),
          ),
          if (_shop != null) ...[
            const SizedBox(height: 16),
            WCard(
              child: Row(children: [
                const IconBubble(Icons.storefront, size: 44),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text('${_shop!['name']}', style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 16)),
                    Text('${_shop!['institutionName']}', style: const TextStyle(color: WooluColors.muted)),
                  ]),
                ),
              ]),
            ),
            const SizedBox(height: 16),
            AmountField(controller: _amount),
            const SizedBox(height: 24),
            FilledButton(onPressed: _busy ? null : _pay, child: Text(_busy ? 'Paying…' : 'Pay with PIN')),
          ],
        ]),
      );
}
