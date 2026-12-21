# kotlinx-datetime 0.9.0 reads this JDK class, which the Android SDK does not have, in TimeZone.toString() only.
# Never print a kotlinx TimeZone in the app: use its id.
-dontwarn java.time.zone.ZoneRulesProvider
