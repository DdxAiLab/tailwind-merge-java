package com.github.ddxailab.tailwindmerge;

import static com.github.ddxailab.tailwindmerge.common.Validators.IS_ARBITRARY_VALUE;
import static com.github.ddxailab.tailwindmerge.common.Validators.IS_ARBITRARY_VARIABLE;
import static com.github.ddxailab.tailwindmerge.common.Validators.IS_NUMBER;

import java.util.Arrays;
import java.util.List;

/**
 * The {@code <utility>-opacity-*} classes of Tailwind CSS v3 and the class groups of the colors that
 * take their value. Tailwind CSS v4 replaced them with the {@code <utility>-<color>/<value>} syntax.
 */
enum LegacyOpacity {
    BG("bg", "bg-color"),
    TEXT("text", "text-color"),
    BORDER("border", "border-color", "border-color-x", "border-color-y", "border-color-s", "border-color-e",
            "border-color-bs", "border-color-be", "border-color-t", "border-color-r", "border-color-b",
            "border-color-l"),
    RING("ring", "ring-color"),
    DIVIDE("divide", "divide-color");

    private final String classGroupId;
    private final String classNameStart;
    private final List<String> colorClassGroupIds;

    LegacyOpacity(String utility, String... colorClassGroupIds) {
        this.classGroupId = utility + "-opacity";
        this.classNameStart = classGroupId + Constants.CLASS_NAME_SEPARATOR;
        this.colorClassGroupIds = Arrays.asList(colorClassGroupIds);
    }

    /**
     * Gets the group of these classes. It only exists while merging and parsing, it is not a config
     * group, so they do not conflict with the colors.
     */
    String getClassGroupId() {
        return classGroupId;
    }

    /** Tells whether the colors of a class group take the value of these classes. */
    boolean appliesTo(String colorClassGroupId) {
        return colorClassGroupIds.contains(colorClassGroupId);
    }

    /**
     * Gets the opacity of a {@code <utility>-opacity-<value>} base class name.
     *
     * @return the value ({@code 50}, {@code [0.35]}, {@code (--my-opacity)}), or {@code null} if the
     *         class is not an opacity class of this utility
     */
    String opacityOf(String baseClassName) {
        if (!baseClassName.startsWith(classNameStart)) {
            return null;
        }

        String value = baseClassName.substring(classNameStart.length());
        return IS_NUMBER.test(value) || IS_ARBITRARY_VALUE.test(value) || IS_ARBITRARY_VARIABLE.test(value)
                ? value
                : null;
    }
}
