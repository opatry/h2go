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

package net.opatry.h2go.settings.presentation

import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.settings.domain.LibrariesRepository
import net.opatry.h2go.settings.domain.Library
import net.opatry.h2go.settings.domain.License
import net.opatry.h2go.settings.domain.LoadCreditsUseCase
import net.opatry.test.util.MainDispatcherExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@ExtendWith(MainDispatcherExtension::class)
class CreditsViewModelTest {

    private class FakeLibrariesRepository(
        private val libraries: List<Library>,
    ) : LibrariesRepository {
        var loadCount = 0
        override suspend fun libraries(): List<Library> {
            loadCount++
            return libraries
        }
    }

    private val koin = Library(
        name = "Koin",
        version = "4.2.2",
        description = "Dependency injection",
        provider = "Koin Contributors",
        website = "https://insert-koin.io",
        licenses = listOf(License("Apache License 2.0", "https://spdx.org/licenses/Apache-2.0.html")),
    )

    @Test
    fun `given libraries, when loading credits, then should expose them as presentation groups`() = runTest {
        // Given
        val viewModel = CreditsViewModel(LoadCreditsUseCase(FakeLibrariesRepository(listOf(koin))))

        // When
        viewModel.loadCredits()
        advanceUntilIdle()

        // Then
        val ready = viewModel.uiState.value as CreditsUiState.Ready
        assertThat(ready.groups).containsExactly(
            CreditGroup(
                maker = "Koin Contributors",
                initial = 'K',
                credits = listOf(
                    Credit(
                        name = "Koin",
                        description = "Dependency injection",
                        version = "4.2.2",
                        license = "Apache License 2.0",
                        url = "https://insert-koin.io",
                    ),
                ),
            ),
        )
    }

    @Test
    fun `given credits already loaded, when loading again, then should not read the libraries twice`() = runTest {
        // Given
        val repository = FakeLibrariesRepository(listOf(koin))
        val viewModel = CreditsViewModel(LoadCreditsUseCase(repository))
        viewModel.loadCredits()
        advanceUntilIdle()

        // When
        viewModel.loadCredits()
        advanceUntilIdle()

        // Then
        assertThat(repository.loadCount).isEqualTo(1)
    }

    @Test
    fun `given a library without description, when loading credits, then should show an empty description`() = runTest {
        // Given
        val library = koin.copy(description = null)
        val viewModel = CreditsViewModel(LoadCreditsUseCase(FakeLibrariesRepository(listOf(library))))

        // When
        viewModel.loadCredits()
        advanceUntilIdle()

        // Then
        val ready = viewModel.uiState.value as CreditsUiState.Ready
        assertThat(ready.groups.single().credits.single().description).isEmpty()
    }
}
