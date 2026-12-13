# Abdul Samad Meer

## Extra Feature: Polarity

The twist is the ability to switch colors to shoot and absorb-to-charge system: matching enemy bullets fill a 100-point energy meter, and filling it temporarily gives the player faster, stronger shots. This is the right size because it changes dodging and combat into a risk-versus-reward decision, and its tests cover absorption, meter limits, activation, shot damage, cooldown, timer expiration, and reset behavior.

## Decomposition

| # | Step | Oracle |
|---:|---|---|
| 1 | Create the 600×800 Swing playfield and title/menu screen | eyes |
| 2 | Add held-key player movement inside the boundary | test + eyes |
| 3 | Implement polarity switching and matching/opposite bullet rules | test + eyes |
| 4 | Add enemy movement, enemy fire, meteors, scoring, and collisions | test + run |
| 5 | Add lives, game-over state, restart, and fresh-state reset | test + run |
| 6 | Add enemy health, player health effects, and boss scoring | test + run |
| 7 | Add HUD for score, lives, stage, energy, and polarity | eyes |
| 8 | Implement title, controls, pause, win, loss, and restart flow | eyes + run |
| 9 | Add animated ship and enemy visual effects | eyes |
| 10 | Twist part 1: absorb matching bullets and charge the energy meter | test |
| 11 | Twist part 2: activate Overdrive and apply stronger, faster shots | test + eyes |
| 12 | Add stage progression and the final boss at 2500 score | test + run |

## Grader Tour

| Requirement | Where to see it |
|---|---|
| Two kinds of opponents | Polarity enemies (CYAN and MAGENTA) shoot and drift in every stage; neutral meteors begin in stage 2, and the final boss appears after 2500 score. |
| Three kinds of things in the world | **Active:** polarity enemies that shoot and drift. **Passive:** neutral meteors (stage 2+) and green shield pickups that grant a one-hit shield. **Projectiles:** incoming enemy and boss bullets. |
| Three stages | The HUD advances through `STAGE 1`, `STAGE 2`, and later stages every 600 update frames. Enemy speed, health, shot interval, and meteor behavior become harder over time. Press **N** to advance one stage or **B** to jump straight to the boss. |
| Animation | The ship genuinely 2-frame animates between `ship_1.png` and `ship_2.png` every 8 scroll units; enemies use tinted/animated sprites; effects use their own sprites. |
| Twist | Match polarity to incoming enemy bullets to fill the green ENERGY meter. At 100, Overdrive begins automatically: 3-damage shots at a faster rate while the timer drains. |
| Title and controls | The title screen shows the game name **and the goal** ("Absorb matching bullets, survive the waves, and defeat the BOSS to win."); choose CONTROLS for the full in-game control guide including N/B skip keys. |
| Win and lose | Lose all three lives for the game-over screen. Defeat the boss to reach the win screen. |
| Restart | Press R after a win or loss to reset the game, or return to the title and start again. |

Stages are timed, and the boss is reached by score (2500 which is very easy to attain).

## Log Entries

### Entry 1: Java project setup and pure game model
**Prompt(s):** The game idea will be similar to that of Ikaruga which is Shoot Dodge Get Hit "Ikaruga" is a vertical shooter that features an unique polarity-switching gameplay. Switch the ship's polarity and "get hit and absorb" enemy bullets 

Create a pure-Java class GameModel (with no java.awt or javax.swing imports) and a Polarity enum with two values: CYAN and MAGENTA. Add a Player class with x, y, width, height, lives (the player has 3 lives ), absorbedEnergy (0 to 100), and activePolarity (default CYAN). Add methods to move the player within a 600x800 playable boundary, clamp coordinates so it cannot leave the screen, and toggle activePolarity between CYAN and MAGENTA. the key to toggle polarity should be E and the key to shoot a bullet should be SPACE. Keep all classes in the top-level directory with no package declarations."  
**Result:** ACCEPTED. The project was organized at the workspace root with no package declarations. `Player`, `Polarity`, and `GameModel` established the model boundary without Swing imports.  
**Verified by:** Compiled the Java sources. <br>
**Went wrong:** Some later GUI work initially lived outside the model; it was kept separate so non-GUI logic remained testable.

### Entry 2: Title and game-state flow
**Prompt(s):** “add a title screen to the game” and “Add game states TITLE, PLAYING, WIN, and GAME_OVER to GamePanel.” and "Add game states TITLE, PLAYING, WIN, and GAME_OVER to GamePanel. On TITLE, show the game title, goal, controls (Arrow keys/WASD to move, Space to shoot, Shift/Z to switch polarity, X for Overdrive, N to skip stage), and a Start button/Enter key trigger".
**Result:** ACCEPTED. `PolarityGamePanel` gained title-screen menu rendering and the play, win, and game-over states.  
**Verified by:** Ran `java Main.java`, moved through the title menu, opened controls page, and returned to the menu.  
**Went wrong:** The panel needed `requestFocusInWindow()` so Arrow keys and game controls were received reliably.

### Entry 3: Held-key movement and boundaries
**Prompt(s):** “Move Java Files from src to Workspace Root” and “Add continuous arrow-key movement and keep the ship inside the 600×800 boundary.”  
**Result:** ACCEPTED. The model clamped player coordinates inside the 600×800 playfield, while the panel polled held Arrow keys.  
**Verified by:** Ran the game and held each Arrow key against the screen boundaries and through the center of the field.  
**Went wrong:** Nothing.

