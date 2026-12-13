# Project 5 CS180 — Polarity

A 2D polarity-based shooter built in Java Swing. Pilot a ship, absorb matching-color bullets to charge Overdrive, dodge enemies and meteors, catch shield pickups, and defeat the boss to win.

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
| E | Switch polarity (CYAN ↔ MAGENTA) |
| P | Pause / resume |
| N | Skip to next stage (makes the game harder) |
| B | Skip directly to the boss (defeating the boss ends the game) |
| ESC | Back to menu |
| R | Restart (after win or loss) |

**Gameplay notes:**
- Matching-color enemy bullets are **absorbed** (charge the ENERGY meter); opposite-color bullets **damage** you.
- At 100 ENERGY, **Overdrive** activates: faster, stronger shots for a limited time.
- Green **shield pickups** spawn periodically — catching one blocks the next hit.
- The **boss** appears at 2500 score; defeat it to win.
- Stages advance automatically; use **N** or **B** to skip ahead for quick grading.

## How to Compile & Run the JUnit Tests

The project ships with `junit-platform-console-standalone-1.14.3.jar`.

```bash
# 1. Compile all source files (including the test)
javac -cp junit-platform-console-standalone-1.14.3.jar *.java

# 2. Run the test suite
java -jar junit-platform-console-standalone-1.14.3.jar execute -cp . --scan-class-path
```

This will discover and run `GameModelTest` and print a summary to the console.

In the future, I would approach the project differently by providing the AI with sprites and assets from the start. This allows me to plan my game around the assets and colors. In this project, I unfortunately did not have that luxury as I was bounded by the colors that the AI chose and I decided to go with it. This is also becasue of various outages of qwen and the model's limited capabilities. 