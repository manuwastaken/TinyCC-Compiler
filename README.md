# TinyCC — TinyC to RISC-V compiler

TinyCC is a Java compiler for a C subset (TinyC). It parses source files into
an AST, checks types, can generate verification conditions for Z3, and emits
RISC-V assembly that runs on the [Venus](https://github.com/kvakil/venus)
simulator.

## Features

- Lexer and parser (provided framework) with a full AST implementation
- Semantic analysis for TinyC types, including pointers and functions
- RISC-V code generation (integer arithmetic, locals/globals, control flow, calls, pointers)
- Optional constant folding and dead-branch elimination (`-O`)
- Deductive verification with `_Assume`, `_Assert`, and annotated loops (`-v`)

## Requirements

- JDK 17 or newer (`java` and `javac` on `PATH`)
- Bash (Linux, macOS, WSL, or Git Bash on Windows)
- Native Z3 libraries for the verification tests (`-v`)
- `curl` or `wget`, plus `unzip`, to install Z3 on POSIX systems

Java dependencies used at compile and test time live in `libs/` (`junit`,
Hamcrest, Z3 Java API, Venus, MARS). Native Z3 binaries are platform-specific
and are installed locally.

## Quick start

```sh
bash build.sh
bash scripts/test.sh
```

Compile a TinyC program to RISC-V assembly:

```sh
scripts/tinycc -c path/to/program.c -o program.s
```

Verify a program with Z3 (after installing native libraries):

```sh
scripts/tinycc -v path/to/program.c
```

Enable optimizations before code generation:

```sh
scripts/tinycc -O -c path/to/program.c -o program.s
```

## Native Z3

Verification tests need `libz3` and `libz3java` next to the Java API jar.

Linux / macOS:

```sh
bash scripts/install_z3_posix.sh
```

Windows (from the repository root):

```bat
scripts\install_z3_windows.bat
```

Reinstall on POSIX with `Z3_FORCE=1 bash scripts/install_z3_posix.sh`.

## Repository layout

| Path | Contents |
|------|----------|
| `src/tinycc/` | Compiler, parser, semantic analysis, verification, RISC-V backend |
| `src/prog2/tests/` | Public JUnit 4 tests (AST, semantics, codegen, verification) |
| `scripts/` | `tinycc` launcher, test runner, Venus helper, Z3 installers |
| `libs/` | Java libraries (`*.jar`). Native Z3 files are installed here and gitignored |
| `.github/workflows/` | CI: JDK 17, Z3, build, and tests |

## Development container

`.devcontainer/` defines a VS Code Dev Container with the course Java / RISC-V
tooling. It is optional; a local JDK 17 install is enough to build and test.

## License

MIT. See [LICENSE](LICENSE).
