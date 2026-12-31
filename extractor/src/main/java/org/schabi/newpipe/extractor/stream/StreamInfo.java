/*
 * Created by Christian Schabesberger on 26.08.15.
 *
 * Copyright (C) 2016 Christian Schabesberger <chris.schabesberger@mailbox.org>
 * StreamInfo.java is part of NewPipe Extractor.
 *
 * NewPipe Extractor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * NewPipe Extractor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with NewPipe Extractor.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.schabi.newpipe.extractor.stream;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.Info;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MetaInfo;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.stream.interfaces.Stream;
import org.schabi.newpipe.extractor.utils.ExtractorHelper;
import org.schabi.newpipe.extractor.utils.ExtractorLogger;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nonnull;

import static org.schabi.newpipe.extractor.utils.Utils.isNullOrEmpty;

/**
 * Info object for opened contents, i.e. the content ready to play.
 */
public class StreamInfo extends Info {
    private static final String TAG = StreamInfo.class.getSimpleName();
    public static class StreamExtractException extends ExtractionException {
        StreamExtractException(final String message) {
            super(message);
        }
    }

    public StreamInfo(final int serviceId,
                      final String url,
                      final String originalUrl,
                      final StreamType streamType,
                      final String id,
                      final String name,
                      final int ageLimit) {
        super(serviceId, id, url, originalUrl, name);
        this.streamType = streamType;
        this.ageLimit = ageLimit;
        ExtractorLogger.d(TAG, "Created {}", this);
    }

    @Override
    public String toString() {
        return TAG + "["
            + "serviceId=" + getServiceId()
            + ", url='" + getUrl() + '\''
            + ", originalUrl='" + getOriginalUrl() + '\''
            + ", id='" + getId() + '\''
            + ", name='" + getName() + '\''
            + ", streamType=" + streamType
            + ", ageLimit=" + ageLimit
            + ']';
    }

    public static StreamInfo getInfo(final String url) throws IOException, ExtractionException {
        ExtractorLogger.d(TAG, "getInfo({url})", url);
        return getInfo(NewPipe.getServiceByUrl(url), url);
    }

    public static StreamInfo getInfo(@Nonnull final StreamingService service,
                                     final String url) throws IOException, ExtractionException {
        ExtractorLogger.d(TAG, "getInfo({service},{url})", service, url);
        return getInfo(service.getStreamExtractor(url));
    }

    public static StreamInfo getInfo(@Nonnull final StreamExtractor extractor)
            throws ExtractionException, IOException {
        ExtractorLogger.d(TAG, "getInfo({extractor})", extractor);
        extractor.fetchPage();
        final StreamInfo streamInfo;
        try {
            streamInfo = extractImportantData(extractor);
            extractStreams(streamInfo, extractor);
            extractOptionalData(streamInfo, extractor);
            return streamInfo;

        } catch (final ExtractionException e) {
            // Currently, YouTube does not distinguish between age restricted videos and videos
            // blocked by country. This means that during the initialisation of the extractor, the
            // extractor will assume that a video is age restricted while in reality it is blocked
            // by country.
            //
            // We will now detect whether the video is blocked by country or not.

            final String errorMessage = extractor.getErrorMessage();
            if (isNullOrEmpty(errorMessage)) {
                throw e;
            } else {
                throw new ContentNotAvailableException(errorMessage, e);
            }
        }
    }

    @Nonnull
    private static StreamInfo extractImportantData(@Nonnull final StreamExtractor extractor)
            throws ExtractionException {
        // Important data, without it the content can't be displayed.
        // If one of these is not available, the frontend will receive an exception directly.

        final String url = extractor.getUrl();
        final StreamType streamType = extractor.getStreamType();
        final String id = extractor.getId();
        final String name = extractor.getName();
        final int ageLimit = extractor.getAgeLimit();

        // Suppress always-non-null warning as here we double-check it really is not null
        //noinspection ConstantConditions
        if (streamType == StreamType.NONE
                || isNullOrEmpty(url)
                || isNullOrEmpty(id)
                || name == null /* but it can be empty of course */
                || ageLimit == -1) {
            throw new ExtractionException("Some important stream information was not given.");
        }

        return new StreamInfo(extractor.getServiceId(), url, extractor.getOriginalUrl(),
                streamType, id, name, ageLimit);
    }

