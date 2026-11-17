/*
 * SPDX-FileCopyrightText: 2020-2023 NewPipe contributors <https://newpipe.net>
 * SPDX-FileCopyrightText: 2026 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.extractor

import java.io.Serializable

public class Page(
    public val url: String?,
    public val id: String?,
    public val ids: List<String>?,
    public val cookies: Map<String, String>?,
    public val body: ByteArray?
) : Serializable {

    public constructor(url: String?) : this(
        url = url,
        id = null,
        ids = null,
        cookies = null,
        body = null
    )

    public constructor(url: String?, id: String?) : this(
        url = url,
        id = id,
        ids = null,
        cookies = null,
        body = null
    )

    public constructor(url: String?, id: String?, body: ByteArray?) : this(
        url = url,
        id = id,
        ids = null,
        cookies = null,
        body = body
    )

    public constructor(url: String?, body: ByteArray?) : this(
        url = url,
        id = null,
        ids = null,
        cookies = null,
        body = body
    )

    public constructor(url: String?, cookies: Map<String, String>?) : this(
        url = url,
        id = null,
        ids = null,
        cookies = cookies,
        body = null
    )

    public constructor(ids: List<String>?) : this(
        url = null,
        id = null,
        ids = ids,
        cookies = null,
        body = null
    )

    public constructor(ids: List<String>?, cookies: Map<String, String>?) : this(
        url = null,
        id = null,
        ids = ids,
        cookies = cookies,
        body = null
    )

    public companion object {

        @JvmStatic
        public fun isValid(page: Page?): Boolean {
            return page != null && (!page.url.isNullOrEmpty() || !page.ids.isNullOrEmpty())
        }
    }
}
