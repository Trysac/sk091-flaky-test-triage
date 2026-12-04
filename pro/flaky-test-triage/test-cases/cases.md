# Test cases

Each case has an input and the findings the script must print. Inert samples, never executed.

## Case 1: sleep

```java
class ATest { void a() { Thread.sleep(500); } }
```

Expected: `SK091-R01`.

## Case 2: clock in an assertion

```java
class ATest { void a() { assert LocalDateTime.now().getYear() > 2000; } }
```

Expected: `SK091-R02`.

## Case 3: unseeded random

```java
class ATest { void a() { Random r = new Random(); } }
```

Expected: `SK091-R03`.

## Case 4: mutable static field

```java
class ATest { private static int counter = 0; }
```

Expected: `SK091-R04`.

## Case 5: ordering annotation

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ATest {}
```

Expected: `SK091-R05`.

## Case 6: fixed port

```java
class ATest { void a() { new ServerSocket(8080); } }
```

Expected: `SK091-R06`.

## Case 7: hash set with ordered assertion

```java
class ATest {
  void a() {
    Set<Integer> s = new HashSet<>(List.of(3, 1, 2));
    assertIterableEquals(List.of(1, 2, 3), s);
  }
}
```

Expected: `SK091-R07`.

## Case 8: clean test

```java
class ATest { void a() { Random r = new Random(42); } }
```

Expected: no findings, exit 0.
