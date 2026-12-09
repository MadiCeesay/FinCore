import 'package:go_router/go_router.dart';

import 'screens/activity_screen.dart';
import 'screens/add_money_screen.dart';
import 'screens/airtime_screen.dart';
import 'screens/auth_screens.dart';
import 'screens/bank_screen.dart';
import 'screens/exchange_screen.dart';
import 'screens/home_screen.dart';
import 'screens/insights_screen.dart';
import 'screens/loan_screen.dart';
import 'screens/osusu_screen.dart';
import 'screens/payments_screen.dart';
import 'screens/profile_screen.dart';
import 'screens/save_screen.dart';
import 'screens/scan_screen.dart';
import 'screens/send_screen.dart';
import 'state/session.dart';

const _public = {'/welcome', '/login', '/pin'};

GoRouter buildRouter(Session session) => GoRouter(
      initialLocation: '/home',
      refreshListenable: session,
      redirect: (context, state) {
        final path = state.matchedLocation;
        if (!session.loggedIn && !_public.contains(path)) return '/welcome';
        if (path == '/pin' && session.setupToken == null && !session.loggedIn) return '/login';
        if (session.loggedIn && _public.contains(path)) return '/home';
        return null;
      },
      routes: [
        GoRoute(path: '/welcome', builder: (_, __) => const WelcomeScreen()),
        GoRoute(path: '/login', builder: (_, __) => const PhoneScreen()),
        GoRoute(path: '/pin', builder: (_, __) => const PinScreen()),
        GoRoute(path: '/home', builder: (_, __) => const HomeScreen()),
        GoRoute(path: '/activity', builder: (_, __) => const ActivityScreen()),
        GoRoute(path: '/insights', builder: (_, __) => const InsightsScreen()),
        GoRoute(path: '/profile', builder: (_, __) => const ProfileScreen()),
        GoRoute(path: '/send', builder: (_, state) => SendScreen(initialPhone: state.uri.queryParameters['to'])),
        GoRoute(path: '/add-money', builder: (_, __) => const AddMoneyScreen()),
        GoRoute(path: '/payments', builder: (_, __) => const PaymentsScreen()),
        GoRoute(path: '/airtime', builder: (_, __) => const AirtimeScreen()),
        GoRoute(path: '/bank', builder: (_, __) => const BankScreen()),
        GoRoute(path: '/save', builder: (_, __) => const SaveScreen()),
        GoRoute(path: '/loans', builder: (_, __) => const LoanScreen()),
        GoRoute(path: '/osusu', builder: (_, __) => const OsusuScreen()),
        GoRoute(path: '/exchange', builder: (_, __) => const ExchangeScreen()),
        GoRoute(path: '/scan', builder: (_, __) => const ScanScreen()),
      ],
    );
