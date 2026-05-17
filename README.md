# Smart Package Locker Management System

A Java implementation of the Everest Engineering **Smart Package Locker
Management System** coding challenge. The system lets delivery agents store
packages in the smallest suitable locker, generates a pickup code, and lets
customers retrieve their package using the locker id + pickup code, with
tiered storage charges applied for longer stays and safe concurrent
allocation across many delivery agents.

All four levels described in the challenge brief are implemented:

| Level | Feature | Where |
|-------|---------|-------|
| 1 | Locker creation, listing, smallest-fit package storage | `LockerService.createLocker`, `LockerService.store`, `SmallestFitLockerAllocationStrategy` |
| 2 | Package retrieval via locker id + pickup code, error handling | `LockerService.retrieve`, `InvalidPickupException`, `LockerNotFoundException` |
| 3 | Tiered storage charges (X / 2X / 3X per day) | `TieredStorageChargeCalculator`, `Clock` injection |
| 4 | Thread-safe concurrent storage | `InMemoryLockerRepository` (single `ReentrantLock` over allocate-and-occupy) |

## Quick start

Prerequisites: **JDK 11+**. Maven is *not* required &mdash; the project ships
with the Maven Wrapper so the first `./mvnw` invocation will download Maven
3.9.9 for you.

### Run the test suite

```bash
./mvnw test                # Unix / macOS
mvnw.cmd test              # Windows
```

You should see `Tests run: 63, Failures: 0, Errors: 0, Skipped: 0`.

### Run the interactive CLI

```bash
./mvnw -q package
java -jar target/smart-package-locker.jar
```

Sample session:

```
locker> add-locker SMALL
Added SMALL-1
locker> add-locker MEDIUM
Added MEDIUM-1
locker> add-locker LARGE
Added LARGE-1
locker> list
  SMALL-1      size=SMALL  AVAILABLE
  MEDIUM-1     size=MEDIUM AVAILABLE
  LARGE-1      size=LARGE  AVAILABLE
locker> store SMALL alice@example.com
Stored. Locker=SMALL-1 pickupCode=H7K2M9PQ
locker> pickup SMALL-1 H7K2M9PQ
Retrieved package <uuid> from locker SMALL-1
Stored for PT0S - storage charge: 0
```

## Architecture

```
com.everest.locker
├── domain          Pure domain types (Locker, Package, Size, PickupCode,
│                   StorageReceipt, RetrievalReceipt). No framework, no I/O.
├── repository      LockerRepository abstraction + InMemoryLockerRepository
│                   implementation. Owns the locking concern for atomic
│                   allocate-and-occupy and release operations.
├── service         Application services (LockerService) plus the pluggable
│                   strategies: LockerAllocationStrategy, PickupCodeGenerator,
│                   StorageChargeCalculator.
├── exception       Domain exception hierarchy under LockerException.
└── cli             Thin interactive front-end (LockerCli) - exists so a
                    reviewer can drive the system manually.
```

### Design notes (mapping to the assessment criteria)

* **SOLID.** The service depends only on small interfaces
  (`LockerRepository`, `LockerAllocationStrategy`, `PickupCodeGenerator`,
  `StorageChargeCalculator`, `Clock`). Each has exactly one reason to change
  and can be swapped without touching the rest of the system. Allocation
  policy is a Strategy; pricing is a Strategy; persistence is hidden behind
  the repository interface.

* **TDD.** Tests are organised one class per behaviour family
  (`LockerServiceLevel1Test`, `...Level2Test`, etc.) so each level of the
  brief is independently exercised. Pure unit tests for `Size`, `Locker`,
  `TieredStorageChargeCalculator` and `SmallestFitLockerAllocationStrategy`
  pin down the algorithmic pieces in isolation. A dedicated
  `LockerServiceLevel4ConcurrencyTest` fans 200 concurrent `store()` calls
  into a pool of 50 lockers and asserts every successful allocation gets a
  distinct locker and pickup code, with the remaining 150 requests failing
  with `NoSuitableLockerException`.

