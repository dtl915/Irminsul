# Code quality: Checkstyle

Checkstyle runs in the `verify` phase (`./mvnw -B verify`, which CI runs) over main and test sources,
using [`config/checkstyle/checkstyle.xml`](../config/checkstyle/checkstyle.xml): Sun checks
(Checkstyle 10.26.1), adapted as that file's comments explain.

To see the report locally:

```bash
./mvnw -B checkstyle:check@checkstyle
```

## Baseline

- Date: 2026-12-06
- Commit: `ca8c8dd` (`main` before Checkstyle was added), checked with the config added in this change
- Total: **1558** violations

Top 10 rules:

| Rule | Violations |
|---|---:|
| JavadocVariable | 746 |
| MagicNumber | 232 |
| HiddenField | 170 |
| AvoidStarImport | 91 |
| JavadocPackage | 80 |
| DesignForExtension | 45 |
| VisibilityModifier | 43 |
| JavadocMethod | 39 |
| NewlineAtEndOfFile | 31 |
| RegexpSingleline (trailing spaces) | 24 |

The other 13 rules had 57 between them: LineLength 13, UnusedImports 8, JavadocStyle 7,
MultipleVariableDeclarations 6, MissingJavadocMethod 6, Indentation 6, WhitespaceAround 2,
ParameterNumber 2, MethodParamPad 2, JavadocType 2, NoWhitespaceBefore 1, MissingSwitchDefault 1,
HideUtilityClassConstructor 1.

## After

- Date: 2026-12-06
- Total: **0** violations (`./mvnw -B verify` passes, 577 tests)
- The build now fails on any violation (`failOnViolation=true`, `violationSeverity=warning`), so CI rejects
  new ones.

How the baseline went to zero:

| Rule | Baseline | How it was fixed |
|---|---:|---|
| JavadocVariable | 746 | A Javadoc comment on every field and enum constant (the count rose to 844 with the constants added for MagicNumber) |
| MagicNumber | 232 | Main code: named constants (JavaFX sizes and spacing, the icon grid, bounds indices) and a parameter counter in the DAOs. Tests: suppressed, see below |
| HiddenField | 170 | 166 were constructor and setter parameters, now allowed (see the config); 4 renamed |
| AvoidStarImport | 91 | Star imports replaced by single-type imports |
| JavadocPackage | 80 | A `package-info.java` in every main and test package |
| DesignForExtension | 45 | 17 classes nothing extends made `final`; Javadoc on the overridable methods of the two test fakes that are extended |
| VisibilityModifier | 43 | All in tests: fields made private, with accessors in `DaoTestBase`, `RepositoryContract` and `FakeLLMGateway` |
| JavadocMethod | 39 | Missing `@param`/`@return`/`@throws` tags added |
| NewlineAtEndOfFile, RegexpSingleline | 55 | Final newlines added, trailing spaces removed |
| Others (13 rules) | 57 | Lines wrapped, unused imports, Javadoc first sentences, one declaration per line, indentation, an exhaustive `switch` given a `default` |

## Suppressions

All are in [`config/checkstyle/suppressions.xml`](../config/checkstyle/suppressions.xml).

| Check | Where | Violations | Why |
|---|---|---:|---|
| MagicNumber | `src/test` | 90 | Expected values and sample data (node counts, timestamps, HTTP status codes) read best as literals next to the assertion that uses them. |
| ParameterNumber | `view/MainWindow.java` | 1 | Its public constructor takes 15 view models, controllers and views from `AppBuilder`. Fewer would need a parameter object, which changes a public signature, so it is left for its own change. |
| ParameterNumber | `view/ConceptActions.java` | 1 | Same, with 8 parameters. |
