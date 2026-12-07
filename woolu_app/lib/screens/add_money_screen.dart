import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

class AddMoneyScreen extends StatefulWidget {
  const AddMoneyScreen({super.key});
  @override
  State<AddMoneyScreen> createState() => _AddMoneyScreenState();
}

class _AddMoneyScreenState extends State<AddMoneyScreen> {
  static const _providers = [('WAVE', 'Wave'), ('QMONEY', 'QMoney'), ('AFRIMONEY', 'Afrimoney')];
  String _provider = 'WAVE';
  final _phone = TextEditingController();
  final _amount = TextEditingController();
  Account? _into;
  bool _busy = false;
  String _key = ApiClient.newIdempotencyKey();

  Future<void> _submit() async {
    final amount = parseAmount(_amount.text);
    if (_into == null || amount == null || _phone.text.isEmpty) {
      showError(context, ApiException('INCOMPLETE', 'Choose an account, your wallet number and an amount'));
      return;
    }
    setState(() => _busy = true);
    try {
      final res = await context.read<ApiClient>().post('/deposits/mobile-money', idempotencyKey: _key, data: {
        'accountId': _into!.id,
        'provider': _provider,
        'phone': _phone.text,
        'amount': amount,
      });
      if (!mounted) return;
      _key = ApiClient.newIdempotencyKey();
      await showReceipt(context, title: '${res['message']}', amount: res['amount'], lines: {
        'Into': _into!.label,
        'From': '${_providers.firstWhere((p) => p.$1 == _provider).$2} ${_phone.text}',
        'Status': '${res['status']}',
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
        appBar: AppBar(title: const Text('Add money')),
        body: Loader<AccountsOverview>(
          load: () async => AccountsOverview.fromJson(await context.read<ApiClient>().get('/accounts')),
          builder: (context, data, _) {
            final targets = data.accounts.where((a) => a.isSavings || a.isOsusu).toList();
            _into ??= targets.firstOrNull;
            return ListView(padding: const EdgeInsets.all(20), children: [
              const Text('Pay with', style: TextStyle(color: WooluColors.muted, fontWeight: FontWeight.w700)),
              const SizedBox(height: 8),
              for (final p in _providers)
                Padding(
                  padding: const EdgeInsets.only(bottom: 8),
                  child: Material(
                    color: Colors.white,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(16),
                      side: BorderSide(color: _provider == p.$1 ? WooluColors.green : WooluColors.line, width: _provider == p.$1 ? 2 : 1),
                    ),
                    child: ListTile(
                      leading: CircleAvatar(backgroundColor: WooluColors.greenTint, child: Text(p.$2[0], style: const TextStyle(color: WooluColors.greenDark, fontWeight: FontWeight.w800))),
                      title: Text(p.$2, style: const TextStyle(fontWeight: FontWeight.w800)),
                      trailing: _provider == p.$1 ? const Icon(Icons.check_circle, color: WooluColors.green) : null,
                      onTap: () => setState(() => _provider = p.$1),
                    ),
                  ),
                ),
              const SizedBox(height: 8),
              TextField(controller: _phone, keyboardType: TextInputType.phone, decoration: const InputDecoration(labelText: 'Wallet number', prefixText: '+220 ')),
              const SizedBox(height: 16),
              AccountPicker(accounts: targets, value: _into, label: 'Into', onChanged: (a) => setState(() => _into = a)),
              if (_into?.nextDueAmount != null)
                Padding(
                  padding: const EdgeInsets.only(top: 8),
                  child: Text('Contribution due: ${dalasi(_into!.nextDueAmount!)}', style: const TextStyle(color: WooluColors.warning, fontWeight: FontWeight.w700)),
                ),
              const SizedBox(height: 16),
              AmountField(controller: _amount, quick: const [500, 1000, 2000]),
              const SizedBox(height: 24),
              FilledButton(onPressed: _busy ? null : _submit, child: Text(_busy ? 'Please wait…' : 'Continue')),
            ]);
          },
        ),
      );
}
