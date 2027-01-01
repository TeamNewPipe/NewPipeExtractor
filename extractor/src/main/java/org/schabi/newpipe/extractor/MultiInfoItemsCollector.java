package org.schabi.newpipe.extractor;

import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemsCollector;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItemExtractor;
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItemsCollector;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/*
 * Created by Christian Schabesberger on 12.02.17.
 *
 * Copyright (C) 2017 Christian Schabesberger <chris.schabesberger@mailbox.org>
 * InfoItemsSearchCollector.java is part of NewPipe Extractor.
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
 * along with NewPipe Extractor.  If not, see <http://www.gnu.org/licenses/>.
 */

/**
 * A collector that can handle many extractor types, to be used when a list contains items of
 * different types (e.g. search)
 * <p>
 * By default, this collector registers collectors for the following extractor types:
 * <ul>
 *     <li>{@link StreamInfoItemExtractor}</li>
 *     <li>{@link ChannelInfoItemExtractor}</li>
 *     <li>{@link PlaylistInfoItemExtractor}</li>
 * </ul>
 * Additional or custom collectors can be registered via {@link #registerCollector(Class,
 * InfoItemsCollector)}. Calling {@link #extract(InfoItemExtractor)} or
 * {@link #commit(InfoItemExtractor)} with an unregistered extractor type will raise an exception.
 */
public class MultiInfoItemsCollector extends InfoItemsCollector<InfoItem, InfoItemExtractor> {
    private final Map<Class<? extends InfoItemExtractor>,
            InfoItemsCollector<? extends InfoItem, ? extends InfoItemExtractor>> collectors =
            new LinkedHashMap<>();

    public MultiInfoItemsCollector(final int serviceId) {
        super(serviceId);
        registerCollector(StreamInfoItemExtractor.class, new StreamInfoItemsCollector(serviceId));
        registerCollector(ChannelInfoItemExtractor.class, new ChannelInfoItemsCollector(serviceId));
        registerCollector(
                PlaylistInfoItemExtractor.class, new PlaylistInfoItemsCollector(serviceId));
    }

    /**
     * Registers a collector for the given extractor type. If a collector is already registered
     * for {@code extractorType}, it is replaced.
     *
     * @param <E>           the extractor type handled by the collector
     * @param extractorType the extractor class to match using {@link Class#isInstance(Object)}
     * @param collector     the collector to delegate extraction, error reporting, and reset to
     */
    public final <E extends InfoItemExtractor> void registerCollector(
            final Class<E> extractorType,
            final InfoItemsCollector<? extends InfoItem, E> collector) {
        Objects.requireNonNull(extractorType, "extractorType must not be null");
        Objects.requireNonNull(collector, "collector must not be null");
        collectors.put(extractorType, collector);
    }

    @Override
    public List<Throwable> getErrors() {
        final List<Throwable> errors = new ArrayList<>(super.getErrors());
        for (final InfoItemsCollector<? extends InfoItem, ? extends InfoItemExtractor> collector
                : collectors.values()) {
            errors.addAll(collector.getErrors());
        }

        return Collections.unmodifiableList(errors);
    }

    @Override
    public void reset() {
        super.reset();
        for (final InfoItemsCollector<? extends InfoItem, ? extends InfoItemExtractor> collector
                : collectors.values()) {
            collector.reset();
        }
    }

    @Override
    public InfoItem extract(final InfoItemExtractor extractor) throws ParsingException {
        for (final Map.Entry<Class<? extends InfoItemExtractor>,
                InfoItemsCollector<? extends InfoItem, ? extends InfoItemExtractor>> entry
                : collectors.entrySet()) {
            if (entry.getKey().isInstance(extractor)) {
                return extractWithCollector(entry.getValue(), extractor);
            }
        }
        throw new IllegalArgumentException("Invalid extractor type: " + extractor);
    }

    @SuppressWarnings("unchecked")
    private <E extends InfoItemExtractor> InfoItem extractWithCollector(
            final InfoItemsCollector<? extends InfoItem, E> collector,
            final InfoItemExtractor extractor) throws ParsingException {
        return collector.extract((E) extractor);
    }
}
