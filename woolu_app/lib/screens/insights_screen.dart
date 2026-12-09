import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/main_nav.dart';

class InsightsScreen extends StatefulWidget {
  const InsightsScreen({super.key});
  @override
  State<InsightsScreen> createState() => _InsightsScreenState();
}

class _InsightsScreenState extends State<InsightsScreen> {
  DateTime _month = DateTime(DateTime.now().year, DateTime.now().month);

  @override
  Widget build(BuildContext context) {
    final key = DateFormat('yyyy-MM').format(_month);
    return MainScaffold(
      current: '/insights',
      title: 'Insights',
      body: Loader<Map<String, dynamic>>(
        key: ValueKey(key),
        load: () async => await context.read<ApiClient>().get('/insights', query: {'month': key}) as Map<String, dynamic>,
        builder: (context, data, _) {
          final spending = data['spending'] as List<dynamic>;
          final maxAmount = spending.isEmpty ? 1 : (spending.first['amount'] as num);
          final moneyIn = data['moneyIn'] as num;
          final moneyOut = data['moneyOut'] as num;
          return ListView(padding: const EdgeInsets.fromLTRB(20, 0, 20, 24), children: [
            Row(children: [
              IconButton(onPressed: () => setState(() => _month = DateTime(_month.year, _month.month - 1)), icon: const Icon(Icons.chevron_left)),
              Expanded(child: Text(DateFormat('MMMM yyyy').format(_month), textAlign: TextAlign.center, style: const TextStyle(fontWeight: FontWeight.w800))),
              IconButton(onPressed: () => setState(() => _month = DateTime(_month.year, _month.month + 1)), icon: const Icon(Icons.chevron_right)),
            ]),
            Row(children: [
              Expanded(child: _tile('Money in', moneyIn, WooluColors.greenDark)),
              const SizedBox(width: 10),
              Expanded(child: _tile('Money out', moneyOut, WooluColors.ink)),
            ]),
            const SizedBox(height: 16),
            WCard(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                const SectionTitle('Where it went'),
                const SizedBox(height: 8),
                if (spending.isEmpty) const Text('No spending this month', style: TextStyle(color: WooluColors.muted)),
                for (final s in spending) ...[
                  Row(children: [
                    Expanded(child: Text('${s['label']}', style: const TextStyle(fontWeight: FontWeight.w700))),
                    Text(dalasi(s['amount']), style: const TextStyle(fontWeight: FontWeight.w800)),
                  ]),
                  const SizedBox(height: 6),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(99),
                    child: LinearProgressIndicator(
                      value: maxAmount == 0 ? 0 : (s['amount'] as num) / maxAmount,
                      minHeight: 10,
                      color: WooluColors.green,
                      backgroundColor: const Color(0xFFE4EFE4),
                    ),
                  ),
                  const SizedBox(height: 14),
                ],
              ]),
            ),
            const SizedBox(height: 16),
            if (moneyIn > 0 || moneyOut > 0)
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(color: WooluColors.greenTint, borderRadius: BorderRadius.circular(14)),
                child: Text(
                  moneyIn >= moneyOut
                      ? 'You kept ${dalasi(moneyIn - moneyOut)} more than you spent this month.'
                      : 'You spent ${dalasi(moneyOut - moneyIn)} more than came in this month.',
                  style: const TextStyle(color: WooluColors.greenDeep, fontWeight: FontWeight.w700),
                ),
              ),
          ]);
        },
      ),
    );
  }

  Widget _tile(String label, num value, Color color) => WCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text(label, style: const TextStyle(color: WooluColors.muted)),
          const SizedBox(height: 4),
          Text(dalasi(value), style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800, color: color)),
        ]),
      );
}
