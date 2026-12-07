# Woolu (formerly FinCore)

> **Now:** this repository is becoming **Woolu**, a core banking platform and member app for Gambian
> credit unions and savings groups. The new backend lives in `java-backend/` — see
> [`java-backend/README.md`](java-backend/README.md) for how to run it, the API, and what is still to do.
> Quick start: `docker compose up --build`, then open http://localhost:8080/swagger-ui.html.
>
> The original CPS 314 coursework description is kept below for reference.

---

# FinCore Micro-Banking Platform
### CPS 314 – Organization of Programming Languages
#### Three-Week Practical Assignment

---

## System Overview

FinCore is a **multi-paradigm, enterprise-ready micro-banking platform** built with:

| Module | Language | Paradigm | Role |
|--------|----------|----------|------|
| Module A | **Java 17 + Spring Boot 3** | Object-Oriented | Core banking engine |
| Module B | **Python 3.12 + Flask** | Functional/Scripting | Analytics & risk engine |

Integration: **REST API** (Java calls Python's `/analytics/*` endpoints)

---

## Week 1 Deliverables

### Language Justification

**Java (Module A)**
- Strongly typed, compiled to JVM bytecode
- Mature OOP paradigm: classes, interfaces, generics, inheritance
- Spring Boot = enterprise-grade DI, REST, JPA
- Concurrency: `ExecutorService`, `BlockingQueue`, `AtomicInteger`

**Python (Module B)**
- Dynamically typed, interpreted
- Native functional constructs: `lambda`, `map`, `filter`, `reduce`
- Pattern matching via `match/case` (3.10+)
- Rapid prototyping; ideal for analytics/ML pipelines

### BNF/EBNF Grammar – FinCore Transaction Rule Language

```ebnf
<program>        ::= { <rule> }
<rule>           ::= "RULE" <identifier> "WHEN" <condition> "THEN" <action> ";"
<condition>      ::= <expr> { ("AND" | "OR") <expr> }
<expr>           ::= <field> <comparator> <value>
<field>          ::= "amount" | "type" | "account" | "risk"
<comparator>     ::= ">" | "<" | ">=" | "<=" | "==" | "!="
<value>          ::= <number> | <string>
<action>         ::= "FLAG" | "BLOCK" | "APPROVE" | "NOTIFY" <string>
<identifier>     ::= letter { letter | digit | "_" }
<number>         ::= digit { digit } [ "." digit { digit } ]
<string>         ::= '"' { character } '"'
<digit>          ::= "0" | "1" | … | "9"
<letter>         ::= "a" | … | "z" | "A" | … | "Z"
```

**Sample statement:**
```
RULE suspicious_transfer WHEN amount > 50000 AND type == "TRANSFER" THEN FLAG;
```

**Parse tree for sample:**
```
<rule>
├── RULE suspicious_transfer
├── WHEN
│   └── <condition>
│       ├── <expr>: amount > 50000
│       ├── AND
│       └── <expr>: type == "TRANSFER"
└── THEN
    └── <action>: FLAG
```

**Ambiguity:** `AND`/`OR` precedence is unspecified. Resolution: `AND` binds tighter than `OR` (standard Boolean algebra). Add parentheses to the grammar to allow explicit grouping.

---

## Project Structure

```
FinCore/
├── docker-compose.yml
├── java-backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/fincore/
│       ├── FinCoreApplication.java
│       ├── model/
│       │   ├── BaseEntity.java          ← ADT 1: Generic base
│       │   ├── Customer.java            ← ADT 3: Customer
│       │   ├── Account.java             ← ADT 2: Account (enums, controlled mutation)
│       │   └── Transaction.java         ← ADT 4: Transaction
│       ├── repository/
│       │   ├── BaseRepository.java      ← Generic<T, ID> repository
│       │   ├── CustomerRepository.java
│       │   ├── AccountRepository.java
│       │   └── TransactionRepository.java
│       ├── service/
│       │   ├── CustomerService.java     ← Caching, exception propagation
│       │   ├── AccountService.java      ← Lambda, Predicate, Consumer, streams
│       │   └── TransactionService.java  ← Atomic @Transactional transfer
│       ├── concurrency/
│       │   └── TransactionProcessor.java ← Producer-consumer, thread pool,
│       │                                    semaphore (BlockingQueue), AtomicInteger
│       ├── controller/
│       │   ├── CustomerController.java
│       │   ├── AccountController.java
│       │   ├── TransactionController.java
│       │   └── MetricsController.java
│       └── exception/
│           ├── FincoreException.java         ← Root exception
│           ├── InsufficientFundsException.java
│           ├── AccountNotActiveException.java
│           ├── ResourceNotFoundException.java
│           └── GlobalExceptionHandler.java   ← @RestControllerAdvice
└── python-analytics/
    ├── Dockerfile
    ├── requirements.txt
    ├── analytics_service.py  ← Flask + functional pipeline
    └── test_analytics.py     ← Unit tests
```

---

## Setup & Running

### Option 1 – Docker (Recommended, runs everything)
```bash
docker-compose up --build
```
- Java API: http://localhost:8080
- Python API: http://localhost:5000

### Option 2 – Local

**PostgreSQL (must be running):**
```sql
CREATE DATABASE fincoredb;
CREATE USER fincore WITH PASSWORD 'fincore123';
GRANT ALL PRIVILEGES ON DATABASE fincoredb TO fincore;
```

**Java backend:**
```bash
cd java-backend
./mvnw spring-boot:run
```

**Python analytics:**
```bash
cd python-analytics
pip install -r requirements.txt
python analytics_service.py
```

---

## API Reference

### Customers
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/customers` | List all customers |
| GET | `/api/customers/{id}` | Get customer by ID |
| POST | `/api/customers` | Create customer |
| PUT | `/api/customers/{id}` | Update customer |
| DELETE | `/api/customers/{id}` | Delete customer |

### Accounts
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/accounts/customer/{id}` | Customer's accounts |
| GET | `/api/accounts/customer/{id}/active` | Active accounts only |
| POST | `/api/accounts/open?customerId=1&type=SAVINGS` | Open new account |
| POST | `/api/accounts/{number}/deposit` | Deposit funds |
| POST | `/api/accounts/{number}/withdraw` | Withdraw funds |

### Transactions
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/transactions/transfer` | Transfer between accounts |
| GET | `/api/transactions/history/{accountId}` | Transaction history |

### Analytics (Python)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/analytics/summary` | Statistical summary |
| POST | `/analytics/fees` | Fee computation |
| POST | `/analytics/risk` | Risk assessment |
| GET | `/analytics/health` | Health check |

---

## Sample API Calls (curl)

```bash
# Create customer
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Babou","lastName":"Ceesay","email":"babou@fincore.gm","country":"Gambia"}'

# Open savings account (customerId=1)
curl -X POST "http://localhost:8080/api/accounts/open?customerId=1&type=SAVINGS"

# Deposit
curl -X POST http://localhost:8080/api/accounts/FIN123456/deposit \
  -H "Content-Type: application/json" \
  -d '{"amount": 5000}'

# Transfer
curl -X POST http://localhost:8080/api/transactions/transfer \
  -H "Content-Type: application/json" \
  -d '{"from":"FIN111","to":"FIN222","amount":"1000"}'

# Analytics risk check
curl -X POST http://localhost:5000/analytics/risk \
  -H "Content-Type: application/json" \
  -d '{"transactions":[{"amount":75000,"type":"TRANSFER"},{"amount":200,"type":"DEPOSIT"}]}'
```

---

## OPL Concepts Demonstrated

| Concept | Where |
|---------|-------|
| Generics / Templates | `BaseRepository<T,ID>`, `BaseEntity<ID>` |
| ADTs | `Account`, `Customer`, `Transaction`, `BaseEntity` |
| Encapsulation | Private balance, controlled `credit()`/`debit()` |
| Inheritance | `Customer extends BaseEntity`, `Account extends BaseEntity` |
| Lambda expressions | `AccountService.filterAccounts()`, Python `lambda` |
| Functional interfaces | `Predicate<Account>`, `Consumer<Account>` |
| Higher-order functions | `filterAccounts(Predicate)`, Python `map/filter/reduce` |
| Functional composition | Python `compose()` and `pipe()` |
| Recursion | Python `factorial()` |
| Pattern matching | Python `match/case` in `assess_risk()` |
| Concurrency: thread pool | `Executors.newFixedThreadPool(5)` |
| Concurrency: producer-consumer | `BlockingQueue<TransactionTask>` |
| Concurrency: monitor | `synchronized` in `processTask()` |
| Concurrency: atomic ops | `AtomicInteger`, `AtomicLong` |
| Exception hierarchy | `FincoreException` → `InsufficientFundsException` etc. |
| Exception propagation | Service → Controller → `GlobalExceptionHandler` |
| Caching layer | `@Cacheable`, `@CacheEvict` on service methods |
| Design patterns | Builder, Strategy (Predicate), Observer-ready structure |
| BNF/EBNF Grammar | Transaction rule language in README |
| Multi-language integration | Java calls Python via REST API |

---

## Running Tests

**Java:**
```bash
cd java-backend
./mvnw test
```

**Python:**
```bash
cd python-analytics
python -m pytest test_analytics.py -v
```
