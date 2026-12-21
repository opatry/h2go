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

package net.opatry.h2go.settings.domain

import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class LoadCreditsUseCaseTest {

    private class FakeLibrariesRepository(
        private val libraries: List<Library>,
    ) : LibrariesRepository {
        override suspend fun libraries(): List<Library> = libraries
    }

    private fun aLibrary(name: String, provider: String?) = Library(
        name = name,
        version = "1.0",
        description = null,
        provider = provider,
        website = "https://example.com/$name",
        licenses = listOf(License("MIT", "https://opensource.org/license/mit")),
    )

    @Test
    fun `given libraries from the same provider, when loading, then should group them under that provider`() = runTest {
        // Given
        val useCase = LoadCreditsUseCase(
            FakeLibrariesRepository(
                listOf(
                    aLibrary("Room", "Google"),
                    aLibrary("Koin", "Koin Contributors"),
                    aLibrary("Compose", "Google"),
                ),
            ),
        )

        // When
        val groups = useCase()

        // Then
        assertThat(groups.map { it.maker }).containsExactly("Google", "Koin Contributors")
        assertThat(groups.first().libraries.map { it.name }).containsExactly("Compose", "Room")
    }

    @Test
    fun `given a library without provider, when loading, then should group it under its own name`() = runTest {
        // Given
        val useCase = LoadCreditsUseCase(FakeLibrariesRepository(listOf(aLibrary("lucide", provider = null))))

        // When
        val groups = useCase()

        // Then
        assertThat(groups).hasSize(1)
        assertThat(groups.single().maker).isEqualTo("lucide")
        assertThat(groups.single().initial).isEqualTo('L')
    }

    @Test
    fun `given a library without name, when loading, then should group it under a placeholder initial`() = runTest {
        // Given
        val useCase = LoadCreditsUseCase(FakeLibrariesRepository(listOf(aLibrary(name = "", provider = null))))

        // When
        val groups = useCase()

        // Then
        assertThat(groups.single().initial).isEqualTo('?')
    }
}
