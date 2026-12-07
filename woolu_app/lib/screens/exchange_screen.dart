import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../theme.dart';
import '../widgets/common.dart';

/// Indicative rates only. Exchanging opens once Woolu partners with a licensed forex bureau.
class ExchangeScreen extends StatefulWidget {
  const ExchangeScreen({super.key});
  @override
  State<ExchangeScreen> createState() => _ExchangeScreenState();
}

class _ExchangeScreenState extends State<ExchangeScreen> {
  final _amount = TextEditingController(text: '100');
  String _currency = 'USD';

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Exchange')),
        body: Loader<Map<String, dynamic>>(
          load: () async => await context.read<ApiClient>().get('/fx/rates') as Map<String, dynamic>,
          builder: (context, data, _) {
            final rates = data['rates'] as List<dynamic>;
            final rate = rates.where((r) => r['currency'] == _currency).firstOrNull?['gmdPerUnit'] as num?;
            final amount = double.tryParse(_amount.text) ?? 0;
            return ListView(padding: const EdgeInsets.all(20), children: [
              Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(color: const Color(0xFFFDEBD8), borderRadius: BorderRadius.circular(14)),
                child: const Text('Coming soon. Rates are for information; exchanging opens with a licensed forex partner.',
                    style: TextStyle(color: WooluColors.warning, fontWeight: FontWeight.w700)),
              ),
              const SizedBox(height: 16),
              WCard(
                child: Column(children: [
                  Row(children: [
                    Expanded(
                      child: TextField(
                        controller: _amount,
                        keyboardType: TextInputType.number,
                        onChanged: (_) => setState(() {}),
                        style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w800),
                        decoration: const InputDecoration(labelText: 'You have'),
                      ),
                    ),
                    const SizedBox(width: 12),
                    DropdownButton<String>(
                      value: _currency,
                      items: [for (final r in rates) DropdownMenuItem(value: '${r['currency']}', child: Text('${r['currency']}'))],
                      onChanged: (v) => setState(() => _currency = v ?? 'USD'),
                    ),
                  ]),
                  const Divider(height: 32),
                  Row(children: [
                    const Expanded(child: Text("You'd get about", style: TextStyle(color: WooluColors.muted))),
                    Text(rate == null ? 'D —' : dalasi(amount * rate), style: const TextStyle(fontSize: 24, fontWeight: FontWeight.w800)),
                  ]),
                ]),
              ),
              const SizedBox(height: 16),
              const SectionTitle("Today's rates"),
              WCard(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                child: Column(children: [
                  for (final r in rates)
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: Text('${r['currency']}', style: const TextStyle(fontWeight: FontWeight.w800)),
                      trailing: Text(r['gmdPerUnit'] == null ? 'D —' : dalasi(r['gmdPerUnit'])),
                    ),
                ]),
              ),
              const SizedBox(height: 20),
              FilledButton(
                onPressed: () => ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text("We'll let you know when exchange opens"))),
                child: const Text('Notify me when it opens'),
              ),
            ]);
          },
        ),
      );
}
