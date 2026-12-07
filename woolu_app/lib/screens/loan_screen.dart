import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/money_widgets.dart';

class LoanScreen extends StatefulWidget {
  const LoanScreen({super.key});
  @override
  State<LoanScreen> createState() => _LoanScreenState();
}

class _LoanScreenState extends State<LoanScreen> {
  Key _reloadKey = UniqueKey();

  Future<(Map<String, dynamic>?, AccountsOverview)> _load() async {
    final api = context.read<ApiClient>();
    final accounts = AccountsOverview.fromJson(await api.get('/accounts'));
    final loan = accounts.accounts.where((a) => a.isLoan).firstOrNull;
    if (loan == null) return (null, accounts);
    return (await api.get('/loans/${loan.id}') as Map<String, dynamic>, accounts);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Loans')),
        body: Loader<(Map<String, dynamic>?, AccountsOverview)>(
          key: _reloadKey,
          load: _load,
          builder: (context, data, _) {
            final (loan, accounts) = data;
            if (loan == null) {
              return const Center(
                child: Padding(
                  padding: EdgeInsets.all(24),
                  child: Text('You have no loans. Ask your credit union about a loan; once approved it shows here.',
                      textAlign: TextAlign.center, style: TextStyle(color: WooluColors.muted)),
                ),
              );
            }
            final principal = loan['principal'] as num;
            final outstanding = loan['outstanding'] as num;
            final schedule = loan['installments'] as List<dynamic>;
            return ListView(padding: const EdgeInsets.all(20), children: [
              Text('${loan['name']} · ${loan['institutionName']}', style: const TextStyle(color: WooluColors.muted, fontWeight: FontWeight.w700)),
              const SizedBox(height: 12),
              GreenCard(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  const Text('Left to repay', style: TextStyle(color: WooluColors.greenTint)),
                  Text(dalasi(outstanding), style: const TextStyle(color: Colors.white, fontSize: 32, fontWeight: FontWeight.w800)),
                  const SizedBox(height: 12),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(99),
                    child: LinearProgressIndicator(
                      value: principal == 0 ? 0 : (principal - outstanding) / principal,
                      minHeight: 10,
                      color: WooluColors.leaf,
                      backgroundColor: Colors.white24,
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text('${dalasi(principal - outstanding)} repaid of ${dalasi(principal)}', style: const TextStyle(color: WooluColors.greenTint)),
                ]),
              ),
              const SizedBox(height: 16),
              if (loan['nextDueDate'] != null)
                WCard(
                  child: Row(children: [
                    const IconBubble(Icons.event, size: 44, background: Color(0xFFFDEBD8), color: WooluColors.warning),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                        const Text('Next repayment', style: TextStyle(color: WooluColors.muted)),
                        Text(dalasi(loan['nextDueAmount']), style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
                      ]),
                    ),
                    Text(DateFormat('d MMM').format(DateTime.parse(loan['nextDueDate'])), style: const TextStyle(fontWeight: FontWeight.w800)),
                  ]),
                ),
              const SizedBox(height: 16),
              const SectionTitle('Schedule'),
              WCard(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                child: Column(children: [
                  for (final i in schedule.take(6))
                    ListTile(
                      dense: true,
                      contentPadding: EdgeInsets.zero,
                      leading: Icon(i['status'] == 'PAID' ? Icons.check_circle : Icons.radio_button_unchecked,
                          color: i['status'] == 'PAID' ? WooluColors.green : WooluColors.muted),
                      title: Text(DateFormat('d MMM yyyy').format(DateTime.parse(i['dueDate']))),
                      trailing: Text(dalasi(i['amountDue']), style: const TextStyle(fontWeight: FontWeight.w700)),
                    ),
                ]),
              ),
              const SizedBox(height: 20),
              if (loan['nextDueAmount'] != null)
                FilledButton(
                  onPressed: () => _repay(loan, accounts, loan['nextDueAmount'] as num),
                  child: Text('Repay ${dalasi(loan['nextDueAmount'])}'),
                ),
            ]);
          },
        ),
      );

  Future<void> _repay(Map<String, dynamic> loan, AccountsOverview accounts, num amount) async {
    final from = accounts.savings.firstOrNull;
    if (from == null) return;
    final pin = await askPin(context, title: 'Repay ${dalasi(amount)}?');
    if (pin == null || !mounted) return;
    try {
      final res = await context.read<ApiClient>().post('/loans/${loan['accountId']}/repayments',
          idempotencyKey: ApiClient.newIdempotencyKey(), data: {'fromAccountId': from.id, 'amount': amount.toString(), 'pin': pin});
      if (!mounted) return;
      await showReceipt(context, title: 'Repayment received', amount: res['amount'], lines: {
        'Left to repay': dalasi(res['outstanding']),
        'Savings balance': dalasi(res['fromNewBalance']),
        'Reference': '${res['reference']}',
      });
      setState(() => _reloadKey = UniqueKey());
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }
}
