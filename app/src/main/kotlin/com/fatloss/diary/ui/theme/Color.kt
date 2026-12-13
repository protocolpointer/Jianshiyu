package com.fatloss.diary.ui.theme

import androidx.compose.ui.graphics.Color

// 自定义配色：常青绿主色 + 暖沙强调色。
// 模板只填了 primary/secondary/tertiary 四个角色，其余走 Material3 默认（紫色系），
// 会导致 primaryContainer 上的文字撞色，所以这里把用到的角色全部定死。

// ---------- Light ----------
val primaryLight = Color(0xFF2F6D5B)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFB7EEDC)
val onPrimaryContainerLight = Color(0xFF00201A)

val secondaryLight = Color(0xFF4E635B)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFD1E8DF)
val onSecondaryContainerLight = Color(0xFF0B1F19)

val tertiaryLight = Color(0xFF7A5C2E)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFF5E0BE)
val onTertiaryContainerLight = Color(0xFF2A1A00)

val errorLight = Color(0xFFBA1A1A)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFFDAD6)
val onErrorContainerLight = Color(0xFF410002)

val backgroundLight = Color(0xFFFAFDFB)
val onBackgroundLight = Color(0xFF191C1A)
val surfaceLight = Color(0xFFFAFDFB)
val onSurfaceLight = Color(0xFF191C1A)
val surfaceVariantLight = Color(0xFFDBE5DF)
val onSurfaceVariantLight = Color(0xFF404944)
val outlineLight = Color(0xFF707974)
val outlineVariantLight = Color(0xFFBFC9C3)

// 卡片、底部导航等组件用的是 surfaceContainer 系列，不定义就会回退到 M3 默认紫色
val surfaceDimLight = Color(0xFFDADFDA)
val surfaceBrightLight = Color(0xFFFAFDFB)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF2F6F3)
val surfaceContainerLight = Color(0xFFECF1EE)
val surfaceContainerHighLight = Color(0xFFE6ECE8)
val surfaceContainerHighestLight = Color(0xFFE0E6E2)

// ---------- Dark ----------
val primaryDark = Color(0xFF9BD2BE)
val onPrimaryDark = Color(0xFF003829)
val primaryContainerDark = Color(0xFF155040)
val onPrimaryContainerDark = Color(0xFFB7EEDC)

val secondaryDark = Color(0xFFB5CCC2)
val onSecondaryDark = Color(0xFF20352C)
val secondaryContainerDark = Color(0xFF364B42)
val onSecondaryContainerDark = Color(0xFFD1E8DF)

val tertiaryDark = Color(0xFFE3C28D)
val onTertiaryDark = Color(0xFF432C05)
val tertiaryContainerDark = Color(0xFF5A4520)
val onTertiaryContainerDark = Color(0xFFFFDFA8)

val errorDark = Color(0xFFFFB4AB)
val onErrorDark = Color(0xFF690005)
val errorContainerDark = Color(0xFF93000A)
val onErrorContainerDark = Color(0xFFFFDAD6)

val backgroundDark = Color(0xFF0F1512)
val onBackgroundDark = Color(0xFFDFE4E0)
val surfaceDark = Color(0xFF0F1512)
val onSurfaceDark = Color(0xFFDFE4E0)
val surfaceVariantDark = Color(0xFF404944)
val onSurfaceVariantDark = Color(0xFFBFC9C3)
val outlineDark = Color(0xFF89938D)
val outlineVariantDark = Color(0xFF404944)

val surfaceDimDark = Color(0xFF0F1512)
val surfaceBrightDark = Color(0xFF353A37)
val surfaceContainerLowestDark = Color(0xFF0A100D)
val surfaceContainerLowDark = Color(0xFF171D19)
val surfaceContainerDark = Color(0xFF1B211D)
val surfaceContainerHighDark = Color(0xFF252B27)
val surfaceContainerHighestDark = Color(0xFF303632)
