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

package net.opatry.h2go.app.sync.ui

import androidx.compose.ui.graphics.vector.ImageVector
import net.opatry.h2go.R
import net.opatry.h2go.app.sync.presentation.SyncIndicator
import net.opatry.lucideicons.CircleAlert
import net.opatry.lucideicons.CloudCheck
import net.opatry.lucideicons.CloudOff
import net.opatry.lucideicons.CloudUpload
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.WifiOff

internal fun SyncIndicator.icon(): ImageVector = when (this) {
    SyncIndicator.NotConnected -> LucideIcons.CloudOff
    SyncIndicator.UpToDate -> LucideIcons.CloudCheck
    SyncIndicator.NeedsSync -> LucideIcons.CloudUpload
    SyncIndicator.Offline -> LucideIcons.WifiOff
    SyncIndicator.Failed -> LucideIcons.CircleAlert
}

internal fun SyncIndicator.label(): Int = when (this) {
    SyncIndicator.NotConnected -> R.string.sync_state_not_connected
    SyncIndicator.UpToDate -> R.string.sync_state_up_to_date
    SyncIndicator.NeedsSync -> R.string.sync_state_needs_sync
    SyncIndicator.Offline -> R.string.sync_state_offline
    SyncIndicator.Failed -> R.string.sync_state_failed
}
