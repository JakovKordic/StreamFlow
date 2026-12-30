package com.streamflow.backend.media;

public record MediaMetadata(
        String codecName,
        int width,
        int height,
        double duration
) {}