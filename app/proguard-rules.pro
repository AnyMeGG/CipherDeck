# PentestDroid proguard rules. Application ships unminified.
-keepattributes Signature, *Annotation*
-keep class com.pentestdroid.core.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
