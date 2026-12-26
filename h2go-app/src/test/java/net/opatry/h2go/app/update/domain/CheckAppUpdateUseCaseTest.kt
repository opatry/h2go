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

package net.opatry.h2go.app.update.domain

import kotlinx.coroutines.test.runTest
import net.opatry.h2go.app.update.FakeAppUpdates
import net.opatry.h2go.app.update.appUpdateReport
import net.opatry.h2go.app.update.updateInProgress
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource

class CheckAppUpdateUseCaseTest {
    private val updates = FakeAppUpdates { appUpdateReport(priority = 0) }
    private val session = AppUpdateSession()
    private val checkAppUpdate = CheckAppUpdateUseCase(updates, session)
    private val recordOffer = RecordAppUpdateOfferUseCase(session)

    @ParameterizedTest
    @MethodSource("priorities")
    fun `given an available update, when checking, then its priority should decide the offer`(
        priority: Int,
        allowedKinds: Set<AppUpdateKind>,
        expected: AppUpdateStep,
    ) = runTest {
        // Given
        updates.answer = { appUpdateReport(priority = priority, allowedKinds = allowedKinds) }

        // When
        val step = checkAppUpdate()

        // Then
        assertThat(step).isEqualTo(expected)
    }

    @Test
    fun `given no update, when checking, then there should be nothing to do`() = runTest {
        // Given
        updates.answer = { appUpdateReport(status = AppUpdateStatus.None, priority = 5) }

        // When
        val step = checkAppUpdate()

        // Then
        assertThat(step).isEqualTo(AppUpdateStep.None)
    }

    @Test
    fun `given a downloaded update, when checking, then the app should restart`() = runTest {
        // Given
        updates.answer = { appUpdateReport(status = AppUpdateStatus.Downloaded, priority = 0) }

        // When
        val step = checkAppUpdate()

        // Then
        assertThat(step).isEqualTo(AppUpdateStep.Restart)
    }

    @Test
    fun `given an offer already made, when checking, then only a newer version should be offered`() = runTest {
        // Given
        updates.answer = { appUpdateReport(priority = 5, versionCode = 42) }
        recordOffer(AppUpdateStep.Offer(AppUpdateKind.Immediate, 42))

        // When
        val sameVersion = checkAppUpdate()
        updates.answer = { appUpdateReport(priority = 5, versionCode = 43) }
        val newerVersion = checkAppUpdate()

        // Then
        assertThat(sameVersion).isEqualTo(AppUpdateStep.None)
        assertThat(newerVersion).isEqualTo(AppUpdateStep.Offer(AppUpdateKind.Immediate, 43))
    }

    @Test
    fun `given an immediate update left before the end, when checking, then it should go on`() = runTest {
        // Given
        recordOffer(AppUpdateStep.Offer(AppUpdateKind.Immediate, 42))
        updates.answer = { updateInProgress() }

        // When
        val step = checkAppUpdate()

        // Then
        assertThat(step).isEqualTo(AppUpdateStep.Offer(AppUpdateKind.Immediate, 42))
    }

    @Test
    fun `given a flexible update downloading, when checking, then it should not be interrupted`() = runTest {
        // Given
        recordOffer(AppUpdateStep.Offer(AppUpdateKind.Flexible, 42))
        updates.answer = { updateInProgress() }

        // When
        val step = checkAppUpdate()

        // Then
        assertThat(step).isEqualTo(AppUpdateStep.None)
    }

    @Test
    fun `given an update from a previous launch, when checking, then it should not be interrupted`() = runTest {
        // Given
        updates.answer = { updateInProgress() }

        // When
        val step = checkAppUpdate()

        // Then
        assertThat(step).isEqualTo(AppUpdateStep.None)
    }

    private companion object {
        private val all = setOf(AppUpdateKind.Flexible, AppUpdateKind.Immediate)
        private val flexible = AppUpdateStep.Offer(AppUpdateKind.Flexible, 42)
        private val immediate = AppUpdateStep.Offer(AppUpdateKind.Immediate, 42)

        @JvmStatic
        fun priorities(): List<Arguments> = listOf(
            arguments(0, all, AppUpdateStep.None),
            arguments(1, all, flexible),
            arguments(3, all, flexible),
            arguments(5, all, immediate),
            arguments(5, setOf(AppUpdateKind.Flexible), flexible),
            arguments(3, setOf(AppUpdateKind.Immediate), AppUpdateStep.None),
            arguments(5, emptySet<AppUpdateKind>(), AppUpdateStep.None),
        )
    }
}
