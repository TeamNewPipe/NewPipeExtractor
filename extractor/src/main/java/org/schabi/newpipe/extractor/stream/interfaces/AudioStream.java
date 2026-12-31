// SPDX-Copyright: 2026 NewPipe Extractor contributors <team@newpipe.net>
// SPDX-License-Identifier: GPL-3.0-or-later

package org.schabi.newpipe.extractor.stream.interfaces;

import org.schabi.newpipe.extractor.stream.interfaces.base.BaseAudioStream;

/**
 * Interface representing an audio stream.
 *
 * <p>
 * See {@link BaseAudioStream} and {@link DemuxedStream} for available methods.
 * </p>
 */
public interface AudioStream extends BaseAudioStream, DemuxedStream {
}
