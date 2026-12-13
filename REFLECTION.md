### Entry 6: HUD, states, and visual assets
**Prompt(s):** “Using Image Assets to Improve Game Visuals,” “for the background use only the background,” and “The lives remaining counter is not very visible with the spacebars and the background; improve contrast.”  
**Result:** ACCEPTED. Existing image assets were integrated where appropriate, the background remained the visual base, and HUD elements for lives, score, stage, energy, and polarity received clearer contrast.  
**Verified by:** Opened the game and checked the title, playfield, HUD, and win/loss screens against the background.  
**Went wrong:** Initial sprite and text combinations could blend into the background. The HUD and polarity effects were separated with stronger color and outline treatment.

## Reflection
One of the main hurdles with using AI to code a game is when you want to implement game assets from 3rd party sources into the game. The problem with zoo code however is that it is unable to view images. The prompt that I gave zoo was:

"I have added assets in the asset folder that contain various images that are labelled according to what they do. please use those assets in this game to make it look better"

Because zoo was unable to view images, it created something smart. It created a python script that recreated the image using ASCII characters.

Example:
```
=== flaming_meteor.png (32, 32) ===
|                |
|       :        |
|       +:       |
|      .*-       |
|      :*=       |
|      -#+.      |
|      =#*:      |
|     .+%#-      |
|     :*@%=      |
|     :*@#=      |
|     =%@@*:     |
|    .*+++*=     |
|    :-...-=     |
|    :.:-:::     |
|    :::::::     |
|     :-:-:      |
```

```
=== ship_1.png (32, 32) ===
|                |
|       ..       |
|       .:       |
| .  :: :-..:. . |
| .. :: :-..-. ..|
| .. :-.::::-. ..|
| ...--:::---:.:.|
| .::-:::.:---::.|
| .::-::=..---:. |
| .::-:::..--::: |
|  ::::::::-:::. |
|  :-:.::::..::. |
|  :-.  .:.  :-. |
|  ::   -=.  .-. |
|  :.   +*:   :. |
|       :-       |
```

This was extremely surprising to me because I was not expecting the AI to recreate the image in ASCII. Zoo was able to accurately assign each sprite in the assets folder to each mechanic in the game. Furthermore, I was also not expecting the game to change the colors of the bullets as well. For example, the original asset for the bullet is yellow. Howveer the AI changed the color of the bullet in game to cyan and magenta. 

However the AI had multiple instances where the background of the game was using the `background.jpg` made the background look extremely cluttered. hence I had to tell the AI to make its own stars using java instead of using the image in the asset folder. Furthermor, the spaceship asset would blend into the background and make the game hard to play. Hence I would have to step in and tell AI what specific colors to use.