# Room and Hilt ship consumer rules. Keep entity names out of reflection risk.
-keep class ir.hesabyar.app.data.local.entity.** { *; }

# Gson reads/writes these DTO field names reflectively; R8 must not rename them.
-keep class ir.hesabyar.app.domain.backup.** { *; }
