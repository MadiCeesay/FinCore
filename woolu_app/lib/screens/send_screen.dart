import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

class SendScreen extends StatefulWidget {
  const SendScreen({super.key, this.initialPhone});

  /// Filled in when the person scanned someone's Woolu QR code.
  final String? initialPhone;
  @override
  State<SendScreen> createState() => _SendScreenState();
}

class _SendScreenState extends State<SendScreen> {
  final _phone = TextEditingController();
  final _amount = TextEditingController();
  final _note = TextEditingController();
  Account? _from;
  String? _recipient;
  bool _busy = false;
  String _key = ApiClient.newIdempotencyKey();

  @override
  void initState() {
    super.initState();
    final phone = widget.initialPhone;
    if (phone != null && phone.isNotEmpty) {
      _phone.text = phone;
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted) _lookup();
      });
    }
  }

  Future<void> _lookup() async {
    if (_phone.text.trim().length < 7) return;
    try {
      final res = await context.read<ApiClient>().get('/recipients/lookup', query: {'phone': _phone.text});
      setState(() => _recipient = '${res['fullName']} · ${res['institutionName']}');
    } catch (e) {
      setState(() => _recipient = null);
      if (mounted) showError(context, e);
    }
  }

  Future<void> _send() async {
    final amount = parseAmount(_amount.text);
    if (_from == null || amount == null || _phone.text.isEmpty) {
      showError(context, ApiException('INCOMPLETE', 'Choose an account, a recipient and an amount'));
      return;
    }
    final pin = await askPin(context, title: 'Send D $amount?');
    if (pin == null || !mounted) return;
    setState(() => _busy = true);
    try {
      final res = await context.read<ApiClient>().post('/transfers', idempotencyKey: _key, data: {
        'fromAccountId': _from!.id,
        'toPhone': _phone.text,
        'amount': amount,
        'note': _note.text.isEmpty ? null : _note.text,
        'pin': pin,
      });
      if (!mounted) return;
      _key = ApiClient.newIdempotencyKey();
      await showReceipt(context, title: 'Money sent', amount: res['amount'], lines: {
        'To': '${res['recipientName']}',
        'From': '${res['fromAccountName']}',
        'Fee': dalasi(res['fee']),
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
        appBar: AppBar(title: const Text('Send money')),
        body: Loader<AccountsOverview>(
          load: () async => AccountsOverview.fromJson(await context.read<ApiClient>().get('/accounts')),
          builder: (context, data, _) {
            _from ??= data.savings.firstOrNull;
            return ListView(padding: const EdgeInsets.all(20), children: [
              TextField(
                controller: _phone,
                keyboardType: TextInputType.phone,
                decoration: InputDecoration(
                  labelText: 'Phone number',
                  prefixText: '+220 ',
                  suffixIcon: IconButton(icon: const Icon(Icons.search), onPressed: _lookup, tooltip: 'Check name'),
                ),
                onEditingComplete: _lookup,
              ),
              if (_recipient != null)
                Container(
                  margin: const EdgeInsets.only(top: 10),
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(color: WooluColors.greenTint, borderRadius: BorderRadius.circular(14)),
                  child: Row(children: [
                    const Icon(Icons.verified, color: WooluColors.greenDark),
                    const SizedBox(width: 10),
                    Expanded(child: Text(_recipient!, style: const TextStyle(fontWeight: FontWeight.w800))),
                  ]),
                ),
              const SizedBox(height: 16),
              AccountPicker(accounts: data.savings, value: _from, onChanged: (a) => setState(() => _from = a)),
              const SizedBox(height: 16),
              AmountField(controller: _amount, quick: const [500, 1000, 2500]),
              const SizedBox(height: 16),
              TextField(controller: _note, decoration: const InputDecoration(labelText: 'Note (optional)')),
              const SizedBox(height: 8),
              const Text('Free between Woolu members', style: TextStyle(color: WooluColors.greenDark, fontWeight: FontWeight.w700)),
              const SizedBox(height: 24),
              FilledButton(onPressed: _busy ? null : _send, child: Text(_busy ? 'Sending…' : 'Confirm with PIN')),
            ]);
          },
        ),
      );
}
