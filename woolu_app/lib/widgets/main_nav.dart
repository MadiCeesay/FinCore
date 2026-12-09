import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../theme.dart';

/// Bottom bar for the main tabs with the round Scan button in the middle.
class MainScaffold extends StatelessWidget {
  const MainScaffold({super.key, required this.current, required this.body, this.title});
  final String current;
  final Widget body;
  final String? title;

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: title == null ? null : AppBar(title: Text(title!), automaticallyImplyLeading: false),
        body: SafeArea(child: body),
        floatingActionButtonLocation: FloatingActionButtonLocation.centerDocked,
        floatingActionButton: FloatingActionButton(
          heroTag: 'scan',
          backgroundColor: WooluColors.green,
          foregroundColor: Colors.white,
          shape: const CircleBorder(),
          tooltip: 'Scan to pay',
          onPressed: () => context.push('/scan'),
          child: const Icon(Icons.qr_code_scanner, size: 28),
        ),
        bottomNavigationBar: BottomAppBar(
          color: Colors.white,
          shape: const CircularNotchedRectangle(),
          height: 68,
          child: Row(children: [
            _item(context, '/home', Icons.home_outlined, 'Home'),
            _item(context, '/activity', Icons.receipt_long_outlined, 'Activity'),
            const Expanded(child: SizedBox()),
            _item(context, '/insights', Icons.bar_chart_rounded, 'Insights'),
            _item(context, '/profile', Icons.person_outline, 'Profile'),
          ]),
        ),
      );

  Widget _item(BuildContext context, String path, IconData icon, String label) {
    final active = current == path;
    final color = active ? WooluColors.green : WooluColors.muted;
    return Expanded(
      child: InkWell(
        onTap: active ? null : () => context.go(path),
        child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
          Icon(icon, color: color),
          Text(label, style: TextStyle(fontSize: 11.5, fontWeight: FontWeight.w700, color: color)),
        ]),
      ),
    );
  }
}
