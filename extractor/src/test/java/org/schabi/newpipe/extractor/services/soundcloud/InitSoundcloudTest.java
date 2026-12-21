package org.schabi.newpipe.extractor.services.soundcloud;

import org.junit.jupiter.api.BeforeAll;
import org.schabi.newpipe.extractor.InitNewPipeTest;

public interface InitSoundcloudTest extends InitNewPipeTest {
    @BeforeAll
    @Override
    default void setUp() throws Exception {
        InitNewPipeTest.super.setUp();
        SoundcloudTestUtils.ensureStateless();
    }
}
