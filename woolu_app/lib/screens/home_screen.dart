import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/main_nav.dart';

class _HomeData {
  _HomeData(this.name, this.overview, this.recent);
  final String name;
  final AccountsOverview overview;
  final List<Txn> recent;
}

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  bool _hidden = false;

  Future<_HomeData> _load() async {
    final api = context.read<ApiClient>();
    final results = await Future.wait([
      api.get('/me'),
      api.get('/accounts'),
      api.get('/transactions', query: {'size': 3}),
    ]);
    final me = results[0] as Map<String, dynamic>;
    final fullName = (me['fullName'] ?? '') as String;
    return _HomeData(
      fullName.split(' ').first,
      AccountsOverview.fromJson(results[1] as Map<String, dynamic>),
      ((results[2] as Map<String, dynamic>)['items'] as List).map((t) => Txn.fromJson(t)).toList(),
    );
  }

  static const _tiles = [
    (Icons.north_east, 'Send', '/send'),
    (Icons.receipt_long_outlined, 'Payments', '/payments'),
    (Icons.phone_iphone, 'Airtime', '/airtime'),
    (Icons.account_balance_outlined, 'Bank', '/bank'),
    (Icons.savings_outlined, 'Save', '/save'),
    (Icons.handshake_outlined, 'Loans', '/loans'),
    (Icons.groups_outlined, 'Osusu', '/osusu'),
    (Icons.currency_exchange, 'Exchange', '/exchange'),
  ];

  String _greeting() {
    final h = DateTime.now().hour;
    return h < 12 ? 'Good morning,' : (h < 17 ? 'Good afternoon,' : 'Good evening,');
  }

  @override
  Widget build(BuildContext context) => MainScaffold(
        current: '/home',
        body: Loader<_HomeData>(
          load: _load,
          builder: (context, data, reload) => RefreshIndicator(
            onRefresh: reload,
            child: ListView(padding: const EdgeInsets.fromLTRB(20, 16, 20, 24), children: [
              Row(children: [
                CircleAvatar(
                  radius: 22,
                  backgroundColor: WooluColors.green,
                  child: Text(data.name.isEmpty ? '?' : data.name[0],
                      style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w800)),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(_greeting(), style: const TextStyle(color: WooluColors.muted, fontSize: 13)),
                    Text(data.name, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
                  ]),
                ),
                IconButton.outlined(onPressed: () {}, icon: const Icon(Icons.notifications_none), tooltip: 'Notifications'),
              ]),
              const SizedBox(height: 18),
              GreenCard(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Row(children: [
                    const Expanded(child: Text('Total balance', style: TextStyle(color: WooluColors.greenTint, fontWeight: FontWeight.w600))),
                    IconButton(
                      tooltip: _hidden ? 'Show balance' : 'Hide balance',
                      onPressed: () => setState(() => _hidden = !_hidden),
                      icon: Icon(_hidden ? Icons.visibility_off_outlined : Icons.visibility_outlined, color: Colors.white),
                    ),
                  ]),
                  Text(_hidden ? 'D ••••••' : dalasi(data.overview.total),
                      style: const TextStyle(color: Colors.white, fontSize: 34, fontWeight: FontWeight.w800, letterSpacing: -1)),
                  const SizedBox(height: 6),
                  Row(children: [
                    Expanded(
                      child: Text('Across ${data.overview.accounts.length} accounts',
                          style: const TextStyle(color: WooluColors.greenTint)),
                    ),
                    FilledButton.icon(
                      style: FilledButton.styleFrom(
                        backgroundColor: Colors.white,
                        foregroundColor: WooluColors.greenDark,
                        minimumSize: const Size(0, 36),
                        padding: const EdgeInsets.symmetric(horizontal: 14),
                        textStyle: const TextStyle(fontWeight: FontWeight.w800, fontSize: 13),
                      ),
                      onPressed: () => context.push('/add-money'),
                      icon: const Icon(Icons.add, size: 16),
                      label: const Text('Add money'),
                    ),
                  ]),
                ]),
              ),
              const SizedBox(height: 20),
              GridView.count(
                crossAxisCount: 4,
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                mainAxisSpacing: 14,
                childAspectRatio: 0.82,
                children: [
                  for (final t in _tiles)
                    InkWell(
                      borderRadius: BorderRadius.circular(16),
                      onTap: () => context.push(t.$3),
                      child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
                        IconBubble(t.$1, size: 54),
                        const SizedBox(height: 8),
                        Text(t.$2, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 12.5)),
                      ]),
                    ),
                ],
              ),
              const SizedBox(height: 16),
              WCard(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
                child: Column(children: [
                  SectionTitle('Recent', trailing: TextButton(onPressed: () => context.go('/activity'), child: const Text('See all'))),
                  if (data.recent.isEmpty)
                    const Padding(padding: EdgeInsets.all(16), child: Text('No activity yet', style: TextStyle(color: WooluColors.muted))),
                  for (final t in data.recent)
                    TxnTile(
                      title: t.description,
                      subtitle: DateFormat('d MMM, HH:mm').format(t.createdAt.toLocal()),
                      amount: t.amount,
                      incoming: t.incoming,
                    ),
                ]),
              ),
            ]),
          ),
        ),
      );
}
