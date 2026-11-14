# 数据层实体与数据库：保留字段名，避免 Room 反射/迁移被混淆打乱
-keep class com.rzplan.yh.data.** { *; }
-keepclassmembers class com.rzplan.yh.data.** { *; }

# 只保留 Compose 运行时会用到的元信息，不整体 keep（整体 keep 会挡住收缩）
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod
-dontwarn androidx.compose.**

# okhttp 可选依赖
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
