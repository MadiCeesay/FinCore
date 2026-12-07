import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'api/api_client.dart';
import 'router.dart';
import 'state/session.dart';
import 'theme.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final session = Session();
  await session.load();
  runApp(WooluApp(session: session));
}

class WooluApp extends StatefulWidget {
  const WooluApp({super.key, required this.session});
  final Session session;
  @override
  State<WooluApp> createState() => _WooluAppState();
}

class _WooluAppState extends State<WooluApp> {
  late final ApiClient api = ApiClient(widget.session);
  late final router = buildRouter(widget.session);

  @override
  Widget build(BuildContext context) => MultiProvider(
        providers: [
          ChangeNotifierProvider<Session>.value(value: widget.session),
          Provider<ApiClient>.value(value: api),
        ],
        child: MaterialApp.router(
          title: 'Woolu',
          debugShowCheckedModeBanner: false,
          theme: buildWooluTheme(),
          routerConfig: router,
          builder: (context, child) => PhoneFrame(child: child!),
        ),
      );
}

/// On wide screens (desktop browsers) keep the app at phone width, centred,
/// so layouts designed for phones don't stretch across the whole window.
class PhoneFrame extends StatelessWidget {
  const PhoneFrame({super.key, required this.child});
  final Widget child;

  static const double maxWidth = 440;

  @override
  Widget build(BuildContext context) {
    final media = MediaQuery.of(context);
    if (media.size.width <= maxWidth) return child;
    return ColoredBox(
      color: const Color(0xFFE8EFE8),
      child: Center(
        child: ClipRect(
          child: SizedBox(
            width: maxWidth,
            child: MediaQuery(
              data: media.copyWith(size: Size(maxWidth, media.size.height)),
              child: child,
            ),
          ),
        ),
      ),
    );
  }
}
