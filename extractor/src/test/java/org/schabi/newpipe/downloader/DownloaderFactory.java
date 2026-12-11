package org.schabi.newpipe.downloader;

import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.utils.Utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

/**
 * <p>
 * Provides methods to obtain a {@link Downloader} implementation
 * and the path to the folder where mocks are saved/retrieved.
 * </p>
 * <p>
 * The DownloaderFactory checks the system property {@code downloader}.
 * If it is set and is one of {@link DownloaderType}, then a downloader of that type is returned.
 * It can be passed with Gradle by adding the argument {@code -Ddownloader=abcd},
 * where {@code abcd} is one of {@link DownloaderType}
 * or the shortcut {@code REC} for {@link DownloaderType#RECORDING}.
 * If the system property is not set, it falls back to
 * {@link DownloaderFactory#DEFAULT_DOWNLOADER}.
 * You may change this during development to use a different downloader type for all tests.
 * </p>
 */
public class DownloaderFactory {

    private static final DownloaderType DEFAULT_DOWNLOADER = DownloaderType.REAL;

    private static DownloaderType cachedDownloaderType;

    /**
     * @return the downloader type to use, either from the system property {@code downloader}
     * or the default {@link DownloaderFactory#DEFAULT_DOWNLOADER}.
     * @throws IllegalArgumentException If the system property {@code downloader} is set
     *         to an unknown value.
     */
    private static DownloaderType getDownloaderType() {
        if (cachedDownloaderType == null) {
            cachedDownloaderType = determineDownloaderType();
        }

        return cachedDownloaderType;
    }

    /**
     * Determines the downloader type to use based on the system property {@code downloader}.
     * If the property is not set, it falls back to {@link DownloaderFactory#DEFAULT_DOWNLOADER}.
     * @return The downloader type to use.
     * @throws IllegalArgumentException If the system property {@code downloader} is set
     *         to an unknown value.
     */
    @Nonnull
    private static DownloaderType determineDownloaderType() {
        String propValue = System.getProperty("downloader");
        if (Utils.isNullOrEmpty(propValue)) {
            return DEFAULT_DOWNLOADER;
        }
        propValue = propValue.toUpperCase();
        // Use shortcut because RECORDING is quite long
        if (propValue.equals("REC")) {
            return DownloaderType.RECORDING;
        }
        try {
            return DownloaderType.valueOf(propValue);
        } catch (final IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown downloader name: " + propValue, e);
        }
    }

    @Nonnull
    public static Downloader getDownloader(final Class<?> clazz) {
        return getDownloader(getMockPath(clazz, null));
    }

    @Nonnull
    public static Downloader getDownloader(final Class<?> clazz,
                                           @Nullable final String specificUseCase) {
        return getDownloader(getMockPath(clazz, specificUseCase));
    }

    /**
     * Always returns a path without a trailing '/', so that it can be used both as a folder name
     * and as a filename. The {@link MockDownloader} will use it as a folder name, but other tests
     * can use it as a filename, if only one custom mock file is needed for that test.
     */
    @Nonnull
    public static String getMockPath(final Class<?> clazz,
                                     @Nullable final String specificUseCase) {
        String baseName = clazz.getName();
        if (specificUseCase != null) {
            baseName += "." + specificUseCase;
        }
        return "src/test/resources/mocks/v1/"
                + baseName
                .toLowerCase(Locale.ENGLISH)
                .replace('$', '.')
                .replace("test", "")
                .replace('.', '/');
    }

    /**
     * <p>
     * Returns an implementation of a {@link Downloader}.
     * </p>
     * <p>
     * If the system property {@code downloader} is set and is one of {@link DownloaderType},
     * then a downloader of that type is returned.
     * It can be passed in with Gradle by adding the argument {@code -Ddownloader=abcd},
     * where {@code abcd} is one of {@link DownloaderType}.
     * </p>
     * <p>
     * Otherwise it falls back to {@link DownloaderFactory#DEFAULT_DOWNLOADER}.
     * </p>
     *
     * @param path The path to the folder where mocks are saved/retrieved.
     * @throws IllegalArgumentException If the {@code downloader} system property is set
     *         to an unknown value.
     */
    @Nonnull
    protected static Downloader getDownloader(final String path) {
        final DownloaderType type = getDownloaderType();
        return switch (type) {
            case REAL -> DownloaderTestImpl.getInstance();
            case MOCK -> new MockDownloader(path);
            case RECORDING -> new RecordingDownloader(path);
        };
    }
}
