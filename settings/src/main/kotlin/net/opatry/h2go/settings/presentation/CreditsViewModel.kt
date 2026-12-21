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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.opatry.h2go.settings.domain.Library
import net.opatry.h2go.settings.domain.LibraryGroup
import net.opatry.h2go.settings.domain.LoadCreditsUseCase

class CreditsViewModel(
    private val loadCreditsUseCase: LoadCreditsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CreditsUiState>(CreditsUiState.Idle)
    val uiState: StateFlow<CreditsUiState> = _uiState.asStateFlow()

    fun loadCredits() {
        if (_uiState.value !is CreditsUiState.Idle) return
        _uiState.value = CreditsUiState.Loading
        viewModelScope.launch {
            val groups = loadCreditsUseCase().map { it.toPresentation() }
            _uiState.value = CreditsUiState.Ready(groups)
        }
    }
}

private fun LibraryGroup.toPresentation() = CreditGroup(
    maker = maker,
    initial = initial,
    credits = libraries.map { it.toPresentation() },
)

private fun Library.toPresentation() = Credit(
    name = name,
    description = description.orEmpty(),
    version = version,
    license = licenses.joinToString(", ") { it.name },
    url = website,
)
