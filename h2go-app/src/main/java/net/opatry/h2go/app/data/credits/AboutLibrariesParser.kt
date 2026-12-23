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

import com.mikepenz.aboutlibraries.Libs
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import net.opatry.h2go.settings.domain.Library
import net.opatry.h2go.settings.domain.License

/**
 * Reads the `aboutlibraries.json` blob the AboutLibraries Gradle plugin generates for the app,
 * through the AboutLibraries core parser, and adds the assets the plugin cannot see.
 */
class AboutLibrariesParser {

    fun parse(json: String): List<Library> {
        requireLicensesDeclared(json)
        val libs = Libs.Builder()
            .withJson(dropIncompleteLibraries(json))
            .build()
        val generated = libs.libraries.map { library ->
            Library(
                name = library.name,
                version = library.artifactVersion?.takeIf { it.isNotBlank() },
                description = library.description?.takeIf { it.isNotBlank() },
                provider = library.organization?.name?.takeIf { it.isNotBlank() }
                    ?: library.developers
                        .mapNotNull { it.name }
                        .filter { it.isNotBlank() }
                        .take(MAX_DEVELOPERS)
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(", "),
                website = library.website?.takeIf { it.isNotBlank() } ?: DEFAULT_WEBSITE,
                licenses = library.licenses.map { license -> License(name = license.name, url = license.url) },
            )
        }
        return generated + handCredited
    }

    // The core parser silently drops a library whose license is missing from the blob: fail instead, so the license gets listed.
    private fun requireLicensesDeclared(json: String) {
        val root = Json.parseToJsonElement(json).jsonObject
        val declared = root["licenses"]?.let { it as? JsonObject }?.keys.orEmpty()
        root["libraries"]?.jsonArray?.filterIsInstance<JsonObject>()?.forEach { library ->
            val name = library.string("name") ?: library.string("uniqueId")
            (library["licenses"] as? JsonArray).orEmpty().forEach { hash ->
                val key = (hash as? JsonPrimitive)?.contentOrNull
                check(key != null && key in declared) {
                    "License '$key' of '$name' is not declared in aboutlibraries.json: add it to license_config"
                }
            }
        }
    }

    // The core parser aborts the whole blob when one row lacks a name or an id, so incomplete rows are dropped first.
    private fun dropIncompleteLibraries(json: String): String {
        val root = Json.parseToJsonElement(json).jsonObject
        val libraries = root["libraries"]?.jsonArray ?: return json
        val complete = libraries.filterIsInstance<JsonObject>().filter { library ->
            library.string("name")?.isNotBlank() == true && library.string("uniqueId") != null
        }
        return Json.encodeToString(
            JsonObject.serializer(),
            JsonObject(root + ("libraries" to JsonArray(complete))),
        )
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private val handCredited = listOf(
        Library(
            name = "Lucide",
            version = null,
            description = "Icons",
            provider = "Lucide",
            website = LUCIDE_URL,
            licenses = listOf(License("ISC License", ISC_URL)),
        ),
        Library(
            name = "M PLUS Rounded 1c",
            version = null,
            description = "Font",
            provider = null,
            website = GOOGLE_FONTS_URL,
            licenses = listOf(License("SIL Open Font License 1.1", OFL_URL)),
        ),
        Library(
            name = "Nunito Sans",
            version = null,
            description = "Font",
            provider = null,
            website = GOOGLE_FONTS_URL,
            licenses = listOf(License("SIL Open Font License 1.1", OFL_URL)),
        ),
    )

    private companion object {
        const val DEFAULT_WEBSITE = "https://search.maven.org/"
        const val GOOGLE_FONTS_URL = "https://fonts.google.com"
        const val LUCIDE_URL = "https://lucide.dev"
        const val ISC_URL = "https://spdx.org/licenses/ISC.html"
        const val OFL_URL = "https://openfontlicense.org"
        const val MAX_DEVELOPERS = 3
    }
}
