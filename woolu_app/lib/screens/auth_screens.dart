import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../api/api_client.dart';
import '../state/session.dart';
import '../theme.dart';
import '../widgets/common.dart';
import '../widgets/woolu_logo.dart';

class WelcomeScreen extends StatelessWidget {
  const WelcomeScreen({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
        body: Container(
          width: double.infinity,
          decoration: const BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [WooluColors.green, Color(0xFF006E00), Color(0xFF004D00)],
            ),
          ),
          child: SafeArea(
            child: Padding(
              padding: const EdgeInsets.fromLTRB(28, 24, 28, 28),
              child: Column(children: [
                const Spacer(),
                const WooluLogo(size: 104, onGreen: true),
                const SizedBox(height: 22),
                const Text('woolu', style: TextStyle(color: Colors.white, fontSize: 52, fontWeight: FontWeight.w800, letterSpacing: -2)),
                const SizedBox(height: 12),
                const Text('Money you can trust.', style: TextStyle(color: Colors.white, fontSize: 22, fontWeight: FontWeight.w700)),
                const SizedBox(height: 10),
                const Text('Your credit union, osusu and loans together in one app.',
                    textAlign: TextAlign.center, style: TextStyle(color: WooluColors.greenTint, fontSize: 16, height: 1.5)),
                const Spacer(),
                FilledButton(
                  style: FilledButton.styleFrom(backgroundColor: Colors.white, foregroundColor: WooluColors.greenDark),
                  onPressed: () => context.go('/login'),
                  child: const Text('Get started'),
                ),
                const SizedBox(height: 12),
                TextButton(
                  onPressed: () => context.go('/login'),
                  child: const Text('I already have an account',
                      style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 15)),
                ),
              ]),
            ),
          ),
        ),
      );
}

class PhoneScreen extends StatefulWidget {
  const PhoneScreen({super.key});
  @override
  State<PhoneScreen> createState() => _PhoneScreenState();
}

class _PhoneScreenState extends State<PhoneScreen> {
  final _phone = TextEditingController();
  final _code = TextEditingController();
  bool _codeSent = false;
  bool _busy = false;
  String? _devHint;

  Future<void> _sendCode() async {
    setState(() => _busy = true);
    try {
      final res = await context.read<ApiClient>().post('/auth/otp/request', data: {'phone': _phone.text});
      setState(() {
        _codeSent = true;
        _devHint = res['devMode'] == true ? 'Test mode: the code is 123456' : null;
      });
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _verify() async {
    setState(() => _busy = true);
    try {
      final res = await context.read<ApiClient>().post('/auth/otp/verify', data: {'phone': _phone.text, 'code': _code.text});
      if (!mounted) return;
      context.read<Session>().startSetup(token: res['setupToken'], hasPin: res['hasPin'] == true, phone: _phone.text);
      context.go('/pin');
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(leading: BackButton(onPressed: () => context.go('/welcome'))),
        body: SafeArea(
          child: ListView(padding: const EdgeInsets.all(20), children: [
            const Text('Enter your phone number', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w800)),
            const SizedBox(height: 8),
            const Text("Use the number your credit union or group has on file. We'll text you a code.",
                style: TextStyle(color: WooluColors.muted, fontSize: 15, height: 1.5)),
            const SizedBox(height: 24),
            TextField(
              controller: _phone,
              keyboardType: TextInputType.phone,
              enabled: !_codeSent,
              decoration: const InputDecoration(labelText: 'Phone number', prefixText: '+220 '),
            ),
            if (_codeSent) ...[
              const SizedBox(height: 16),
              TextField(
                controller: _code,
                keyboardType: TextInputType.number,
                maxLength: 6,
                autofocus: true,
                style: const TextStyle(fontSize: 24, letterSpacing: 10, fontWeight: FontWeight.w800),
                decoration: const InputDecoration(labelText: '6-digit code', counterText: ''),
              ),
              if (_devHint != null) Text(_devHint!, style: const TextStyle(color: WooluColors.warning, fontWeight: FontWeight.w700)),
              TextButton(onPressed: _busy ? null : _sendCode, child: const Text('Send the code again')),
            ],
            const SizedBox(height: 24),
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(color: WooluColors.greenTint, borderRadius: BorderRadius.circular(14)),
              child: const Row(children: [
                Icon(Icons.lock_outline, color: WooluColors.greenDeep, size: 20),
                SizedBox(width: 10),
                Expanded(child: Text('Woolu will never ask for your PIN or code by phone or SMS.', style: TextStyle(color: WooluColors.greenDeep))),
              ]),
            ),
            const SizedBox(height: 24),
            FilledButton(
              onPressed: _busy ? null : (_codeSent ? _verify : _sendCode),
              child: Text(_busy ? 'Please wait…' : (_codeSent ? 'Continue' : 'Send code')),
            ),
          ]),
        ),
      );
}

/// Creates a PIN for new members, or asks for it on a new device.
class PinScreen extends StatefulWidget {
  const PinScreen({super.key});
  @override
  State<PinScreen> createState() => _PinScreenState();
}

class _PinScreenState extends State<PinScreen> {
  final _pin = TextEditingController();
  final _name = TextEditingController();
  bool _busy = false;

  Future<void> _submit() async {
    final session = context.read<Session>();
    final api = context.read<ApiClient>();
    setState(() => _busy = true);
    try {
      final res = session.setupHasPin
          ? await api.post('/auth/pin/login', data: {'pin': _pin.text}, token: session.setupToken)
          : await api.post('/auth/pin', data: {'pin': _pin.text, 'fullName': _name.text}, token: session.setupToken);
      await session.saveTokens(res['accessToken'], res['refreshToken']);
      if (mounted) context.go('/home');
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final hasPin = context.watch<Session>().setupHasPin;
    return Scaffold(
      appBar: AppBar(leading: BackButton(onPressed: () => context.go('/login'))),
      body: SafeArea(
        child: ListView(padding: const EdgeInsets.all(20), children: [
          Text(hasPin ? 'Enter your PIN' : 'Create your PIN',
              textAlign: TextAlign.center, style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w800)),
          const SizedBox(height: 8),
          Text(hasPin ? 'Welcome back.' : "You'll use these 4 digits to confirm every payment.",
              textAlign: TextAlign.center, style: const TextStyle(color: WooluColors.muted, fontSize: 15)),
          const SizedBox(height: 28),
          if (!hasPin) ...[
            TextField(controller: _name, decoration: const InputDecoration(labelText: 'Your full name')),
            const SizedBox(height: 16),
          ],
          TextField(
            controller: _pin,
            obscureText: true,
            maxLength: 4,
            keyboardType: TextInputType.number,
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 32, letterSpacing: 20, fontWeight: FontWeight.w800),
            decoration: const InputDecoration(hintText: '••••', counterText: ''),
          ),
          if (!hasPin)
            const Padding(
              padding: EdgeInsets.only(top: 8),
              child: Text('Avoid easy PINs like 1234 or your birth year.',
                  textAlign: TextAlign.center, style: TextStyle(color: WooluColors.muted, fontSize: 13)),
            ),
          const SizedBox(height: 28),
          FilledButton(onPressed: _busy ? null : _submit, child: Text(_busy ? 'Please wait…' : (hasPin ? 'Log in' : 'Set PIN'))),
        ]),
      ),
    );
  }
}
