# Contributing

Bug reports, fixes and improvements are welcome.

- For anything bigger than a small fix, open an issue first so we can agree on the approach.
- Found a security problem? Don't open a public issue, see [SECURITY.md](SECURITY.md).
- Everyone taking part follows the [Code of Conduct](CODE_OF_CONDUCT.md).

## Build

Building needs JDK 17 or newer. The library itself runs on Java 8 and newer.

```bash
./mvnw verify          # compile, test and check formatting
./mvnw spotless:apply  # fix formatting
```

On Windows, use `mvnw.cmd`.

## Tests

- A fix comes with a test that fails without it.
- Use JUnit 5, AssertJ for assertions and Awaitility for waiting. Don't use `Thread.sleep`.
- Filesystem events differ between operating systems and JDKs. CI runs Linux, macOS and Windows on JDK 8, 11 and 21.

## Pull requests

- One change per pull request, explaining what changes and why.
- Run `./mvnw verify` before opening it.
- For changes users will notice, add a line under "Unreleased" in the [changelog](README.md#changelog).
- CI and SonarCloud must pass.

By contributing, you agree that your contribution is licensed under the [MIT License](LICENSE).

## Git blame

The code was reformatted once. To hide that commit from `git blame` (GitHub already does):

```bash
git config blame.ignoreRevsFile .git-blame-ignore-revs
```

## Releasing (maintainers)

Push a tag `vX.Y.Z`. GitHub Actions runs the full test matrix and, if it passes, publishes version `X.Y.Z` to Maven Central.
