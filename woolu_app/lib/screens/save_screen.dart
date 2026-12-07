import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

class SaveScreen extends StatefulWidget {
  const SaveScreen({super.key});
  @override
  State<SaveScreen> createState() => _SaveScreenState();
}

class _SaveScreenState extends State<SaveScreen> {
  Key _reloadKey = UniqueKey();

  Future<(Map<String, dynamic>, AccountsOverview)> _load() async {
    final api = context.read<ApiClient>();
    final goals = await api.get('/goals') as Map<String, dynamic>;
    final accounts = AccountsOverview.fromJson(await api.get('/accounts'));
    return (goals, accounts);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Save')),
        body: Loader<(Map<String, dynamic>, AccountsOverview)>(
          key: _reloadKey,
          load: _load,
          builder: (context, data, reload) {
            final (goals, accounts) = data;
            final list = goals['goals'] as List<dynamic>;
            return ListView(padding: const EdgeInsets.all(20), children: [
              GreenCard(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  const Text('Saved in goals', style: TextStyle(color: WooluColors.greenTint)),
                  Text(dalasi(goals['totalSaved']), style: const TextStyle(color: Colors.white, fontSize: 32, fontWeight: FontWeight.w800)),
                ]),
              ),
              const SizedBox(height: 16),
              if (list.isEmpty) const Text('No goals yet. Start one below.', style: TextStyle(color: WooluColors.muted)),
              for (final g in list)
                Padding(
                  padding: const EdgeInsets.only(bottom: 12),
                  child: WCard(
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Row(children: [
                        Expanded(child: Text('${g['name']}', style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w800))),
                        if (g['targetDate'] != null)
                          Text('by ${DateFormat('MMM yyyy').format(DateTime.parse(g['targetDate']))}',
                              style: const TextStyle(color: WooluColors.muted, fontSize: 13)),
                      ]),
                      const SizedBox(height: 10),
                      ClipRRect(
                        borderRadius: BorderRadius.circular(99),
                        child: LinearProgressIndicator(
                          value: (g['percent'] as num) / 100,
                          minHeight: 10,
                          color: WooluColors.green,
                          backgroundColor: const Color(0xFFE4EFE4),
                        ),
                      ),
                      const SizedBox(height: 8),
                      Row(children: [
                        Expanded(child: Text(dalasi(g['saved']), style: const TextStyle(fontWeight: FontWeight.w800))),
                        Text('of ${dalasi(g['target'])}', style: const TextStyle(color: WooluColors.muted)),
                      ]),
                      const SizedBox(height: 8),
                      Row(children: [
                        Expanded(child: OutlinedButton(onPressed: () => _move(g, accounts, false), child: const Text('Withdraw'))),
                        const SizedBox(width: 10),
                        Expanded(child: FilledButton(onPressed: () => _move(g, accounts, true), child: const Text('Add'))),
                      ]),
                    ]),
                  ),
                ),
              const SizedBox(height: 8),
              FilledButton.icon(onPressed: () => _create(accounts), icon: const Icon(Icons.add), label: const Text('New savings goal')),
            ]);
          },
        ),
      );

  Future<void> _move(dynamic goal, AccountsOverview accounts, bool intoGoal) async {
    final savings = accounts.savings.firstOrNull;
    if (savings == null) return;
    final amountCtrl = TextEditingController();
    final amountText = await showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(intoGoal ? 'Add to ${goal['name']}' : 'Withdraw from ${goal['name']}'),
        content: TextField(controller: amountCtrl, keyboardType: TextInputType.number, decoration: const InputDecoration(prefixText: 'D ')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context), child: const Text('Cancel')),
          TextButton(onPressed: () => Navigator.pop(context, amountCtrl.text), child: const Text('Next')),
        ],
      ),
    );
    final amount = amountText == null ? null : parseAmount(amountText);
    if (amount == null || !mounted) return;
    final pin = await askPin(context);
    if (pin == null || !mounted) return;
    try {
      await context.read<ApiClient>().post('/goals/${goal['id']}/${intoGoal ? 'deposits' : 'withdrawals'}',
          idempotencyKey: ApiClient.newIdempotencyKey(), data: {'accountId': savings.id, 'amount': amount, 'pin': pin});
      setState(() => _reloadKey = UniqueKey());
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  Future<void> _create(AccountsOverview accounts) async {
    final savings = accounts.savings.firstOrNull;
    if (savings == null) return;
    final name = TextEditingController();
    final target = TextEditingController();
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('New savings goal'),
        content: Column(mainAxisSize: MainAxisSize.min, children: [
          TextField(controller: name, decoration: const InputDecoration(labelText: 'What are you saving for?')),
          const SizedBox(height: 12),
          TextField(controller: target, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Target', prefixText: 'D ')),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancel')),
          TextButton(onPressed: () => Navigator.pop(context, true), child: const Text('Create')),
        ],
      ),
    );
    final amount = parseAmount(target.text);
    if (ok != true || amount == null || !mounted) return;
    try {
      await context.read<ApiClient>().post('/goals', data: {'fundingAccountId': savings.id, 'name': name.text, 'targetAmount': amount});
      setState(() => _reloadKey = UniqueKey());
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }
}
