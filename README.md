# Launch Kit

CLI tool by Pyronix Studio to launch Minecraft: Java Edition.

Logs in with your Microsoft account, checks that you own the game, and
launches it with the right config, passing arguments directly instead
of going through the official launcher.

Right now it's CLI-only — a GUI (PyronixLauncher) is planned on top of
this later on.

## Requirements

- Java 21 (to run Launch Kit itself)
- The Java version required by the Minecraft version you want to launch
  (e.g. Java 17 for 1.17–1.20.4, Java 21 for 1.20.5+) — pass its path via `--javaDir`
- An owned copy of Minecraft: Java Edition
- A Microsoft account

## Usage

```
java -jar launch_kit.jar --mcv <version> --workDir <path> --gameDir <path> --javaDir <path> --noChecking <true|false>
```

All flags are optional and take a value (`--flag value`, no `--flag=value`).

| Flag           | Default                    | Description                         |
|----------------|------------------------------|--------------------------------------|
| `--mcv`        | `1.21.4`                    | Minecraft version to launch          |
| `--workDir`    | `.`                          | Base working directory               |
| `--gameDir`    | `<workDir>`                  | Minecraft game directory             |
| `--javaDir`    | `<java.home>` (current JRE) | Java installation directory          |
| `--noChecking` | `false`                      | Skips only the local resource/asset integrity checks |

Example:

```
java -jar launch_kit.jar --mcv 1.21.4 --workDir . --gameDir . --javaDir /usr/lib/jvm/java-21 --noChecking false
```

## License
Copyright (C) 2026 Pyronix Studio

This project is licensed under the GNU General Public License v3.0 —
see the [LICENSE](LICENSE) file for details.

---

This is an unofficial, third-party tool. Not affiliated with, endorsed,
sponsored, or specifically approved by Mojang Studios or Microsoft.
Minecraft is a trademark of Mojang Synergies AB. You need to own a
copy of Minecraft to use this tool.