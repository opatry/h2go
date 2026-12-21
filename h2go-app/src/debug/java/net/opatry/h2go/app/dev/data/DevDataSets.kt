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

package net.opatry.h2go.app.dev.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.opatry.h2go.app.data.DATABASE_NAME
import net.opatry.h2go.app.data.H2GoDatabase
import net.opatry.h2go.preference.data.UserPreferencesMapper
import net.opatry.h2go.preference.data.UserPreferencesRepositoryImpl
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.data.DailyRecordMapper
import net.opatry.h2go.tracking.data.DailyRecordRepositoryImpl
import kotlin.time.Clock

/** Database of the generated history. Kept apart from the user's own [DATABASE_NAME], which is never touched. */
const val FAKE_DATABASE_NAME = "database-fake"

private const val PREFERENCES_FILE = "dev_tools"
private const val KEY_FAKE_DATA = "fake_data"

/** Whether the fake data set is the active one. Read before the database opens, so it picks the right file. */
fun isFakeDataEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE).getBoolean(KEY_FAKE_DATA, false)

/**
 * Switches between the data sets. Enabling rebuilds the fake database from scratch, so it always starts from the
 * same generated history. The app restarts afterwards to open the chosen database.
 */
class DevDataSets(private val context: Context) {

    fun isFakeDataEnabled(): Boolean = isFakeDataEnabled(context)

    suspend fun enableFakeData() {
        context.deleteDatabase(FAKE_DATABASE_NAME)
        val database = Room.databaseBuilder<H2GoDatabase>(context, FAKE_DATABASE_NAME).build()
        try {
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            seed(database, FakeHistory.generate(today, TimeZone.currentSystemDefault()))
        } finally {
            database.close()
        }
        setFakeData(enabled = true)
    }

    fun disableFakeData() = setFakeData(enabled = false)

    // One transaction for the whole history: one per glass made seeding take seconds.
    private suspend fun seed(database: H2GoDatabase, data: FakeData) = database.withTransaction {
        UserPreferencesRepositoryImpl(database.userPreferencesDao(), UserPreferencesMapper())
            .updateUserPreferences(data.preferences)
        val records = DailyRecordRepositoryImpl(database.dailyRecordDao(), DailyRecordMapper())
        data.glasses.forEach { item ->
            records.addGlass(
                date = item.date,
                target = data.preferences.dailyTarget,
                unit = VolumeUnit.Milliliter,
                glass = item.glass,
            )
        }
    }

    private fun setFakeData(enabled: Boolean) {
        context.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FAKE_DATA, enabled)
            .commit()
    }
}
