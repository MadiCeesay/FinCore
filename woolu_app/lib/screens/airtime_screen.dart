import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../theme.dart';
import '../widgets/common.dart';
import 'payments_screen.dart';

/// Airtime goes through the bills API with the network's airtime biller.
class AirtimeScreen extends StatelessWidget {
  const AirtimeScreen({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: const Text('Airtime')),
        body: Loader<List<dynamic>>(
          load: () async => await context.read<ApiClient>().get('/bills/billers') as List<dynamic>,
          builder: (context, billers, _) {
            final networks = billers.where((b) => b['category'] == 'AIRTIME').toList();
            return ListView(padding: const EdgeInsets.all(20), children: [
              const Text('Choose the network', style: TextStyle(color: WooluColors.muted, fontWeight: FontWeight.w700)),
              const SizedBox(height: 8),
              for (final n in networks)
                Padding(
                  padding: const EdgeInsets.only(bottom: 10),
                  child: WCard(
                    padding: EdgeInsets.zero,
                    child: ListTile(
                      leading: const IconBubble(Icons.phone_iphone, size: 40),
                      title: Text('${n['name']}', style: const TextStyle(fontWeight: FontWeight.w800)),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => PayBillScreen(biller: n))),
                    ),
                  ),
                ),
            ]);
          },
        ),
      );
}
