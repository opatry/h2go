/*
 * Copyright (c) 2026 Olivier Patry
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

package net.opatry.h2go.diagnostics

/**
 * Where the app reports what the user did, which screen they are on, and the errors it caught and recovered from.
 *
 * Attributes are short identifiers and counts, never glass volumes, dates or free text: the reports leave the device.
 */
interface AppLogger {
    /** A user action, such as `"glass_added"`. */
    fun event(name: String, attributes: Map<String, String> = emptyMap())

    /** The screen now in front of the user, such as `"Today"`. */
    fun screen(name: String)

    /** An error the app caught and carried on from. [where] names the code path, such as `"onboarding.save"`. */
    fun nonFatal(error: Throwable, where: String)
}

/** One line describing an event, for logs and breadcrumbs: `name key=value ...`. */
fun formatEvent(name: String, attributes: Map<String, String>): String = buildString {
    append(name)
    attributes.forEach { (key, value) -> append(' ').append(key).append('=').append(value) }
}
