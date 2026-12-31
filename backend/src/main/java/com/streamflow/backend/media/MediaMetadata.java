package com.streamflow.backend.media;

public record MediaMetadata(
        MediaType mediaType,
        String videoCodec,
        String audioCodec,
        Integer width,
        Integer height,
        Integer sampleRate,
        Integer channels,
        double duration
) {}