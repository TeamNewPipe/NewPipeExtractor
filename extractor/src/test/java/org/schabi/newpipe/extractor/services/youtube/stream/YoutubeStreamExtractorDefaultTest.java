/*
 * Created by Christian Schabesberger on 30.12.15.
 *
 * Copyright (C) 2015 Christian Schabesberger <chris.schabesberger@mailbox.org>
 * YoutubeVideoExtractorDefault.java is part of NewPipe Extractor.
 *
 * NewPipe Extractor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * NewPipe Extractor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with NewPipe Extractor. If not, see <https://www.gnu.org/licenses/>.
 */

package org.schabi.newpipe.extractor.services.youtube.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.schabi.newpipe.extractor.ServiceList.YouTube;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.InitNewPipeTest;
import org.schabi.newpipe.extractor.MetaInfo;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException;
import org.schabi.newpipe.extractor.exceptions.PaidContentException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.exceptions.PrivateContentException;
import org.schabi.newpipe.extractor.exceptions.YoutubeMusicPremiumContentException;
import org.schabi.newpipe.extractor.services.DefaultSimpleExtractorTest;
import org.schabi.newpipe.extractor.services.DefaultStreamExtractorTest;
import org.schabi.newpipe.extractor.services.youtube.InitYoutubeTest;
import org.schabi.newpipe.extractor.services.youtube.YoutubeTestsUtils;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.AudioTrackType;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamSegment;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.annotation.Nullable;

public class YoutubeStreamExtractorDefaultTest {
    static final String BASE_URL = "https://www.youtube.com/watch?v=";
    public static final String YOUTUBE_LICENCE = "YouTube licence";

    public static class NotAvailable {

        void initNewPipe(final String useCase) {
            InitNewPipeTest.initNewPipe(this.getClass(), useCase);
            YoutubeTestsUtils.ensureStateless();
        }

        /**
         * <p>
         * Geo-restricted in the following countries according to
         * <a href="https://tools.watannetwork.com/blocked#url=3i_taK5yQZo">
         *     Watan Network Restrictions Checker</a>.
         * </p>
         * <ul>
         *     <li> IQ - Iraq</li>
         *     <li> JO - Jordan</li>
         *     <li> KW - Kuwait</li>
         *     <li> LB - Lebanon</li>
         *     <li> LY - Libya</li>
         *     <li> MA - Morocco</li>
         *     <li> OM - Oman</li>
         *     <li> PS - Palestine</li>
         *     <li> QA - Qatar</li>
         *     <li> SA - Saudi Arabia</li>
         *     <li> SY - Syria</li>
         *     <li> TN - Tunisia</li>
         *     <li> YE - Yemen</li>
         * </ul>
         * <p>
         *     Make sure to use a VPN to one of these locations for recording this mock!
         *     Oman causes GeographicRestrictionException.
         * </p>
         */
        @Test
        void geoRestrictedContent() throws Exception {
            initNewPipe("restricted");

            final StreamExtractor extractor =
                    YouTube.getStreamExtractor(BASE_URL + "3i_taK5yQZo");
            assertThrows(GeographicRestrictionException.class, extractor::fetchPage);
        }

        @Test
        void nonExistentFetch() throws Exception {
            initNewPipe("nonExistent");

            final StreamExtractor extractor =
                    YouTube.getStreamExtractor(BASE_URL + "don-t-exist");
            assertThrows(ParsingException.class, extractor::fetchPage);
        }

        @Test
        void invalidId() throws Exception {
            initNewPipe("invalidId");

            final StreamExtractor extractor =
                    YouTube.getStreamExtractor(BASE_URL + "INVALID_ID_INVALID_ID");
            assertThrows(ParsingException.class, extractor::fetchPage);
        }

        @Test
        void paidContent() throws Exception {
            initNewPipe("paidContent");

            final StreamExtractor extractor =
                    YouTube.getStreamExtractor(BASE_URL + "ayI2iBwGdxw");
            assertThrows(PaidContentException.class, extractor::fetchPage);
        }

        @Test
        void privateContent() throws Exception {
            initNewPipe("privateContent");

            final StreamExtractor extractor =
                    YouTube.getStreamExtractor(BASE_URL + "8VajtrESJzA");
            assertThrows(PrivateContentException.class, extractor::fetchPage);
        }

