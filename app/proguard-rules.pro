# Compose / AdMob ship their own consumer rules.

# WorkManager is pulled in by the Google Mobile Ads SDK (this app does not use it directly).
# Room creates WorkDatabase by name (WorkDatabase + "_Impl") through reflection, and
# androidx.startup creates the initializers by name. Keep them so R8 does not rename or remove them.
-keep class androidx.work.impl.WorkDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.startup.Initializer { <init>(); }
-keep class androidx.work.WorkManagerInitializer { *; }

# apksig (signs the APK made from an AAB) encodes PKCS#7/X.509 structures by reading its own classes'
# annotated fields through reflection. R8 renaming or stripping them makes signing fail in release only
# ("Failed to sign using signer ...").
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.android.apksig.** { *; }
-keep @interface com.android.apksig.internal.asn1.** { *; }
-dontwarn com.android.apksig.**

# okhttp arrives with the Vungle SDK, which the Liftoff adapter pulls in. Its optional TLS providers - BouncyCastle,
# Conscrypt and OpenJSSE - are desktop JVM only and are never on Android, so R8's missing-class check fails the whole
# release build unless they are waved through. This is exactly the list AGP writes to
# app/build/outputs/mapping/release/missing_rules.txt when it fails.
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
