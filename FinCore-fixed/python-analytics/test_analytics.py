"""
FinCore Python Analytics – Unit Tests
Week 3: Unit tests for Module B
"""

import unittest
from functools import reduce
from analytics_service import (
    classify_amount, compute_fee, is_suspicious,
    filter_by_type, total_amount, factorial,
    assess_risk, analytics_pipeline, compose, pipe
)


class TestLambdaFunctions(unittest.TestCase):

    def test_classify_amount_micro(self):
        self.assertEqual(classify_amount(50), "micro")

    def test_classify_amount_small(self):
        self.assertEqual(classify_amount(500), "small")

    def test_classify_amount_medium(self):
        self.assertEqual(classify_amount(5000), "medium")

    def test_classify_amount_large(self):
        self.assertEqual(classify_amount(100000), "large")

    def test_compute_fee_percentage(self):
        self.assertAlmostEqual(compute_fee(1000), 15.0)

    def test_compute_fee_minimum(self):
        # 1% of 10 = 0.10, but minimum is 0.50
        self.assertAlmostEqual(compute_fee(10), 0.50)

    def test_is_suspicious_true(self):
        self.assertTrue(is_suspicious({"amount": 60000}))

    def test_is_suspicious_false(self):
        self.assertFalse(is_suspicious({"amount": 100}))


class TestHigherOrderFunctions(unittest.TestCase):

    def setUp(self):
        self.transactions = [
            {"amount": 500, "type": "DEPOSIT"},
            {"amount": 1000, "type": "TRANSFER"},
            {"amount": 200, "type": "DEPOSIT"},
            {"amount": 75000, "type": "WITHDRAWAL"},
        ]

    def test_filter_by_type_deposits(self):
        deposits = filter_by_type("DEPOSIT")(self.transactions)
        self.assertEqual(len(deposits), 2)

    def test_total_amount(self):
        total = total_amount(self.transactions)
        self.assertAlmostEqual(total, 76700.0)

    def test_analytics_pipeline(self):
        stats = analytics_pipeline(self.transactions)
        self.assertIn("mean", stats)
        self.assertIn("total", stats)
        self.assertAlmostEqual(stats["total"], 76700.0)


class TestRecursion(unittest.TestCase):

    def test_factorial_base(self):
        self.assertEqual(factorial(1), 1)

    def test_factorial_5(self):
        self.assertEqual(factorial(5), 120)

    def test_factorial_10(self):
        self.assertEqual(factorial(10), 3628800)


class TestPatternMatching(unittest.TestCase):

    def test_high_risk_large_transfer(self):
        tx = {"amount": 75000, "type": "TRANSFER"}
        self.assertEqual(assess_risk(tx), "HIGH")

    def test_medium_risk_transfer(self):
        tx = {"amount": 15000, "type": "TRANSFER"}
        self.assertEqual(assess_risk(tx), "MEDIUM")

    def test_low_risk_deposit(self):
        tx = {"amount": 500, "type": "DEPOSIT"}
        self.assertEqual(assess_risk(tx), "LOW")

    def test_high_risk_large_withdrawal(self):
        tx = {"amount": 25000, "type": "WITHDRAWAL"}
        self.assertEqual(assess_risk(tx), "HIGH")


class TestFunctionalComposition(unittest.TestCase):

    def test_compose(self):
        double = lambda x: x * 2
        add_one = lambda x: x + 1
        double_then_add = compose(add_one, double)
        self.assertEqual(double_then_add(5), 11)  # (5*2)+1

    def test_pipe(self):
        double = lambda x: x * 2
        add_one = lambda x: x + 1
        add_then_double = pipe(add_one, double)
        self.assertEqual(add_then_double(5), 12)  # (5+1)*2


if __name__ == "__main__":
    unittest.main(verbosity=2)
