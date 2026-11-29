package com.github.ddxailab.tailwindmerge;

import com.github.ddxailab.tailwindmerge.common.ArbitraryValue;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A utility for merging conflicting Tailwind CSS classes and for parsing single class names.
 *
 * <p>The configuration is copied when the instance is created, so changing it afterwards has no
 * effect. Instances are safe to share between threads.</p>
 */
public final class TwMerge {

    private static final Pattern CLASSES_SEPARATOR = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);

    private final TwMergeContext context;
    private final LruCache<String, String> cache;
    /** The legacy opacity classes that the configuration enables. */
    private final Set<LegacyOpacity> legacyOpacities;
    private final boolean rewriteLegacyClassNames;
    private final boolean rewriteLegacyImportantModifier;

    /** Holder idiom: the shared instance is created the first time {@link #getDefault()} is called. */
    private static final class DefaultHolder {
        static final TwMerge INSTANCE = new TwMerge();
    }

    /**
     * Gets a shared instance with the default configuration, created lazily on first use.
     *
     * <p>It is the Java counterpart of registering {@code TwMerge} as a singleton in the C# dependency
     * injection container. Use it when the default configuration is enough; to customize the
     * configuration create your own instance with {@link #TwMerge(TwMergeConfig)} and share it.</p>
     *
     * @return the shared instance; it is thread-safe
     */
    public static TwMerge getDefault() {
        return DefaultHolder.INSTANCE;
    }

    /**
     * Initializes a new instance with the default configuration.
     */
    public TwMerge() {
        this(new TwMergeConfig());
    }

    /**
     * Initializes a new instance with the given configuration.
     *
     * @param config the configuration; it is copied, so later changes to it are ignored
     */
    public TwMerge(TwMergeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("config must not be null");
        }
        this.context = new TwMergeContext(config);
        this.cache = new LruCache<>(config.getCacheSize());
        this.legacyOpacities = enabledLegacyOpacities(config);
        this.rewriteLegacyClassNames = config.isRewriteLegacyClassNames();
        this.rewriteLegacyImportantModifier = config.isRewriteLegacyImportantModifier();
    }

    private static Set<LegacyOpacity> enabledLegacyOpacities(TwMergeConfig config) {
        Set<LegacyOpacity> enabled = EnumSet.noneOf(LegacyOpacity.class);
        if (config.isLegacyBgOpacity()) {
            enabled.add(LegacyOpacity.BG);
        }
        if (config.isLegacyColorOpacity()) {
            enabled.addAll(EnumSet.complementOf(EnumSet.of(LegacyOpacity.BG)));
        }
        return enabled;
    }

    /**
     * Merges the given class names, resolving any conflicts if present.
     *
     * <p>With the default configuration, the Tailwind CSS classes that are kept are also updated to the
     * current syntax:</p>
     *
     * <ul>
     * <li>the leading important modifier of v3 is moved to the end ({@code !p-4} becomes {@code p-4!},
     * see {@link TwMergeConfig#setRewriteLegacyImportantModifier(boolean)});</li>
     * <li>renamed classes get their current name ({@code flex-shrink-0} becomes {@code shrink-0}, see
     * {@link TwMergeConfig#setRewriteLegacyClassNames(boolean)});</li>
     * <li>an opacity class like {@code bg-opacity-50} or {@code text-opacity-50} is merged into its
     * color (see {@link TwMergeConfig#setLegacyBgOpacity(boolean)} and
     * {@link TwMergeConfig#setLegacyColorOpacity(boolean)}).</li>
     * </ul>
     *
     * @param classNames the CSS classes to be merged; {@code null} and blank entries are ignored
     * @return the merged CSS classes, or an empty string if there is nothing to merge
     */
    public String merge(String... classNames) {
        if (classNames == null) {
            return "";
        }

        StringBuilder joined = new StringBuilder();
        for (String className : classNames) {
            if (className == null || isBlank(className)) {
                continue;
            }
            if (joined.length() > 0) {
                joined.append(' ');
            }
            joined.append(className);
        }

        if (joined.length() == 0) {
            return "";
        }

        String joinedClassNames = joined.toString();
        String cachedResult = cache.get(joinedClassNames);
        if (cachedResult != null) {
            return cachedResult;
        }

        String result = merge(joinedClassNames);
        cache.put(joinedClassNames, result);

        return result;
    }

    /**
     * Splits a single class name into its parts, interpreting it as {@link #merge(String...)} does with
     * the configuration of this instance (prefix, theme and class groups).
     *
     * <p>White space around the class is ignored. A class that does not belong to any class group, or
     * that lacks the configured prefix, is not an error: see {@link ParsedClass#isRecognized()} and
     * {@link ParsedClass#isExternal()}. The result is not cached.
     *
     * @param className the class to parse, e.g. {@code md:hover:bg-red-300/50!}
     * @return the parts of the class
     * @throws IllegalArgumentException if {@code className} is {@code null}, is blank or holds more
     *         than one class
     */
    public ParsedClass parse(String className) {
        String singleClassName = requireSingleClassName(className);
        ClassModifiersInfo info = context.splitModifiers(singleClassName);
        Resolution resolution = info.isExternal() ? null : resolve(info);

        String baseClassName = info.getBaseClassName();

        if (resolution == null) {
            return new ParsedClass(singleClassName, info.getModifiers(), info.hasImportantModifier(),
                    baseClassName, "", null, null, "", info.isExternal());
        }

        String modifier = "";

        if (resolution.hasPostfixModifier) {
            int slash = info.getPostfixModifierPosition();

            if (slash < baseClassName.length() - 1
                    && !context.isSlashPartOfValue(baseClassName, resolution.classGroupId)) {
                modifier = baseClassName.substring(slash + 1);
                baseClassName = baseClassName.substring(0, slash);
            }
        }

        ArbitraryValue arbitraryValue = null;
        ParsedClass.ArbitraryProperty arbitraryProperty = null;

        if (resolution.classGroupId.startsWith(TwMergeContext.ARBITRARY_PROPERTY_GROUP_PREFIX)
                && baseClassName.startsWith("[")) {
            String name = resolution.classGroupId.substring(TwMergeContext.ARBITRARY_PROPERTY_GROUP_PREFIX.length());
            // The base class name is "[name:value]"
            arbitraryProperty = new ParsedClass.ArbitraryProperty(
                    name, baseClassName.substring(name.length() + 2, baseClassName.length() - 1));
        } else {
            arbitraryValue = findArbitraryValue(baseClassName);
        }

        return new ParsedClass(singleClassName, info.getModifiers(), info.hasImportantModifier(), baseClassName,
                modifier, arbitraryValue, arbitraryProperty, resolution.classGroupId, false);
    }

    /** Gets the only class of a string, splitting it on white space as the merge does. */
    private static String requireSingleClassName(String className) {
        if (className == null) {
            throw new IllegalArgumentException("className must not be null");
        }

        String result = null;
        if (!isBlank(className)) {
            for (String part : CLASSES_SEPARATOR.split(className)) {
                if (part.isEmpty()) {
                    continue;
                }
                if (result != null) {
                    throw new IllegalArgumentException("className must hold a single class: " + className);
                }
                result = part;
            }
        }

        if (result == null) {
            throw new IllegalArgumentException("className must not be blank");
        }
        return result;
    }

    /**
     * Finds the arbitrary value or variable that ends a base class name, after the first {@code -} that
     * is followed by {@code [} or {@code (}.
     *
     * @return the arbitrary value, or {@code null} if there is none
     */
    private static ArbitraryValue findArbitraryValue(String baseClassName) {
        for (int i = 1; i < baseClassName.length(); i++) {
            char currChar = baseClassName.charAt(i);
            if (currChar == '[' || currChar == '(') {
                return baseClassName.charAt(i - 1) == Constants.CLASS_NAME_SEPARATOR
                        ? ArbitraryValue.from(baseClassName.substring(i)).orElse(null)
                        : null;
            }
        }
        return null;
    }

    /**
     * Finds the class group of a class that has the configured prefix. It is the interpretation shared
     * by {@link #merge(String...)} and {@link #parse(String)}.
     *
     * @return the class group of the class, or {@code null} if it is not a Tailwind class
     */
    private Resolution resolve(ClassModifiersInfo info) {
        String baseClassName = info.getBaseClassName();
        Integer postfixModifierPosition = info.getPostfixModifierPosition();
        boolean hasPostfixModifier = postfixModifierPosition != null;
        String classGroupId;

        if (!hasPostfixModifier) {
            Resolution legacy = resolveLegacy(baseClassName);
            if (legacy != null) {
                return legacy;
            }
        }

        if (hasPostfixModifier) {
            String baseClassNameWithoutPostfix = baseClassName.substring(0, postfixModifierPosition);
            classGroupId = context.getClassGroupId(baseClassNameWithoutPostfix);

            String classGroupIdWithPostfix =
                    !isNullOrEmpty(classGroupId) && context.isPostfixLookupClassGroup(classGroupId)
                            ? context.getClassGroupId(baseClassName)
                            : null;
            if (!isNullOrEmpty(classGroupIdWithPostfix) && !classGroupIdWithPostfix.equals(classGroupId)) {
                classGroupId = classGroupIdWithPostfix;
                hasPostfixModifier = false;
            }
        } else {
            classGroupId = context.getClassGroupId(baseClassName);
        }

        if (isNullOrEmpty(classGroupId)) {
            if (!hasPostfixModifier) {
                return null;
            }

            classGroupId = context.getClassGroupId(baseClassName);

            if (isNullOrEmpty(classGroupId)) {
                return null;
            }

            hasPostfixModifier = false;
        }

        return new Resolution(classGroupId, hasPostfixModifier);
    }

    /**
     * Finds the class group of a class of an older Tailwind CSS version that has to be updated.
     *
     * @param baseClassName a base class name without a postfix modifier
     * @return the resolution, or {@code null} if the class is not a legacy one that is enabled
     */
    private Resolution resolveLegacy(String baseClassName) {
        for (LegacyOpacity opacity : legacyOpacities) {
            String value = opacity.opacityOf(baseClassName);
            if (value != null) {
                return new Resolution(opacity.getClassGroupId(), false, null, opacity, value);
            }
        }

        String currentName = rewriteLegacyClassNames ? LegacyClassNames.currentNameOf(baseClassName) : null;
        if (currentName == null) {
            return null;
        }

        // A custom configuration may not have the class group of the current name
        String classGroupId = context.getClassGroupId(currentName);
        return isNullOrEmpty(classGroupId)
                ? null
                : new Resolution(classGroupId, false, currentName, null, null);
    }

    private String merge(String classList) {
        Set<String> classGroupsInConflict = new HashSet<>();
        String[] classNames = CLASSES_SEPARATOR.split(classList);

        // The classes are visited from the last to the first, so the result is built in reverse
        List<KeptClass> kept = new ArrayList<>();

        for (int i = classNames.length - 1; i >= 0; i--) {
            String originalClassName = classNames[i];
            if (originalClassName.isEmpty()) {
                // Leading whitespace produces an empty first part
                continue;
            }

            ClassModifiersInfo info = context.splitModifiers(originalClassName);
            Resolution resolution = info.isExternal() ? null : resolve(info);

            if (resolution == null) {
                // Not a Tailwind class
                kept.add(KeptClass.unrelated(originalClassName));
                continue;
            }

            String classGroupId = resolution.classGroupId;
            boolean hasPostfixModifier = resolution.hasPostfixModifier;

            String variantModifier = String.join(String.valueOf(Constants.MODIFIER_SEPARATOR),
                    context.sortModifiers(info.getModifiers()));

            String modifierId = info.hasImportantModifier()
                    ? variantModifier + Constants.IMPORTANT_MODIFIER
                    : variantModifier;

            String classId = modifierId + classGroupId;

            if (!classGroupsInConflict.add(classId)) {
                // Tailwind class omitted due to conflict
                continue;
            }

            for (String classGroup : context.getConflictingClassGroupIds(classGroupId, hasPostfixModifier)) {
                classGroupsInConflict.add(modifierId + classGroup);
            }

            // Tailwind class not in conflict
            String text = toCurrentSyntax(originalClassName, info, resolution.currentBaseClassName);
            kept.add(new KeptClass(
                    text, modifierId, classGroupId, hasPostfixModifier, resolution.opacity, resolution.opacityValue));
        }

        applyLegacyOpacities(kept);

        StringBuilder result = new StringBuilder();
        for (int i = kept.size() - 1; i >= 0; i--) {
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(kept.get(i).text);
        }
        return result.toString();
    }

    /**
     * Moves the value of every surviving legacy opacity class (Tailwind CSS v3), like
     * {@code text-opacity-50}, into the surviving colors of its utility that have the same modifiers,
     * as {@code text-<color>/<value>}, and drops the opacity class. An opacity class with no matching
     * color is kept. A color that already has its own {@code /<value>} keeps it, as in Tailwind CSS v3
     * where an explicit alpha ignores the opacity class; the opacity class is dropped.
     */
    private static void applyLegacyOpacities(List<KeptClass> kept) {
        for (int i = 0; i < kept.size(); i++) {
            KeptClass opacity = kept.get(i);
            if (opacity.opacity == null) {
                continue;
            }

            // Several border colors may survive, one per side; the other utilities have at most one
            boolean hasColor = false;
            for (KeptClass color : kept) {
                if (opacity.opacity.appliesTo(color.classGroupId)
                        && opacity.modifierId.equals(color.modifierId)) {
                    hasColor = true;
                    if (!color.hasPostfixModifier) {
                        color.text = withOpacity(color.text, opacity.opacityValue);
                    }
                }
            }

            if (hasColor) {
                kept.remove(i);
                i--;
            }
        }
    }

    /**
     * Writes a Tailwind class in the current syntax: with the current name of a renamed class and, if
     * the configuration says so, with the important modifier at the end ({@code hover:!p-4} becomes
     * {@code hover:p-4!}). The prefix and the variants are not changed.
     *
     * @param currentBaseClassName the current name of the base class name, or {@code null} if it has not
     *                             changed
     */
    private String toCurrentSyntax(String className, ClassModifiersInfo info, String currentBaseClassName) {
        boolean important = info.hasImportantModifier();
        boolean leading = important && className.charAt(className.length() - 1) != Constants.IMPORTANT_MODIFIER;
        boolean moveImportant = leading && rewriteLegacyImportantModifier;
        if (currentBaseClassName == null && !moveImportant) {
            return className;
        }

        // Everything before the base class name and its important modifier, wherever that one is
        String baseClassName = info.getBaseClassName();
        String start = className.substring(0, className.length() - baseClassName.length() - (important ? 1 : 0));
        String name = currentBaseClassName != null ? currentBaseClassName : baseClassName;

        if (!important) {
            return start + name;
        }
        return leading && !moveImportant
                ? start + Constants.IMPORTANT_MODIFIER + name
                : start + name + Constants.IMPORTANT_MODIFIER;
    }

    /** Appends {@code /<opacity>} to a class, before its trailing important modifier if it has one. */
    private static String withOpacity(String className, String opacity) {
        boolean trailingImportant =
                !className.isEmpty() && className.charAt(className.length() - 1) == Constants.IMPORTANT_MODIFIER;
        String body = trailingImportant ? className.substring(0, className.length() - 1) : className;
        return body + '/' + opacity + (trailingImportant ? String.valueOf(Constants.IMPORTANT_MODIFIER) : "");
    }

    /** The class group of a Tailwind class and how it was found. */
    private static final class Resolution {
        final String classGroupId;
        /** Whether the class group was found treating the {@code /} as a postfix modifier. */
        final boolean hasPostfixModifier;
        /** The current name of a renamed base class name, otherwise {@code null}. */
        final String currentBaseClassName;
        /** The kind of a legacy opacity class, otherwise {@code null}. */
        final LegacyOpacity opacity;
        /** The value of a legacy opacity class, otherwise {@code null}. */
        final String opacityValue;

        Resolution(String classGroupId, boolean hasPostfixModifier) {
            this(classGroupId, hasPostfixModifier, null, null, null);
        }

        Resolution(String classGroupId, boolean hasPostfixModifier, String currentBaseClassName,
                LegacyOpacity opacity, String opacityValue) {
            this.classGroupId = classGroupId;
            this.hasPostfixModifier = hasPostfixModifier;
            this.currentBaseClassName = currentBaseClassName;
            this.opacity = opacity;
            this.opacityValue = opacityValue;
        }
    }

    /** A class that survived the conflict resolution, with what is needed to merge legacy opacities. */
    private static final class KeptClass {
        /** The class as it goes into the result: as written, or updated to the current syntax. */
        String text;
        /** Variants and important modifier, or {@code null} for classes that are not Tailwind classes. */
        final String modifierId;
        final String classGroupId;
        final boolean hasPostfixModifier;
        /** The kind of a legacy opacity class, otherwise {@code null}. */
        final LegacyOpacity opacity;
        /** The value of a legacy opacity class, otherwise {@code null}. */
        final String opacityValue;

        KeptClass(String text, String modifierId, String classGroupId, boolean hasPostfixModifier,
                LegacyOpacity opacity, String opacityValue) {
            this.text = text;
            this.modifierId = modifierId;
            this.classGroupId = classGroupId;
            this.hasPostfixModifier = hasPostfixModifier;
            this.opacity = opacity;
            this.opacityValue = opacityValue;
        }

        static KeptClass unrelated(String text) {
            return new KeptClass(text, null, null, false, null, null);
        }
    }

    private static boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }

    /** Like {@code string.IsNullOrWhiteSpace}: whitespace is the Unicode one, not only ASCII. */
    private static boolean isBlank(String value) {
        for (int i = 0; i < value.length(); ) {
            int codePoint = value.codePointAt(i);
            if (!Character.isWhitespace(codePoint) && !Character.isSpaceChar(codePoint)
                    && codePoint != '\u0085') {
                return false;
            }
            i += Character.charCount(codePoint);
        }
        return true;
    }
}
