# tailwind-merge-java

A utility to efficiently merge [Tailwind CSS](https://tailwindcss.com) classes in Java without style conflicts.

- Supports Tailwind CSS v4 up to v4.3 (the same target as the reference project)
- [Updates classes to the current Tailwind CSS syntax](./features.md#updates-classes-to-the-current-tailwind-css-syntax):
  `!p-4` becomes `p-4!`, `flex-shrink-0` becomes `shrink-0`, and `bg-red-300 bg-opacity-50` becomes
  `bg-red-300/50`
- Thread-safe LRU caching
- Compatible with Java 8 or newer, no runtime dependencies

## Get Started

- [What is it for](./what-is-it-for.md)
- [Features](./features.md)
- [Limitations](./limitations.md)
- [Configuration](./configuration.md)
- [API reference](./api-reference.md)

## For maintainers

- [Development guide](./DEVELOPMENT.md)
- [Conversion checklist](./CHECKLIST.md)

## Contributing

Contributions are always welcome!

See [CONTRIBUTING.md](../CONTRIBUTING.md) for ways to get started. Please adhere to this project's
[CODE_OF_CONDUCT](../CODE_OF_CONDUCT.md).

## Acknowledgements 🙏

This project is a Java adaptation of [tailwind-merge-dotnet](https://github.com/desmondinho/tailwind-merge-dotnet)
by [desmondinho](https://github.com/desmondinho), which in turn is a C# adaptation of
[tailwind-merge](https://github.com/dcastil/tailwind-merge) originally developed by
[dcastil](https://github.com/dcastil).
