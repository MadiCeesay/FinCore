import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../theme.dart';
import '../widgets/common.dart';

class BankScreen extends StatelessWidget {
  const BankScreen({super.key});

  Future<(List<dynamic>, List<dynamic>)> _load(BuildContext context) async {
    final api = context.read<ApiClient>();
    final partners = await api.get('/banks/partners') as List<dynamic>;
    final links = await api.get('/banks/links') as List<dynamic>;
    return (partners, links);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Bank')),
        body: Loader<(List<dynamic>, List<dynamic>)>(
          load: () => _load(context),
          builder: (context, data, _) {
            final (partners, links) = data;
            return ListView(padding: const EdgeInsets.all(20), children: [
              GreenCard(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  const Text('Move money between your bank and Woolu', style: TextStyle(color: Colors.white, fontSize: 17, fontWeight: FontWeight.w800)),
                  const SizedBox(height: 6),
                  Text(links.isEmpty ? 'No bank linked yet' : '${links.length} bank account(s) linked',
                      style: const TextStyle(color: WooluColors.greenTint)),
                ]),
              ),
              const SizedBox(height: 16),
              if (links.isNotEmpty) ...[
                const SectionTitle('Your banks'),
                for (final l in links)
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: const IconBubble(Icons.account_balance, size: 40),
                    title: Text('${l['bankName']} ${l['accountMask']}', style: const TextStyle(fontWeight: FontWeight.w700)),
                    subtitle: Text(l['status'] == 'ACTIVE' ? 'Ready' : 'Waiting for the bank to connect'),
                  ),
                const SizedBox(height: 12),
              ],
              const SectionTitle('Link a bank'),
              const SizedBox(height: 8),
              if (partners.isEmpty)
                Container(
                  padding: const EdgeInsets.all(14),
                  decoration: BoxDecoration(color: WooluColors.greenTint, borderRadius: BorderRadius.circular(14)),
                  child: const Text('Bank links open bank by bank as partnerships are signed. We will let you know when yours is ready.',
                      style: TextStyle(color: WooluColors.greenDeep, height: 1.5)),
                ),
              for (final p in partners)
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const IconBubble(Icons.account_balance_outlined, size: 40),
                  title: Text('${p['name']}', style: const TextStyle(fontWeight: FontWeight.w700)),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () => _link(context, p['code']),
                ),
            ]);
          },
        ),
      );

  Future<void> _link(BuildContext context, String code) async {
    final last4 = TextEditingController();
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Last 4 digits of your account'),
        content: TextField(controller: last4, maxLength: 4, keyboardType: TextInputType.number),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancel')),
          TextButton(onPressed: () => Navigator.pop(context, true), child: const Text('Link')),
        ],
      ),
    );
    if (ok != true || !context.mounted) return;
    try {
      await context.read<ApiClient>().post('/banks/links', data: {'bankCode': code, 'last4': last4.text});
      if (context.mounted) ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Request sent to your bank')));
    } catch (e) {
      if (context.mounted) showError(context, e);
    }
  }
}
