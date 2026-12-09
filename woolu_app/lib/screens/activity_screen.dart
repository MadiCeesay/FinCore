import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/main_nav.dart';

class ActivityScreen extends StatefulWidget {
  const ActivityScreen({super.key});
  @override
  State<ActivityScreen> createState() => _ActivityScreenState();
}

class _ActivityScreenState extends State<ActivityScreen> {
  String? _direction;

  @override
  Widget build(BuildContext context) => MainScaffold(
        current: '/activity',
        title: 'Activity',
        body: Column(children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 20),
            child: Row(children: [
              for (final f in const [(null, 'All'), ('IN', 'Money in'), ('OUT', 'Money out')])
                Padding(
                  padding: const EdgeInsets.only(right: 8),
                  child: ChoiceChip(
                    label: Text(f.$2),
                    selected: _direction == f.$1,
                    selectedColor: WooluColors.greenTint,
                    onSelected: (_) => setState(() => _direction = f.$1),
                  ),
                ),
            ]),
          ),
          Expanded(
            child: Loader<List<Txn>>(
              key: ValueKey(_direction),
              load: () async {
                final res = await context.read<ApiClient>().get('/transactions', query: {
                  'size': 50,
                  if (_direction != null) 'direction': _direction,
                }) as Map<String, dynamic>;
                return (res['items'] as List).map((t) => Txn.fromJson(t)).toList();
              },
              builder: (context, items, reload) => RefreshIndicator(
                onRefresh: reload,
                child: items.isEmpty
                    ? ListView(children: const [Padding(padding: EdgeInsets.all(32), child: Center(child: Text('Nothing here yet')))])
                    : ListView(padding: const EdgeInsets.fromLTRB(20, 8, 20, 24), children: [
                        WCard(
                          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                          child: Column(children: [
                            for (final t in items)
                              TxnTile(
                                title: t.description,
                                subtitle: '${DateFormat('d MMM, HH:mm').format(t.createdAt.toLocal())} · ${t.reference}',
                                amount: t.amount,
                                incoming: t.incoming,
                              ),
                          ]),
                        ),
                      ]),
              ),
            ),
          ),
        ]),
      );
}
