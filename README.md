# Project 5 CS180 — Polarity

A 2D side-scrolling shooter built in Java Swing. Pilot a ship, dodge meteors, shoot enemies, and switch polarities to survive.

## How to Compile & Run the Game

All commands are run from the **top folder of the workspace** (where `Main.java` lives).

```bash
# 1. Compile all source files
javac *.java

# 2. Run the game
java Main
```


### How to Play

| Control | Action |
|---|---|
| Arrow keys / WASD | Move the ship |
| Space | Fire |
| Shift (or E) | Switch polarity |

## How to Compile & Run the JUnit Tests

The project ships with `junit-platform-console-standalone-1.14.3.jar`.

```bash
# 1. Compile all source files (including the test)
javac -cp junit-platform-console-standalone-1.14.3.jar *.java

# 2. Run the test suite
java -jar junit-platform-console-standalone-1.14.3.jar execute -cp . --scan-class-path
```

This will discover and run `GameModelTest` and print a summary to the console.
