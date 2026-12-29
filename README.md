# JMeter Bottleneck Practice

A small load testing exercise: find a bottleneck in a local Java shop with Apache JMeter, fix it and compare the results.

The shop (`Shop.java`) was created with AI help and has a bottleneck added on purpose.

## Contents

| Path | What it is |
|---|---|
| `Shop.java` | Practice application (with the lock) |
| `jmeter/shop-test.jmx` | JMeter test plan |
| `results/before.png` | Aggregate Report with the lock |
| `results/after.png` | Aggregate Report without the lock |

## Requirements

- JDK 11 or newer
- Apache JMeter

## Run it

Start the shop (it listens on `http://localhost:8080`):

```
java Shop.java
```

Run the test from a second terminal:

```
jmeter -n -t jmeter/shop-test.jmx -l results.jtl -e -o report
```

## Test setup

| Setting | Value |
|---|---|
| Thread Groups | Just looking, Adding to cart, Buying |
| Users | 30 per group (90 total) |
| Ramp-up | 10 s |
| Duration | 120 s |
| Think time | 300 ms before each request |

## Apply the fix

In `Shop.java`, change

```java
synchronized (orderLock) { pause(500); }
```

to

```java
pause(500);
```

Restart the shop and run the test again. Use a new results file and report folder.

## Results (checkout)

| Metric | With lock | Without lock |
|---|---|---|
| Orders completed | 259 | 1757 |
| Throughput | 2.0/s | 14.8/s |
| Average | 12.6 s | 0.5 s |
| 95th percentile | 26 s | 0.5 s |
| Errors | 0% | 0% |

Results will differ from machine to machine.

## Note

Removing the lock is fine for this demo. In a real system, a lock may protect shared data, so check that before changing it.

Blog: https://ranveerrchavare.blogspot.com/2026/12/one-keyword-26-seconds-finding.html

## Author

Ranveer Chavare
