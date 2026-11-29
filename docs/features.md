# Features

## Merging behavior

tailwind-merge-java is built to be intuitive. It follows a set of rules to determine which class wins when there
are conflicts. Here is a brief overview of its conflict resolution.

### Last conflicting class wins

```java
twMerge.merge("p-5 p-2 p-4"); // → "p-4"
```

### Allows refinements

```java
twMerge.merge("p-3 px-5"); // → "p-3 px-5"
twMerge.merge("inset-x-4 right-4"); // → "inset-x-4 right-4"
```

### Resolves non-trivial conflicts

```java
twMerge.merge("inset-x-px -inset-1"); // → "-inset-1"
twMerge.merge("bottom-auto inset-y-6"); // → "inset-y-6"
twMerge.merge("inline block"); // → "block"
```

### Supports modifiers and stacked modifiers

```java
twMerge.merge("p-2 hover:p-4"); // → "p-2 hover:p-4"
twMerge.merge("hover:p-2 hover:p-4"); // → "hover:p-4"
twMerge.merge("hover:focus:p-2 focus:hover:p-4"); // → "focus:hover:p-4"
```

tailwind-merge-java knows when the order of standard modifiers matters and when not and resolves conflicts
accordingly.

### Supports arbitrary values

```java
twMerge.merge("bg-black bg-(--my-color) bg-[color:var(--mystery-var)]"); // → "bg-[color:var(--mystery-var)]"
twMerge.merge("grid-cols-[1fr,auto] grid-cols-2"); // → "grid-cols-2"
```

