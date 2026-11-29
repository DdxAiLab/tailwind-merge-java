package com.github.ddxailab.tailwindmerge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Support for the {@code text-opacity-*}, {@code border-opacity-*}, {@code ring-opacity-*} and
 * {@code divide-opacity-*} classes of Tailwind CSS v3. It is an addition to the reference library,
 * which treats them as one more color.
 */
class LegacyColorOpacityTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "text-red-500 text-opacity-50                       | text-red-500/50",
        "text-opacity-50 text-red-500                       | text-red-500/50",
        "border-red-500 border-opacity-50                   | border-red-500/50",
        "ring-red-500 ring-opacity-50                       | ring-red-500/50",
        "divide-red-500 divide-opacity-50                   | divide-red-500/50",
        "text-[#B91C1C] text-opacity-[0.35]                 | text-[#B91C1C]/[0.35]",
        "ring-(--my-color) ring-opacity-(--my-opacity)      | ring-(--my-color)/(--my-opacity)",
        // The last opacity wins and goes into the color that survives
        "text-red-500 text-opacity-50 text-opacity-75       | text-red-500/75",
        "text-red-500 text-opacity-50 text-blue-500         | text-blue-500/50",
        // Each utility has its own opacity
        "text-red-500 border-blue-500 text-opacity-50       | text-red-500/50 border-blue-500",
        "text-red-500 bg-blue-500 bg-opacity-25 text-opacity-50 | text-red-500/50 bg-blue-500/25",
        "text-opacity-50 border-opacity-50                  | text-opacity-50 border-opacity-50",
        // A border opacity applies to the colors of every side
        "border-t-red-500 border-opacity-50                 | border-t-red-500/50",
        "border-red-500 border-x-blue-500 border-opacity-50 | border-red-500/50 border-x-blue-500/50",
        "border-t-red-500/25 border-b-blue-500 border-opacity-50 | border-t-red-500/25 border-b-blue-500/50",
        // Only the colors with the same modifiers receive the opacity
        "hover:text-red-500 hover:text-opacity-50           | hover:text-red-500/50",
        "text-red-500 hover:text-opacity-50                 | text-red-500 hover:text-opacity-50",
        // The important modifier, in both syntaxes
        "text-red-500! text-opacity-50!                     | text-red-500/50!",
        "!text-red-500 !text-opacity-50                     | text-red-500/50!",
        "text-red-500! text-opacity-50                      | text-red-500! text-opacity-50",
        // An explicit opacity of the color wins
        "text-red-500/25 text-opacity-50                    | text-red-500/25",
        // Classes of the same utilities that are not colors
        "text-lg text-opacity-50                            | text-lg text-opacity-50",
        "border-2 border-dashed border-opacity-50           | border-2 border-dashed border-opacity-50",
        "ring-2 ring-opacity-50                             | ring-2 ring-opacity-50",
        "divide-x-2 divide-opacity-50                       | divide-x-2 divide-opacity-50",
    })
    void mergesTheOpacityIntoTheColor(String classLists, String expected) {
        assertEquals(expected, new TwMerge().merge(classLists));
    }

    @Test
    void worksWithAPrefix() {
        TwMergeConfig config = new TwMergeConfig();
        config.setPrefix("tw");

        assertEquals("tw:text-red-500/50", new TwMerge(config).merge("tw:text-red-500 tw:text-opacity-50"));
    }

    @Test
    void isEnabledByDefault() {
        assertTrue(new TwMergeConfig().isLegacyColorOpacity());
    }

    @Test
    void whenDisabledItBehavesLikeTheReference() {
        TwMergeConfig config = new TwMergeConfig();
        config.setLegacyColorOpacity(false);
        TwMerge twMerge = new TwMerge(config);

        assertEquals("text-opacity-50", twMerge.merge("text-red-500 text-opacity-50"));
        // The background opacity has its own option
        assertEquals("bg-red-300/50", twMerge.merge("bg-red-300 bg-opacity-50"));
    }

    @Test
    void doesNotDependOnTheBackgroundOpacityOption() {
        TwMergeConfig config = new TwMergeConfig();
        config.setLegacyBgOpacity(false);
        TwMerge twMerge = new TwMerge(config);

        assertEquals("text-red-500/50", twMerge.merge("text-red-500 text-opacity-50"));
        assertEquals("bg-opacity-50", twMerge.merge("bg-red-300 bg-opacity-50"));
    }

    @Test
    void changingTheOptionAfterCreationHasNoEffect() {
        TwMergeConfig config = new TwMergeConfig();
        TwMerge twMerge = new TwMerge(config);

        config.setLegacyColorOpacity(false);

        assertEquals("text-red-500/50", twMerge.merge("text-red-500 text-opacity-50"));
    }
}
