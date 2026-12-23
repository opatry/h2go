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

package net.opatry.h2go.tracking.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeHomeScreenWidget
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class SuggestWidgetUseCaseTest {
    private val today = LocalDate(2026, 12, 21)
    private val widget = FakeHomeScreenWidget()
    private val records = FakeDailyRecordRepository()
    private val preferences = FakeUserPreferencesRepository()
    private val suggestWidget = SuggestWidgetUseCase(widget, records, preferences)

    private suspend fun log(vararg days: Int, volume: Int = 250) = days.forEach { day ->
        records.addGlass(
            date = LocalDate(2026, 12, day),
            target = 2000,
            unit = VolumeUnit.Milliliter,
            glass = Glass("$day-${glassCount++}", volume, VolumeUnit.Milliliter, Instant.parse("2026-12-21T10:00:00Z")),
        )
    }

    private var glassCount = 0

    private suspend fun isDone() = preferences.getUserPreferences().first()?.isWidgetSuggestionDone

    @Test
    fun `given glasses on three days, when suggesting, then should offer the widget`() = runTest {
        // Given
        log(10, 15, 21)

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isTrue()
        assertThat(isDone()).isTrue()
    }

    @Test
    fun `given an offer already made, when suggesting again, then should not offer it`() = runTest {
        // Given
        log(10, 15, 21)
        suggestWidget(today)

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isFalse()
    }

    @Test
    fun `given glasses on two days only, when suggesting, then should wait`() = runTest {
        // Given
        log(15, 21, 21)

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isFalse()
        assertThat(isDone()).isFalse()
    }

    @Test
    fun `given a day left without any glass, when suggesting, then should not count it`() = runTest {
        // Given
        log(10, 15, 21)
        records.removeGlass("10-0", Instant.parse("2026-12-21T10:00:00Z"))

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isFalse()
    }

    @Test
    fun `given no record at all, when suggesting, then should wait`() = runTest {
        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isFalse()
    }

    @Test
    fun `given today left without any glass, when suggesting, then should still count the other days`() = runTest {
        // Given
        log(10, 12, 15, 21)
        records.removeGlass("21-3", Instant.parse("2026-12-21T10:00:00Z"))

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isTrue()
    }

    @Test
    fun `given the glass reaching the target, when suggesting, then should wait for a later one`() = runTest {
        // Given
        log(10, 15)
        log(21, volume = 2000)

        // When
        val onTarget = suggestWidget(today)
        log(21)
        val afterTarget = suggestWidget(today)

        // Then
        assertThat(onTarget).isFalse()
        assertThat(afterTarget).isTrue()
    }

    @Test
    fun `given a widget already placed, when suggesting, then should never offer it`() = runTest {
        // Given
        widget.placed = true

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isFalse()
        assertThat(isDone()).isTrue()
    }

    @Test
    fun `given a launcher unable to pin, when suggesting, then should not offer it`() = runTest {
        // Given
        widget.isSupported = false
        log(10, 15, 21)

        // When
        val isSuggested = suggestWidget(today)

        // Then
        assertThat(isSuggested).isFalse()
        assertThat(isDone()).isFalse()
    }

    @Test
    fun `given no preferences, when suggesting, then should not offer it`() = runTest {
        // Given
        val useCase = SuggestWidgetUseCase(widget, records, FakeUserPreferencesRepository(initialPreferences = null))
        log(10, 15, 21)

        // When
        val isSuggested = useCase(today)

        // Then
        assertThat(isSuggested).isFalse()
    }
}
