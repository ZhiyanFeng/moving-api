package com.lycheetech.movingapi.lookup.reviewtag;

/**
 * Whether a {@link ReviewTag} reads as a compliment or a complaint, so the
 * mobile app can render it with the right color/icon (e.g. green chip for
 * POSITIVE, red for NEGATIVE) without hardcoding a tag-code allowlist.
 */
public enum ReviewTagSentiment {
    POSITIVE,
    NEGATIVE
}
