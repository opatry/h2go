/*
 * Copyright (c) 2025 Olivier Patry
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

package net.opatry.h2go.app.platform

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SystemBarsTest {

    @Test
    fun `given light theme outside onboarding, when choosing status bar icons, then should use dark icons`() {
        assertThat(statusBarUsesDarkIcons(isImmersive = false, isDarkTheme = false)).isTrue()
    }

    @Test
    fun `given dark theme outside onboarding, when choosing status bar icons, then should use light icons`() {
        assertThat(statusBarUsesDarkIcons(isImmersive = false, isDarkTheme = true)).isFalse()
    }

    @Test
    fun `given an immersive screen whatever the theme, when choosing status bar icons, then should use light icons`() {
        assertThat(statusBarUsesDarkIcons(isImmersive = true, isDarkTheme = false)).isFalse()
        assertThat(statusBarUsesDarkIcons(isImmersive = true, isDarkTheme = true)).isFalse()
    }
}
