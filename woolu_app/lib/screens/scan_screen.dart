import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:mobile_scanner/mobile_scanner.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

/// Scan a Woolu QR code with the camera, or type a shop number.
/// Shop QR codes hold "woolu:merchant:CODE"; a member's QR (Profile) holds "woolu:pay:PHONE".
/// In a browser the camera needs https (or localhost); over plain http on a phone,
/// typing the shop number still works.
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
  bool _handlingScan = false;

  final MobileScannerController _camera = MobileScannerController(
    detectionSpeed: DetectionSpeed.noDuplicates,
    formats: const [BarcodeFormat.qrCode],
  );

  @override
  void dispose() {
    _camera.dispose();
    _code.dispose();
    _amount.dispose();
    super.dispose();
  }

  Future<void> _onDetect(BarcodeCapture capture) async {
    final raw = capture.barcodes.isEmpty ? null : capture.barcodes.first.rawValue;
    if (raw == null || _handlingScan || _shop != null) return;
    _handlingScan = true;
    final value = raw.trim();
    try {
      if (value.startsWith('woolu:pay:')) {
        final phone = value.substring('woolu:pay:'.length);
        await _camera.stop();
        if (mounted) context.pushReplacement('/send?to=${Uri.encodeQueryComponent(phone)}');
        return;
      }
      final code = value.startsWith('woolu:merchant:') ? value.substring('woolu:merchant:'.length) : value;
      if (RegExp(r'^\d{4,8}$').hasMatch(code)) {
        _code.text = code;
        await _find();
        if (_shop != null) await _camera.stop();
        return;
      }
      if (mounted) showError(context, ApiException('NOT_WOOLU', 'That QR code is not a Woolu code'));
    } finally {
      _handlingScan = false;
    }
  }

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
          if (_shop == null) ...[
            ClipRRect(
              borderRadius: BorderRadius.circular(24),
              child: SizedBox(
                height: 300,
                child: Stack(fit: StackFit.expand, children: [
                  Container(color: const Color(0xFF0B140D)),
                  MobileScanner(controller: _camera, onDetect: _onDetect),
                  // Viewfinder.
                  Center(
                    child: Container(
                      width: 200,
                      height: 200,
                      decoration: BoxDecoration(
                        border: Border.all(color: WooluColors.leaf, width: 3),
                        borderRadius: BorderRadius.circular(20),
                      ),
                    ),
                  ),
                ]),
              ),
            ),
            const SizedBox(height: 10),
            const Text('Point your camera at a Woolu QR code',
                textAlign: TextAlign.center, style: TextStyle(color: WooluColors.muted)),
            const SizedBox(height: 4),
            const Text("Camera not working? Type the shop number below.",
                textAlign: TextAlign.center, style: TextStyle(color: WooluColors.muted, fontSize: 12)),
          ],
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
