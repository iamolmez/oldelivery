# Building from Source

## Requirements

- Java Development Kit 21
- Git, when cloning from a repository

Gradle does not need to be installed separately because the wrapper is included.

## Windows

```powershell
.\gradlew.bat clean build
```

## Linux and macOS

```bash
chmod +x gradlew
./gradlew clean build
```

The compiled file is created at:

```text
build/libs/OlDelivery-1.1.6.jar
```

## Build target

- Java toolchain: 21
- Paper API: 1.21
- Compile-only integrations: VaultAPI and PlaceholderAPI
- Runtime library: SQLite JDBC

Always run a clean build before publishing. Then test startup, task creation, scheduling, delivery completion, restart persistence, and every optional integration included in the release claims.