    private static void extractStreams(final StreamInfo streamInfo,
                                       final StreamExtractor extractor) {
        try {
            streamInfo.setStreams(extractor.getStreams());
        } catch (final Exception e) {
            streamInfo.addError(new ExtractionException("Couldn't get streams", e));
        }
    }

    @SuppressWarnings("MethodLength")
    private static void extractOptionalData(final StreamInfo streamInfo,
                                            final StreamExtractor extractor) {
        /* ---- Optional data goes here: ---- */
        // If one of these fails, the frontend needs to handle that they are not available.
        // Exceptions are therefore not thrown into the frontend, but stored into the error list,
        // so the frontend can afterwards check where errors happened.

        try {
            streamInfo.setThumbnails(extractor.getThumbnails());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setDuration(extractor.getLength());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setUploaderName(extractor.getUploaderName());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setUploaderUrl(extractor.getUploaderUrl());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setUploaderAvatars(extractor.getUploaderAvatars());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setUploaderVerified(extractor.isUploaderVerified());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setUploaderSubscriberCount(extractor.getUploaderSubscriberCount());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }

        try {
            streamInfo.setSubChannelName(extractor.getSubChannelName());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setSubChannelUrl(extractor.getSubChannelUrl());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setSubChannelAvatars(extractor.getSubChannelAvatars());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }

        try {
            streamInfo.setDescription(extractor.getDescription());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setViewCount(extractor.getViewCount());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setTextualUploadDate(extractor.getTextualUploadDate());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setUploadDate(extractor.getUploadDate());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setStartPosition(extractor.getTimeStamp());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setLikeCount(extractor.getLikeCount());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setDislikeCount(extractor.getDislikeCount());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }

        // Additional info
        try {
            streamInfo.setHost(extractor.getHost());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setPrivacy(extractor.getPrivacy());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setCategory(extractor.getCategory());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setLicence(extractor.getLicence());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setLanguageInfo(extractor.getLanguageInfo());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setTags(extractor.getTags());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setSupportInfo(extractor.getSupportInfo());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setStreamSegments(extractor.getStreamSegments());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setMetaInfo(extractor.getMetaInfo());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setPreviewFrames(extractor.getFrames());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setShortFormContent(extractor.isShortFormContent());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setContentAvailability(extractor.getContentAvailability());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }
        try {
            streamInfo.setLiveChat(extractor.hasLiveChat());
            streamInfo.setLiveChatContinuation(extractor.getLiveChatContinuation());
        } catch (final Exception e) {
            streamInfo.addError(e);
        }

        streamInfo.setRelatedItems(ExtractorHelper.getRelatedItemsOrLogError(streamInfo,
                extractor));
    }

    private StreamType streamType;
    @Nonnull
    private List<Image> thumbnails = List.of();
    private String textualUploadDate;
    private DateWrapper uploadDate;
    private long duration = -1;
    private int ageLimit;
    private Description description;

    private long viewCount = -1;
    private long likeCount = -1;
    private long dislikeCount = -1;

    private String uploaderName = "";
    private String uploaderUrl = "";
    @Nonnull
    private List<Image> uploaderAvatars = List.of();
    private boolean uploaderVerified = false;
    private long uploaderSubscriberCount = -1;

    private String subChannelName = "";
    private String subChannelUrl = "";
    @Nonnull
    private List<Image> subChannelAvatars = List.of();

    @Nonnull
    private List<Stream> streams = List.of();

    private List<InfoItem> relatedItems = List.of();

    private long startPosition = 0;