        @Test
        void youtubeMusicPremiumContent() throws Exception {
            initNewPipe("musicPremiumContent");

            final StreamExtractor extractor =
                    YouTube.getStreamExtractor(BASE_URL + "sMJ8bRN2dak");
            assertThrows(YoutubeMusicPremiumContentException.class, extractor::fetchPage);
        }
    }

    public static class DescriptionTestPewdiepie extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
        private static final String ID = "7PIMiDcwNvc";
        private static final int TIMESTAMP = 7483;
        private static final String URL = BASE_URL + ID + "&t=" + TIMESTAMP + "s";

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "Marzia & Felix - Wedding 19.08.2019"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "PewDiePie"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UC-lHJZR3Gqxm24_Vd_AJ5Yw"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 100_000_000; }
        @Override public List<String> expectedDescriptionContains() {
            return Arrays.asList("https://www.youtube.com/channel/UC7l23W7gFi4Uho6WSzckZRA",
                    "https://www.handcraftpictures.com/");
        }
        @Override public boolean expectedUploaderVerified() { return true; }
        @Override public long expectedLength() { return 381; }
        @Override public long expectedTimestamp() { return TIMESTAMP; }
        @Override public long expectedViewCountAtLeast() { return 26682500; }
        @Nullable @Override public String expectedUploadDate() { return "2019-08-24 15:39:57.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2019-08-24T08:39:57-07:00"; }
        @Override public long expectedLikeCountAtLeast() { return 5212900; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public int expectedStreamSegmentsCount() { return 0; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "Entertainment"; }
        // @formatter:on
    }

    public static class DescriptionTestUnboxing extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
        private static final String ID = "cV5TjZCJkuA";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "This Smartphone Changes Everything..."; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return URL; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "Unbox Therapy"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UCsTcErHg8oDvUnTzoqsYeNw"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 18_000_000; }
        @Override public List<String> expectedDescriptionContains() {
            return Arrays.asList("https://www.youtube.com/watch?v=X7FLCHVXpsA&amp;list=PL7u4lWXQ3wfI_7PgX0C-VTiwLeu0S4v34",
                    "https://www.youtube.com/watch?v=Lqv6G0pDNnw&amp;list=PL7u4lWXQ3wfI_7PgX0C-VTiwLeu0S4v34",
                    "https://www.youtube.com/watch?v=XxaRBPyrnBU&amp;list=PL7u4lWXQ3wfI_7PgX0C-VTiwLeu0S4v34",
                    "https://www.youtube.com/watch?v=U-9tUEOFKNU&amp;list=PL7u4lWXQ3wfI_7PgX0C-VTiwLeu0S4v34");
        }
        @Override public long expectedLength() { return 434; }
        @Override public long expectedViewCountAtLeast() { return 21229200; }
        @Nullable @Override public String expectedUploadDate() { return "2018-06-19 19:41:34.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2018-06-19T12:41:34-07:00"; }
        @Override public long expectedLikeCountAtLeast() { return 340100; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public boolean expectedUploaderVerified() { return true; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "Science & Technology"; }
        @Override public List<String> expectedTags() {
            return Arrays.asList("2018", "8 plus", "apple", "apple iphone", "apple iphone x", "best", "best android",
                    "best smartphone", "cool gadgets", "find", "find x", "find x review", "find x unboxing", "findx",
                    "galaxy s9", "galaxy s9+", "hands on", "iphone 8", "iphone 8 plus", "iphone x", "new iphone", "nex",
                    "oneplus 6", "oppo", "oppo find x", "oppo find x hands on", "oppo find x review",
                    "oppo find x unboxing", "oppo findx", "pixel 2 xl", "review", "samsung", "samsung galaxy",
                    "samsung galaxy s9", "smartphone", "unbox therapy", "unboxing", "vivo", "vivo apex", "vivo nex");
        }
        // @formatter:on
    }

