package org.schabi.newpipe.extractor.services.youtube.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.schabi.newpipe.extractor.ServiceList.YouTube;

import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.services.DefaultStreamExtractorTest;
import org.schabi.newpipe.extractor.services.youtube.InitYoutubeTest;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

/**
 * Test for a video made for kids, which the {@code VISIONOS} client answers as unplayable and
 * which is so extracted with the {@code IOS_PRODUCER} client.
 */
public class YoutubeStreamExtractorMadeForKidsTest extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
    static final String ID = "_WVvPDwCT9g";
    static final String URL = YoutubeStreamExtractorDefaultTest.BASE_URL + ID;
    private static final String IOS_PRODUCER_URL_PARAMETER = "&c=IOS_PRODUCER";

    @Override
    protected StreamExtractor createExtractor() throws Exception {
        return YouTube.getStreamExtractor(URL);
    }

    // @formatter:off
    @Override public StreamingService expectedService() { return YouTube; }
    @Override public String expectedName() { return "Carlita -\"Ride\" Lyric Video | GABBY'S DOLLHOUSE | Netflix"; }
    @Override public String expectedId() { return ID; }
    @Override public String expectedUrlContains() { return URL; }
    @Override public String expectedOriginalUrlContains() { return URL; }

    @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
    @Override public String expectedUploaderName() { return "Gabby's Dollhouse"; }
    @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UC_jCXm9x_z9_kp8DNbIs6mQ"; }
    @Override public boolean expectedUploaderVerified() { return true; }
    @Override public long expectedUploaderSubscriberCountAtLeast() { return 3_000_000; }
    @Override public List<String> expectedDescriptionContains() { return Arrays.asList("Carlita", "Netflix"); }
    @Override public long expectedLength() { return 158; }
    @Override public long expectedViewCountAtLeast() { return 3_400_000; }
    @Nullable @Override public String expectedUploadDate() { return "2021-08-04 16:59:47.000"; }
    @Nullable @Override public String expectedTextualUploadDate() { return "2021-08-04T09:59:47-07:00"; }
    @Override public long expectedLikeCountAtLeast() { return 4000; }
    @Override public long expectedDislikeCountAtLeast() { return -1; }
    // The IOS_PRODUCER client returns neither captions nor storyboards
    @Override public boolean expectedHasSubtitles() { return false; }
    @Override public boolean expectedHasFrames() { return false; }
    @Override public String expectedLicence() { return YoutubeStreamExtractorDefaultTest.YOUTUBE_LICENCE; }
    @Override public String expectedCategory() { return "Entertainment"; }
    @Override public List<String> expectedTags() {
        return Arrays.asList("Rhyme Time Town", "netflix", "nursery rhymes",
                "nursery rhyme characters", "daisy and cole", "gabby & friends",
                "gabby's dollhouse", "gabby and friends", "lyric video", "gabby's dollhouse music",
                "carlita", "cat of the day", "word of the day");
    }
    // @formatter:on

    @Test
    void testVideoOnlyStreamsComeFromIosProducerClient() throws Exception {
        final List<VideoStream> videoOnlyStreams = extractor().getVideoOnlyStreams();
        assertFalse(videoOnlyStreams.isEmpty());

        for (final VideoStream stream : videoOnlyStreams) {
            assertTrue(stream.getContent().contains(IOS_PRODUCER_URL_PARAMETER),
                    "Not an IOS_PRODUCER streaming URL: " + stream.getContent());
            // This client only returns H.264 streams
            assertEquals(MediaFormat.MPEG_4, stream.getFormat());
        }

        assertTrue(videoOnlyStreams.stream().anyMatch(stream -> stream.getHeight() >= 720),
                "No video stream of at least 720p");
    }

    @Test
    void testAudioStreamsComeFromIosProducerClient() throws Exception {
        final List<AudioStream> audioStreams = extractor().getAudioStreams();
        assertFalse(audioStreams.isEmpty());

        for (final AudioStream stream : audioStreams) {
            assertTrue(stream.getContent().contains(IOS_PRODUCER_URL_PARAMETER),
                    "Not an IOS_PRODUCER streaming URL: " + stream.getContent());
            // This client only returns AAC streams
            assertEquals(MediaFormat.M4A, stream.getFormat());
        }
    }
}