    private String host = "";
    private StreamExtractor.Privacy privacy;
    private String category = "";
    private String licence = "";
    private String supportInfo = "";
    private Locale language = null;
    private List<String> tags = List.of();
    private List<StreamSegment> streamSegments = List.of();
    private List<MetaInfo> metaInfo = List.of();
    private boolean shortFormContent = false;
    @Nonnull
    private ContentAvailability contentAvailability = ContentAvailability.AVAILABLE;
    private boolean liveChat = false;
    private String liveChatContinuation = null;

    /**
     * Preview frames, e.g. for the storyboard / seekbar thumbnail preview
     */
    private List<Frameset> previewFrames = List.of();

    /**
     * Get the stream type
     *
     * @return the stream type
     */
    public StreamType getStreamType() {
        return streamType;
    }

    public void setStreamType(final StreamType streamType) {
        this.streamType = streamType;
    }

    /**
     * Get the thumbnail url
     *
     * @return the thumbnail url as a string
     */
    @Nonnull
    public List<Image> getThumbnails() {
        return thumbnails;
    }

    public void setThumbnails(@Nonnull final List<Image> thumbnails) {
        this.thumbnails = thumbnails;
    }

    /**
     * The original textual date provided by the service. Should be used as a fallback if
     * {@link #getUploadDate()} isn't provided by the service, or it fails for some reason.
     *
     * <p>If the stream is a live stream, {@code null} should be returned.</p>
     *
     * @return the original textual date provided by the service, or {@code null}
     * @see #getUploadDate()
     */
    public String getTextualUploadDate() {
        return textualUploadDate;
    }

    public void setTextualUploadDate(final String textualUploadDate) {
        this.textualUploadDate = textualUploadDate;
    }

    /**
     * The date this stream was uploaded.
     *
     * <p>If the stream is a live stream, {@code null} should be returned.</p>
     *
     * @return the upload date of this stream, or {@code null}
     * @see #getTextualUploadDate()
     */
    public DateWrapper getUploadDate() {
        return uploadDate;
    }

    public void setUploadDate(final DateWrapper uploadDate) {
        this.uploadDate = uploadDate;
    }

    /**
     * Get the duration in seconds
     *
     * @return the duration in seconds
     */
    public long getDuration() {
        return duration;
    }

    public void setDuration(final long duration) {
        this.duration = duration;
    }

    /**
     * Get the age limit.
     *
     * @return the age which limits the content or {@value StreamExtractor#NO_AGE_LIMIT} if there
     * is no limit
     */
    public int getAgeLimit() {
        return ageLimit;
    }

    public void setAgeLimit(final int ageLimit) {
        this.ageLimit = ageLimit;
    }

    /**
     * This is the stream description.
     *
     * @return the description of the stream/video or {@link Description#EMPTY_DESCRIPTION} if the
     * description is empty.
     */
    public Description getDescription() {
        return description;
    }

    public void setDescription(final Description description) {
        this.description = description;
    }

    /**
     * The count of how many people have watched the video/listened to the audio stream.
     *
     * @return amount of views or -1 if not available
     */
    public long getViewCount() {
        return viewCount;
    }

    public void setViewCount(final long viewCount) {
        this.viewCount = viewCount;
    }

    /**
     * Get the number of likes.
     *
     * @return The number of likes or -1 if this information is not available
     */
    public long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(final long likeCount) {
        this.likeCount = likeCount;
    }

    /**
     * Get the number of dislikes.
     *
     * @return The number of likes or -1 if this information is not available
     */
    public long getDislikeCount() {
        return dislikeCount;
    }

    public void setDislikeCount(final long dislikeCount) {
        this.dislikeCount = dislikeCount;
    }

    /**
     * The name of the creator/uploader of the stream.
     *
     * @return the name of the creator/uploader of the stream or an empty string
     */
    public String getUploaderName() {
        return uploaderName;
    }

    public void setUploaderName(final String uploaderName) {
        this.uploaderName = uploaderName;
    }

    /**
     * The URL to the page of the creator/uploader of the stream.
     *
     * @return the URL to the page of the creator/uploader of the stream or an empty string
     */
    public String getUploaderUrl() {
        return uploaderUrl;
    }

