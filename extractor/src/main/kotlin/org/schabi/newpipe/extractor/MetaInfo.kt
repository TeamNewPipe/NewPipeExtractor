/*
 * SPDX-FileCopyrightText: 2020-2022 NewPipe contributors <https://newpipe.net>
 * SPDX-FileCopyrightText: 2026 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.extractor

import java.io.Serializable
import java.net.URL
import org.schabi.newpipe.extractor.stream.Description

public class MetaInfo : Serializable {

    public var title: String = ""
    public var content: Description = Description.EMPTY_DESCRIPTION

    public val urls: List<URL>
        field = mutableListOf()

    public val urlTexts: List<String>
        field = mutableListOf()

    public fun addUrl(url: URL) {
        urls.add(url)
    }

    public fun addUrlText(urlText: String) {
        urlTexts.add(urlText)
    }
}
