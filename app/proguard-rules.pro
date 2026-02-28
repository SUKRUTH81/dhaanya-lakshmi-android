# Keep Room schema and generated classes
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep OpenCSV internals
-keep class com.opencsv.** { *; }

# Keep ESC/POS library
-keep class com.dantsu.escposprinter.** { *; }

# Keep MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }

# Keep model classes used by reflection (if any)
-keepclassmembers class com.yourcompany.billing.data.local.entity.** { *; }
