package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.InvalidListingTitleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public class ListingTextNormalizerTest {
    private final ListingTextNormalizer normalizer = new ListingTextNormalizer();

    @ParameterizedTest(name = "[{0}] -> display [{1}], key [{2}]")
    @CsvSource({
            "'10000 WoW Gold',      '10000 WoW Gold',       '10000 wow gold'",
            "'    10000   WoW   Gold  ',       '10000 WoW Gold', '10000 wow gold'",
            "'10000\u00A0WoW\u3000Gold',    '10000 WoW Gold',   '10000 wow gold'",
            "'ＷｏＷ Ｇｏｌｄ １００',        'ＷｏＷ Ｇｏｌｄ １００', 'wow gold 100'",
            // the 'ﬁ' ligature (one character) becomes 'f' + 'i' in the key
            "'ﬁnal fantasy gil',         'ﬁnal fantasy gil', 'final fantasy gil'"
    })
    void normalizesTitle(String raw, String expectedDisplay, String expectedKey) {
        ListingTextNormalizer.NormalizedText result = normalizer.normalizeTitle(raw);

        assertEquals(expectedDisplay, result.displayValue());
        assertEquals(expectedKey, result.comparisonKey());
    }

    @Test
    void treatsTabsAndLineBreaksAsSpaces() {
        ListingTextNormalizer.NormalizedText result = normalizer.normalizeTitle("10000\tWoW\nGold");

        assertEquals("10000 WoW Gold", result.displayValue());
    }

    @Test
    void composesAccentedCharactersInDisplayValue() {
        ListingTextNormalizer.NormalizedText result = normalizer.normalizeTitle("Poke\u0301mon cards");

        assertEquals("Pok\u00E9mon cards", result.displayValue());
    }

    @Test
    void titlesThatDifferOnlyInCaseAndSpacingShareTheSameKey() {
        String first = normalizer.normalizeTitle("10000 WoW Gold").comparisonKey();
        String second = normalizer.normalizeTitle("  10000   wow   GOLD ").comparisonKey();
        String third = normalizer.normalizeTitle("１００００ ＷｏＷ Ｇｏｌｄ").comparisonKey();

        assertEquals(first, second);
        assertEquals(first, third);
    }

    @Test
    void acceptsTitleWithExactlyMinimumLength() {
        String title = "a".repeat(ListingTextNormalizer.TITLE_MIN_CODE_POINTS);

        assertEquals(title, normalizer.normalizeTitle(title).displayValue());
    }

    @Test
    void rejectsTitleShorterThanMinimumLength() {
        String title = "a".repeat(ListingTextNormalizer.TITLE_MIN_CODE_POINTS - 1);

        assertThrows(InvalidListingTitleException.class, () ->
                normalizer.normalizeTitle(title));
    }

    @Test
    void acceptsTitleWithExactlyMaximumLength() {
        String title = "a".repeat(ListingTextNormalizer.TITLE_MAX_CODE_POINTS);

        assertEquals(title, normalizer.normalizeTitle(title).displayValue());
    }

    @Test
    void rejectsTitleLongerThanMaximumLength() {
        String title = "a".repeat(ListingTextNormalizer.TITLE_MAX_CODE_POINTS + 1);

        assertThrows(InvalidListingTitleException.class, () ->
                normalizer.normalizeTitle(title));
    }

    @Test
    void measuresLengthAfterCollapsingWhitespace() {
        assertThrows(InvalidListingTitleException.class, () -> normalizer.normalizeTitle("a             b"));
    }

    @Test
    void countsAnEmojiAsOneCharacter() {
        String title = "\uD83C\uDFAE".repeat(ListingTextNormalizer.TITLE_MAX_CODE_POINTS);

        assertDoesNotThrow(() -> normalizer.normalizeTitle(title));
    }

    @ParameterizedTest(name = "rejects invisible character #{index}")
    @ValueSource(strings = {
            "WoW gold\u200B 100k", //zero width space
            "WoW gold\u0007 100k", //control character(bell)
            "WoW gold\uE000 100k", //private-use character
            "WoW \u202Egold 100k", //right-to-left override
    })
    void rejectsInvisibleCharacters(String title) {
        assertThrows(InvalidListingTitleException.class, () -> normalizer.normalizeTitle(title));
    }

    @Test
    void rejectsNullTitle() {
        assertThrows(InvalidListingTitleException.class, () ->
                normalizer.normalizeTitle(null));
    }

}
