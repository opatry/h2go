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

package net.opatry.h2go.tracking.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.tracking.presentation.GlassItem
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.HistoryUiState
import net.opatry.h2go.tracking.presentation.TodayMotivation
import net.opatry.h2go.tracking.presentation.TodayUiState
import org.assertj.core.api.Assertions.assertThat
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Renders the real screens, with chosen content, into the images the store screenshots are made of. The size, the
 * density and the language are set here, whatever the device. A part of a screen is found by its test tag.
 * `tools/store/capture.sh` runs it; it is skipped in any other run.
 */
@OptIn(ExperimentalTestApi::class)
class StoreScreenCaptureTest {

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun onlyWhenCapturing() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("storeCapture").toBoolean())
    }

    @Test
    fun givenEachStoreLocale_whenRenderingToday_thenShouldWriteTheScreenAndItsButton() = forEachLocale { locale ->
        capture(
            locale = locale,
            size = DpSize(411.dp, 880.dp),
            tagOfImage = mapOf("today" to SCREEN, "today-add" to TodayScreenTestTag.ADD_BUTTON),
        ) {
            TodayScreen(
                uiState = todayOf(locale),
                onAddGlass = {},
                onRemoveGlass = {},
                onOpenHistory = {},
                onOpenSettings = {},
            )
        }
    }

    @Test
    fun givenEachStoreLocale_whenRenderingHistory_thenShouldWriteThePeriodsAndTheCharts() = forEachLocale { locale ->
        capture(
            locale = locale,
            size = HistorySize,
            tagOfImage = mapOf(
                "history-periods" to HistoryScreenTestTag.PERIODS,
                "history-month" to HistoryScreenTestTag.CHART,
            ),
        ) {
            StaticHistory(historyOf(locale, HistoryRangeOption.Month, LocalDate(2027, 5, 1), MonthGlasses))
        }
        capture(locale = locale, size = HistorySize, tagOfImage = mapOf("history-week" to HistoryScreenTestTag.CHART)) {
            StaticHistory(historyOf(locale, HistoryRangeOption.Week, locale.weekStart, WeekGlasses))
        }
    }

    @Composable
    private fun StaticHistory(uiState: HistoryUiState) {
        HistoryScreen(
            uiState = uiState,
            onSelectRange = {},
            onShowPrevious = {},
            onShowNext = {},
            onSelectBar = {},
            onDrillDown = {},
            onOpenDay = {},
            onBack = {},
        )
    }

    private fun todayOf(locale: StoreLocale) = TodayUiState.Ready(
        date = LocalDate(2027, 6, 10),
        isOunce = locale.isOunce,
        consumedVolume = FULL_GLASSES * locale.glassVolume,
        target = GLASSES_PER_DAY * locale.glassVolume,
        glasses = List(FULL_GLASSES) { GlassItem(id = "$it", volume = locale.glassVolume) },
        emptyGlassCount = GLASSES_PER_DAY - FULL_GLASSES,
        glassVolume = locale.glassVolume,
        motivation = TodayMotivation.OnPaceThird,
    )

    private fun historyOf(
        locale: StoreLocale,
        range: HistoryRangeOption,
        start: LocalDate,
        glasses: List<Int>,
    ): HistoryUiState {
        val bars = glasses.mapIndexed { index, count ->
            HistoryBar(
                date = start.plus(index, DateTimeUnit.DAY),
                consumedVolume = count * locale.glassVolume,
                target = GLASSES_PER_DAY * locale.glassVolume,
            )
        }
        return HistoryUiState.Ready(
            range = range,
            periodStart = start,
            periodEnd = bars.last().date,
            isOunce = locale.isOunce,
            bars = bars,
            dailyAverage = (glasses.average() * locale.glassVolume).toInt(),
            daysOnTarget = glasses.count { it >= GLASSES_PER_DAY },
            canGoPrevious = true,
            canGoNext = true,
            selectedBar = null,
        )
    }

    private fun forEachLocale(render: (StoreLocale) -> Unit) = StoreLocale.entries.forEach(render)

    private fun capture(
        locale: StoreLocale,
        size: DpSize,
        tagOfImage: Map<String, String>,
        content: @Composable () -> Unit,
    ) = runComposeUiTest {
        // Given
        lateinit var layer: GraphicsLayer
        mainClock.autoAdvance = false
        setContent {
            val context = LocalContext.current.forLocale(locale)
            CompositionLocalProvider(
                LocalContext provides context,
                LocalConfiguration provides context.resources.configuration,
                LocalDensity provides Density(CAPTURE_DENSITY, fontScale = 1f),
            ) {
                H2GoTheme(darkTheme = false) {
                    layer = rememberGraphicsLayer()
                    // The insets of this device must not show in the image.
                    Surface(
                        modifier = Modifier
                            .requiredSize(size)
                            .testTag(SCREEN)
                            .drawWithContent {
                                val screen = this
                                layer.record { screen.drawContent() }
                                drawLayer(layer)
                            }
                            .consumeWindowInsets(PaddingValues(200.dp)),
                        content = content,
                    )
                }
            }
        }

        // When
        mainClock.advanceTimeBy(ANIMATIONS_END_MILLIS)
        waitForIdle()
        val screen = runOnUiThread { runBlocking { layer.toImageBitmap() } }.asAndroidBitmap()

        // Then
        val directory = File(appContext.filesDir, "store/${locale.tag}").apply { mkdirs() }
        for ((name, tag) in tagOfImage) {
            val isWritten = File(directory, "$name.png").outputStream().use {
                partOf(screen, tag).compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            assertThat(isWritten).isTrue()
        }
    }

    private fun ComposeUiTest.partOf(screen: Bitmap, tag: String): Bitmap {
        val origin = onNodeWithTag(SCREEN).fetchSemanticsNode().positionInRoot
        val node = onNodeWithTag(tag).fetchSemanticsNode()
        val position = node.positionInRoot - origin
        return Bitmap.createBitmap(
            screen.copy(Bitmap.Config.ARGB_8888, false),
            position.x.toInt(),
            position.y.toInt(),
            node.size.width,
            node.size.height,
        )
    }

    private fun Context.forLocale(locale: StoreLocale): Context = createConfigurationContext(
        Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(locale.tag)) },
    )

    private enum class StoreLocale(
        val tag: String,
        val isOunce: Boolean,
        val glassVolume: Int,
        val weekStart: LocalDate,
    ) {
        English("en-US", isOunce = true, glassVolume = 8, weekStart = LocalDate(2027, 5, 30)),
        French("fr-FR", isOunce = false, glassVolume = 250, weekStart = LocalDate(2027, 5, 31)),
    }

    private companion object {
        const val SCREEN = "STORE_SCREEN"
        const val CAPTURE_DENSITY = 4f

        // Long enough for every entrance, and short of the moment the encouragement fades out.
        const val ANIMATIONS_END_MILLIS = 3_000L
        const val GLASSES_PER_DAY = 8
        const val FULL_GLASSES = 5
        val HistorySize = DpSize(411.dp, 760.dp)
        val WeekGlasses = listOf(6, 8, 9, 7, 10, 8, 9)

        // A month that gets better: the caption is about progress.
        val MonthGlasses = listOf(
            4, 5, 3, 6, 5, 7, 5, 6, 8, 6, 7, 5, 8, 7, 9, 6, 8, 7, 9, 8, 6, 9, 8, 10, 7, 9, 8, 9, 10, 8, 9,
        )
    }
}
