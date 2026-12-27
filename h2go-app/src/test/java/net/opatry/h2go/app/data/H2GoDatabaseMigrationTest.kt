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

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.io.File

/** Runs the generated migration on plain SQLite: Room's own migration helper needs a device. */
class H2GoDatabaseMigrationTest {
    private val connections = mutableListOf<SQLiteConnection>()

    @AfterEach
    fun teardown() = connections.forEach(SQLiteConnection::close)

    private fun newDatabaseAt(version: Int): SQLiteConnection {
        val connection = BundledSQLiteDriver().open(":memory:").also(connections::add)
        val schema = Json.parseToJsonElement(
            File("schemas/net.opatry.h2go.app.data.H2GoDatabase/$version.json").readText()
        )
        schema.jsonObject.getValue("database").jsonObject.getValue("entities").jsonArray
            .map { it.jsonObject }
            .forEach { entity ->
                val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(entity) + indices).forEach { connection.execSQL(it.createSql(entity)) }
            }
        return connection
    }

    private fun JsonObject.createSql(entity: JsonObject) = getValue("createSql").jsonPrimitive.content
        .replace("\${TABLE_NAME}", entity.getValue("tableName").jsonPrimitive.content)

    private fun SQLiteConnection.readAll(query: String): List<List<String>> = prepare(query).use { statement ->
        buildList {
            while (statement.step()) {
                add(List(statement.getColumnCount(), statement::getText))
            }
        }
    }

    private fun SQLiteConnection.schema() =
        readAll("SELECT name, sql FROM sqlite_master WHERE sql IS NOT NULL ORDER BY name")

    @Test
    fun `given preferences in version 2, when migrating to version 3, then should keep them`() {
        // Given
        val connection = newDatabaseAt(version = 2)
        connection.execSQL("INSERT INTO user_preferences VALUES (1, 2500, 300, 'Milliliter', 1, 4, 'Dark')")

        // When
        H2GoDatabase_AutoMigration_2_3_Impl().migrate(connection)

        // Then
        assertThat(connection.readAll("SELECT * FROM user_preferences"))
            .containsExactly(listOf("1", "2500", "300", "Milliliter", "1", "4", "Dark"))
    }

    @Test
    fun `given version 2, when migrating to version 3, then should have the tables of a new installation`() {
        // Given
        val connection = newDatabaseAt(version = 2)

        // When
        H2GoDatabase_AutoMigration_2_3_Impl().migrate(connection)

        // Then
        assertThat(connection.schema()).isEqualTo(newDatabaseAt(version = 3).schema())
    }

    @Test
    fun `given preferences in version 4, when migrating to version 5, then should not have offered the widget`() {
        // Given
        val connection = newDatabaseAt(version = 4)
        connection.execSQL(
            "INSERT INTO user_preferences VALUES (1, 2500, 300, 'Milliliter', 1, 4, 8, 22, 'Dark')"
        )

        // When
        H2GoDatabase_AutoMigration_4_5_Impl().migrate(connection)

        // Then
        assertThat(connection.readAll("SELECT isWidgetSuggestionDone FROM user_preferences"))
            .containsExactly(listOf("0"))
    }

    @Test
    fun `given data in version 5, when migrating to version 6, then should keep it and mark it pending`() {
        // Given
        val connection = newDatabaseAt(version = 5)
        connection.execSQL("INSERT INTO daily_record (date, target, unit) VALUES ('2026-12-21', 2000, 'Milliliter')")
        connection.execSQL(
            "INSERT INTO glass (id, date, volume, unit, loggedAt, isRemoved, updatedAt) " +
                "VALUES ('a', '2026-12-21', 250, 'Milliliter', 1000, 0, 1000)"
        )

        // When
        H2GoDatabase_AutoMigration_5_6_Impl().migrate(connection)

        // Then
        assertThat(connection.readAll("SELECT date, target, updatedAt, pendingSync FROM daily_record"))
            .containsExactly(listOf("2026-12-21", "2000", "0", "1"))
        assertThat(connection.readAll("SELECT id, pendingSync FROM glass")).containsExactly(listOf("a", "1"))
    }

    @Test
    fun `given version 5, when migrating to version 6, then should have the tables of a new installation`() {
        // Given
        val connection = newDatabaseAt(version = 5)

        // When
        H2GoDatabase_AutoMigration_5_6_Impl().migrate(connection)

        // Then
        assertThat(connection.schema()).isEqualTo(newDatabaseAt(version = 6).schema())
    }

    @Test
    fun `given version 6, when migrating to version 7, then should have the tables of a new installation`() {
        // Given
        val connection = newDatabaseAt(version = 6)

        // When
        H2GoDatabase_AutoMigration_6_7_Impl().migrate(connection)

        // Then
        assertThat(connection.schema()).isEqualTo(newDatabaseAt(version = 7).schema())
    }
}