    @Disabled("Broken, as we cannot extract videos made for kids for now and this is one of them")
    public static class RatingsDisabledTest extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
        private static final String ID = "it3OtbTxQk0";
        private static final int TIMESTAMP = 17;
        private static final String URL = BASE_URL + ID + "&t=" + TIMESTAMP;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "Introduction to Doodle for Google 2023"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "GoogleDoodles"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UCdq61m8s_48EhJ5OM_MCeGw"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 2200000; }
        @Override public List<String> expectedDescriptionContains() { return Arrays.asList("Doodle", "Google", "video"); }
        @Override public long expectedLength() { return 145; }
        @Override public long expectedTimestamp() { return TIMESTAMP; }
        @Override public long expectedViewCountAtLeast() { return 40000; }
        @Nullable @Override public String expectedUploadDate() { return "2023-01-13 21:53:57.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2023-01-13T13:53:57-08:00"; }
        @Override public long expectedLikeCountAtLeast() { return -1; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "Education"; }
        // @formatter:on
    }

    public static class StreamSegmentsTestTagesschau extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
        // StreamSegment example with single macro-makers panel
        private static final String ID = "KI7fMGRg0Wk";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "tagesschau 20:00 Uhr, 17.03.2021"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "tagesschau"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UC5NOEUbkLheQcaaRldYW5GA"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 1_000_000; }
        @Override public boolean expectedUploaderVerified() { return true; }
        @Override public List<String> expectedDescriptionContains() {
            return Arrays.asList("Themen der Sendung", "07:15", "Wetter", "Sendung nachträglich bearbeitet");
        }
        @Override public long expectedLength() { return 953; }
        @Override public long expectedViewCountAtLeast() { return 270000; }
        @Nullable @Override public String expectedUploadDate() { return "2021-03-17 19:56:59.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2021-03-17T12:56:59-07:00"; }
        @Override public long expectedLikeCountAtLeast() { return 2300; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public int expectedStreamSegmentsCount() { return 13; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "News & Politics"; }
        // @formatter:on

        @Test
        void testStreamSegment0() throws Exception {
            final StreamSegment segment = extractor().getStreamSegments().get(0);
            assertEquals(0, segment.getStartTimeSeconds());
            assertEquals(false, segment.isAutoGenerated());
            assertEquals("Guten Abend", segment.getTitle());
            assertEquals(BASE_URL + ID + "?t=0", segment.getUrl());
            assertNotNull(segment.getPreviewUrl());
        }

        @Test
        void testStreamSegment3() throws Exception {
            final StreamSegment segment = extractor().getStreamSegments().get(3);
            assertEquals(224, segment.getStartTimeSeconds());
            assertEquals(false, segment.isAutoGenerated());
            assertEquals("Pandemie dämpft Konjunkturprognose für 2021", segment.getTitle());
            assertEquals(BASE_URL + ID + "?t=224", segment.getUrl());
            assertNotNull(segment.getPreviewUrl());
        }
    }

    public static class StreamSegmentsTestMaiLab extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
        // StreamSegment example with macro-makers panel and transcription panel
        private static final String ID = "ud9d5cMDP_0";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "Vitamin D wissenschaftlich gepr\u00fcft"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "MAITHINK X"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UCyHDQ5C6z1NDmJ4g6SerW8g"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 1_400_000; }
        @Override public List<String> expectedDescriptionContains()  {return Arrays.asList("Vitamin", "2:44", "Was ist Vitamin D?");}
        @Override public boolean expectedUploaderVerified() { return true; }
        @Override public long expectedLength() { return 1010; }
        @Override public long expectedViewCountAtLeast() { return 815500; }
        @Nullable @Override public String expectedUploadDate() { return "2020-11-19 05:30:01.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2020-11-18T21:30:01-08:00"; }
        @Override public long expectedLikeCountAtLeast() { return 48500; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public int expectedStreamSegmentsCount() { return 7; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "Science & Technology"; }
        @Override public List<String> expectedTags() {
            return Arrays.asList("Diabetes", "Erkältung", "Gesundheit", "Immunabwehr", "Immunsystem", "Infektion",
                    "Komisch alles chemisch", "Krebs", "Lab", "Lesch", "Mai", "Mai Thi", "Mai Thi Nguyen-Kim",
                    "Mangel", "Nahrungsergänzungsmittel", "Nguyen", "Nguyen Kim", "Nguyen-Kim", "Quarks", "Sommer",
                    "Supplemente", "Supplements", "Tabletten", "Terra X", "TerraX", "The Secret Life Of Scientists",
                    "Tropfen", "Vitamin D", "Vitamin-D-Mangel", "Vitamine", "Winter", "einnehmen", "maiLab", "nehmen",
                    "supplementieren", "Überdosis", "Überschuss");
        }
        // @formatter:on

        @Test
        void testStreamSegment() throws Exception {
            final StreamSegment segment = extractor().getStreamSegments().get(1);
            assertEquals(164, segment.getStartTimeSeconds());
            assertEquals("Was ist Vitamin D?", segment.getTitle());
            assertEquals(BASE_URL + ID + "?t=164", segment.getUrl());
            assertNotNull(segment.getPreviewUrl());
        }

        @Override
        @Test
        @Disabled("encoding problem")
        public void testName() {}

        @Override
        @Test
        @Disabled("encoding problem")
        public void testTags() {}
    }

    public static class StreamSegmentsTestAutoChapters extends DefaultStreamExtractorTest
            implements InitYoutubeTest {
        // StreamSegment example with YouTube's auto-generated chapters
        // (the description itself contains no timestamps)
        private static final String ID = "lMFwPh0GkBQ";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "The book that helps you achieve EVERYTHING!"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "Audiobooks Empowerment"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UCkoctTfFBuT2o0qyC8fZuTQ"; }
        @Nullable @Override public String expectedUploadDate() { return "2024-06-16 18:07:00.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2024-06-16T11:07:00-07:00"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 60_000; }
        @Override public List<String> expectedDescriptionContains() { return Arrays.asList("Subscribe", "Audiobooks"); }
        @Override public long expectedLength() { return 1986; } // 33:06
        @Override public long expectedViewCountAtLeast() { return 500_000; }
        @Override public long expectedLikeCountAtLeast() { return 14_000; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public int expectedStreamSegmentsCount() { return 10; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "People & Blogs"; }
        // @formatter:on

        @Test
        void testStreamSegment0() throws Exception {
            final StreamSegment segment = extractor().getStreamSegments().get(0);
            assertEquals(0, segment.getStartTimeSeconds());
            assertEquals(true, segment.isAutoGenerated());
            assertEquals("The secret in your pocket", segment.getTitle());
            assertEquals(BASE_URL + ID + "?t=0", segment.getUrl());
            // note: auto-generated chapters may have no preview image,
            // so don't copy Tagesschau's assertNotNull(getPreviewUrl()) here
        }

        @Test
        void testStreamSegment1() throws Exception {
            final StreamSegment segment = extractor().getStreamSegments().get(1);
            assertEquals(122, segment.getStartTimeSeconds());
            assertEquals(true, segment.isAutoGenerated());
            assertEquals("Searching for the answer", segment.getTitle());
            assertEquals(BASE_URL + ID + "?t=122", segment.getUrl());
        }
    }

    public static class PublicBroadcasterTest extends DefaultStreamExtractorTest
            implements InitYoutubeTest {
        private static final String ID = "cJ9to6EmElQ";
        private static final int TIMESTAMP = 0;
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "Merci pour les 3 millions d'abonnés \uD83C\uDF89| ARTE"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "ARTE"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UCwI-JbGNsojunnHbFAc0M4Q"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 3_000_000; }
        @Override public List<String> expectedDescriptionContains() { return Arrays.asList("sommets", "fans", "cadeau"); }
        @Override public long expectedLength() { return 45; }
        @Override public long expectedTimestamp() { return TIMESTAMP; }
        @Override public long expectedViewCountAtLeast() { return 20_000; }
        @Nullable @Override public String expectedUploadDate() { return "2023-07-07 15:30:08.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2023-07-07T08:30:08-07:00"; }
        @Override public long expectedLikeCountAtLeast() { return 1000; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public List<MetaInfo> expectedMetaInfo() throws MalformedURLException {
            return Collections.singletonList(new MetaInfo(
                    "",
                    new Description("Arte is a French/German public broadcast service.", Description.Type.PLAIN_TEXT),
                    List.of(new URL("https://en.wikipedia.org/wiki/Arte?wprov=yicw1")),
                    List.of("Wikipedia")
            ));
        }
        @Override public boolean expectedUploaderVerified() { return true; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "News & Politics"; }
        @Override public List<String> expectedTags() {
            return Arrays.asList("arte", "arte 3 millions", "arte remerciement",
                    "documentaire arte", "arte documentaire", "fan d'arte", "arte youtube");
        }
        // @formatter:on
    }

    public static class LicensedDoctorTest extends DefaultStreamExtractorTest
            implements InitYoutubeTest {
        private static final String ID = "rCAS2eD-mcw";
        private static final int TIMESTAMP = 0;
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        // @formatter:off
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "Laryngeal Mask Airway (LMA) insertion | ESSENTIAL TECHNIQUES for standard patients"; }
        @Override public String expectedId() { return ID; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "ABCs of Anaesthesia"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UCs1fy2n5Ey0c9VZRBL7UCsg"; }
        @Override public long expectedUploaderSubscriberCountAtLeast() { return 200_000; }
        @Override public List<String> expectedDescriptionContains() { return Arrays.asList("https://www.facebook.com/groups/2082807131964430", "LMA"); }
        @Override public long expectedLength() { return 343; }
        @Override public long expectedTimestamp() { return TIMESTAMP; }
        @Override public long expectedViewCountAtLeast() { return 60_000; }
        @Nullable @Override public String expectedUploadDate() { return "2022-07-03 11:00:25.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2022-07-03T04:00:25-07:00"; }
        @Override public long expectedLikeCountAtLeast() { return 800; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public List<MetaInfo> expectedMetaInfo() throws MalformedURLException {
            return Collections.singletonList(new MetaInfo(
                    "",
                    new Description("From a licensed doctor in Australia", Description.Type.PLAIN_TEXT),
                    List.of(new URL("https://support.google.com/youtube/answer/9795167")),
                    List.of("Learn more about how experts define health sources")
            ));
        }
        @Override public boolean expectedUploaderVerified() { return true; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public String expectedCategory() { return "Education"; }
        @Override public List<String> expectedTags() {
            return Arrays.asList("ANZCA", "Anaesthesia", "FANZCA", "LMA", "Vortex", "abcs of anaesthesia",
                    "airway", "anaesthesiology", "anaesthetics", "anaesthetist", "anesthesia", "anesthesiologist",
                    "anesthesiology", "anesthetics", "anesthetist", "bag", "basics", "cannula insertion technique",
                    "cannulation procedure", "cannulation tips and tricks", "cico", "classic", "cuff", "das",
                    "difficult airway", "igel", "intravenous cannula insertion", "intubation", "laryngeal", "mask",
                    "medical", "medicine", "nurse", "oxygenation", "procedure", "proseal", "student", "supreme",
                    "technique", "tips", "venepuncture", "ventilation");
        }
        // @formatter:on
    }

    public static class NoVisualMetadataVideoTest extends DefaultStreamExtractorTest
        implements InitYoutubeTest {
        // Video without visual metadata on YouTube clients (video title, upload date, channel name,
        // comments, ...)
        private static final String ID = "An8vtD1FDqs";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        @Override public StreamType expectedStreamType() { return StreamType.VIDEO_STREAM; }
        @Override public String expectedUploaderName() { return "Makani"; }
        @Override public String expectedUploaderUrl() { return "https://www.youtube.com/channel/UC-iMZJ8NppwT2fLwzFWJKOQ"; }
        @Override public List<String> expectedDescriptionContains() { return Arrays.asList("Makani", "prototype", "rotors"); }
        @Override public long expectedLength() { return 175; }
        @Override public long expectedViewCountAtLeast() { return 88_000; }
        @Nullable @Override public String expectedUploadDate() { return "2017-05-16 14:50:53.000"; }
        @Nullable @Override public String expectedTextualUploadDate() { return "2017-05-16T07:50:53-07:00"; }
        @Override public long expectedLikeCountAtLeast() { return -1; }
        @Override public long expectedDislikeCountAtLeast() { return -1; }
        @Override public StreamingService expectedService() { return YouTube; }
        @Override public String expectedName() { return "Makani’s first commercial-scale energy kite"; }
        @Override public String expectedId() { return "An8vtD1FDqs"; }
        @Override public String expectedUrlContains() { return BASE_URL + ID; }
        @Override public String expectedOriginalUrlContains() { return URL; }
        @Override public String expectedCategory() { return "Science & Technology"; }
        @Override public String expectedLicence() { return YOUTUBE_LICENCE; }
        @Override public List<String> expectedTags() {
            return Arrays.asList("Makani", "Moonshot", "Moonshot Factory", "Prototyping",
                    "california", "california wind", "clean", "clean energy", "climate change",
                    "climate crisis", "energy", "energy kite", "google", "google x", "green",
                    "green energy", "kite", "kite power", "kite power solutions",
                    "kite power systems", "makani power", "power", "renewable", "renewable energy",
                    "renewable energy engineering", "renewable energy projects",
                    "renewable energy sources", "renewables", "solutions", "tech", "technology",
                    "turbine", "wind", "wind energy", "wind power", "wind turbine", "windmill");
        }

        @Test
        @Override
        public void testSubscriberCount() {
            assertThrows(ParsingException.class, () -> extractor().getUploaderSubscriberCount());
        }

        @Test
        @Override
        public void testLikeCount() {
            assertThrows(ParsingException.class, () -> extractor().getLikeCount());
        }

        @Test
        @Override
        public void testUploaderAvatars() {
            assertThrows(ParsingException.class, () -> extractor().getUploaderAvatars());
        }
    }

    public static class UnlistedTest extends DefaultSimpleExtractorTest<YoutubeStreamExtractor>
        implements InitYoutubeTest {

        @Override
        protected YoutubeStreamExtractor createExtractor() throws Exception {
            return (YoutubeStreamExtractor) YouTube
                .getStreamExtractor("https://www.youtube.com/watch?v=tjz2u2DiveM");
        }

        @Test
        void testGetUnlisted() {
            assertEquals(StreamExtractor.Privacy.UNLISTED, extractor().getPrivacy());
        }
    }

    public static class CCLicensed extends DefaultSimpleExtractorTest<StreamExtractor>
        implements InitYoutubeTest {
        private static final String ID = "M4gD1WSo5mA";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        @Test
        void testGetLicence() throws ParsingException {
            assertEquals("Creative Commons Attribution licence (reuse allowed)", extractor().getLicence());
        }
    }

    public static class AudioTrackLanguage extends DefaultSimpleExtractorTest<StreamExtractor>
        implements InitYoutubeTest {

        private static final String ID = "kX3nB4PpJko";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        @Test
        void testCheckAudioStreams() throws Exception {
            final List<AudioStream> audioStreams = extractor().getAudioStreams();
            assertFalse(audioStreams.isEmpty());

            for (final AudioStream stream : audioStreams) {
                assertNotNull(stream.getAudioTrackName());
            }

            assertTrue(audioStreams.stream()
                    .anyMatch(audioStream ->
                            "English original".equals(audioStream.getAudioTrackName())));

            final Locale hindiLocale = Locale.forLanguageTag("hi");
            assertTrue(audioStreams.stream()
                    .anyMatch(audioStream ->
                            Objects.equals(audioStream.getAudioLocale(), hindiLocale)));
        }
    }

    public static class AudioTrackTypes extends DefaultSimpleExtractorTest<StreamExtractor>
        implements InitYoutubeTest {
        private static final String ID = "Kn56bMZ9OE8";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        @Test
        void testCheckOriginalAudio() throws Exception {
            assertFalse(extractor().getAudioStreams().isEmpty());

            assertTrue(extractor().getAudioStreams()
                    .stream()
                    .anyMatch(s -> s.getAudioTrackType() == AudioTrackType.ORIGINAL));
        }

        @Test
        void testCheckDubbedAudio() throws Exception {
            assertTrue(extractor().getAudioStreams()
                    .stream()
                    .anyMatch(s -> s.getAudioTrackType() == AudioTrackType.DUBBED));
        }

        @Test
        void testCheckDescriptiveAudio() throws Exception {
            assertTrue(extractor().getAudioStreams()
                    .stream()
                    .anyMatch(s -> s.getAudioTrackType() == AudioTrackType.DESCRIPTIVE));
        }
    }

    public static class AutoGeneratedAudio extends DefaultSimpleExtractorTest<StreamExtractor>
        implements InitYoutubeTest {
        private static final String ID = "3JW3J4_Ukrs";
        private static final String URL = BASE_URL + ID;

        @Override
        protected StreamExtractor createExtractor() throws Exception {
            return YouTube.getStreamExtractor(URL);
        }

        @Test
        void testAutogeneratedTracks() throws Exception {
            assertFalse(extractor().getAudioStreams().isEmpty());

            assertTrue(extractor().getAudioStreams()
                    .stream()
                    .anyMatch(s -> s.getItagItem().isAutoGenerated()));
        }
    }
}
