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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.opatry.h2go.app.update.domain.AppUpdateStep
import net.opatry.h2go.app.update.domain.CheckAppUpdateUseCase
import net.opatry.h2go.app.update.domain.ObserveAppUpdateDownloadsUseCase
import net.opatry.h2go.app.update.domain.RecordAppUpdateOfferUseCase
import net.opatry.h2go.diagnostics.AppLogger

/** The update of the app, offered on Today. */
class AppUpdateViewModel(
    private val checkAppUpdate: CheckAppUpdateUseCase,
    private val recordAppUpdateOffer: RecordAppUpdateOfferUseCase,
    private val observeAppUpdateDownloads: ObserveAppUpdateDownloadsUseCase,
    private val logger: AppLogger,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private var downloadsJob: Job? = null
    private var isFailureReported = false

    /** Follows the download of an update while the app is open. */
    fun loadDownloads() {
        if (downloadsJob != null) return
        downloadsJob = viewModelScope.launch {
            observeAppUpdateDownloads().collect { _uiState.value = AppUpdateUiState.Downloaded }
        }
    }

    /** Asks the store for an update. A failed check changes nothing on screen. */
    fun checkForUpdate() {
        viewModelScope.launch {
            try {
                _uiState.value = when (val step = checkAppUpdate()) {
                    AppUpdateStep.None -> AppUpdateUiState.Idle
                    is AppUpdateStep.Offer -> AppUpdateUiState.Offered(step)
                    AppUpdateStep.Restart -> AppUpdateUiState.Downloaded
                }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("detekt:TooGenericExceptionCaught") e: Exception) {
                logFailure(e)
            }
        }
    }

    /** The store flow of [offer] is started: it is not made again for this version. */
    fun acceptOffer(offer: AppUpdateStep.Offer) {
        recordAppUpdateOffer(offer)
        _uiState.value = AppUpdateUiState.Idle
    }

    // An install the store does not own, or a device offline, fails at every resume: one error report is enough.
    private fun logFailure(error: Exception) {
        if (isFailureReported) {
            logger.event("app_update_check_failed", mapOf("error" to error::class.java.simpleName))
        } else {
            isFailureReported = true
            logger.nonFatal(error, "app_update.check")
        }
    }
}

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState

    /** An update whose store flow has to be started. */
    data class Offered(val offer: AppUpdateStep.Offer) : AppUpdateUiState

    /** A flexible update waiting for the user to restart the app. */
    data object Downloaded : AppUpdateUiState
}
