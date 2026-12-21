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

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import net.opatry.h2go.settings.domain.Library
import net.opatry.h2go.settings.domain.License

/**
 * Reads the `aboutlibraries.json` blob the AboutLibraries Gradle plugin generates for the app,
 * and adds the assets the plugin cannot see.
 */
class AboutLibrariesParser {

    fun parse(json: String): List<Library> {
        val blob = Json { ignoreUnknownKeys = true }.decodeFromString<Blob>(json)
        val generated = blob.libraries.mapNotNull { library ->
            library.name?.takeIf { it.isNotBlank() }?.let { name -> library.toLibrary(name, blob.licenses) }
        }
        return generated + handCredited
    }

    private fun BlobLibrary.toLibrary(name: String, licenses: Map<String, BlobLicense>) = Library(
        name = name,
        version = artifactVersion?.takeIf { it.isNotBlank() },
        description = description?.takeIf { it.isNotBlank() },
        provider = organization?.name?.takeIf { it.isNotBlank() }
            ?: developers
                .mapNotNull { it.name }
                .filter { it.isNotBlank() }
                .take(MAX_DEVELOPERS)
                .takeIf { it.isNotEmpty() }
                ?.joinToString(", "),
        website = website?.takeIf { it.isNotBlank() } ?: DEFAULT_WEBSITE,
        licenses = this.licenses.map { hash ->
            val license = licenses[hash]
            License(name = license?.name ?: hash, url = license?.url)
        },
    )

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

    @Serializable
    private data class Blob(
        val libraries: List<BlobLibrary> = emptyList(),
        val licenses: Map<String, BlobLicense> = emptyMap(),
    )

    @Serializable
    private data class BlobLibrary(
        val uniqueId: String? = null,
        val name: String? = null,
        val artifactVersion: String? = null,
        val description: String? = null,
        val website: String? = null,
        val organization: BlobNamed? = null,
        val developers: List<BlobNamed> = emptyList(),
        val licenses: List<String> = emptyList(),
    )

    @Serializable
    private data class BlobNamed(val name: String? = null)

    @Serializable
    private data class BlobLicense(val name: String? = null, val url: String? = null)

    private companion object {
        const val DEFAULT_WEBSITE = "https://search.maven.org/"
        const val GOOGLE_FONTS_URL = "https://fonts.google.com"
        const val LUCIDE_URL = "https://lucide.dev"
        const val ISC_URL = "https://spdx.org/licenses/ISC.html"
        const val OFL_URL = "https://openfontlicense.org"
        const val MAX_DEVELOPERS = 3
    }
}
