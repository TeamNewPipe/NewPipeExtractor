package org.schabi.newpipe.extractor.services.soundcloud;

import static org.schabi.newpipe.extractor.Image.ResolutionLevel.LOW;
import static org.schabi.newpipe.extractor.Image.ResolutionLevel.MEDIUM;
import static org.schabi.newpipe.extractor.ServiceList.SoundCloud;
import static org.schabi.newpipe.extractor.utils.Utils.isNullOrEmpty;
import static org.schabi.newpipe.extractor.utils.Utils.replaceHttpWithHttps;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemsCollector;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.HttpResponseException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.services.soundcloud.extractors.SoundcloudChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.services.soundcloud.extractors.SoundcloudPlaylistInfoItemExtractor;
import org.schabi.newpipe.extractor.services.soundcloud.extractors.SoundcloudLikesInfoItemExtractor;
import org.schabi.newpipe.extractor.services.soundcloud.extractors.SoundcloudStreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;
import org.schabi.newpipe.extractor.utils.ImageSuffix;
import org.schabi.newpipe.extractor.utils.JsonUtils;
import org.schabi.newpipe.extractor.utils.Parser;
import org.schabi.newpipe.extractor.utils.Parser.RegexException;
import org.schabi.newpipe.extractor.utils.Utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

public final class SoundcloudParsingHelper {
    // CHECKSTYLE:OFF
    // From https://web.archive.org/web/20210214185000/https://developers.soundcloud.com/docs/api/reference#tracks
    // and researches on images used by the websites
    // CHECKSTYLE:ON
    /*
    SoundCloud avatars and artworks are almost always squares.

    When we get non-square pictures, all these images variants are still squares, except the
    original and the crop versions provides images which are respecting aspect ratios.
    The websites only use the square variants.

    t2400x2400 and t3000x3000 variants also exists, but are not returned as several images are
    uploaded with a lower size than these variants: in this case, these variants return an upscaled
    version of the original image.
    */
    private static final List<ImageSuffix> ALBUMS_AND_ARTWORKS_IMAGE_SUFFIXES =
            List.of(new ImageSuffix("mini", 16, 16, LOW),
                    new ImageSuffix("t20x20", 20, 20, LOW),
                    new ImageSuffix("small", 32, 32, LOW),
                    new ImageSuffix("badge", 47, 47, LOW),
                    new ImageSuffix("t50x50", 50, 50, LOW),
                    new ImageSuffix("t60x60", 60, 60, LOW),
                    // Seems to work also on avatars, even if it is written to be not the case in
                    // the old API docs
                    new ImageSuffix("t67x67", 67, 67, LOW),
                    new ImageSuffix("t80x80", 80, 80, LOW),
                    new ImageSuffix("large", 100, 100, LOW),
                    new ImageSuffix("t120x120", 120, 120, LOW),
                    new ImageSuffix("t200x200", 200, 200, MEDIUM),
                    new ImageSuffix("t240x240", 240, 240, MEDIUM),
                    new ImageSuffix("t250x250", 250, 250, MEDIUM),
                    new ImageSuffix("t300x300", 300, 300, MEDIUM),
                    new ImageSuffix("t500x500", 500, 500, MEDIUM));

    private static final List<ImageSuffix> VISUALS_IMAGE_SUFFIXES =
            List.of(new ImageSuffix("t1240x260", 1240, 260, MEDIUM),
                    new ImageSuffix("t2480x520", 2480, 520, MEDIUM));

    private static String clientId;
    public static final String SOUNDCLOUD_API_V2_URL = "https://api-v2.soundcloud.com/";

    private static final Pattern ON_URL_PATTERN = Pattern.compile(
        "^https?://on.soundcloud.com/[0-9a-zA-Z]+$"
    );

    private SoundcloudParsingHelper() {
    }

