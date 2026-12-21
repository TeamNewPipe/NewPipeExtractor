/*
 * SPDX-FileCopyrightText: 2019 Fynn Godau
 * SPDX-FileCopyrightText: 2026 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.extractor.services.bandcamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.schabi.newpipe.extractor.ExtractorAsserts.assertContains;
import static org.schabi.newpipe.extractor.ExtractorAsserts.assertTabsContain;
import static org.schabi.newpipe.extractor.ServiceList.Bandcamp;

import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.services.BaseChannelExtractorTest;
import org.schabi.newpipe.extractor.services.DefaultSimpleExtractorTest;

public class BandcampChannelExtractorTest extends DefaultSimpleExtractorTest<ChannelExtractor>
    implements BaseChannelExtractorTest {

    @Override
    protected ChannelExtractor createExtractor() throws Exception {
        return Bandcamp.getChannelExtractor("https://cropscropscrops.bandcamp.com/releases");
    }

    @Test
    @Override
    public void testDescription() throws Exception {
        assertContains("montreal-based", extractor().getDescription());
    }

    @Test
    @Override
    public void testAvatars() throws Exception {
        BandcampTestUtils.testImages(extractor().getAvatars());
    }

    @Test
    @Override
    public void testBanners() throws Exception {
        BandcampTestUtils.testImages(extractor().getBanners());
    }

    @Test
    @Override
    public void testFeedUrl() throws Exception {
        assertNull(extractor().getFeedUrl());
    }

    @Test
    @Override
    public void testSubscriberCount() throws Exception {
        assertEquals(-1, extractor().getSubscriberCount());
    }

    @Test
    @Override
    public void testVerified() throws Exception {
        assertFalse(extractor().isVerified());
    }

    @Test
    @Override
    public void testServiceId() {
        assertEquals(Bandcamp.getServiceId(), extractor().getServiceId());
    }

    @Test
    @Override
    public void testName() throws Exception {
        assertEquals("cropscropscrops", extractor().getName());
    }

    @Test
    @Override
    public void testId() throws Exception {
        assertEquals("2831644810", extractor().getId());
    }

    @Test
    @Override
    public void testUrl() throws Exception {
        assertEquals("https://cropscropscrops.bandcamp.com", extractor().getUrl());
    }

    @Test
    @Override
    public void testOriginalUrl() throws Exception {
        assertEquals("https://cropscropscrops.bandcamp.com", extractor().getUrl());
    }

    @Test
    @Override
    public void testTabs() throws Exception {
        assertTabsContain(extractor().getTabs(), ChannelTabs.ALBUMS, ChannelTabs.TRACKS);
    }

    @Test
    @Override
    public void testTags() throws Exception {
        assertTrue(extractor().getTags().isEmpty());
    }
}
