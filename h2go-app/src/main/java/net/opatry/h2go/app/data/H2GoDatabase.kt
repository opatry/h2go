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

package net.opatry.h2go.app.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import net.opatry.h2go.app.data.sync.SyncStateDao
import net.opatry.h2go.app.data.sync.SyncStateEntity
import net.opatry.h2go.app.review.data.ReviewStateDao
import net.opatry.h2go.app.review.data.ReviewStateEntity
import net.opatry.h2go.preference.data.UserPreferencesDao
import net.opatry.h2go.preference.data.entity.UserPreferencesEntity
import net.opatry.h2go.tracking.data.AnalyticsMarkDao
import net.opatry.h2go.tracking.data.DailyRecordDao
import net.opatry.h2go.tracking.data.DailyRecordSyncDao
import net.opatry.h2go.tracking.data.ReminderLogDao
import net.opatry.h2go.tracking.data.entity.AnalyticsMarkEntity
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.GlassEntity
import net.opatry.h2go.tracking.data.entity.ReminderLogEntity

/** File name of the database of the user, in the app's database folder. */
const val DATABASE_NAME = "database"

@Database(
    entities = [
        UserPreferencesEntity::class,
        DailyRecordEntity::class,
        GlassEntity::class,
        SyncStateEntity::class,
        ReviewStateEntity::class,
        ReminderLogEntity::class,
        AnalyticsMarkEntity::class,
    ],
    version = 9,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
    ],
)
abstract class H2GoDatabase : RoomDatabase() {
    abstract fun userPreferencesDao(): UserPreferencesDao

    abstract fun dailyRecordDao(): DailyRecordDao

    abstract fun dailyRecordSyncDao(): DailyRecordSyncDao

    abstract fun syncStateDao(): SyncStateDao

    abstract fun reviewStateDao(): ReviewStateDao

    abstract fun reminderLogDao(): ReminderLogDao

    abstract fun analyticsMarkDao(): AnalyticsMarkDao
}