### Entry 4: Polarity switching and collision rules
**Prompt(s):** “Implement Bullet Class with Polarity-Based Collisions,” “When E toggles the player polarity, matching enemy bullets should be absorbed and opposite bullets should remove a life,” and “Color-Matching Bullets and Fixing Enemy Off-Screen.”  
**Result:** ACCEPTED. E toggles polarity. Matching bullets charge energy and award score; opposite bullets damage the player; bullets and enemies are constrained to the playfield.  
**Verified by:** Used E during play and ran JUnit tests for matching and opposite collisions.  
**Went wrong:** The first collision tests compared image corners instead of the exact player rectangle and bullet center.

### Entry 5: Enemies, meteors, shots, and scoring
**Prompt(s):** “Creating Randomized Enemies That Fight Back,” “Add drifting, firing enemies and neutral meteors, plus scoring for kills and bullet absorption,” and “Add game enemies and fight-back behavior.”  
**Result:** ACCEPTED. Cyan and magenta enemies drift and fire, neutral meteors enter later stages, and kills or absorbed bullets update the score.  
**Verified by:** Ran the game through multiple stages and did multiple playtesting sessions.  
**Went wrong:** Some of flaming meteors were visually terrible so they got scrapped from the final game.

### Entry 6: HUD, states, and visual assets
**Prompt(s):** “Using Image Assets to Improve Game Visuals,” “for the background use only the background,” and “The lives remaining counter is not very visible with the spacebars and the background; improve contrast.”  
**Result:** ACCEPTED. Existing image assets were integrated where appropriate, the background remained the visual base, and HUD elements for lives, score, stage, energy, and polarity received clearer contrast.  
**Verified by:** Opened the game and checked the title, playfield, HUD, and win/loss screens against the background.  
**Went wrong:** Initial sprite and text combinations could blend into the background. The HUD and polarity effects were separated with stronger color and outline treatment.

### Entry 7: Rejected doubled-laser rendering
**Prompt(s):** “Make the ship fire a solid, clearly visible laser from the spaceship using the laser/shape rendering instead of separate shot sprites.”  
**Result:** REJECTED. The AI added two parallel laser shapes instead of producing one continuous solid beam originating from the ship.  
**Verified by:** Ran `java Main.java` and held Space. The visual result showed doubled laser shapes rather than the requested single solid laser.  
**Went wrong:** The AI interpreted the request as creating additional laser beams instead of replacing the existing shot rendering. The doubled-laser diff was rejected, and the existing projectile implementation remained in place.

### Entry 8: JUnit non-GUI test coverage
**Prompt(s):** "Create a test class named GameModelTest.java in the workspace top folder, using the default package. Write at least 10 substantive tests covering gameplay rules such as player movement and boundaries, collisions, polarity absorption versus damage, scoring, losing, win behavior, and reset. At least 3 tests must exercise the boss feature, for example boss activation, its attack/polarity behavior, and defeating it to reach WIN. Tests must check behavior, not just getters or constants.”  
**Result:** ACCEPTED. `GameModelTest` covers player movement, polarity rules, collisions, absorption, meter limits, damage, reset behavior, and progression.  
**Verified by:** Compiled all sources and ran the JUnit 5 suite using the direct commands documented in `README.md`.  
**Went wrong:** Some tests initially relied on Swing timing or randomized setup. They were rewritten around direct model state and fixed coordinates.

### Entry 9: Polarity Overdrive twist
**Prompt(s):** “add an overdrive mode where you once you absorb matching bullets, the energy meter charges” and “Fill a 100-point meter from absorbed bullets, trigger a timed powered state, and make its shots faster and stronger.”  
**Result:** ACCEPTED. At 100 energy, Overdrive activates automatically. Its shots move faster, deal 3 damage, have a shorter cooldown, and expire through a timer.  
**Verified by:** Ran the game and did multiple playtests and checked shot speed and damage, timer expiry, meter limits, and reset; also watched the HUD drain during play.  
**Went wrong:** None.

### Entry 10: Boss, stages, win/loss, and restart
**Prompt(s):** “Spawn a boss at 2500 score, let any polarity damage it, then show win or game-over and fix the restart screen.”  
**Result:** ACCEPTED. Stage difficulty advances, the boss appears at 2500 score and attacks with radial bursts, and defeat or depletion of three lives reaches the win or game-over state. R resets the game to a fresh state.  
**Verified by:** Ran boss-victory and final-life tests, then ran `java Main.java` and verified R restarts after both outcomes.  
**Went wrong:** None.

## Sprite Credits

- `ship_1.png`, `ship_2.png`, and `ship_3.png`: AX Assets, Spaceship Simple Assets, https://axassets.itch.io/spaceship-simple-assets?download
- `meteor.png` and `flaming_meteor.png`: AX Assets, Spaceship Simple Assets, https://axassets.itch.io/spaceship-simple-assets?download
- `laser.png`, `flare.png`, `explosion.png`, `powerup_icon.png`, and `score.png`: AX Assets, Spaceship Simple Assets, https://axassets.itch.io/spaceship-simple-assets?download
- Polarity tints, overlays, HUD shapes, enemies and remaining visual elements: drawn at runtime with `Graphics2D`.
