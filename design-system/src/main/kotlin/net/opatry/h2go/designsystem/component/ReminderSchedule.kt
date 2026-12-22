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

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.R
import kotlin.math.roundToInt

private const val MIN_WINDOW_HOUR = 0
private const val MAX_WINDOW_HOUR = 24

/** Hour of the day as read on a clock, for example 08:00. */
fun reminderHourText(hour: Int): String = "%02d:00".format(hour)

@Composable
fun reminderWindowText(startHour: Int, endHour: Int): String =
    stringResource(R.string.design_system_reminder_window, reminderHourText(startHour), reminderHourText(endHour))

/** Summary of a reminder schedule, for example "Every 2 hours, 08:00–22:00". */
@Composable
fun reminderScheduleText(hours: Int, startHour: Int, endHour: Int): String {
    val frequency = pluralStringResource(R.plurals.design_system_reminder_frequency, hours, hours)
    val window = reminderWindowText(startHour, endHour)
    return "$frequency, $window"
}

/** Hours of the day when reminders may come, from the start hour to the end hour. */
@Composable
fun ReminderWindowSlider(
    startHour: Int,
    endHour: Int,
    onWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = remember {
        RangeSliderState(
            startHour.toFloat(),
            endHour.toFloat(),
            MAX_WINDOW_HOUR - MIN_WINDOW_HOUR - 1,
            MIN_WINDOW_HOUR.toFloat()..MAX_WINDOW_HOUR.toFloat(),
        )
    }
    // Follows the stored window when it changes from outside the slider
    LaunchedEffect(startHour, endHour) {
        state.startValue = startHour.toFloat()
        state.endValue = endHour.toFloat()
    }
    val startInteraction = remember { MutableInteractionSource() }
    val endInteraction = remember { MutableInteractionSource() }
    val startLabel = stringResource(R.string.design_system_reminder_start)
    val endLabel = stringResource(R.string.design_system_reminder_end)
    Column(modifier = modifier) {
        RangeSlider(
            state = state,
            onValueChange = { range: ClosedFloatingPointRange<Float> ->
                val start = range.start.roundToInt().coerceIn(MIN_WINDOW_HOUR, MAX_WINDOW_HOUR - 1)
                val end = range.endInclusive.roundToInt().coerceIn(start + 1, MAX_WINDOW_HOUR)
                onWindowChanged(start, end)
            },
            startThumbInteractionSource = startInteraction,
            endThumbInteractionSource = endInteraction,
            startThumb = { _ ->
                SliderDefaults.Thumb(
                    interactionSource = startInteraction,
                    modifier = Modifier.semantics {
                        contentDescription = startLabel
                        stateDescription = reminderHourText(state.startValue.roundToInt())
                    },
                )
            },
            endThumb = { _ ->
                SliderDefaults.Thumb(
                    interactionSource = endInteraction,
                    modifier = Modifier.semantics {
                        contentDescription = endLabel
                        stateDescription = reminderHourText(state.endValue.roundToInt())
                    },
                )
            },
        )
        Text(
            text = reminderWindowText(startHour, endHour),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Frequency, window and the rule that stops reminders once the goal is reached. */
@Suppress("LongParameterList") // one callback per slider, as the other preference components
@Composable
fun ReminderScheduleSection(
    hours: Int,
    onHoursChanged: (Int) -> Unit,
    startHour: Int,
    endHour: Int,
    onWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ReminderFrequencySlider(hours = hours, onHoursChanged = onHoursChanged)
        Spacer(modifier = Modifier.height(16.dp))
        ReminderWindowSlider(startHour = startHour, endHour = endHour, onWindowChanged = onWindowChanged)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.design_system_reminder_stop_at_goal),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The [ReminderScheduleSection] as a row of an [H2GoListGroup]. */
@Suppress("LongParameterList") // same parameters as the section
@Composable
fun ReminderScheduleItem(
    hours: Int,
    onHoursChanged: (Int) -> Unit,
    startHour: Int,
    endHour: Int,
    onWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shapes.shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        ReminderScheduleSection(
            hours = hours,
            onHoursChanged = onHoursChanged,
            startHour = startHour,
            endHour = endHour,
            onWindowChanged = onWindowChanged,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
