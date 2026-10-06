package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.InvalidListingTitleException;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public final class ListingTextNormalizer {
    public static final int TITLE_MIN_CODE_POINTS = 8;
    public static final int TITLE_MAX_CODE_POINTS = 120;
    private static final Pattern WHITESPACE = Pattern.compile("[\\p{Z}\\s]+");

    public NormalizedText normalizeTitle(String raw) {
        if (raw == null) {
            throw new InvalidListingTitleException("Title is required");
        }

        //Display value : preserve casing and ordinary characters
        String display = Normalizer.normalize(raw, Normalizer.Form.NFC);
        display = WHITESPACE.matcher(display).replaceAll(" ").strip();

        rejectForbiddenCodePoints(display);

        int length = display.codePointCount(0, display.length());


        if (length < TITLE_MIN_CODE_POINTS || length > TITLE_MAX_CODE_POINTS) {
            throw new InvalidListingTitleException("Title must contain between 8 and 120 characters");
        }

        String comparisonKey =
                Normalizer.normalize(display, Normalizer.Form.NFKC)
                        .toLowerCase(Locale.ROOT);

        comparisonKey =
                WHITESPACE.matcher(comparisonKey).replaceAll(" ").strip();

        return new NormalizedText(display, comparisonKey);
    }

    private void rejectForbiddenCodePoints(String value) {
        boolean forbidden = value.codePoints().anyMatch(codePoint -> {
            int type = Character.getType(codePoint);

            return type == Character.CONTROL || type == Character.FORMAT ||
                    type == Character.PRIVATE_USE || type == Character.UNASSIGNED || type == Character.SURROGATE;
        });

        if (forbidden) {
            throw new InvalidListingTitleException("Title contains unsupported invisible characters");
        }
    }

    public record NormalizedText(String displayValue, String comparisonKey) {
    }
}
