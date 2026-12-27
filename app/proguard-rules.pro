# Keep Room entities and projection classes intact under R8
-keep class com.cartman.scanner.data.TripEntity { *; }
-keep class com.cartman.scanner.data.CartItemEntity { *; }
-keep class com.cartman.scanner.data.TripSummary { *; }

# ML Kit Latin Text Recognition v2 on-device native bindings
-keep class com.google.mlkit.vision.text.** { *; }
-dontwarn com.google.mlkit.vision.text.**
-dontwarn com.google.android.gms.**