> **Note — Labels necessary in ambiguous cases**
>
> When using arbitrary values in ambiguous classes like `text-[calc(var(--rebecca)-1rem)]` tailwind-merge-java looks at the arbitrary value for clues to determine what type of class it is. In this case, like in most ambiguous classes, it would try to figure out whether `calc(var(--rebecca)-1rem)` is a length (making it a font-size class) or a color (making it a text-color class). For lengths it takes clues into account like the presence of the `calc()` function or a digit followed by a length unit like `1rem`.
>
> But it isn't always possible to figure out the type by looking at the arbitrary value. E.g. in the class `text-[theme(myCustomScale.rebecca)]` tailwind-merge-java can't know the type of the arbitrary value and will default to a text-color class. To make tailwind-merge-java understand the correct type of the arbitrary value in those cases, you can use CSS data type labels [which are used by Tailwind CSS to disambiguate classes](https://tailwindcss.com/docs/adding-custom-styles#resolving-ambiguities): `text-[length:theme(myCustomScale.rebecca)]`.

### Supports arbitrary properties

```java
twMerge.merge("[mask-type:luminance] [mask-type:alpha]"); // → "[mask-type:alpha]"
twMerge.merge("[--scroll-offset:56px] lg:[--scroll-offset:44px]");
// → "[--scroll-offset:56px] lg:[--scroll-offset:44px]"

// Don't do this!
twMerge.merge("[padding:1rem] p-8"); // → "[padding:1rem] p-8"
```

> **Note**
>
> tailwind-merge-java does not resolve conflicts between arbitrary properties and their matching Tailwind classes.

### Supports arbitrary variants

```java
twMerge.merge("[&:nth-child(3)]:py-0 [&:nth-child(3)]:py-4"); // → "[&:nth-child(3)]:py-4"
twMerge.merge("dark:hover:[&:nth-child(3)]:py-0 hover:dark:[&:nth-child(3)]:py-4");
// → "hover:dark:[&:nth-child(3)]:py-4"

// Don't do this!
twMerge.merge("[&:focus]:ring focus:ring-4"); // → "[&:focus]:ring focus:ring-4"
```

> **Note**
>
> Similarly to arbitrary properties, tailwind-merge-java does not resolve conflicts between arbitrary variants and their matching predefined modifiers for bundle size reasons.

The order of standard modifiers before and after an arbitrary variant in isolation (all modifiers before are one
group, all modifiers after are another group) does not matter for tailwind-merge-java. However, it does matter
whether a standard modifier is before or after an arbitrary variant both for Tailwind CSS and tailwind-merge-java
because the resulting CSS selectors are different.

### Supports important modifier

```java
twMerge.merge("p-3! p-4! p-5"); // → "p-4! p-5"
twMerge.merge("right-2! -inset-x-1!"); // → "-inset-x-1!"
```

The leading form of Tailwind CSS v3 (`!p-4`) is supported too, and
[rewritten to the current one](#moves-the-important-modifier-to-the-end).

### Supports postfix modifiers

```java
twMerge.merge("text-sm leading-6 text-lg/7"); // → "text-lg/7"
```

### Preserves non-Tailwind classes

```java
twMerge.merge("p-5 p-2 my-non-tailwind-class p-4"); // → "my-non-tailwind-class p-4"
```

### Supports custom colors out of the box

```java
twMerge.merge("text-red text-secret-sauce"); // → "text-secret-sauce"
```

## Updates classes to the current Tailwind CSS syntax

Besides resolving conflicts, tailwind-merge-java rewrites some classes written in the syntax of an older Tailwind
CSS version into the current one, so the result of `merge` can be used as it is with Tailwind CSS v4. It covers
the cases below. Only classes that tailwind-merge-java recognizes as Tailwind CSS classes are rewritten, and each
rewrite can be turned off in the [configuration](./api-reference.md#twmergeconfig). `parse` does not rewrite
anything.

### Moves the important modifier to the end

Tailwind CSS v3 wrote the important modifier before the utility (`!p-4`). Tailwind CSS v4 writes it at the end
(`p-4!`) and keeps the old form only as deprecated. `merge` understands both and returns the current one.

```java
twMerge.merge("!p-4"); // → "p-4!"
twMerge.merge("hover:!p-4"); // → "hover:p-4!"
twMerge.merge("!p-2 p-4!"); // → "p-4!" (both syntaxes conflict with each other)
twMerge.merge("!text-sm !leading-6 !text-lg/7"); // → "text-lg/7!"
twMerge.merge("!my-class !-m-2"); // → "!my-class -m-2!" (my-class is not a Tailwind class)
```

> **Note — Changed in 0.5.0**
>
> Up to 0.4.0 the `!` stayed where it was written, so the result of `merge` is different now. Also, a leading `!`
> combined with a `/` modifier could be given the wrong class group: `!text-lg/7` was taken for a text color, so
> `!text-lg/7 !text-sm` kept both classes. It is now a font size, like `text-lg/7!`.

To keep the `!` where it was written call `config.setRewriteLegacyImportantModifier(false)`.

### Renames classes of older versions

Some classes only changed their name. `merge` understands the old one, resolves its conflicts as the current one
and returns the current one.

| Old class | Current class |
| --- | --- |
| `bg-gradient-to-*` | `bg-linear-to-*` |
| `decoration-slice`, `decoration-clone` | `box-decoration-slice`, `box-decoration-clone` |
| `flex-grow`, `flex-grow-*` | `grow`, `grow-*` |
| `flex-shrink`, `flex-shrink-*` | `shrink`, `shrink-*` |
| `overflow-ellipsis` | `text-ellipsis` |
| `order-none` | `order-0` |

```java
twMerge.merge("flex-shrink-0"); // → "shrink-0"
twMerge.merge("bg-red-500 bg-gradient-to-r"); // → "bg-red-500 bg-linear-to-r"
twMerge.merge("decoration-red-500 decoration-slice"); // → "decoration-red-500 box-decoration-slice"
twMerge.merge("flex-grow-0 grow"); // → "grow"
twMerge.merge("hover:!overflow-ellipsis"); // → "hover:text-ellipsis!"
```

> **Note — Changed in 0.5.0**
>
> Up to 0.4.0 these classes were returned as written. `flex-grow*`, `flex-shrink*` and `overflow-ellipsis` were
> not recognized, and `bg-gradient-to-*`, `decoration-slice` and `decoration-clone` were taken for colors, so
> they removed the real color.

Classes that exist in both versions with a different meaning, like `shadow-sm`, `rounded`, `blur`, `ring` or
`outline-none`, are **not** renamed: there is no way to know for which version they were written. The
[upgrade guide](https://tailwindcss.com/docs/upgrade-guide) lists them.

Renaming is on by default; to turn it off call `config.setRewriteLegacyClassNames(false)`.

### Merges the legacy opacity classes

Tailwind CSS v3 set the opacity of a color with a separate class, like `bg-opacity-50`. Tailwind CSS v4 removed
those classes in favor of the `/<value>` syntax. tailwind-merge-java understands `bg-opacity-*`,
`text-opacity-*`, `border-opacity-*`, `ring-opacity-*` and `divide-opacity-*`: they do not remove the color, and
once the conflicts are resolved the value is moved into the color that survives.

```java
twMerge.merge("bg-red-300 bg-opacity-50"); // → "bg-red-300/50"
twMerge.merge("bg-opacity-50 bg-red-300"); // → "bg-red-300/50" (the order does not matter)
twMerge.merge("bg-red-300 bg-opacity-50 bg-blue-500"); // → "bg-blue-500/50"
twMerge.merge("bg-red-300 bg-opacity-[0.35]"); // → "bg-red-300/[0.35]"
twMerge.merge("hover:bg-red-300 hover:bg-opacity-50"); // → "hover:bg-red-300/50"
twMerge.merge("text-red-300 text-opacity-50"); // → "text-red-300/50"
twMerge.merge("border-t-red-300 border-b-blue-500 border-opacity-50");
// → "border-t-red-300/50 border-b-blue-500/50"
```

- The opacity is only applied to the color of the same utility that has the **same modifiers**:
  `bg-red-300 hover:bg-opacity-50` is left as it is, because the opacity only applies on hover.
- `border-opacity-*` applies to the border colors of every side.
- A color that already has its own opacity keeps it, as in Tailwind CSS v3: `bg-red-300/25 bg-opacity-50` →
  `bg-red-300/25`.
- Without a color, the opacity class is kept: `bg-opacity-50` → `bg-opacity-50`.
- The value is added to any color, also to `current` and `inherit`, which Tailwind CSS v3 left opaque.
- `placeholder-opacity-*` is not supported.
- It is on by default. To get the behavior of the reference library, where `bg-opacity-50` is just another
  background color, call `config.setLegacyBgOpacity(false)`; for the other four utilities,
  `config.setLegacyColorOpacity(false)`.

## Composition

tailwind-merge-java has some features that simplify composing class strings together.

### Supports multiple arguments

```java
twMerge.merge("some-class", "another-class yet-another-class", "so-many-classes");
// → "some-class another-class yet-another-class so-many-classes"
```

`null` and blank arguments are ignored, so optional classes can be passed directly:

```java
twMerge.merge("px-2", isActive ? "bg-blue-500" : null, extraClasses);
```

When there is nothing to merge, `merge` returns an empty string (never `null`).

## Performance

### Results are cached

Results get cached by default, so you don't need to worry about wasteful re-renders. The library uses a
computationally lightweight [LRU cache](<https://en.wikipedia.org/wiki/Cache_replacement_policies#Least_recently_used_(LRU)>)
which stores up to 500 different results by default (see `TwMergeConfig.setCacheSize`; a size lower than 1 turns
the cache off). The cache is applied after all arguments are joined together to a single string. This means that
if you call `merge` repeatedly with different arguments that result in the same string when joined, the cache
will be hit.

### Thread safety

A `TwMerge` instance is immutable apart from its cache, which is thread-safe, so a single instance can be shared
by all the threads of an application.

### Lazy initialization

`TwMerge.getDefault()` creates the shared default instance the first time it is called, rather than when the
class is loaded.

---

[Back to overview](./README.md)
