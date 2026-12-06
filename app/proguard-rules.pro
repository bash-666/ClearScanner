# ClearScanner proguard rules

# iText (cifrado PDF con contraseña) y BouncyCastle
-keep class com.itextpdf.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn com.itextpdf.**
-dontwarn org.bouncycastle.**
