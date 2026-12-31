package org.skriptlang.skriptio.utility.web;

/**
 * Per-website settings.
 */
public record WebsiteSettings(long maxRequestBodySize) {

    public static final long DEFAULT_MAX_REQUEST_BODY = 64_000_000L;

    public WebsiteSettings {
        if (maxRequestBodySize <= 0) {
            throw new IllegalArgumentException("maxRequestBodySize must be positive");
        }
    }

    public static WebsiteSettings defaults() {
        return new WebsiteSettings(DEFAULT_MAX_REQUEST_BODY);
    }

}
