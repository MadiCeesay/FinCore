import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

/// Woolu brand: green #008A00 and white.
class WooluColors {
  static const green = Color(0xFF008A00);
  static const greenDark = Color(0xFF006B00);
  static const greenDeep = Color(0xFF005200);
  static const greenTint = Color(0xFFE3F5E3);
  static const leaf = Color(0xFFB6F09C);
  static const ink = Color(0xFF0F1A12);
  static const muted = Color(0xFF4D5B50);
  static const line = Color(0xFFDCE8DC);
  static const background = Color(0xFFF6F9F6);
  static const warning = Color(0xFF9A5B00);
  static const danger = Color(0xFFA12A2A);

  /// The glossy balance-card gradient.
  static const cardGradient = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [green, Color(0xFF006E00), greenDeep],
  );
}

ThemeData buildWooluTheme() {
  final base = ThemeData(
    useMaterial3: true,
    colorScheme: ColorScheme.fromSeed(seedColor: WooluColors.green, primary: WooluColors.green),
    scaffoldBackgroundColor: WooluColors.background,
  );
  final text = GoogleFonts.manropeTextTheme(base.textTheme).apply(
    bodyColor: WooluColors.ink,
    displayColor: WooluColors.ink,
  );
  return base.copyWith(
    textTheme: text,
    appBarTheme: AppBarTheme(
      backgroundColor: WooluColors.background,
      foregroundColor: WooluColors.ink,
      elevation: 0,
      centerTitle: false,
      titleTextStyle: GoogleFonts.manrope(fontSize: 22, fontWeight: FontWeight.w800, color: WooluColors.ink),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        backgroundColor: WooluColors.green,
        foregroundColor: Colors.white,
        minimumSize: const Size.fromHeight(56),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        textStyle: GoogleFonts.manrope(fontSize: 16, fontWeight: FontWeight.w800),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        foregroundColor: WooluColors.ink,
        minimumSize: const Size.fromHeight(52),
        side: const BorderSide(color: WooluColors.line, width: 1.5),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        textStyle: GoogleFonts.manrope(fontSize: 15, fontWeight: FontWeight.w800),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: Colors.white,
      contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 16),
      border: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: const BorderSide(color: WooluColors.line)),
      enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: const BorderSide(color: WooluColors.line)),
      focusedBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: const BorderSide(color: WooluColors.green, width: 2)),
    ),
    snackBarTheme: const SnackBarThemeData(behavior: SnackBarBehavior.floating),
  );
}
