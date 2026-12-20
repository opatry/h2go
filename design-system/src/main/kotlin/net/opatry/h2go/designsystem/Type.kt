/*
 * Copyright (c) 2026 Olivier Patry
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the "Software"),
 * to deal in the Software without restriction, including without limitation
 * the rights to use, copy, modify, merge, publish, distribute, sublicense,
 * and/or sell copies of the Software, and to permit persons to whom the Software
 * is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
 * OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY
 * CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
 * TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE
 * OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package net.opatry.h2go.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

internal val TitleFontFamily = FontFamily(
    Font(R.font.m_plus_rounded_1c_bold, FontWeight.Bold),
    Font(R.font.m_plus_rounded_1c_extra_bold, FontWeight.ExtraBold),
)

internal val ContentFontFamily = FontFamily(
    Font(R.font.nunito_sans_regular, FontWeight.Normal),
    Font(R.font.nunito_sans_semi_bold, FontWeight.SemiBold),
    Font(R.font.nunito_sans_bold, FontWeight.Bold),
)

internal val H2GoTypography = with(Typography()) {
    copy(
        displayLarge = displayLarge.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.ExtraBold),
        displayMedium = displayMedium.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.ExtraBold),
        displaySmall = displaySmall.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.ExtraBold),
        headlineLarge = headlineLarge.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.ExtraBold),
        headlineMedium = headlineMedium.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.ExtraBold),
        headlineSmall = headlineSmall.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = TitleFontFamily, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = ContentFontFamily, fontWeight = FontWeight.Bold),
        titleSmall = titleSmall.copy(fontFamily = ContentFontFamily, fontWeight = FontWeight.Bold),
        bodyLarge = bodyLarge.copy(fontFamily = ContentFontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = ContentFontFamily),
        bodySmall = bodySmall.copy(fontFamily = ContentFontFamily),
        labelLarge = labelLarge.copy(fontFamily = ContentFontFamily, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontFamily = ContentFontFamily, fontWeight = FontWeight.SemiBold),
        labelSmall = labelSmall.copy(fontFamily = ContentFontFamily, fontWeight = FontWeight.SemiBold),
    )
}
