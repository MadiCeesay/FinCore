num _n(dynamic v) => v is num ? v : num.tryParse('${v ?? 0}') ?? 0;
num? _nOrNull(dynamic v) => v == null ? null : _n(v);
DateTime? _date(dynamic v) => v == null ? null : DateTime.tryParse('$v');

class Account {
  Account.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        accountNumber = j['accountNumber'],
        type = j['type'],
        name = j['name'],
        balance = _n(j['balance']),
        institutionName = j['institution']?['name'] ?? '',
        nextDueDate = _date(j['nextDueDate']),
        nextDueAmount = _nOrNull(j['nextDueAmount']);

  final String id;
  final String accountNumber;
  final String type;
  final String name;
  final num balance;
  final String institutionName;
  final DateTime? nextDueDate;
  final num? nextDueAmount;

  bool get isSavings => type == 'SAVINGS';
  bool get isLoan => type == 'LOAN';
  bool get isOsusu => type == 'OSUSU';
  String get label => '$institutionName · $name';
}

class AccountsOverview {
  AccountsOverview.fromJson(Map<String, dynamic> j)
      : total = _n(j['totalBalance']),
        owed = _n(j['totalOwed']),
        accounts = (j['accounts'] as List).map((a) => Account.fromJson(a)).toList();

  final num total;
  final num owed;
  final List<Account> accounts;

  List<Account> get savings => accounts.where((a) => a.isSavings).toList();
}

class Txn {
  Txn.fromJson(Map<String, dynamic> j)
      : direction = j['direction'],
        type = j['type'],
        amount = _n(j['amount']),
        description = j['description'] ?? '',
        counterparty = j['counterparty'],
        reference = j['reference'] ?? '',
        createdAt = _date(j['createdAt']) ?? DateTime.now();

  final String direction;
  final String type;
  final num amount;
  final String description;
  final String? counterparty;
  final String reference;
  final DateTime createdAt;

  bool get incoming => direction == 'IN';
}
