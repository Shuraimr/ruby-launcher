# R8 rules for RUBY Launcher release builds.
# RUBY Launcher release derlemeleri için R8 kuralları.

# Keep Compose / Navigation 3 route objects from being unexpectedly stripped.
# Compose / Navigation 3 rota nesnelerinin beklenmedik biçimde silinmesini önler.
-keep class com.shurai.ruby.RubyRoute** { *; }
