import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../theme.dart';
import '../widgets/common.dart';

class OsusuScreen extends StatelessWidget {
  const OsusuScreen({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Osusu')),
        body: Loader<List<dynamic>>(
          load: () async => await context.read<ApiClient>().get('/osusu') as List<dynamic>,
          builder: (context, groups, _) {
            if (groups.isEmpty) {
              return const Center(
                child: Padding(
                  padding: EdgeInsets.all(24),
                  child: Text("You're not in an osusu group yet. Ask your group's treasurer to add your number.",
                      textAlign: TextAlign.center, style: TextStyle(color: WooluColors.muted)),
                ),
              );
            }
            return ListView(padding: const EdgeInsets.all(20), children: [for (final g in groups) _GroupCard(group: g)]);
          },
        ),
      );
}

class _GroupCard extends StatelessWidget {
  const _GroupCard({required this.group});
  final dynamic group;

  @override
  Widget build(BuildContext context) {
    final order = group['payoutOrder'] as List<dynamic>;
    return Padding(
      padding: const EdgeInsets.only(bottom: 20),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        GreenCard(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Row(children: [
              Expanded(child: Text('${group['name']}', style: const TextStyle(color: Colors.white, fontSize: 17, fontWeight: FontWeight.w800))),
              Text('${group['memberCount']} members', style: const TextStyle(color: WooluColors.greenTint)),
            ]),
            const SizedBox(height: 12),
            Row(children: [
              _stat('Each round', group['contributionAmount'] == null ? '—' : dalasi(group['contributionAmount'])),
              const SizedBox(width: 24),
              _stat('Pot', group['potThisRound'] == null ? '—' : dalasi(group['potThisRound'])),
            ]),
            const SizedBox(height: 12),
            Text('${group['paidThisRound']} of ${group['memberCount']} paid this round', style: const TextStyle(color: WooluColors.greenTint)),
          ]),
        ),
        const SizedBox(height: 12),
        WCard(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const SectionTitle('Payout order'),
            for (final p in order)
              ListTile(
                dense: true,
                contentPadding: EdgeInsets.zero,
                leading: Text('${p['seq']}', style: const TextStyle(fontWeight: FontWeight.w800)),
                title: Text('${p['name']}', style: TextStyle(fontWeight: FontWeight.w700, color: p['you'] == true ? WooluColors.greenDark : WooluColors.ink)),
                subtitle: Text(DateFormat('EEE d MMM').format(DateTime.parse(p['date']))),
                trailing: _badge(p['status'], p['you'] == true),
              ),
            const Text('Everyone sees every payment, so there are no arguments.', style: TextStyle(color: WooluColors.muted, fontSize: 12)),
          ]),
        ),
        const SizedBox(height: 12),
        FilledButton(
          onPressed: () => context.push('/add-money'),
          child: Text(group['contributionAmount'] == null ? 'Pay contribution' : 'Pay ${dalasi(group['contributionAmount'])}'),
        ),
      ]),
    );
  }

  Widget _stat(String label, String value) => Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text(label, style: const TextStyle(color: WooluColors.greenTint, fontSize: 12)),
        Text(value, style: const TextStyle(color: Colors.white, fontSize: 20, fontWeight: FontWeight.w800)),
      ]);

  Widget _badge(String status, bool you) {
    final (text, bg) = switch (status) {
      'PAID_OUT' => ('Paid out', const Color(0xFFF1F3F1)),
      'NEXT' => (you ? 'Your turn next' : 'Next', const Color(0xFFFDEBD8)),
      _ => (you ? 'Your turn' : 'Upcoming', you ? WooluColors.greenTint : const Color(0xFFF1F3F1)),
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(color: bg, borderRadius: BorderRadius.circular(99)),
      child: Text(text, style: const TextStyle(fontSize: 11.5, fontWeight: FontWeight.w800)),
    );
  }
}
