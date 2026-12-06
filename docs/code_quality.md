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
