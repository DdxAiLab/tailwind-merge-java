package com.github.ddxailab.tailwindmerge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The leading important modifier of Tailwind CSS v3 is rewritten to the current syntax. It is an
 * addition to the reference library, which keeps the {@code !} where it was written.
 */
class LegacyImportantModifierTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "!p-4                                | p-4!",
        "p-4!                                | p-4!",
        "hover:!p-4                          | hover:p-4!",
        "dark:md:hover:!p-4                  | dark:md:hover:p-4!",
        "!-m-4                               | -m-4!",
        "hover:!-inset-x-px                  | hover:-inset-x-px!",
        "!w-1/2                              | w-1/2!",
        "!text-lg/7                          | text-lg/7!",
        "!bg-red-300/[0.5]                   | bg-red-300/[0.5]!",
        "![color:red]                        | [color:red]!",
        "[&>*]:!underline                    | [&>*]:underline!",
        "data-[state=open]:!w-(--my-width)   | data-[state=open]:w-(--my-width)!",
        "!bg-opacity-50                      | bg-opacity-50!",
        // Conflicts are resolved the same way, whatever the syntax
        "!font-medium !font-bold             | font-bold!",
        "!font-bold font-medium!             | font-medium!",
        "!font-bold font-thin                | font-bold! font-thin",
        "!text-lg/7 !text-sm                 | text-sm!",
        "!text-sm !leading-6 !text-lg/7      | text-lg/7!",
        "text-sm! !text-lg/7                 | text-lg/7!",
        "hover:focus:!p-2 focus:hover:!p-4   | focus:hover:p-4!",
        // Classes that are not Tailwind classes are never changed
        "!my-class hover:!other              | !my-class hover:!other",
        "!                                   | !",
        "!!p-4                               | !!p-4",
        "!p-4!                               | !p-4!",
    })
    void rewritesTheLeadingImportantModifier(String classLists, String expected) {
        assertEquals(expected, new TwMerge().merge(classLists));
    }

    @Test
    void mergingTheResultAgainDoesNotChangeIt() {
        TwMerge twMerge = new TwMerge();
        String result = twMerge.merge("!p-4 hover:!text-lg/7");

        assertEquals(result, twMerge.merge(result));
    }

    @Test
    void worksWithAPrefix() {
        TwMergeConfig config = new TwMergeConfig();
        config.setPrefix("tw");
        TwMerge twMerge = new TwMerge(config);

        assertEquals("tw:hover:p-4!", twMerge.merge("tw:hover:!p-4"));
        assertEquals("tw:p-4!", twMerge.merge("tw:!p-2 tw:p-4!"));
        // Classes without the prefix are not Tailwind classes
        assertEquals("!p-4", twMerge.merge("!p-4"));
    }

    @Test
    void isEnabledByDefault() {
        assertTrue(new TwMergeConfig().isRewriteLegacyImportantModifier());
    }

    @Test
    void whenDisabledTheClassesAreKeptAsWritten() {
        TwMergeConfig config = new TwMergeConfig();
        config.setRewriteLegacyImportantModifier(false);
        TwMerge twMerge = new TwMerge(config);

        assertEquals("hover:!p-4", twMerge.merge("hover:!p-4"));
        assertEquals("!bg-red-300/50", twMerge.merge("!bg-red-300 !bg-opacity-50"));
        // The class group does not depend on the option
        assertEquals("!text-sm", twMerge.merge("!text-lg/7 !text-sm"));
    }

    @Test
    void changingTheOptionAfterCreationHasNoEffect() {
        TwMergeConfig config = new TwMergeConfig();
        TwMerge twMerge = new TwMerge(config);

        config.setRewriteLegacyImportantModifier(false);

        assertEquals("p-4!", twMerge.merge("!p-4"));
    }
}
