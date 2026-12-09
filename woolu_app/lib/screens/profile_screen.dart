import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:qr_flutter/qr_flutter.dart';

import '../api/api_client.dart';
import '../state/session.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/main_nav.dart';

class ProfileScreen extends StatelessWidget {
  const ProfileScreen({super.key});

  @override
  Widget build(BuildContext context) => MainScaffold(
        current: '/profile',
        title: 'Profile',
        body: Loader<Map<String, dynamic>>(
          load: () async => await context.read<ApiClient>().get('/me') as Map<String, dynamic>,
          builder: (context, me, _) {
            final institutions = me['institutions'] as List<dynamic>;
            return ListView(padding: const EdgeInsets.fromLTRB(20, 0, 20, 24), children: [
              WCard(
                child: Row(children: [
                  CircleAvatar(
                    radius: 28,
                    backgroundColor: WooluColors.green,
                    child: Text('${me['fullName'] ?? '?'}'[0], style: const TextStyle(color: Colors.white, fontSize: 20, fontWeight: FontWeight.w800)),
                  ),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Text('${me['fullName'] ?? ''}', style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w800)),
                      Text('${me['phone']}', style: const TextStyle(color: WooluColors.muted)),
                    ]),
                  ),
                  if ((me['kycTier'] as num) >= 2)
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                      decoration: BoxDecoration(color: WooluColors.greenTint, borderRadius: BorderRadius.circular(99)),
                      child: const Text('ID verified', style: TextStyle(color: WooluColors.greenDark, fontWeight: FontWeight.w800, fontSize: 12)),
                    ),
                ]),
              ),
              const SizedBox(height: 16),
              WCard(
                child: Column(children: [
                  const Text('My Woolu code', style: TextStyle(fontWeight: FontWeight.w800)),
                  const SizedBox(height: 4),
                  const Text('Others scan this to pay you', style: TextStyle(color: WooluColors.muted, fontSize: 13)),
                  const SizedBox(height: 12),
                  QrImageView(data: 'woolu:pay:${me['phone']}', size: 180, eyeStyle: const QrEyeStyle(color: WooluColors.ink, eyeShape: QrEyeShape.square)),
                ]),
              ),
              const SizedBox(height: 16),
              const SectionTitle('Linked institutions'),
              for (final i in institutions)
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const IconBubble(Icons.account_balance_outlined, size: 40),
                  title: Text('${i['name']}', style: const TextStyle(fontWeight: FontWeight.w700)),
                ),
              const SizedBox(height: 8),
              WCard(
                padding: const EdgeInsets.symmetric(horizontal: 8),
                child: Column(children: const [
                  ListTile(leading: Icon(Icons.lock_outline), title: Text('PIN and security'), trailing: Icon(Icons.chevron_right)),
                  ListTile(leading: Icon(Icons.language), title: Text('Language'), trailing: Text('English')),
                  ListTile(leading: Icon(Icons.help_outline), title: Text('Help and support'), trailing: Icon(Icons.chevron_right)),
                ]),
              ),
              const SizedBox(height: 16),
              OutlinedButton(
                style: OutlinedButton.styleFrom(foregroundColor: WooluColors.danger),
                onPressed: () => context.read<Session>().logout(),
                child: const Text('Log out'),
              ),
            ]);
          },
        ),
      );
}
