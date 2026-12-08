Run locally, no Android SDK:
```sh
D=$(mktemp -d)
javac -d "$D" app/src/main/java/ro/dj88bid/car/{V11TripMetrics,V11MediaSnapshot,V11MediaControls,V11SystemSnapshot}.java tests/v11-local/ro/dj88bid/car/*.java
java -cp "$D" ro.dj88bid.car.V11LocalTest
java -cp "$D" ro.dj88bid.car.V11Local8BTest
```
Expected: 23 + 33 PASS. Android adapters are not covered.
