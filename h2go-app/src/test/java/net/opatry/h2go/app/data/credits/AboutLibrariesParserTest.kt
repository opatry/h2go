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

package net.opatry.h2go.app.data.credits

import net.opatry.h2go.settings.domain.License
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AboutLibrariesParserTest {

    private val blob = """
        {
          "libraries": [
            {
              "uniqueId": "io.insert-koin:koin-core",
              "artifactVersion": "4.2.2",
              "name": "Koin",
              "description": "Dependency injection",
              "website": "https://insert-koin.io",
              "developers": [{ "name": "Koin Contributors" }],
              "licenses": ["Apache-2.0"]
            },
            {
              "uniqueId": "androidx.room:room-runtime",
              "artifactVersion": "2.8.5",
              "name": "Room-Runtime",
              "organization": { "name": "The Android Open Source Project" },
              "developers": [{ "name": "Someone Else" }],
              "licenses": ["Apache-2.0"]
            },
            {
              "uniqueId": "dev.example:nameless",
              "artifactVersion": "0.1",
              "licenses": []
            }
          ],
          "licenses": {
            "Apache-2.0": {
              "name": "Apache License 2.0",
              "url": "https://spdx.org/licenses/Apache-2.0.html",
              "hash": "Apache-2.0"
            }
          }
        }
    """.trimIndent()

    private val bare = """
        {
          "libraries": [
            {
              "uniqueId": "dev.example:bare",
              "name": "Bare",
              "artifactVersion": " ",
              "description": "",
              "website": " ",
              "organization": { "name": " " },
              "developers": [{ "name": " " }, {}],
              "licenses": ["Unknown-License", "Other"]
            }
          ],
          "licenses": {
            "Other": { "url": "https://example.com/other" }
          }
        }
    """.trimIndent()

    private val many = """
        {
          "libraries": [
            {
              "uniqueId": "dev.example:many",
              "name": "Many",
              "developers": [{ "name": "A" }, { "name": "B" }, { "name": "C" }, { "name": "D" }],
              "licenses": []
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `given a library row, when parsing, then should keep its provider, version and resolved license`() {
        // Given
        val parser = AboutLibrariesParser()

        // When
        val koin = parser.parse(blob).single { it.name == "Koin" }

        // Then
        assertThat(koin.version).isEqualTo("4.2.2")
        assertThat(koin.provider).isEqualTo("Koin Contributors")
        assertThat(koin.website).isEqualTo("https://insert-koin.io")
        assertThat(koin.licenses).containsExactly(
            License("Apache License 2.0", "https://spdx.org/licenses/Apache-2.0.html"),
        )
    }

    @Test
    fun `given an organization and developers, when parsing, then should prefer the organization as provider`() {
        // Given
        val parser = AboutLibrariesParser()

        // When
        val room = parser.parse(blob).single { it.name == "Room-Runtime" }

        // Then
        assertThat(room.provider).isEqualTo("The Android Open Source Project")
    }

    @Test
    fun `given a nameless row, when parsing, then should drop it without losing the other libraries`() {
        // Given
        val parser = AboutLibrariesParser()

        // When
        val names = parser.parse(blob).map { it.name }

        // Then
        assertThat(names).contains("Koin", "Room-Runtime", "Lucide")
        assertThat(names).doesNotContain("")
    }

    @Test
    fun `given a bare row, when parsing, then should fall back to defaults and keep unknown licenses by hash`() {
        // Given
        val parser = AboutLibrariesParser()

        // When
        val bareLibrary = parser.parse(bare).single { it.name == "Bare" }

        // Then
        assertThat(bareLibrary.version).isNull()
        assertThat(bareLibrary.description).isNull()
        assertThat(bareLibrary.provider).isNull()
        assertThat(bareLibrary.website).isEqualTo("https://search.maven.org/")
        assertThat(bareLibrary.licenses).containsExactly(
            License("Unknown-License", null),
            License("Other", "https://example.com/other"),
        )
    }

    @Test
    fun `given more developers than shown, when parsing, then should keep the first three as provider`() {
        // Given
        val parser = AboutLibrariesParser()

        // When
        val manyLibrary = parser.parse(many).single { it.name == "Many" }

        // Then
        assertThat(manyLibrary.provider).isEqualTo("A, B, C")
    }
}
