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
- Filesystem events differ between operating systems and JDKs. CI builds on JDK 21 and runs the tests on Linux, macOS and Windows with JDK 8, 11 and 21.
- To run the tests on another JDK locally, use `./mvnw verify -Djvm=/path/to/jdk/bin/java`.

## Pull requests

- One change per pull request, explaining what changes and why.
- Run `./mvnw verify` before opening it.
- CI and SonarCloud must pass.
- Don't break the public API. `./mvnw verify` checks it against the last release and fails on an incompatible change. Breaking changes wait for the next major version.

By contributing, you agree that your contribution is licensed under the [MIT License](LICENSE).

## Releasing (maintainers)

Push a tag `vX.Y.Z`. GitHub Actions runs the full test matrix and, if it passes, publishes version `X.Y.Z` to Maven Central. It then creates a GitHub Release with notes generated from the merged pull requests.

After a release, set `japicmp.baseline` in `pom.xml` to the released version. For a major version with intended breaking changes, set it to that new version once it's released, and skip the check until then with `-Djapicmp.skip`.
