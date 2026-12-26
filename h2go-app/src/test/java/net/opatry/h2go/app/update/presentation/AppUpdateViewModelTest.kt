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

package net.opatry.h2go.app.update.presentation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.app.update.FakeAppUpdates
import net.opatry.h2go.app.update.appUpdateReport
import net.opatry.h2go.app.update.domain.AppUpdateKind
import net.opatry.h2go.app.update.domain.AppUpdateSession
import net.opatry.h2go.app.update.domain.AppUpdateStatus
import net.opatry.h2go.app.update.domain.AppUpdateStep
import net.opatry.h2go.app.update.domain.CheckAppUpdateUseCase
import net.opatry.h2go.app.update.domain.ObserveAppUpdateDownloadsUseCase
import net.opatry.h2go.app.update.domain.RecordAppUpdateOfferUseCase
import net.opatry.h2go.app.update.updateInProgress
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class AppUpdateViewModelTest {
    private val updates = FakeAppUpdates { appUpdateReport(priority = 5) }
    private val session = AppUpdateSession()
    private val logger = RecordingAppLogger()
    private val hotfix = AppUpdateStep.Offer(AppUpdateKind.Immediate, 42)

    private fun viewModel() = AppUpdateViewModel(
        checkAppUpdate = CheckAppUpdateUseCase(updates, session),
        recordAppUpdateOffer = RecordAppUpdateOfferUseCase(session),
        observeAppUpdateDownloads = ObserveAppUpdateDownloadsUseCase(updates),
        logger = logger,
    )

    @Test
    fun `given a hotfix, when checking, then it should be offered`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.checkForUpdate()

        // Then
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isEqualTo(AppUpdateUiState.Offered(hotfix))
    }

    @Test
    fun `given a dismissed hotfix, when the app is back, then no screen should offer it again`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.checkForUpdate()
        advanceUntilIdle()
        viewModel.acceptOffer(hotfix)
        val newViewModel = viewModel()

        // When
        viewModel.checkForUpdate()
        newViewModel.checkForUpdate()

        // Then
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isEqualTo(AppUpdateUiState.Idle)
        assertThat(newViewModel.uiState.value).isEqualTo(AppUpdateUiState.Idle)
    }

    @Test
    fun `given a hotfix accepted then left, when the app is back, then its flow should go on`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.acceptOffer(hotfix)
        updates.answer = { updateInProgress() }

        // When
        viewModel.checkForUpdate()

        // Then
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isEqualTo(AppUpdateUiState.Offered(hotfix))
    }

    @Test
    fun `given an update already downloaded, when checking, then the app should wait for a restart`() = runTest {
        // Given
        updates.answer = { appUpdateReport(status = AppUpdateStatus.Downloaded, priority = 0) }
        val viewModel = viewModel()

        // When
        viewModel.checkForUpdate()

        // Then
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isEqualTo(AppUpdateUiState.Downloaded)
    }

    @Test
    fun `given downloads are followed, when one finishes, then the app should wait for a restart`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.loadDownloads()
        viewModel.loadDownloads()
        advanceUntilIdle()

        // When
        updates.downloads.emit(Unit)

        // Then
        advanceUntilIdle()
        assertThat(updates.downloads.subscriptionCount.value).isEqualTo(1)
        assertThat(viewModel.uiState.value).isEqualTo(AppUpdateUiState.Downloaded)
    }

    @Test
    fun `given the store keeps failing, when checking twice, then one error report should be sent`() = runTest {
        // Given
        updates.answer = { throw IOException("offline") }
        val viewModel = viewModel()

        // When
        viewModel.checkForUpdate()
        viewModel.checkForUpdate()

        // Then
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isEqualTo(AppUpdateUiState.Idle)
        assertThat(logger.nonFatals.map { it.where }).containsExactly("app_update.check")
        assertThat(logger.events.map { it.name }).containsExactly("app_update_check_failed")
    }

    @Test
    fun `given a check that is cancelled, when checking, then no failure should be reported`() = runTest {
        // Given
        updates.answer = { throw CancellationException("left the screen") }
        val viewModel = viewModel()

        // When
        viewModel.checkForUpdate()

        // Then
        advanceUntilIdle()
        assertThat(logger.nonFatals).isEmpty()
    }
}
