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

package net.opatry.h2go.app.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import net.opatry.h2go.preference.domain.VolumeUnit
import org.assertj.core.api.Assertions.assertThat
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Renders the real widget into the images the store screenshots are made of, without a launcher.
 * `tools/store/capture.sh` runs it; it is skipped in any other run.
 */
class StoreWidgetCaptureTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val appContext = instrumentation.targetContext

    @Before
    fun onlyWhenCapturing() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("storeCapture").toBoolean())
    }

    @Test
    fun givenEachStoreLocale_whenRenderingWidgets_thenShouldWriteOneImagePerShot() {
        // Given
        val shots = listOf(
            Shot("3x2-light", DpSize(218.dp, 206.dp), glasses = 3, isDark = false),
            Shot("4x2-light", DpSize(296.dp, 206.dp), glasses = 5, isDark = false),
            Shot("2x2-dark", DpSize(140.dp, 206.dp), glasses = 3, isDark = true),
            Shot("2x1-light", DpSize(140.dp, 95.dp), glasses = 4, isDark = false),
            Shot("2x1-dark", DpSize(140.dp, 95.dp), glasses = 8, isDark = true),
        )

        for ((localeTag, unit) in listOf("en-US" to VolumeUnit.Oz, "fr-FR" to VolumeUnit.Milliliter)) {
            val directory = File(appContext.filesDir, "store/$localeTag").apply { mkdirs() }
            for (shot in shots) {
                // When
                val bitmap = render(shot, localeTag, unit)

                // Then
                val file = File(directory, "widget-${shot.name}.png")
                val isWritten = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                assertThat(isWritten).isTrue()
            }
        }
    }

    private fun render(shot: Shot, localeTag: String, unit: VolumeUnit): Bitmap {
        val context = appContext.createConfigurationContext(
            Configuration(appContext.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(localeTag))
                densityDpi = CAPTURE_DENSITY
                fontScale = 1f
                val night = if (shot.isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or night
            },
        )
        val remoteViews = runBlocking {
            FixedWidget(progressOf(shot.glasses, unit), shot.size).compose(context, size = shot.size)
        }
        lateinit var bitmap: Bitmap
        instrumentation.runOnMainSync { bitmap = remoteViews.draw(context, shot.size) }
        return bitmap
    }

    private fun RemoteViews.draw(context: Context, size: DpSize): Bitmap {
        fun Dp.toPixels() = (value * context.resources.displayMetrics.density).toInt()
        val width = size.width.toPixels()
        val height = size.height.toPixels()
        val parent = FrameLayout(context)
        parent.addView(apply(context, parent), FrameLayout.LayoutParams(width, height))
        parent.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        parent.layout(0, 0, width, height)
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { parent.draw(Canvas(it)) }
    }

    private fun progressOf(glasses: Int, unit: VolumeUnit): WidgetProgress {
        val glassVolume = when (unit) {
            VolumeUnit.Milliliter -> 250
            VolumeUnit.Oz -> 8
        }
        return WidgetProgress(
            glasses = glasses,
            total = GLASSES_PER_DAY,
            fraction = glasses.toFloat() / GLASSES_PER_DAY,
            remainingVolume = (GLASSES_PER_DAY - glasses) * glassVolume,
            unit = unit,
        )
    }

    private data class Shot(val name: String, val size: DpSize, val glasses: Int, val isDark: Boolean)

    /** The content of [H2GoWidget] for a given progress, instead of the one stored on the device. */
    private class FixedWidget(private val progress: WidgetProgress, private val size: DpSize) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Exact

        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
            WidgetContent(progress, widgetLayoutFor(size))
        }
    }

    private companion object {
        const val CAPTURE_DENSITY = 640
        const val GLASSES_PER_DAY = 8
    }
}
