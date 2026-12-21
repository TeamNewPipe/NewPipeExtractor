// SPDX-Copyright: 2026 NewPipe Extractor contributors <team@newpipe.net>
// SPDX-License-Identifier: GPL-3.0-or-later

package org.schabi.newpipe.extractor.stream;

/**
 * Enum representing the different streaming protocols.
 */
public enum StreamingProtocol {

    /**
     * Protocol where requests points to a single file, whether they are ranged.
     */
    PROGRESSIVE,

    /**
     * Delivery Adaptive Streaming over HTTP.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Dynamic_Adaptive_Streaming_over_HTTP">
     * https://en.wikipedia.org/wiki/Dynamic_Adaptive_Streaming_over_HTTP</a>
     */
    DASH,

    /**
     * HTTP Live Streaming.
     *
     * @see <a href="https://en.wikipedia.org/wiki/HTTP_Live_Streaming">
     * https://en.wikipedia.org/wiki/HTTP_Live_Streaming</a>
     */
    HLS,

    /**
     * YouTube's Server-side Adaptive Bitrate (SABR) protocol.
     *
     * <p>
     * Unlike the URI-based protocols above, SABR streams are delivered by a stateful session:
     * the client sends protobuf requests to an endpoint and receives a stream of media parts.
     * The stream still exposes an HTTP delivery source for that endpoint, but its URL cannot
     * be opened as a media file.
     * </p>
     */
    SABR,

    /**
     * A custom, service specific delivery protocol.
     */
    CUSTOM
}
