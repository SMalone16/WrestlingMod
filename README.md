# WrestlingMod 1.2

Open-world folkstyle for the TigerCraft classroom browser and Paper 1.21.11. Two players can tie up anywhere with clear sight and solid footing. Up to ten pairs can wrestle independently in a 20-player session.

## Start a round

1. In [TigerCraft](https://github.com/SMalone16/mc-web-client2026/tree/wrestling) use the `wrestling` branch or a version of `tigercraft` containing its changes. Run `bash startup.sh --lab wrestling` or choose **16** in the picker. Start with a fresh session if an earlier plugin revision is pinned.
2. Open the usual port 8080 link. Left- or right-click a player within normal reach (up to three blocks from your eyes to their hitbox). Either player can start the match immediately. You get 2.5 seconds of protection on join and four seconds after a bout.
3. Use `/wrestle` for standings. Run `wrestle reset` in the Paper console to end current bouts without scoring them, bring everyone back to spawn and clear eliminations, including offline players. Season totals survive. A new launcher SESSION starts fresh.

The [compiled plugin](dist/WrestlingMod.jar) needs the matching browser input handler for keyboard controls and the HUD. Use a dedicated session. This activity changes everyone to Adventure, blocks item use, pickups, drops, hunger and player combat, and makes pinned players spectators. It does not delete anyone's inventory. The launcher isolates wrestling from other activities.

## Stay in the circle

Find a clear 13 × 13 space away from other matches. A temporary orange wool mat appears beneath you. You face each other at center while “Wrestling Match Beginning in 3… 2… 1…” counts down. Start moving on the whistle or the GO! cue.

The black wool counts as in bounds. If the block under your feet is beyond the black circle, your opponent scores one point for your first exit and two more for your second. Your third exit forfeits the match. Each wrestler has a separate count. If both cross on the same tick, neither takes a penalty. After a stoppage, return to neutral at center for a one-second restart. The match clock pauses during countdowns. The mat disappears at the end and both players return to their starting locations.

## Learn the pressure

Keep WASD on your left hand and put your right middle finger on J. A row selects height. A column selects the side and distance from center. Hold a key for pressure. Release to recover. Chords average contact positions and consume more energy.

| Left outside | Left | Center | Right | Right outside | Contact |
| --- | --- | --- | --- | --- | --- |
| | Y | U | I | | Shoulders • long turning lever, narrower base |
| G | H | J | K | L | Hips • steer wide or drive straight |
| | N | M | , | | Knees • lower the center, post or settle |

**Hands off the mouse** — After the click, the view automatically tracks the other wrestler. W drives toward them, S creates space and A/D circle even when you are facing skyward. The camera switches to first person, then restores the previous perspective and returns to a level view after release. Spectators keep free look.

**Throw drill** — Circle right with D and reach to the right shoulder with I. Mirror with A and Y. The hips row also transfers rotation through an outside tie. Build rotation in one direction while the opponent loses balance. A successful throw scores a single three-point takedown. The defender can hold M during flight to land closer to their base. Back points cannot accrue in flight.

**First drill** — Have a partner stand still. Click them, wait for the whistle, hold M until the three-point takedown, then reach with I or Y. Follow their rotation with your view. Once tilt passes 55, switch to M for centered pressure. Keep both shoulders down until the gold ring closes. If you stay wide you can collect back points but cannot complete the pin.

**Second drill** — Start underneath. Match the attacker's local reach to cancel rotation. Try M and back away while they reach wide for an escape. If the pressure comes off, rotate with N or comma for a reversal. From neutral, step across with A or D and reach on that side. A square opponent with a low base is harder to move.

Watch the balance dot. Up is toward your opponent, sideways is across the line of contact. Orange means your weight is nearing the edge of your base. Gas measures remaining effort. Colored particles show each player's modeled center in the world. Turns and pins use physics and HUD feedback. Paper locks the crouching or swimming pose for the contact state. TigerCraft rotates the skin and moves the limbs for each role. This is a visual lift and roll around the contact line. The server keeps the players on the terrain instead of launching them into the air.

## What each wrestler sees

| Situation | Body and view |
| --- | --- |
| Stance / tie | Crouch facing the opponent, eyes just below standing height |
| Shot / sprawl | Shooter drops and looks up. Defender stretches out and looks down |
| Load / lift / air | Circle into the tie. The thrower tracks the lift and landing. The receiver rises through an arc and rotates toward the ceiling |
| Drive / land | Follow the opponent to the ground and descend into the ride |
| Ride / base | Top looks down over the opponent. Bottom posts and looks forward from knee height |
| Belly / turn / side | Swim pose low on the front, then roll toward the exposed side while the attacker follows the turn |
| Back / bridge | Look up from the mat, or raise a hip and turn the head to fight the count |
| Cover / flat | Top faces down. Both shoulders flat puts the bottom camera straight up |
| Switch / rolled | Counter-rotate into reversed roles |
| Rise / release | Recover to a neutral crouch as control breaks |

The HUD uses a signed turn meter from −100 to +100. At 55 the back is exposed. At 88 the model reaches a full face-up turn. The pin count also requires centered pressure.

## Scoring and round rules

| Event | Result |
| --- | --- |
| Establish control from neutral | 3 |
| Get free from bottom | 1 |
| Take control directly from bottom | 2 |
| Expose the back for 2 / 3 / 4 seconds | 2 / 3 / 4 once the turn ends |
| Settle at 88 or more with dominant centered pressure for 40 consecutive ticks | Pin and elimination until reset |
| Lead by 15 after exposure ends | Technical fall |
| Two minutes | Decision or sudden victory on the next lead |

This is a classroom adaptation. It uses one period with neutral restarts and no weight classes. Physical separation beyond four blocks, a height gap over 1.65 blocks or blocked sight for 12 ticks ends the exchange. The bottom player gets an escape if applicable, the leader wins, and a tie is released. Disconnecting during a bout forfeits. Only a pin eliminates. Top three total individual points and best records (wins, then fewest losses, then points) appear on every connected TigerCraft HUD. Statistics use player UUIDs in the plugin config and update at bout completion.

## Implementation and verification

The browser sends an unsigned two-byte big-endian mask over `club:wrestle`. Bits 0–10 follow `yuighjklnm,`. Changes send immediately, holds refresh every 150 ms and Paper drops stale input after nine ticks. The client supplies no target, force, score or outcome. The 10 Hz return payload contains HUD text, optional balance and pin metrics, and a JSON list of active bodies separated from the metrics by a tab. A fourth field signals the browser to synthesize a whistle once at each start. Each row is [entity ID, position name, heading in Mineflayer degrees, signed exposure, reach percent, transition percent, turn direction].

At 20 Hz, Paper uses WASD along the line joining the players and its tangent. Turn speed comes from the changing contact line. A damped spring integrates each center relative to the feet. Stance, lateral reach and displacement alter balance. Facing, yaw rate, drive, fatigue and moment arm feed control and roll. The contact spring and tangential velocity move both players in the world. The model uses equal mass and one signed roll axis. Tune coefficients in [Bout.java](src/club/Bout.java).

Build with JDK 21, zip and a bootstrapped Paper 1.21.11 server using `bash build.sh /path/to/paper/libraries`. Set ECJ to an absolute Eclipse compiler JAR path if javac is unavailable. The build runs [deterministic checks](src/club/Check.java) with assertions enabled before packaging. After changing the JAR, refresh the TigerCraft commit and SHA-256 pin.

For a classroom trial, verify chat and inventory release held keys, try opposite circles, break a count with a low post, reconnect a pinned player, and reset from console. Check simultaneous bouts on school hardware before a full class round.