    public static synchronized String clientId() throws ExtractionException, IOException {
        if (!isNullOrEmpty(clientId)) {
            return clientId;
        }

        final Downloader dl = NewPipe.getDownloader();

        final String responseBody = dl.get("https://soundcloud.com")
                                      .ensureSuccessResponseCode()
                                      .responseBody();
        final String clientIdPattern = ",client_id:\"(.*?)\"";

        final Document doc = Jsoup.parse(responseBody);
        final Elements possibleScripts = doc.select(
                "script[src*=\"sndcdn.com/assets/\"][src$=\".js\"]");
        // The one containing the client id will likely be the last one
        Collections.reverse(possibleScripts);

        final var headers = Map.of("Range", List.of("bytes=0-50000"));

        for (final var element : possibleScripts) {
            final String srcUrl = element.attr("src");
            if (!isNullOrEmpty(srcUrl)) {
                try {
                    clientId = Parser.matchGroup1(clientIdPattern, dl.get(srcUrl, headers)
                            .ensureSuccessResponseCode()
                            .responseBody());
                    return clientId;
                } catch (final RegexException ignored) {
                    // Ignore it and proceed to try searching other script
                }
            }
        }

        // Officially give up
        throw new ExtractionException("Couldn't extract client id");
    }

    /**
     * Reset the SoundCloud client id. Should only be used by tests.
     */
    public static synchronized void resetClientId() {
        clientId = null;
    }

