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

package net.opatry.h2go.app.update.data

import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import net.opatry.h2go.app.update.domain.AppUpdateKind
import net.opatry.h2go.app.update.domain.AppUpdateReport
import net.opatry.h2go.app.update.domain.AppUpdateStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource

class PlayUpdateMapperTest {
    private val mapper = PlayUpdateMapper()
    private val info = PlayUpdateInfo(
        availability = UpdateAvailability.UPDATE_AVAILABLE,
        installStatus = InstallStatus.UNKNOWN,
        priority = 5,
        versionCode = 42,
        isFlexibleAllowed = true,
        isImmediateAllowed = true,
    )

    @Test
    fun `given an available update, when mapping it, then the report should carry what Play says`() {
        // When
        val report = mapper.toReport(info)

        // Then
        assertThat(report).isEqualTo(
            AppUpdateReport(
                status = AppUpdateStatus.Available,
                priority = 5,
                versionCode = 42,
                allowedKinds = setOf(AppUpdateKind.Flexible, AppUpdateKind.Immediate),
            )
        )
    }

    @Test
    fun `given no allowed kind, when mapping it, then the report should allow none`() {
        // When
        val report = mapper.toReport(info.copy(isFlexibleAllowed = false, isImmediateAllowed = false))

        // Then
        assertThat(report.allowedKinds).isEmpty()
    }

    @ParameterizedTest
    @MethodSource("statuses")
    fun `given an update at some stage, when mapping it, then the report should say where it stands`(
        availability: Int,
        installStatus: Int,
        expected: AppUpdateStatus,
    ) {
        // When
        val report = mapper.toReport(info.copy(availability = availability, installStatus = installStatus))

        // Then
        assertThat(report.status).isEqualTo(expected)
    }

    private companion object {
        private const val IN_PROGRESS = UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS

        @JvmStatic
        fun statuses(): List<Arguments> = listOf(
            arguments(UpdateAvailability.UPDATE_NOT_AVAILABLE, InstallStatus.UNKNOWN, AppUpdateStatus.None),
            arguments(UpdateAvailability.UNKNOWN, InstallStatus.UNKNOWN, AppUpdateStatus.None),
            arguments(IN_PROGRESS, InstallStatus.DOWNLOADING, AppUpdateStatus.InProgress),
            arguments(IN_PROGRESS, InstallStatus.DOWNLOADED, AppUpdateStatus.Downloaded),
            arguments(UpdateAvailability.UPDATE_AVAILABLE, InstallStatus.DOWNLOADED, AppUpdateStatus.Downloaded),
        )
    }
}
