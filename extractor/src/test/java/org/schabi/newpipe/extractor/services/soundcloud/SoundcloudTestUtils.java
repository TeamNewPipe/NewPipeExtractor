package org.schabi.newpipe.extractor.services.soundcloud;

public class SoundcloudTestUtils {

    public static void ensureStateless() {
        SoundcloudParsingHelper.resetClientId();
    }

}
