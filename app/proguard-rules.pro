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
