package com.github.ddxailab.tailwindmerge;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Renamed classes of older Tailwind CSS versions get their current name. It is an addition to the
 * reference library.
 */
class LegacyClassNamesTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "bg-gradient-to-t          | bg-linear-to-t",
        "bg-gradient-to-tr         | bg-linear-to-tr",
        "bg-gradient-to-r          | bg-linear-to-r",
        "bg-gradient-to-br         | bg-linear-to-br",
        "bg-gradient-to-b          | bg-linear-to-b",
        "bg-gradient-to-bl         | bg-linear-to-bl",
        "bg-gradient-to-l          | bg-linear-to-l",
        "bg-gradient-to-tl         | bg-linear-to-tl",
        "decoration-slice          | box-decoration-slice",
        "decoration-clone          | box-decoration-clone",
        "flex-grow                 | grow",
        "flex-grow-0               | grow-0",
        "flex-grow-[2]             | grow-[2]",
        "flex-shrink               | shrink",
        "flex-shrink-0             | shrink-0",
        "flex-shrink-(--my-shrink) | shrink-(--my-shrink)",
        "overflow-ellipsis         | text-ellipsis",
        "order-none                | order-0",
    })
    void writesTheCurrentName(String legacy, String current) {
        TwMerge twMerge = new TwMerge();

        assertAll(
                () -> assertEquals(current, twMerge.merge(legacy)),
                () -> assertEquals("md:hover:" + current, twMerge.merge("md:hover:" + legacy)),
                () -> assertEquals(current + "!", twMerge.merge(legacy + "!")),
                () -> assertEquals("hover:" + current + "!", twMerge.merge("hover:!" + legacy)),
                // Both names are the same class
                () -> assertEquals(current, twMerge.merge(current + " " + legacy)),
                () -> assertEquals(current, twMerge.merge(legacy + " " + current)),
                () -> assertEquals(
                        twMerge.parse(current).getClassGroupId(), twMerge.parse(legacy).getClassGroupId()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        // They no longer remove the colors
        "bg-red-500 bg-gradient-to-r              | bg-red-500 bg-linear-to-r",
        "decoration-red-500 decoration-slice      | decoration-red-500 box-decoration-slice",
        // They conflict as their current names do
        "bg-none bg-gradient-to-r                 | bg-linear-to-r",
        "flex-shrink-0 shrink                     | shrink",
        "flex-grow-0 flex-1                       | flex-1",
        "overflow-ellipsis text-clip              | text-clip",
        "order-none order-2                       | order-2",
        "decoration-clone box-decoration-slice    | box-decoration-slice",
    })
    void resolvesConflictsAsTheCurrentName(String classLists, String expected) {
        assertEquals(expected, new TwMerge().merge(classLists));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "bg-gradient-to-x", "bg-gradient-to-r/50", "flex-shrink-foo", "flex-shrink-1.5", "flex-shrink-",
        "flex-shrink-[1]/[2]", "flex-grown", "overflow-ellipsis-2", "-order-none", "my-flex-grow",
        // Classes whose meaning depends on the Tailwind CSS version are never renamed
        "shadow", "shadow-sm", "rounded", "rounded-sm", "blur", "drop-shadow", "ring", "outline",
        "outline-none",
    })
    void keepsOtherClasses(String className) {
        assertEquals(className, new TwMerge().merge(className));
    }

    @Test
    void mergingTheResultAgainDoesNotChangeIt() {
        TwMerge twMerge = new TwMerge();
        String result = twMerge.merge("!flex-shrink-0 bg-gradient-to-r order-none");

        assertEquals("shrink-0! bg-linear-to-r order-0", result);
        assertEquals(result, twMerge.merge(result));
    }

    @Test
    void worksWithAPrefix() {
        TwMergeConfig config = new TwMergeConfig();
        config.setPrefix("tw");
        TwMerge twMerge = new TwMerge(config);

        assertEquals("tw:hover:shrink-0!", twMerge.merge("tw:hover:!flex-shrink-0"));
        // Classes without the prefix are not Tailwind classes
        assertEquals("flex-shrink-0", twMerge.merge("flex-shrink-0"));
    }

    @Test
    void parseReportsTheClassAsWritten() {
        ParsedClass parsed = new TwMerge().parse("hover:flex-shrink-[2]!");

        assertEquals("hover:flex-shrink-[2]!", parsed.getClassName());
        assertEquals("flex-shrink-[2]", parsed.getBaseClassName());
        assertEquals("shrink", parsed.getClassGroupId());
        assertEquals("2", parsed.getArbitraryValue().get().getValue());
    }

    @Test
    void isEnabledByDefault() {
        assertTrue(new TwMergeConfig().isRewriteLegacyClassNames());
    }

    @Test
    void whenDisabledItBehavesLikeTheReference() {
        TwMergeConfig config = new TwMergeConfig();
        config.setRewriteLegacyClassNames(false);
        TwMerge twMerge = new TwMerge(config);

        assertEquals("flex-shrink-0 shrink", twMerge.merge("flex-shrink-0 shrink"));
        assertEquals("bg-gradient-to-r", twMerge.merge("bg-red-500 bg-gradient-to-r"));
        // Not a recognized class then, so its important modifier is not moved either
        assertEquals("!flex-shrink-0", twMerge.merge("!flex-shrink-0"));
        // The important modifier has its own option
        assertEquals("p-4!", twMerge.merge("!p-4"));
    }

    @Test
    void keepsTheLeadingImportantModifierWhenOnlyItsRewriteIsDisabled() {
        TwMergeConfig config = new TwMergeConfig();
        config.setRewriteLegacyImportantModifier(false);

        assertEquals("hover:!shrink-0", new TwMerge(config).merge("hover:!flex-shrink-0"));
    }

    @Test
    void changingTheOptionAfterCreationHasNoEffect() {
        TwMergeConfig config = new TwMergeConfig();
        TwMerge twMerge = new TwMerge(config);

        config.setRewriteLegacyClassNames(false);

        assertEquals("shrink-0", twMerge.merge("flex-shrink-0"));
    }
}
