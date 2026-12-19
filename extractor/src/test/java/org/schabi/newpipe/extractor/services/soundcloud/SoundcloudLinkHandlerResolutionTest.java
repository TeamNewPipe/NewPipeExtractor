package org.schabi.newpipe.extractor.services.soundcloud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.soundcloud.linkHandler.SoundcloudChannelLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.soundcloud.linkHandler.SoundcloudPlaylistLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.soundcloud.linkHandler.SoundcloudStreamLinkHandlerFactory;

import java.lang.reflect.Field;
import java.util.stream.Stream;

class SoundcloudLinkHandlerResolutionTest {
    private static final String BASE = "https://soundcloud.com";
    private static final String SHORT = "https://on.soundcloud.com/Ab12";
    private final CountingDownloader downloader = new CountingDownloader();
    private final Downloader previous = NewPipe.getDownloader();
    private Field clientId;
    private Object previousId;

    @BeforeEach
    void installDownloader() throws ReflectiveOperationException {
        clientId = SoundcloudParsingHelper.class.getDeclaredField("clientId");
        clientId.setAccessible(true);
        previousId = clientId.get(null);
        clientId.set(null, null);
        setDownloader(downloader);
    }

    @AfterEach
    void restoreDownloader() throws IllegalAccessException {
        setDownloader(previous);
        clientId.set(null, previousId);
    }

    private static void setDownloader(final Downloader value) {
        NewPipe.init(value, NewPipe.getPreferredLocalization(), NewPipe.getPreferredContentCountry());
    }

    static Stream<Arguments> links() {
        return Stream.of(
                Arguments.of(SoundcloudStreamLinkHandlerFactory.getInstance(), BASE + "/old/song"),
                Arguments.of(SoundcloudStreamLinkHandlerFactory.getInstance(), SHORT),
                Arguments.of(SoundcloudChannelLinkHandlerFactory.getInstance(), BASE + "/old"),
                Arguments.of(SoundcloudPlaylistLinkHandlerFactory.getInstance(), BASE + "/old/sets/mix"));
    }

    @ParameterizedTest
    @MethodSource("links")
    void usesWidgetPermalink(final LinkHandlerFactory factory, final String url) throws Exception {
        final String canonical = SHORT.equals(url) ? BASE + "/new/song" : url.replace("/old", "/new");
        downloader.widgetBody = "{\"id\":123,\"permalink_url\":\"" + canonical + "\"}";
        for (int call = 1; call <= 2; call++) {
            final var handler = call == 1 ? factory.fromUrl(url) : factory.fromUrl(url, BASE);
            assertEquals("123", handler.getId());
            assertEquals(url, handler.getOriginalUrl());
            assertEquals(canonical, handler.getUrl());
            if (factory instanceof ListLinkHandlerFactory) {
                final var list = (ListLinkHandler) handler;
                assertTrue(list.getContentFilters().isEmpty());
                assertEquals("", list.getSortFilter());
            }
            assertEquals(call, downloader.widgets);
            assertEquals(0, downloader.embeds);
            assertEquals(2, downloader.bootstrap);
            assertEquals(SHORT.equals(url) ? call : 0, downloader.redirects);
        }
    }

    @ParameterizedTest
    @MethodSource("links")
    void fallsBackForMissingOrEmptyPermalink(final LinkHandlerFactory factory, final String url)
            throws Exception {
        downloader.widgetBody = "{\"id\":123}";
        assertEquals(BASE + "/fallback", factory.fromUrl(url).getUrl());
        assertEquals(1, downloader.widgets);
        assertEquals(1, downloader.embeds);
        downloader.widgetBody = "{\"id\":123,\"permalink_url\":\"\"}";
        assertEquals(BASE + "/fallback", factory.fromUrl(url).getUrl());
        assertEquals(2, downloader.widgets);
        assertEquals(2, downloader.embeds);
    }

    @ParameterizedTest
    @MethodSource("links")
    void rejectsInvalidInputWithoutFallback(final LinkHandlerFactory factory, final String url) {
        assertThrows(ParsingException.class, () -> factory.fromUrl("https://example.org/invalid"));
        assertEquals(0, downloader.bootstrap);
        assertEquals(0, downloader.widgets);
        downloader.widgetBody = "{";
        assertThrows(ParsingException.class, () -> factory.fromUrl(url));
        downloader.widgetBody = "{}";
        assertThrows(ParsingException.class, () -> factory.fromUrl(url));
        assertEquals(2, downloader.widgets);
        downloader.widgetStatus = 503;
        downloader.widgetBody = "{\"id\":123}";
        assertThrows(ParsingException.class, () -> factory.fromUrl(url));
        assertEquals(3, downloader.widgets);
        assertEquals(0, downloader.embeds);
    }

    private static final class CountingDownloader extends Downloader {
        private int bootstrap;
        private int redirects;
        private int widgets;
        private int embeds;
        private int widgetStatus = 200;
        private String widgetBody;

        @Override
        public Response execute(final Request request) {
            final String url = request.url();
            final String body;
            if (BASE.equals(url)) {
                bootstrap++;
                body = "<script src='https://a.sndcdn.com/assets/test.js'></script>";
            } else if (url.equals("https://a.sndcdn.com/assets/test.js")) {
                bootstrap++;
                body = ",client_id:\"test\"";
            } else if (SHORT.equals(url)) {
                redirects++;
                return new Response(403, "Forbidden", null, "", BASE + "/old/song?tracking=1");
            } else if (url.startsWith("https://api-widget.soundcloud.com/resolve?")) {
                widgets++;
                return new Response(widgetStatus, "Widget", null, widgetBody, url);
            } else if (url.startsWith("https://w.soundcloud.com/player/?")) {
                embeds++;
                body = "<link rel='canonical' href='" + BASE + "/fallback'>";
            } else {
                throw new AssertionError("Unexpected request: " + url);
            }
            return new Response(200, "OK", null, body, url);
        }
    }
}
