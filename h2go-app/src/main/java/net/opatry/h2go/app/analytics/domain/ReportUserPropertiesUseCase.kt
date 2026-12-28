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

package net.opatry.h2go.app.analytics.domain

import kotlinx.coroutines.flow.first
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.UserProperty
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.tracking.domain.HomeScreenWidget

/**
 * Sets the user properties from the state of the app now. Called each time Today is shown, as the state can change
 * anywhere.
 */
class ReportUserPropertiesUseCase(
    private val observeUserPreferences: ObserveUserPreferencesUseCase,
    private val homeScreenWidget: HomeScreenWidget,
    private val observeSyncStatus: ObserveSyncStatusUseCase,
    private val analytics: Analytics,
) {
    suspend operator fun invoke() {
        val preferences = observeUserPreferences().first()
        analytics.setUserProperty(UserProperty.RemindersOn, enabled = preferences?.areNotificationsEnabled == true)
        analytics.setUserProperty(UserProperty.WidgetPlaced, enabled = homeScreenWidget.isPlaced())
        analytics.setUserProperty(UserProperty.SyncOn, enabled = observeSyncStatus().first().account != null)
    }
}
