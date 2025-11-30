# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Add these rules to your proguard-rules.pro file

# Keep data classes
-keep class com.example.assignmenttest.Repository.** { *; }
-keep class com.example.assignmenttest.AdminScreen.** { *; }

# Keep all classes with @Serializable annotation (if using kotlinx.serialization)
-keep @kotlinx.serialization.Serializable class * {
    public static final *** Companion;
}

# Keep constructor parameters for data classes
-keepclassmembers class * {
    public <init>(...);
}

# Keep all repository classes and their methods
-keep class **.*Repository** { *; }

# Keep data classes used in navigation and state
-keep class com.example.assignmenttest.Repository.BookingInfo { *; }
-keep class com.example.assignmenttest.Repository.ReviewInfo { *; }
-keep class com.example.assignmenttest.AdminScreen.UserProfileInfo { *; }

# Keep enum classes
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}