    @Nullable
    public static DateWrapper parseDate(final String uploadDate) throws ParsingException {
        try {
            return DateWrapper.fromInstant(uploadDate);
        } catch (final DateTimeParseException e) {
            try {
                return new DateWrapper(OffsetDateTime.parse(uploadDate,
                        DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss +0000")));
            } catch (final DateTimeParseException e1) {
                e1.addSuppressed(e);
                throw new ParsingException("Could not parse date: \"" + uploadDate + "\"", e1);
            }
        }
    }

     // CHECKSTYLE:OFF
    /**
     * Call the endpoint "/resolve" of the API.
     * <p>
     * @see <a href="https://web.archive.org/web/20170804051146/https://developers.soundcloud.com/docs/api/reference#resolve">
     *      SoundCloud API docs</a>
     */
     // CHECKSTYLE:ON
    public static JsonObject resolveFor(@Nonnull final Downloader downloader, final String url)
            throws IOException, ExtractionException {
        final String apiUrl = SOUNDCLOUD_API_V2_URL + "resolve"
                + "?url=" + Utils.encodeUrlUtf8(url)
                + "&client_id=" + clientId();

        try {
            final String response = downloader.get(apiUrl, SoundCloud.getLocalization())
                                              .ensureSuccessResponseCode()
                                              .responseBody();
            return JsonParser.object().from(response);
        } catch (final JsonParserException e) {
            throw new ParsingException("Could not parse json response", e);
        }
    }

    /**
     * Fetch the embed player with the apiUrl and return the canonical url (like the permalink_url
     * from the json API).
     *
     * @return the url resolved
     */
    public static String resolveUrlWithEmbedPlayer(final String apiUrl) throws IOException,
        ReCaptchaException, HttpResponseException {

        final var response = NewPipe.getDownloader().get("https://w.soundcloud.com/player/?url="
                + Utils.encodeUrlUtf8(apiUrl), SoundCloud.getLocalization());
        response.ensureSuccessResponseCode();
        final var responseBody = response.responseBody();
        return Jsoup.parse(responseBody).select("link[rel=\"canonical\"]").first()
                .attr("abs:href");
    }

    /**
     * Fetch the widget API with the url and return the id (like the id from the json API).
     *
     * @return the resolved id
     */
    public static String resolveIdWithWidgetApi(final String urlString) throws IOException,
            ParsingException {
        return widgetId(resolveWithWidgetApi(urlString));
    }

    private static String widgetId(@Nonnull final JsonObject response) throws ParsingException {
        return String.valueOf(JsonUtils.getValue(response, "id"));
    }

    /**
     * Resolve the LinkHandler for an URL. Required info is first gathered via the widget API and
     * @param url the original URL to resolve the LinkHandler for
     * @param factory the LinkHandlerFactory to use for getting the URL
     * @return The LinkHandler for the given original URL
     * @throws ParsingException on IOExceptions or JSON parsing errors
     */
    public static LinkHandler resolveLinkHandler(final String url,
                                                 @Nonnull final LinkHandlerFactory factory)
            throws ParsingException {
        Objects.requireNonNull(url, "URL cannot be null");
        if (!factory.acceptUrl(url)) {
            throw new ParsingException("URL not accepted: " + url);
        }

        final JsonObject response;
        try {
            response = resolveWithWidgetApi(url);
        } catch (final IOException | IllegalArgumentException e) {
            throw new ParsingException("Could not resolve URL: " + url, e);
        }
        final String id = widgetId(response);
        final String permalink = response.getString("permalink_url");
        return new LinkHandler(url, isNullOrEmpty(permalink) ? factory.getUrl(id) : permalink, id);
    }

    /**
     * Resolves an URL with the Widget API and returns the retrieved JSON.
     * @param urlString the URL to resolve
     * @return the resolved JSON object
     * @throws IOException if an IOException occurs while making the requests to the widget API
     * @throws ParsingException if the response could not be parsed
     *         or the URL of an on.soundlcoud.com URL redirection could not be parsed
     */
    @Nonnull
    private static JsonObject resolveWithWidgetApi(@Nonnull final String urlString)
            throws IOException, ParsingException {
        String fixedUrl = urlString;

        // if URL is an on.soundcloud link, do a request to resolve the redirect

        if (ON_URL_PATTERN.matcher(fixedUrl).find()) {
            try {
                fixedUrl = NewPipe.getDownloader()
                                  .head(fixedUrl)
                                  .throwIfServerError()
                                  .latestUrl();
                // SoundCloud returns HTTP 403, but it still redirects,
                // so we can get the redirected url via latestUrl regardless.
                // This why only throw for 5xx and not 4xx.

                // remove tracking params which are in the query string
                fixedUrl = fixedUrl.split("\\?")[0];
            } catch (final ExtractionException e) {
                throw new ParsingException("Could not follow on.soundcloud.com redirect", e);
            }
        }

        // Remove the tailing slash from URLs due to issues with the SoundCloud API
        if (fixedUrl.charAt(fixedUrl.length() - 1) == '/') {
            fixedUrl = fixedUrl.substring(0, fixedUrl.length() - 1);
        }
        // Make URL lower case and remove m. and www. if it exists.
        // Without doing this, the widget API does not recognize the URL.
        fixedUrl = Utils.removeMAndWWWFromUrl(fixedUrl.toLowerCase());

        final URL url;
        try {
            url = Utils.stringToURL(fixedUrl);
        } catch (final MalformedURLException e) {
            throw new IllegalArgumentException("The given URL is not valid");
        }

        try {
            final String widgetUrl = "https://api-widget.soundcloud.com/resolve?url="
                    + Utils.encodeUrlUtf8(url.toString())
                    + "&format=json&client_id=" + SoundcloudParsingHelper.clientId();

            final var responseBody = NewPipe.getDownloader()
                                            .get(widgetUrl, SoundCloud.getLocalization())
                                            .ensureSuccessResponseCode()
                                            .responseBody();

            return JsonParser.object().from(responseBody);
        } catch (final JsonParserException e) {
            throw new ParsingException("Could not parse JSON response", e);
        } catch (final ExtractionException e) {
            throw new ParsingException(
                    "Could not resolve id with embedded player. ClientId not extracted", e);
        }
    }

    /**
     * Fetch the users from the given API and commit each of them to the collector.
     * <p>
     * This differs from {@link #getUsersFromApi(ChannelInfoItemsCollector, String)} in the sense
     * that they will always get MIN_ITEMS or more.
     *
     * @param minItems the method will return only when it has extracted this many items
     *                 (equal or more)
     */
    public static String getUsersFromApiMinItems(final int minItems,
                                                 final ChannelInfoItemsCollector collector,
                                                 final String apiUrl) throws IOException,
            ReCaptchaException, ParsingException, HttpResponseException {
        String nextPageUrl = SoundcloudParsingHelper.getUsersFromApi(collector, apiUrl);

        while (!nextPageUrl.isEmpty() && collector.getItems().size() < minItems) {
            nextPageUrl = SoundcloudParsingHelper.getUsersFromApi(collector, nextPageUrl);
        }

        return nextPageUrl;
    }

    /**
     * Fetch the user items from the given API and commit each of them to the collector.
     *
     * @return the next stream's url, empty if don't have
     */
    @Nonnull
    public static String getUsersFromApi(final ChannelInfoItemsCollector collector,
                                         final String apiUrl)
        throws IOException, ReCaptchaException, ParsingException, HttpResponseException {
        final String response = NewPipe.getDownloader()
                                       .get(apiUrl, SoundCloud.getLocalization())
                                       .ensureSuccessResponseCode()
                                       .responseBody();
        final JsonObject responseObject;

        try {
            responseObject = JsonParser.object().from(response);
        } catch (final JsonParserException e) {
            throw new ParsingException("Could not parse json response", e);
        }

        final JsonArray responseCollection = responseObject.getArray("collection");
        for (final Object o : responseCollection) {
            if (o instanceof JsonObject) {
                final JsonObject object = (JsonObject) o;
                collector.commit(new SoundcloudChannelInfoItemExtractor(object));
            }
        }

        return getNextPageUrl(responseObject);
    }

    /**
     * Fetch the streams from the given API and commit each of them to the collector.
     * <p>
     * This differs from {@link #getStreamsFromApi(StreamInfoItemsCollector, String)} in the sense
     * that they will always get MIN_ITEMS or more items.
     *
     * @param minItems the method will return only when it has extracted this many items
     *                 (equal or more)
     */
    public static String getStreamsFromApiMinItems(final int minItems,
                                                   final StreamInfoItemsCollector collector,
                                                   final String apiUrl)
        throws IOException, ReCaptchaException, ParsingException, HttpResponseException {
        String nextPageUrl = SoundcloudParsingHelper.getStreamsFromApi(collector, apiUrl);

        while (!nextPageUrl.isEmpty() && collector.getItems().size() < minItems) {
            nextPageUrl = SoundcloudParsingHelper.getStreamsFromApi(collector, nextPageUrl);
        }

        return nextPageUrl;
    }

    /**
     * Fetch the streams from the given API and commit each of them to the collector.
     *
     * @return the next streams url, empty if don't have
     */
    @Nonnull
    public static String getStreamsFromApi(final StreamInfoItemsCollector collector,
                                           final String apiUrl,
                                           final boolean charts)
        throws IOException, ReCaptchaException, ParsingException, HttpResponseException {
        final String responseBody = NewPipe.getDownloader()
                                           .get(apiUrl, SoundCloud.getLocalization())
                                           .ensureResponseCodeIsNotError()
                                           .responseBody();

        final JsonObject responseObject;
        try {
            responseObject = JsonParser.object().from(responseBody);
        } catch (final JsonParserException e) {
            throw new ParsingException("Could not parse json response", e);
        }

        final JsonArray responseCollection = responseObject.getArray("collection");
        for (final Object o : responseCollection) {
            if (o instanceof JsonObject) {
                final JsonObject object = (JsonObject) o;
                collector.commit(new SoundcloudStreamInfoItemExtractor(charts
                        ? object.getObject("track") : object));
            }
        }

        return getNextPageUrl(responseObject);
    }

    @Nonnull
    private static String getNextPageUrl(@Nonnull final JsonObject response) {
        try {
            String nextPageUrl = response.getString("next_href");
            if (!nextPageUrl.contains("client_id=")) {
                nextPageUrl += "&client_id=" + SoundcloudParsingHelper.clientId();
            }
            return nextPageUrl;
        } catch (final Exception ignored) {
            return "";
        }
    }

    public static String getStreamsFromApi(final StreamInfoItemsCollector collector,
                                           final String apiUrl)
        throws ReCaptchaException, ParsingException, IOException, HttpResponseException {
        return getStreamsFromApi(collector, apiUrl, false);
    }

    public static String getInfoItemsFromApi(final MultiInfoItemsCollector collector,
                                             final String apiUrl)
        throws ReCaptchaException, ParsingException, IOException, HttpResponseException {
        final String responseBody = NewPipe.getDownloader()
                                           .get(apiUrl, SoundCloud.getLocalization())
                                           .ensureResponseCodeIsNotError()
                                           .responseBody();

        final JsonObject responseObject;
        try {
            responseObject = JsonParser.object().from(responseBody);
        } catch (final JsonParserException e) {
            throw new ParsingException("Could not parse json response", e);
        }

        responseObject.getArray("collection")
                .streamAsJsonObjects()
                .forEach(searchResult -> {
                    final String kind = searchResult.getString("kind", "");
                    switch (kind) {
                        case "user":
                            collector.commit(new SoundcloudChannelInfoItemExtractor(searchResult));
                            break;
                        case "track":
                            collector.commit(new SoundcloudStreamInfoItemExtractor(searchResult));
                            break;
                        case "playlist":
                            collector.commit(new SoundcloudPlaylistInfoItemExtractor(searchResult));
                            break;
                        case "like":
                            // Soundcloud users can like tracks or playlists and all end up in the
                            // `Likes` feed, so they should be handled by the correct extractor.
                            final JsonObject likedPlaylist =
                                    searchResult.getObject("playlist", null);
                            collector.commit(likedPlaylist == null
                                ? new SoundcloudLikesInfoItemExtractor(searchResult)
                                : new SoundcloudPlaylistInfoItemExtractor(likedPlaylist)
                            );
                            break;
                    }
                });

        String nextPageUrl;
        try {
            nextPageUrl = responseObject.getString("next_href");
            if (!nextPageUrl.contains("client_id=")) {
                nextPageUrl += "&client_id=" + SoundcloudParsingHelper.clientId();
            }
        } catch (final Exception ignored) {
            nextPageUrl = "";
        }

        return nextPageUrl;
    }

    @Nonnull
    public static String getUploaderUrl(final JsonObject object) {
        final String url = object.getObject("user").getString("permalink_url", "");
        return replaceHttpWithHttps(url);
    }

    @Nonnull
    public static String getAvatarUrl(final JsonObject object) {
        final String url = object.getObject("user").getString("avatar_url", "");
        return replaceHttpWithHttps(url);
    }

    @Nonnull
    public static String getUploaderName(final JsonObject object) {
        return object.getObject("user").getString("username", "");
    }

    @Nonnull
    public static List<Image> getAllImagesFromTrackObject(@Nonnull final JsonObject trackObject)
            throws ParsingException {
        final String artworkUrl = trackObject.getString("artwork_url");
        if (artworkUrl != null) {
            return getAllImagesFromArtworkOrAvatarUrl(artworkUrl);
        }
        final String avatarUrl = trackObject.getObject("user").getString("avatar_url");
        if (avatarUrl != null) {
            return getAllImagesFromArtworkOrAvatarUrl(avatarUrl);
        }

        throw new ParsingException("Could not get track or track user's thumbnails");
    }

    @Nonnull
    public static List<Image> getAllImagesFromArtworkOrAvatarUrl(
            @Nullable final String originalArtworkOrAvatarUrl) {
        if (isNullOrEmpty(originalArtworkOrAvatarUrl)) {
            return List.of();
        }

        return getAllImagesFromImageUrlReturned(
                // Artwork and avatars are originally returned with the "large" resolution, which
                // is 100px wide
                originalArtworkOrAvatarUrl.replace("-large.", "-%s."),
                ALBUMS_AND_ARTWORKS_IMAGE_SUFFIXES);
    }

    @Nonnull
    public static List<Image> getAllImagesFromVisualUrl(
            @Nullable final String originalVisualUrl) {
        if (isNullOrEmpty(originalVisualUrl)) {
            return List.of();
        }

        return getAllImagesFromImageUrlReturned(
                // Images are originally returned with the "original" resolution, which may be
                // huge so don't include it for size purposes
                originalVisualUrl.replace("-original.", "-%s."),
                VISUALS_IMAGE_SUFFIXES);
    }

    private static List<Image> getAllImagesFromImageUrlReturned(
            @Nonnull final String baseImageUrlFormat,
            @Nonnull final List<ImageSuffix> imageSuffixes) {
        return imageSuffixes.stream()
                .map(imageSuffix -> new Image(
                        String.format(baseImageUrlFormat, imageSuffix.getSuffix()),
                        imageSuffix.getHeight(), imageSuffix.getWidth(),
                        imageSuffix.getResolutionLevel()))
                .collect(Collectors.toUnmodifiableList());
    }
}
