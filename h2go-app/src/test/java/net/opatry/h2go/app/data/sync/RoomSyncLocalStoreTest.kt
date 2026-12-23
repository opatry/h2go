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

package net.opatry.h2go.app.data.sync

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.app.data.H2GoDatabase
import net.opatry.h2go.preference.data.UserPreferencesMapper
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.SyncBatch
import net.opatry.h2go.sync.domain.SyncState
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedGlass
import net.opatry.h2go.sync.domain.SyncedSettings
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.GlassEntity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class RoomSyncLocalStoreTest {
    private lateinit var db: H2GoDatabase
    private lateinit var store: RoomSyncLocalStore

    private val date = LocalDate(2026, 12, 21)
    private val preferences = UserPreferences(
        dailyTarget = 2000,
        glassVolume = 250,
        volumeUnit = VolumeUnit.Milliliter,
        areNotificationsEnabled = false,
        notificationsFrequency = 2.hours,
    )

    private fun timeAt(millis: Long) = Instant.fromEpochMilliseconds(millis)

    private fun glass(id: String, updatedAt: Long = 1_000, isRemoved: Boolean = false) = SyncedGlass(
        id = id,
        volume = 250,
        unit = VolumeUnit.Milliliter,
        loggedAt = timeAt(1_000),
        isRemoved = isRemoved,
        updatedAt = timeAt(updatedAt),
    )

    private fun day(vararg glasses: SyncedGlass, targetUpdatedAt: Long = 1_000) =
        SyncedDay(date, 2000, VolumeUnit.Milliliter, timeAt(targetUpdatedAt), glasses.toList())

    private suspend fun logGlass(id: String) {
        db.dailyRecordDao().addGlass(
            DailyRecordEntity(date = date.toString(), target = 2000, unit = "Milliliter", updatedAt = 1_000),
            GlassEntity(
                id = id,
                date = date.toString(),
                volume = 250,
                unit = "Milliliter",
                loggedAt = 1_000,
                isRemoved = false,
                updatedAt = 1_000,
            ),
        )
    }

    @BeforeEach
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<H2GoDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        store = RoomSyncLocalStore(
            dailyRecordDao = db.dailyRecordSyncDao(),
            userPreferencesDao = db.userPreferencesDao(),
            syncStateDao = db.syncStateDao(),
            mapping = SyncMapping(UserPreferencesMapper()),
        )
    }

    @AfterEach
    fun teardown() = db.close()

    @Test
    fun `given a glass logged, when reading the pending batch, then should have its day`() = runTest {
        // Given
        logGlass("a")

        // When
        val batch = store.pendingBatch()

        // Then
        assertThat(batch.days.single().glasses.map(SyncedGlass::id)).containsExactly("a")
    }

    @Test
    fun `given a batch pushed, when reading the pending batch, then should be empty`() = runTest {
        // Given
        logGlass("a")
        val batch = store.pendingBatch()

        // When
        store.markPushed(batch)

        // Then
        assertThat(store.pendingBatch().isEmpty).isTrue()
    }

    @Test
    fun `given a glass logged after the batch was read, when marked pushed, then it stays pending`() = runTest {
        // Given
        logGlass("a")
        val batch = store.pendingBatch()
        logGlass("b")

        // When
        store.markPushed(batch)

        // Then
        assertThat(store.pendingBatch().days.single().glasses.map(SyncedGlass::id)).containsExactly("a", "b")
    }

    @Test
    fun `given a target changed after the batch was read, when marked pushed, then it stays pending`() = runTest {
        // Given
        logGlass("a")
        val batch = store.pendingBatch()
        db.dailyRecordDao().updateTarget(date.toString(), 2500, "Milliliter", updatedAt = 5_000)

        // When
        store.markPushed(batch)

        // Then
        assertThat(store.pendingBatch().days.single().target).isEqualTo(2500)
    }

    @Test
    fun `given preferences saved, when pushed, then the settings are no longer pending`() = runTest {
        // Given
        db.userPreferencesDao().upsert(UserPreferencesMapper().toEntity(preferences, updatedAt = 7_000))
        val batch = store.pendingBatch()

        // When
        store.markPushed(batch)

        // Then
        assertThat(batch.settings?.updatedAt).isEqualTo(timeAt(7_000))
        assertThat(store.pendingBatch().settings).isNull()
    }

    @Test
    fun `given a remote day and settings, when saving them, then they are stored and not pending`() = runTest {
        // Given
        val remote = SyncBatch(
            days = listOf(day(glass("remote"), targetUpdatedAt = 3_000)),
            settings = SyncedSettings(preferences, timeAt(3_000)),
        )

        // When
        store.save(remote)

        // Then
        assertThat(store.pendingBatch().isEmpty).isTrue()
        val current = store.currentBatch(setOf(date), withSettings = true)
        assertThat(current.days.single().glasses.map(SyncedGlass::id)).containsExactly("remote")
        assertThat(current.settings?.preferences).isEqualTo(preferences)
    }

    @Test
    fun `given the widget already offered, when saving remote settings, then should stay offered`() = runTest {
        // Given
        val local = preferences.copy(isWidgetSuggestionDone = true)
        db.userPreferencesDao().upsert(UserPreferencesMapper().toEntity(local, updatedAt = 1_000))
        val remote = preferences.copy(dailyTarget = 2500)

        // When
        store.save(SyncBatch(settings = SyncedSettings(remote, timeAt(3_000))))

        // Then
        val stored = db.userPreferencesDao().getUserPreferencesOnce()
        assertThat(stored?.dailyTarget).isEqualTo(2500)
        assertThat(stored?.isWidgetSuggestionDone).isTrue()
    }

    @Test
    fun `given preferences already pushed, when reading the pending batch, then has no settings`() = runTest {
        // Given
        db.userPreferencesDao().upsert(UserPreferencesMapper().toEntity(preferences, pendingSync = false))

        // When / Then
        assertThat(store.pendingBatch().settings).isNull()
    }

    @Test
    fun `given only settings received, when saving, then only the settings are stored`() = runTest {
        // When
        store.save(SyncBatch(settings = SyncedSettings(preferences, timeAt(3_000))))

        // Then
        assertThat(store.currentBatch(setOf(date), withSettings = true).days).isEmpty()
        assertThat(store.currentBatch(emptySet(), withSettings = true).settings?.updatedAt).isEqualTo(timeAt(3_000))
    }

    @Test
    fun `given days received without settings, when saving, then the stored settings are left alone`() = runTest {
        // Given
        db.userPreferencesDao().upsert(UserPreferencesMapper().toEntity(preferences, updatedAt = 1_000))

        // When
        store.save(SyncBatch(days = listOf(day(glass("remote")))))

        // Then
        assertThat(store.currentBatch(emptySet(), withSettings = true).settings?.updatedAt).isEqualTo(timeAt(1_000))
    }

    @Test
    fun `given settings asked but none stored, when reading the current batch, then has no settings`() = runTest {
        // When / Then
        assertThat(store.currentBatch(emptySet(), withSettings = true).settings).isNull()
    }

    @Test
    fun `given no sync yet, when reading the cursor, then should be zero`() = runTest {
        // When / Then
        assertThat(store.state().cursor).isZero()
    }

    @Test
    fun `given a cursor saved, when reading it, then should keep it`() = runTest {
        // When
        store.saveState(store.state().copy(cursor = 42))

        // Then
        assertThat(store.state().cursor).isEqualTo(42)
    }

    @Test
    fun `given no settings asked, when reading the current batch, then should have no settings`() = runTest {
        // Given
        db.userPreferencesDao().upsert(UserPreferencesMapper().toEntity(preferences))

        // When / Then
        assertThat(store.currentBatch(emptySet(), withSettings = false).settings).isNull()
    }

    @Test
    fun `given a glass removed, when reading the current batch, then the tombstone is kept`() = runTest {
        // Given
        logGlass("a")
        db.dailyRecordDao().setGlassRemoved("a", isRemoved = true, updatedAt = 4_000)

        // When
        val current = store.currentBatch(setOf(date), withSettings = false)

        // Then
        assertThat(current.days.single().glasses).containsExactly(glass("a", updatedAt = 4_000, isRemoved = true))
    }

    @Test
    fun `given no sync yet, when observing the last sync, then should be null`() = runTest {
        // When / Then
        assertThat(store.observeLastSyncedAt().first()).isNull()
    }

    @Test
    fun `given a sync saved, when observing the last sync, then should emit its time`() = runTest {
        // Given
        store.saveState(SyncState(accountId = "user", lastSyncedAt = timeAt(5_000)))

        // When / Then
        assertThat(store.observeLastSyncedAt().first()).isEqualTo(timeAt(5_000))
    }

    @Test
    fun `given a state saved, when reading it, then should keep the account, cursor and last sync`() = runTest {
        // Given
        store.saveState(SyncState(accountId = "user", cursor = 7, lastSyncedAt = timeAt(9_000)))

        // When / Then
        assertThat(store.state()).isEqualTo(SyncState(accountId = "user", cursor = 7, lastSyncedAt = timeAt(9_000)))
    }

    @Test
    fun `given a restore recap set, when saving a new state, then the recap is still pending`() = runTest {
        // Given
        store.setRestoreRecapPending(true)

        // When
        store.saveState(SyncState(accountId = "user", cursor = 3))

        // Then
        assertThat(store.observeRestoreRecapPending().first()).isTrue()
    }

    @Test
    fun `given a restore recap dismissed, when observing it, then is no longer pending`() = runTest {
        // Given
        store.setRestoreRecapPending(true)

        // When
        store.setRestoreRecapPending(false)

        // Then
        assertThat(store.observeRestoreRecapPending().first()).isFalse()
    }

    @Test
    fun `given no sync yet, when observing the restore recap, then is not pending`() = runTest {
        // When / Then
        assertThat(store.observeRestoreRecapPending().first()).isFalse()
    }

    @Test
    fun `given a state without last sync, when reading it, then should have no last sync`() = runTest {
        // Given
        store.saveState(SyncState(accountId = "user"))

        // When / Then
        assertThat(store.state().lastSyncedAt).isNull()
    }

    @Test
    fun `given settings stored and asked, when reading the current batch, then should include them`() = runTest {
        // Given
        db.userPreferencesDao().upsert(UserPreferencesMapper().toEntity(preferences, updatedAt = 1_000))

        // When / Then
        assertThat(store.currentBatch(emptySet(), withSettings = true).settings).isNotNull()
    }

    @Test
    fun `given no settings changed, when reading the pending batch, then should have no settings`() = runTest {
        // Given
        val entity = UserPreferencesMapper().toEntity(preferences, updatedAt = 1_000, pendingSync = false)
        db.userPreferencesDao().upsert(entity)

        // When / Then
        assertThat(store.pendingBatch().settings).isNull()
    }
}
