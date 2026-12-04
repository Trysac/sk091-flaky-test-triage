# Before and after

## Sleep and clock

Before:

```java
@Test
void expires() throws Exception {
  Session s = Session.start();
  Thread.sleep(1000);
  assertTrue(s.isExpired(Instant.now()));
}
```

Findings: SK091-R01 and SK091-R02 on the same test.

After:

```java
@Test
void expires() {
  MutableClock clock = new MutableClock(Instant.EPOCH);
  Session s = Session.start(clock);
  clock.advance(Duration.ofSeconds(1));
  assertTrue(s.isExpired(clock.instant()));
}
```

## Static counter and hash order

Before:

```java
private static int created = 0;

@Test
void listsTags() {
  Set<String> tags = new HashSet<>(List.of("b", "a"));
  assertIterableEquals(List.of("a", "b"), tags);
}
```

After:

```java
@Test
void listsTags() {
  Set<String> tags = new TreeSet<>(List.of("b", "a"));
  assertIterableEquals(List.of("a", "b"), tags);
}
```
