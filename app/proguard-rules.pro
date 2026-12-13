# 混淆规则
#
# 这里故意保持很短：Compose、WorkManager、SQLite 都自带 consumer rules，
# 我们自己的代码没有反射、没有序列化框架，R8 默认规则就够。
#
# 如果以后加了反射/序列化的东西，在这里补 keep 规则。

# 保留行号，崩溃栈里还能看到是哪一行
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
