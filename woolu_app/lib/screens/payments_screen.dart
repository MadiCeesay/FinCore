import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

/// Bills and fees. Billers come from the API; categories without a biller yet show as "coming soon".
class PaymentsScreen extends StatelessWidget {
  const PaymentsScreen({super.key});

  static const _categories = [
    (Icons.bolt, 'Electricity', 'ELECTRICITY'),
    (Icons.water_drop_outlined, 'Water', 'WATER'),
    (Icons.account_balance, 'Government', 'GOVERNMENT'),
    (Icons.school_outlined, 'School fees', 'SCHOOL'),
    (Icons.volunteer_activism_outlined, 'NGOs', 'NGO'),
    (Icons.tv, 'TV', 'TV'),
  ];

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Payments')),
        body: Loader<List<dynamic>>(
          load: () async => await context.read<ApiClient>().get('/bills/billers') as List<dynamic>,
          builder: (context, billers, _) => ListView(padding: const EdgeInsets.all(20), children: [
            GridView.count(
              crossAxisCount: 3,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              mainAxisSpacing: 10,
              crossAxisSpacing: 10,
              children: [
                for (final c in _categories)
                  Material(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(18),
                    child: InkWell(
                      borderRadius: BorderRadius.circular(18),
                      onTap: () {
                        final matches = billers.where((b) => b['category'] == c.$3).toList();
                        if (matches.isEmpty) {
                          ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text('${c.$2} payments are coming soon')));
                        } else {
                          Navigator.of(context).push(MaterialPageRoute(builder: (_) => PayBillScreen(biller: matches.first)));
                        }
                      },
                      child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
                        IconBubble(c.$1, size: 44),
                        const SizedBox(height: 8),
                        Text(c.$2, style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 13)),
                      ]),
                    ),
                  ),
              ],
            ),
            const SizedBox(height: 16),
            const Text('Your token or receipt also comes by SMS.', style: TextStyle(color: WooluColors.muted)),
          ]),
        ),
      );
}

class PayBillScreen extends StatefulWidget {
  const PayBillScreen({super.key, required this.biller, this.presetReference});
  final dynamic biller;
  final String? presetReference;
  @override
  State<PayBillScreen> createState() => _PayBillScreenState();
}

class _PayBillScreenState extends State<PayBillScreen> {
  late final _ref = TextEditingController(text: widget.presetReference);
  final _amount = TextEditingController();
  Account? _from;
  bool _busy = false;
  String _key = ApiClient.newIdempotencyKey();

  Future<void> _pay() async {
    final amount = parseAmount(_amount.text);
    if (_from == null || amount == null || _ref.text.trim().isEmpty) {
      showError(context, ApiException('INCOMPLETE', 'Fill in all the fields'));
      return;
    }
    final pin = await askPin(context, title: 'Pay D $amount?');
    if (pin == null || !mounted) return;
    setState(() => _busy = true);
    try {
      final res = await context.read<ApiClient>().post('/bills/payments', idempotencyKey: _key, data: {
        'fromAccountId': _from!.id,
        'biller': widget.biller['code'],
        'customerReference': _ref.text.trim(),
        'amount': amount,
        'pin': pin,
      });
      if (!mounted) return;
      _key = ApiClient.newIdempotencyKey();
      await showReceipt(context, title: 'Paid', amount: res['amount'], lines: {
        'To': '${res['billerName']}',
        widget.biller['referenceLabel']: '${res['customerReference']}',
        if (res['token'] != null) 'Token': '${res['token']}',
        'New balance': dalasi(res['newBalance']),
        'Reference': '${res['reference']}',
        if (res['sandbox'] == true) 'Note': 'Test payment: no real biller was paid',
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
        appBar: AppBar(title: Text('${widget.biller['name']}')),
        body: Loader<AccountsOverview>(
          load: () async => AccountsOverview.fromJson(await context.read<ApiClient>().get('/accounts')),
          builder: (context, data, _) {
            _from ??= data.savings.firstOrNull;
            return ListView(padding: const EdgeInsets.all(20), children: [
              TextField(controller: _ref, decoration: InputDecoration(labelText: '${widget.biller['referenceLabel']}')),
              const SizedBox(height: 16),
              AccountPicker(accounts: data.savings, value: _from, onChanged: (a) => setState(() => _from = a)),
              const SizedBox(height: 16),
              AmountField(controller: _amount, quick: const [250, 500, 1000]),
              const SizedBox(height: 24),
              FilledButton(onPressed: _busy ? null : _pay, child: Text(_busy ? 'Paying…' : 'Pay with PIN')),
            ]);
          },
        ),
      );
}