* **Determinism in tests.** `Clock`, `PickupCodeGenerator` and
  `LockerAllocationStrategy` are all injected, so tests use fixed clocks and
  scripted pickup-code generators (`TestFixtures.codesInOrder`) and never
  depend on wall-clock time or randomness.

* **Concurrency.** A single `ReentrantLock` inside
  `InMemoryLockerRepository` guards the *whole* "search for a suitable
  locker + mark it occupied" critical section. Per-locker locks were
  rejected because allocation has to compare many lockers atomically; a
  fine-grained scheme would just reintroduce the very race the lock exists
  to prevent. The lock is short-lived (O(N) over the locker list) and is
  more than adequate for a single station with O(100) lockers.

* **Error handling.** All domain failures inherit from `LockerException` so
  upstream callers can either catch one supertype or pattern-match on
  concrete types. Pickup failures (`InvalidPickupException`) intentionally
  do not distinguish "wrong code" from "empty locker" to avoid leaking
  information that would help an attacker brute-force pickup codes.

* **Storage charges.** Calculated by `TieredStorageChargeCalculator` using
  `BigDecimal` to avoid float rounding. A "day" is a 24-hour window from
  the store time, and any started day counts in full
  (`days = ceil(durationMs / 86_400_000)`).

## Assumptions

These are the small interpretation calls I had to make from the brief:

1. **Locker sizes are `SMALL < MEDIUM < LARGE`.** A larger locker can hold a
   smaller package; a smaller locker cannot hold a larger package.

2. **"Smallest available locker"** is interpreted as: amongst all lockers
   that fit the package, prefer the one with the smallest size; break size
   ties by locker id (ascending) so allocation is deterministic.

3. **A "day" for charging purposes is any started 24-hour window.** A pickup
   five minutes after storage costs 1 day; a pickup exactly 24 hours after
   storage also costs 1 day; 24 h + 1 ms costs 2 days. Zero duration costs
   nothing.

4. **Pickup codes are not predictable.** They are 8-character alphanumeric
   strings drawn from a 30-symbol Crockford-style alphabet via
   `SecureRandom` (`RandomPickupCodeGenerator`). The repository also
   enforces uniqueness at the moment of allocation and the service retries
   the generation on the (astronomical) chance of collision.

5. **Validation hides the reason for a pickup failure** &mdash; wrong code,
   wrong locker and empty locker all surface as the same
   `InvalidPickupException` so an attacker cannot probe valid locker/code
   pairs.

6. **In-memory persistence is enough for the challenge.** The
   `LockerRepository` interface exists precisely so that a JDBC- or
   document-store-backed implementation can be added later without
   touching the service.

## Project layout

```
.
├── README.md
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/        Maven Wrapper (no Maven install required)
├── src/main/java/com/everest/locker/...
└── src/test/java/com/everest/locker/...
```

## Tradeoffs and what I would do next

* **Single-process concurrency only.** For a true distributed deployment the
  repository would need a database-level locking strategy (e.g.
  `SELECT ... FOR UPDATE` or optimistic versioning). The repository
  interface is shaped so that this swap is invisible to the service.

* **No persistence beyond process lifetime.** Adding `JpaLockerRepository`
  or an event-sourced variant is mostly mechanical given the current
  abstraction.

* **CLI is intentionally minimal.** A REST or gRPC adapter that delegates
  to `LockerService` would be trivial to add &mdash; the service is the
  natural seam.

## AI usage disclosure

In line with the assignment cover note, I disclose that **I used an AI
pair-programming assistant during development**. The AI was used for:

* drafting the initial Maven scaffolding, package layout and Javadoc;
* generating first-draft test cases for each level, which I then reviewed
  and refined;
* explaining the tradeoffs around per-locker vs. repository-wide locking.

Every line of code was read, understood and amended by me. Design
decisions &mdash; pricing-as-Strategy, repository-owned locking,
`InvalidPickupException` deliberately not distinguishing failure modes,
`BigDecimal` for money, ceiling-rounding for charged days &mdash; are
mine. All tests were run locally with `./mvnw test` before submission.
