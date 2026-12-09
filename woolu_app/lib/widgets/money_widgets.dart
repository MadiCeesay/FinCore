import 'package:flutter/material.dart';

import '../api/models.dart';
import '../theme.dart';
import 'common.dart';

/// Pick which account money comes from (or goes into).
class AccountPicker extends StatelessWidget {
  const AccountPicker({super.key, required this.accounts, required this.value, required this.onChanged, this.label = 'From'});
  final List<Account> accounts;
  final Account? value;
  final ValueChanged<Account?> onChanged;
  final String label;

  @override
  Widget build(BuildContext context) => DropdownButtonFormField<String>(
        value: value?.id,
        isExpanded: true,
        decoration: InputDecoration(labelText: label),
        items: [
          for (final a in accounts)
            DropdownMenuItem(value: a.id, child: Text('${a.label} · ${dalasi(a.balance)}', overflow: TextOverflow.ellipsis)),
        ],
        onChanged: (id) => onChanged(accounts.where((a) => a.id == id).firstOrNull),
      );
}

/// Big amount field with optional quick-pick chips.
class AmountField extends StatelessWidget {
  const AmountField({super.key, required this.controller, this.quick = const []});
  final TextEditingController controller;
  final List<int> quick;

  @override
  Widget build(BuildContext context) => WCard(
        child: Column(children: [
          const Text('Amount', style: TextStyle(color: WooluColors.muted, fontWeight: FontWeight.w700, fontSize: 13)),
          TextField(
            controller: controller,
            keyboardType: const TextInputType.numberWithOptions(decimal: true),
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 40, fontWeight: FontWeight.w800, letterSpacing: -1),
            decoration: const InputDecoration(
              prefixText: 'D ',
              hintText: '0.00',
              border: InputBorder.none,
              enabledBorder: InputBorder.none,
              focusedBorder: InputBorder.none,
              filled: false,
            ),
          ),
          if (quick.isNotEmpty)
            Wrap(spacing: 8, children: [
              for (final q in quick)
                ActionChip(label: Text(dalasi(q).replaceAll('.00', '')), onPressed: () => controller.text = '$q'),
            ]),
        ]),
      );
}

/// Shows a receipt after a successful payment.
Future<void> showReceipt(BuildContext context, {required String title, required num amount, required Map<String, String> lines}) {
  return showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (context) => Padding(
      padding: const EdgeInsets.fromLTRB(24, 0, 24, 24),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        const CircleAvatar(radius: 32, backgroundColor: WooluColors.green, child: Icon(Icons.check, color: Colors.white, size: 34)),
        const SizedBox(height: 12),
        Text(title, style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
        Text(dalasi(amount), style: const TextStyle(fontSize: 34, fontWeight: FontWeight.w800)),
        const SizedBox(height: 12),
        for (final e in lines.entries)
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 6),
            child: Row(children: [
              Expanded(child: Text(e.key, style: const TextStyle(color: WooluColors.muted))),
              Flexible(child: Text(e.value, textAlign: TextAlign.right, style: const TextStyle(fontWeight: FontWeight.w700))),
            ]),
          ),
        const SizedBox(height: 8),
        const Text('An SMS receipt is on its way.', style: TextStyle(color: WooluColors.muted, fontSize: 13)),
        const SizedBox(height: 16),
        FilledButton(onPressed: () => Navigator.pop(context), child: const Text('Done')),
      ]),
    ),
  );
}
