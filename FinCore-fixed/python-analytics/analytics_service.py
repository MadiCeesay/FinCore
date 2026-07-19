"""
FinCore Python Analytics Module
================================
CPS 314 – Module B (Secondary Language Component)

Language: Python
Paradigm:  Functional / Scripting
Integration: REST API (communicates with Java Module A)

Demonstrates:
  - Lambda expressions
  - Higher-order functions (map, filter, reduce)
  - Functional composition (compose, pipe)
  - Immutable constructs (tuples, frozenset)
  - Recursion
  - Pattern matching (match/case – Python 3.10+)
  - Functional pipelines
"""

from flask import Flask, jsonify, request
from functools import reduce
from typing import Callable, TypeVar, List
import statistics

app = Flask(__name__)

T = TypeVar('T')

# ============================================================
# 1. FUNCTIONAL COMPOSITION UTILITIES
# ============================================================

def compose(*fns: Callable) -> Callable:
    """
    Right-to-left function composition.
    compose(f, g, h)(x) == f(g(h(x)))
    Demonstrates: Higher-order functions, functional composition
    """
    return reduce(lambda f, g: lambda x: f(g(x)), fns)

def pipe(*fns: Callable) -> Callable:
    """
    Left-to-right function pipeline.
    pipe(f, g, h)(x) == h(g(f(x)))
    Demonstrates: Functional pipelines
    """
    return reduce(lambda f, g: lambda x: g(f(x)), fns)

# ============================================================
# 2. PURE FUNCTIONAL ANALYTICS FUNCTIONS
# ============================================================

# Lambda: classify a single transaction amount
classify_amount = lambda amount: (
    "micro"  if amount < 100    else
    "small"  if amount < 1000   else
    "medium" if amount < 10000  else
    "large"
)

# Lambda: compute fee (1.5% of amount, min 0.50)
compute_fee = lambda amount: max(round(amount * 0.015, 2), 0.50)

# Lambda: flag suspicious transactions (> 50,000)
is_suspicious = lambda tx: tx.get("amount", 0) > 50_000

# Higher-order function: filter transactions by type
filter_by_type = lambda tx_type: lambda txs: list(
    filter(lambda tx: tx.get("type") == tx_type, txs)
)

# Higher-order function: sum amounts using reduce
total_amount = lambda txs: reduce(
    lambda acc, tx: acc + tx.get("amount", 0), txs, 0.0
)

# Recursive function: compute factorial (demonstrates recursion)
def factorial(n: int) -> int:
    """Purely recursive factorial – demonstrates recursion + immutable pattern."""
    return 1 if n <= 1 else n * factorial(n - 1)

# ============================================================
# 3. ANALYTICS PIPELINE
# ============================================================

def build_summary_pipeline():
    """
    Builds a functional analytics pipeline using compose/pipe.
    Demonstrates: Functional pipelines, higher-order functions
    """

    def extract_amounts(txs):
        return list(map(lambda tx: tx.get("amount", 0), txs))  # map

    def compute_stats(amounts):
        if not amounts:
            return {"mean": 0, "median": 0, "stdev": 0, "total": 0}
        return {
            "mean":   round(statistics.mean(amounts), 2),
            "median": round(statistics.median(amounts), 2),
            "stdev":  round(statistics.stdev(amounts) if len(amounts) > 1 else 0, 2),
            "total":  round(sum(amounts), 2),
        }

    # Pipeline: transactions → amounts → stats
    return pipe(extract_amounts, compute_stats)

analytics_pipeline = build_summary_pipeline()

# ============================================================
# 4. PATTERN MATCHING – risk categorization
# ============================================================

def assess_risk(transaction: dict) -> str:
    """
    Pattern matching on transaction type + amount.
    Demonstrates: match/case (Python 3.10+)
    """
    amount = transaction.get("amount", 0)
    tx_type = transaction.get("type", "UNKNOWN")

    match tx_type:
        case "TRANSFER" if amount > 50_000:
            return "HIGH"
        case "TRANSFER" if amount > 10_000:
            return "MEDIUM"
        case "WITHDRAWAL" if amount > 20_000:
            return "HIGH"
        case "DEPOSIT":
            return "LOW"
        case _:
            return "LOW"

