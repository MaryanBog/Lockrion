# Retain source positions for retracing obfuscated release stack traces.
-keepattributes SourceFile,LineNumberTable
# No blanket keep rules. The journal parser reads explicit JSON keys.
