package org.schabi.newpipe.extractor;

import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.channel.ChannelInfoItem;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem;
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultiInfoItemsCollectorTest {
    private static final int SERVICE_ID = 0;

    @Test
    void testDefaultCollectorsExtractBuiltInTypes() throws ParsingException {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(SERVICE_ID);

        final InfoItem streamItem = collector.extract(new StubStreamExtractor());
        final InfoItem channelItem = collector.extract(new StubChannelExtractor());
        final InfoItem playlistItem = collector.extract(new StubPlaylistExtractor());

        assertInstanceOf(StreamInfoItem.class, streamItem);
        assertInstanceOf(ChannelInfoItem.class, channelItem);
        assertInstanceOf(PlaylistInfoItem.class, playlistItem);
        assertEquals("Stream", streamItem.getName());
        assertEquals("Channel", channelItem.getName());
        assertEquals("Playlist", playlistItem.getName());
    }

    @Test
    void testUnregisteredAndNullExtractorThrow() {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(SERVICE_ID);

        assertThrows(IllegalArgumentException.class,
                () -> collector.extract(new CustomExtractor()));
        assertThrows(IllegalArgumentException.class,
                () -> collector.extract(null));
    }

    @Test
    void testRegisterCustomCollectorHandlesExtractErrorsAndReset() throws ParsingException {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(SERVICE_ID);
        final CustomCollector customCollector = new CustomCollector(SERVICE_ID);
        collector.registerCollector(CustomExtractor.class, customCollector);

        final InfoItem item = collector.extract(new CustomExtractor());
        assertEquals("Custom", item.getName());
        assertEquals(1, collector.getErrors().size());
        assertEquals("custom error", collector.getErrors().get(0).getMessage());

        collector.reset();
        assertTrue(collector.getErrors().isEmpty());
        assertTrue(customCollector.getErrors().isEmpty());
    }

    @Test
    void testRegisterCollectorRejectsNullArguments() {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(SERVICE_ID);
        final CustomCollector customCollector = new CustomCollector(SERVICE_ID);

        assertThrows(NullPointerException.class,
                () -> collector.registerCollector(null, customCollector));
        assertThrows(NullPointerException.class,
                () -> collector.registerCollector(CustomExtractor.class, null));
    }

    private static final class CustomExtractor implements InfoItemExtractor {
        @Override
        public String getName() {
            return "Custom";
        }

        @Override
        public String getUrl() {
            return "https://example.com/custom";
        }

        @Override
        public List<Image> getThumbnails() {
            return List.of();
        }
    }

    private static final class CustomCollector
            extends InfoItemsCollector<InfoItem, CustomExtractor> {
        CustomCollector(final int serviceId) {
            super(serviceId);
        }

        @Override
        public InfoItem extract(final CustomExtractor extractor) {
            addError(new ParsingException("custom error"));
            return new InfoItem(
                    InfoItem.InfoType.STREAM, getServiceId(),
                    extractor.getUrl(), extractor.getName()) {
            };
        }
    }

    private static final class StubStreamExtractor implements StreamInfoItemExtractor {
        @Override
        public StreamType getStreamType() {
            return StreamType.VIDEO_STREAM;
        }

        @Override
        public boolean isAd() {
            return false;
        }

        @Override
        public long getDuration() {
            return 10;
        }

        @Override
        public long getViewCount() {
            return 100;
        }

        @Override
        public String getUploaderName() {
            return "Uploader";
        }

        @Override
        public String getUploaderUrl() {
            return "https://example.com/uploader";
        }

        @Override
        public boolean isUploaderVerified() {
            return false;
        }

        @Override
        public String getTextualUploadDate() {
            return null;
        }

        @Override
        public DateWrapper getUploadDate() {
            return null;
        }

        @Override
        public String getName() {
            return "Stream";
        }

        @Override
        public String getUrl() {
            return "https://example.com/stream";
        }

        @Override
        public List<Image> getThumbnails() {
            return List.of();
        }
    }

    private static final class StubChannelExtractor implements ChannelInfoItemExtractor {
        @Override
        public String getDescription() {
            return "desc";
        }

        @Override
        public long getSubscriberCount() {
            return 50;
        }

        @Override
        public long getStreamCount() {
            return 5;
        }

        @Override
        public boolean isVerified() {
            return true;
        }

        @Override
        public String getName() {
            return "Channel";
        }

        @Override
        public String getUrl() {
            return "https://example.com/channel";
        }

        @Override
        public List<Image> getThumbnails() {
            return List.of();
        }
    }

    private static final class StubPlaylistExtractor implements PlaylistInfoItemExtractor {
        @Override
        public String getUploaderName() {
            return "Uploader";
        }

        @Override
        public String getUploaderUrl() {
            return "https://example.com/uploader";
        }

        @Override
        public boolean isUploaderVerified() {
            return false;
        }

        @Override
        public long getStreamCount() {
            return 3;
        }

        @Override
        public String getName() {
            return "Playlist";
        }

        @Override
        public String getUrl() {
            return "https://example.com/playlist";
        }

        @Override
        public List<Image> getThumbnails() {
            return List.of();
        }
    }
}