# ============================================================
# 5. REST ENDPOINTS (consumed by Java Module A)
# ============================================================

@app.route("/analytics/summary", methods=["POST"])
def transaction_summary():
    """
    POST /analytics/summary
    Body: { "transactions": [ { "amount": 500, "type": "DEPOSIT" }, ... ] }
    Returns statistical summary using functional pipeline.
    """
    data = request.get_json()
    transactions = data.get("transactions", [])

    stats = analytics_pipeline(transactions)

    # Functional classification using map + lambda
    classified = list(map(
        lambda tx: {**tx, "category": classify_amount(tx.get("amount", 0))},
        transactions
    ))

    suspicious = list(filter(is_suspicious, transactions))  # filter with lambda

    return jsonify({
        "stats": stats,
        "count": len(transactions),
        "suspicious_count": len(suspicious),
        "classified_transactions": classified,
    })


@app.route("/analytics/fees", methods=["POST"])
def compute_fees():
    """
    POST /analytics/fees
    Computes transaction fees using lambda + map.
    """
    data = request.get_json()
    transactions = data.get("transactions", [])

    # map + lambda to compute fees for each transaction
    with_fees = list(map(
        lambda tx: {**tx, "fee": compute_fee(tx.get("amount", 0))},
        transactions
    ))

    total_fees = reduce(lambda acc, tx: acc + tx["fee"], with_fees, 0.0)

    return jsonify({
        "transactions_with_fees": with_fees,
        "total_fees": round(total_fees, 2),
    })


@app.route("/analytics/risk", methods=["POST"])
def assess_risk_batch():
    """
    POST /analytics/risk
    Risk assessment using pattern matching for each transaction.
    """
    data = request.get_json()
    transactions = data.get("transactions", [])

    # map with pattern-matching function
    assessed = list(map(
        lambda tx: {**tx, "risk": assess_risk(tx)},
        transactions
    ))

    # Group by risk level using filter
    high_risk   = [t for t in assessed if t["risk"] == "HIGH"]
    medium_risk = [t for t in assessed if t["risk"] == "MEDIUM"]
    low_risk    = [t for t in assessed if t["risk"] == "LOW"]

    return jsonify({
        "total": len(assessed),
        "high_risk":   len(high_risk),
        "medium_risk": len(medium_risk),
        "low_risk":    len(low_risk),
        "transactions": assessed,
    })


@app.route("/analytics/health", methods=["GET"])
def health():
    return jsonify({"status": "UP", "module": "FinCore Python Analytics"})


# ============================================================
# 6. FUNCTIONAL DEMONSTRATION (runs at startup)
# ============================================================

def demo_functional_concepts():
    """Prints demonstration of functional concepts to console."""
    print("\n=== FinCore Python Functional Module Demo ===")

    # Lambda
    amounts = [250, 5000, 75000, 50]
    print("Amounts:", amounts)
    print("Classified:", list(map(classify_amount, amounts)))
    print("Fees:", list(map(compute_fee, amounts)))

    # Filter
    txs = [{"amount": a, "type": "TRANSFER"} for a in amounts]
    suspicious = list(filter(is_suspicious, txs))
    print("Suspicious:", suspicious)

    # Reduce
    total = reduce(lambda acc, a: acc + a, amounts, 0)
    print("Total:", total)

    # Composition
    add_tax = lambda x: x * 1.15
    round2   = lambda x: round(x, 2)
    taxed_and_rounded = compose(round2, add_tax)
    print("Composed (tax+round) on 1000:", taxed_and_rounded(1000))

    # Recursion
    print("Factorial(10):", factorial(10))

    # Pattern matching
    test_tx = {"amount": 75000, "type": "TRANSFER"}
    print("Risk of", test_tx, "→", assess_risk(test_tx))
    print("==============================================\n")


if __name__ == "__main__":
    demo_functional_concepts()
    app.run(host="0.0.0.0", port=5000, debug=True)