    public void setUploaderUrl(final String uploaderUrl) {
        this.uploaderUrl = uploaderUrl;
    }

    /**
     * The image files/profile pictures/avatars of the creator/uploader of the stream.
     *
     * @return the avatars of the creator/uploader of the stream or an empty list
     */
    @Nonnull
    public List<Image> getUploaderAvatars() {
        return uploaderAvatars;
    }

    public void setUploaderAvatars(@Nonnull final List<Image> uploaderAvatars) {
        this.uploaderAvatars = uploaderAvatars;
    }

    /**
     * Whether the uploader has been verified by the service's provider.
     *
     * @return whether the uploader has been verified by the service's provider
     * or {@code false} if no verification is implemented by the service's provider
     */
    public boolean isUploaderVerified() {
        return uploaderVerified;
    }

    public void setUploaderVerified(final boolean uploaderVerified) {
        this.uploaderVerified = uploaderVerified;
    }

    /**
     * The subscriber count of the uploader.
     *
     * @return the subscriber count of the uploader or
     * {@link StreamExtractor#UNKNOWN_SUBSCRIBER_COUNT} if not available
     */
    public long getUploaderSubscriberCount() {
        return uploaderSubscriberCount;
    }

    public void setUploaderSubscriberCount(final long uploaderSubscriberCount) {
        this.uploaderSubscriberCount = uploaderSubscriberCount;
    }

    /**
     * The name of the stream's sub-channel.
     *
     * @return the name of the stream's sub-channel or an empty string
     */
    public String getSubChannelName() {
        return subChannelName;
    }

    public void setSubChannelName(final String subChannelName) {
        this.subChannelName = subChannelName;
    }

    /**
     * The URL to the page of the stream's sub-channel.
     *
     * @return the URL to the page of the stream's sub-channel or an empty string
     */
    public String getSubChannelUrl() {
        return subChannelUrl;
    }

    public void setSubChannelUrl(final String subChannelUrl) {
        this.subChannelUrl = subChannelUrl;
    }

    /**
     * The avatars of the stream's sub-channel.
     *
     * @return the avatars of the stream's sub-channel or an empty list
     */
    @Nonnull
    public List<Image> getSubChannelAvatars() {
        return subChannelAvatars;
    }

    public void setSubChannelAvatars(@Nonnull final List<Image> subChannelAvatars) {
        this.subChannelAvatars = subChannelAvatars;
    }

    /**
     * Get all streams this info contains.
     *
     * <p>
     * Streams are returned as the generic {@link Stream} type, and their type (video, audio,
     * subtitles whether muxed or demuxed) can be filtered by using the type of higher interfaces.
     * </p>
     *
     * <p>
     * If no stream cannot be extracted if the video/audio content isn't available, an empty list
     * is returned.
     * </p>
     *
     * @return an unmodifiable list of available streams
     */
    @Nonnull
    public List<Stream> getStreams() {
        return streams;
    }

    public void setStreams(@Nonnull final List<Stream> streams) {
        this.streams = streams;
    }

    /**
     * Should return a list of streams related to the current stream.
     *
     * @return a list of info items showing related videos/streams
     */
    public List<InfoItem> getRelatedItems() {
        return relatedItems;
    }

    public void setRelatedItems(final List<InfoItem> relatedItems) {
        this.relatedItems = relatedItems;
    }

    /**
     * If the original URL contains a timestamp/seek, this returns the represented position.
     *
     * @return the timestamp in seconds or 0 when there is no timestamp
     */
    public long getStartPosition() {
        return startPosition;
    }

    public void setStartPosition(final long startPosition) {
        this.startPosition = startPosition;
    }

    /**
     * The host of the stream (e.g. peertube.cpy.re).
     *
     * @return the host of the stream or an empty string
     */
    public String getHost() {
        return this.host;
    }

    public void setHost(final String host) {
        this.host = host;
    }

