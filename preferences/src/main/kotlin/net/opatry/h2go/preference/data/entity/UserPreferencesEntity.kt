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

package net.opatry.h2go.preference.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Long = 1,
    val dailyTarget: Int,
    val glassVolume: Int,
    val volumeUnit: String,
    val areNotificationsEnabled: Boolean,
    val notificationFrequencyInHours: Int,
    @ColumnInfo(defaultValue = "8")
    val reminderStartHour: Int = 8,
    @ColumnInfo(defaultValue = "22")
    val reminderEndHour: Int = 22,
    @ColumnInfo(defaultValue = "'System'")
    val themeMode: String = "System",
    @ColumnInfo(defaultValue = "0")
    val isWidgetSuggestionDone: Boolean = false,
    /** When the preferences were last changed, in milliseconds since the epoch. Sync keeps the latest one. */
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = 0,
    /** True until the change has been pushed by sync. */
    @ColumnInfo(defaultValue = "1")
    val pendingSync: Boolean = true,
)
