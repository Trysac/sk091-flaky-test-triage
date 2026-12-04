# Recipes by cause

## SK091-R01 Thread.sleep as synchronization

Before:

```java
service.startAsync();
Thread.sleep(500);
assertTrue(service.isDone());
```

After:

```java
CountDownLatch done = new CountDownLatch(1);
service.startAsync(done::countDown);
assertTrue(done.await(5, TimeUnit.SECONDS));
```

## SK091-R02 Wall clock

Before:

```java
assertEquals(LocalDate.now().getYear(), invoice.year());
```

After:

```java
Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
assertEquals(1970, new Invoices(clock).create().year());
```

## SK091-R03 Randomness without a seed

Before:

```java
Random random = new Random();
```

After:

```java
Random random = new Random(42);
```

## SK091-R04 Mutable static state

Before:

```java
private static List<String> seen = new ArrayList<>();
```

After:

```java
private List<String> seen;

@BeforeEach
void setUp() {
  seen = new ArrayList<>();
}
```

## SK091-R05 Dependence on execution order

Before:

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FlowTest {
  @Test @Order(1) void create() {}
  @Test @Order(2) void read() {}
}
```

After:

```java
class FlowTest {
  private Store store;

  @BeforeEach
  void setUp() {
    store = Store.withOneItem();
  }

  @Test void read() {}
}
```

## SK091-R06 Real external resource

Before:

```java
ServerSocket server = new ServerSocket(8080);
File data = new File("/tmp/data");
```

After:

```java
ServerSocket server = new ServerSocket(0);
Path data = tempDir.resolve("data");
```

## SK091-R07 Order asserted on a hash collection

Before:

```java
Set<Integer> values = new HashSet<>(List.of(3, 1, 2));
assertIterableEquals(List.of(1, 2, 3), values);
```

After:

```java
Set<Integer> values = new TreeSet<>(List.of(3, 1, 2));
assertIterableEquals(List.of(1, 2, 3), values);
```
