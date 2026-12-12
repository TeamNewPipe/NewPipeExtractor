package org.schabi.newpipe.extractor.services.youtube;

final class ClientsConstants {
    private ClientsConstants() {
    }

    // Common client fields

    static final String DESKTOP_CLIENT_PLATFORM = "DESKTOP";
    static final String MOBILE_CLIENT_PLATFORM = "MOBILE";
    static final String WATCH_CLIENT_SCREEN = "WATCH";

    // WEB (YouTube desktop) client fields

    static final String WEB_CLIENT_ID = "1";
    static final String WEB_CLIENT_NAME = "WEB";
    /**
     * The client version for InnerTube requests with the {@code WEB} client, used as the last
     * fallback if the extraction of the real one failed.
     */
    static final String WEB_HARDCODED_CLIENT_VERSION = "2.20260805.01.00";

    // WEB_REMIX (YouTube Music) client fields

    static final String WEB_REMIX_CLIENT_ID = "67";
    static final String WEB_REMIX_CLIENT_NAME = "WEB_REMIX";
    static final String WEB_REMIX_HARDCODED_CLIENT_VERSION = "1.20260804.16.00";

    // WEB_MUSIC_ANALYTICS (YouTube charts)

    static final String WEB_MUSIC_ANALYTICS_CLIENT_ID = "31";
    static final String WEB_MUSIC_ANALYTICS_CLIENT_NAME = "WEB_MUSIC_ANALYTICS";
    static final String WEB_MUSIC_ANALYTICS_CLIENT_VERSION = "2.0";

    // visionOS client fields

    static final String VISIONOS_CLIENT_ID = "101";
    static final String VISIONOS_CLIENT_NAME = "VISIONOS";
    // See https://apps.apple.com/us/app/youtube-for-visionos/id6745572359 for the latest version
    static final String VISIONOS_CLIENT_VERSION = "1.04";
    // See https://theapplewiki.com/wiki/Apple_Vision_Pro_(M5)
    static final String VISIONOS_DEVICE_MODEL = "RealityDevice17,1";
    // See https://theapplewiki.com/wiki/Firmware/Apple_Vision/26.x
    static final String VISIONOS_VERSION = "26.6.0.23O770";
    static final String VISIONOS_USER_AGENT_VERSION = "26_6_0";

    // IOS_PRODUCER client fields
    // This client serves videos made for kids, which the VISIONOS client answers as unplayable,
    // and needs neither a poToken nor the JavaScript player; it only returns H.264 and AAC
    // streams
    // The values are the ones of the ios_producer client of yt-dlp, see
    // https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/youtube/_base.py

    static final String IOS_PRODUCER_CLIENT_ID = "92";
    static final String IOS_PRODUCER_CLIENT_NAME = "IOS_PRODUCER";
    static final String IOS_PRODUCER_CLIENT_VERSION = "0.147.945";
    static final String IOS_PRODUCER_DEVICE_MODEL = "iPhone16,2";
    static final String IOS_PRODUCER_OS_VERSION = "18.3.2.22D82";
    static final String IOS_PRODUCER_USER_AGENT_VERSION = "18_3_2";
}