    /**
     * The privacy of the stream (e.g. Public, Private, Unlisted…).
     *
     * @return the privacy of the stream
     */
    public StreamExtractor.Privacy getPrivacy() {
        return this.privacy;
    }

    public void setPrivacy(final StreamExtractor.Privacy privacy) {
        this.privacy = privacy;
    }

    /**
     * The name of the category of the stream.
     *
     * @return the category of the stream or an empty string
     */
    public String getCategory() {
        return this.category;
    }

    public void setCategory(final String category) {
        this.category = category;
    }

    /**
     * The name of the licence of the stream.
     *
     * @return the licence of the stream or an empty string
     */
    public String getLicence() {
        return this.licence;
    }

    public void setLicence(final String licence) {
        this.licence = licence;
    }

    /**
     * The locale language of the stream.
     *
     * @return the locale language of the stream or {@code null}
     */
    public Locale getLanguageInfo() {
        return this.language;
    }

    public void setLanguageInfo(final Locale locale) {
        this.language = locale;
    }

    /**
     * The list of tags of the stream.
     *
     * @return the list of tags of the stream or an empty list
     */
    public List<String> getTags() {
        return this.tags;
    }

    public void setTags(final List<String> tags) {
        this.tags = tags;
    }

    public void setSupportInfo(final String support) {
        this.supportInfo = support;
    }

    /**
     * The support information of the stream.
     *
     * @return the support information of the stream or an empty string
     */
    public String getSupportInfo() {
        return this.supportInfo;
    }

    /**
     * The list of stream segments by timestamps for the stream.
     *
     * @return the list of segments of the stream or an empty list
     */
    public List<StreamSegment> getStreamSegments() {
        return streamSegments;
    }

    public void setStreamSegments(final List<StreamSegment> streamSegments) {
        this.streamSegments = streamSegments;
    }

    public void setMetaInfo(final List<MetaInfo> metaInfo) {
        this.metaInfo = metaInfo;
    }

    /**
     * Should return a list of frameset objects that contain stream frame previews.
     *
     * @return list of preview frames or an empty list if not supported or not found
     */
    public List<Frameset> getPreviewFrames() {
        return previewFrames;
    }

    public void setPreviewFrames(final List<Frameset> previewFrames) {
        this.previewFrames = previewFrames;
    }

    /**
     * Meta information about the stream.
     * <p>
     * This can be information about the stream creator (e.g. if the creator is a public
     * broadcaster) or further information on the topic (e.g. hints that the video might contain
     * conspiracy theories or contains information about a current health situation like the
     * Covid-19 pandemic).
     * </p>
     * The meta information often contains links to external sources like Wikipedia or the WHO.
     *
     * @return the meta info of the stream or an empty list
     */
    @Nonnull
    public List<MetaInfo> getMetaInfo() {
        return this.metaInfo;
    }

    /**
     * Whether the stream is a short-form content.
     *
     * <p>
     * Short-form contents are contents in the style of TikTok, YouTube Shorts, or Instagram Reels
     * videos.
     * </p>
     *
     * @return whether the stream is a short-form content
     */
    public boolean isShortFormContent() {
        return shortFormContent;
    }

    public void setShortFormContent(final boolean isShortFormContent) {
        this.shortFormContent = isShortFormContent;
    }

    /**
     * Get the availability of the stream.
     *
     * @return the stream's availability
     */
    @Nonnull
    public ContentAvailability getContentAvailability() {
        return contentAvailability;
    }

    public void setContentAvailability(@Nonnull final ContentAvailability availability) {
        this.contentAvailability = availability;
    }

    /**
     * @return {@code true} if this stream has a live chat available
     */
    public boolean hasLiveChat() {
        return liveChat;
    }

    public void setLiveChat(final boolean liveChat) {
        this.liveChat = liveChat;
    }

    /**
     * @return the live chat continuation token, or {@code null} if not available
     */
    public String getLiveChatContinuation() {
        return liveChatContinuation;
    }

    public void setLiveChatContinuation(final String liveChatContinuation) {
        this.liveChatContinuation = liveChatContinuation;
    }
}
