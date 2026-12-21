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

package net.opatry.h2go.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.R
import kotlin.math.roundToInt

private const val MIN_FREQUENCY_HOURS = 1
private const val MAX_FREQUENCY_HOURS = 6

/** Hours between two reminders, from the closest to the furthest one. */
val ReminderFrequencyHours = MIN_FREQUENCY_HOURS..MAX_FREQUENCY_HOURS

@Composable
fun ReminderFrequencySlider(
    hours: Int,
    onHoursChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Slider(
            value = hours.toFloat(),
            onValueChange = { onHoursChanged(it.roundToInt()) },
            valueRange = ReminderFrequencyHours.first.toFloat()..ReminderFrequencyHours.last.toFloat(),
            steps = (ReminderFrequencyHours.last - ReminderFrequencyHours.first).dec(),
        )
        Text(
            text = pluralStringResource(R.plurals.design_system_reminder_frequency, hours, hours),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The [ReminderFrequencySlider] as a row of an [H2GoListGroup]. */
@Composable
fun ReminderFrequencyItem(
    hours: Int,
    onHoursChanged: (Int) -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shapes.shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        ReminderFrequencySlider(
            hours = hours,
            onHoursChanged = onHoursChanged,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
