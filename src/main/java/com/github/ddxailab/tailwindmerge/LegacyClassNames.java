package com.github.ddxailab.tailwindmerge;

import static com.github.ddxailab.tailwindmerge.common.Validators.IS_ARBITRARY_VALUE;
import static com.github.ddxailab.tailwindmerge.common.Validators.IS_ARBITRARY_VARIABLE;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Classes of older Tailwind CSS versions that have another name in the current one and produce the same
 * CSS. Names whose meaning changed between versions ({@code shadow-sm}, {@code rounded},
 * {@code outline-none}, ...) must never be listed here.
 *
 * @see <a href="https://tailwindcss.com/docs/upgrade-guide">Tailwind CSS upgrade guide</a>
 */
final class LegacyClassNames {

    private static final Map<String, String> RENAMED = new HashMap<>();

    static {
        for (String direction : new String[] {"t", "tr", "r", "br", "b", "bl", "l", "tl"}) {
            RENAMED.put("bg-gradient-to-" + direction, "bg-linear-to-" + direction);
        }
        RENAMED.put("decoration-slice", "box-decoration-slice");
        RENAMED.put("decoration-clone", "box-decoration-clone");
        RENAMED.put("overflow-ellipsis", "text-ellipsis");
        RENAMED.put("order-none", "order-0");
    }

    /** {@code flex-shrink} and {@code flex-grow}, with their optional value. */
    private static final Pattern FLEX_GROW_OR_SHRINK = Pattern.compile("^flex-(grow|shrink)(?:-(.+))?$");

    private static final Pattern INTEGER = Pattern.compile("^[0-9]+$");

    private LegacyClassNames() {
    }

    /**
     * Gets the current name of a legacy base class name.
     *
     * @param baseClassName a base class name without a postfix modifier
     * @return the current name, or {@code null} if the class is not a legacy one
     */
    static String currentNameOf(String baseClassName) {
        String renamed = RENAMED.get(baseClassName);
        if (renamed != null) {
            return renamed;
        }

        if (!FLEX_GROW_OR_SHRINK.matcher(baseClassName).find()) {
            return null;
        }

        String current = baseClassName.substring("flex-".length());
        int separator = current.indexOf(Constants.CLASS_NAME_SEPARATOR);
        if (separator < 0) {
            return current;
        }

        String value = current.substring(separator + 1);
        return INTEGER.matcher(value).find() || IS_ARBITRARY_VALUE.test(value) || IS_ARBITRARY_VARIABLE.test(value)
                ? current
                : null;
    }
}
