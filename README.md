# WrestlingMod 1.5 — Reading pressure in 3D

Open-world folkstyle for the TigerCraft classroom browser and Paper 1.21.11. Two players can tie up anywhere with clear sight and solid footing. Up to ten pairs can wrestle independently in a 20-player session.

## Start a round

1. In [TigerCraft](https://github.com/SMalone16/mc-web-client2026/tree/wrestling) use the `wrestling` branch or a version of `tigercraft` containing its changes. Run `bash startup.sh --lab wrestling` or choose **18** in the picker. Start with a fresh session if an earlier plugin revision is pinned.
2. Open the usual port 8080 link. Left- or right-click a player within normal reach (up to three blocks from your eyes to their hitbox). Either player can start the match immediately. You get 2.5 seconds of protection on join and four seconds after a bout.
3. Use `/wrestle` for standings. Run `wrestle reset` in the Paper console to end current bouts without scoring them, bring everyone back to spawn and clear eliminations, including offline players. Season totals survive. A new launcher SESSION starts fresh.

TigerCraft option 18 builds 1.5 from pinned source using JDK 21 and Paper libraries. The older standalone JAR in dist is 1.4. For a standalone 1.5 build use the build instructions below. The plugin needs the matching browser input handler for keyboard controls and the HUD. Use a dedicated session. This activity changes everyone to Adventure, blocks item use, pickups, drops, hunger and player combat, and makes pinned players spectators. It does not delete anyone's inventory. The launcher isolates wrestling from other activities.

## Stay in the circle

Find a clear 13 × 13 space away from other matches. A temporary orange wool mat appears beneath you. You face each other at center while “Wrestling Match Beginning in 3… 2… 1…” counts down. Start moving on the whistle or the GO! cue.

The black wool counts as in bounds. If the block under your feet is beyond the black circle, your opponent scores one point for your first exit and two more for your second. Your third exit forfeits the match. Each wrestler has a separate count. If both cross on the same tick, neither takes a penalty. After a stoppage, return to neutral at center for a one-second restart. The match clock pauses during countdowns. The mat disappears at the end and both players return to their starting locations.

## Learn the controls: one keyboard, five states

WASD is relative to your opponent. W drives toward them, S makes space, A circles left and D circles right. In open neutral the camera faces your opponent. During contact the camera follows the midpoint from a fixed sideline. W still drives toward your opponent even if that means moving across the screen. No mouse is needed. Right-hand rows always represent the same body regions, but the current position determines what the input does. The live HUD shows the state, available chords, current action, balance, gas, score and control/exposure.

| Left outside | Left | Center | Right | Right outside | Body region |
| --- | --- | --- | --- | --- | --- |
| | Y | U | I | | Upper body / shoulders |
| G | H | J | K | L | Hips / waist |
| | N | M | , | | Knees / legs |

Hold a key or chord to build an action; release to recover gas. Keys on the left or right indicate that side. Center keys apply centered pressure. More keys cost more gas. The engine chooses one action per player per tick; the state, not the keyboard itself, decides the result. The listed chords are game abstractions, not instructions for performing physical wrestling moves.

### 1. Neutral — both on feet

| Keys | Action | Counter / destination |
| --- | --- | --- |
| Y / U / I | Left / centered / right hand fight or collar tie; build setup | Release or circle; no points directly |
| A + G/H (or G+H+J) | Left hip throw, including cowboy-style chord | S + hips or legs braces; D + legs sprawls; otherwise scramble |
| D + K/L (or J+K+L) | Right hip throw | Mirror the left counter; otherwise scramble |
| Hips without matching lateral movement | Hip positioning/circle | No automatic score |
| W + N/M/, | Shoot | D + N/M/, sprawls; S + legs/hips braces; otherwise scramble |
| N/M/, alone or with A | Level change / fake | No automatic takedown |
| D + N/M/, (without W) | Sprawl | Against a shot, gains a scramble advantage; then secure control |
| S + GHJKL or NM, | Hips and legs back / brace | Stops throw/shot buildup while held |

When two chords compete, backward brace takes priority over a shot or throw; W + legs takes priority over D + legs when moving diagonally. A throw needs matching hip side and circle direction. Hand fighting and fakes build temporary setup advantage, not points. A shot or throw earns no score until control is established.

### 2. Referee's position — top

| Keys | Action | Counter / destination |
| --- | --- | --- |
| Y / I | Choose the left/right shoulder. Hold W with Y or I to drive across in a half nelson | Bottom base, peel or clear resists; exposure leads to pinning |
| U / J | Centered ride | W strengthens the ride and counters stand-ups/switches |
| A + G/H or D + K/L | Hip tilt in matching direction | Bottom counters by building base and moving with the turn |
| Other hip inputs | Ride / follow hips | Maintains control |
| N / M / , | Ankle/leg ride | W adds pressure; slows bottom leg-clear setup |

A wide turn is not a pin. Once the back is exposed, switch to centered cover.

### 3. Referee's position — bottom

| Keys | Action | Counter / destination |
| --- | --- | --- |
| Y / U / I | Peel the tie / post; build setup | Top ride can maintain control |
| N / M / , | Build base | Creates a stronger stand-up or switch |
| A/D + N/M/, | Clear the leg / build base | Top ankle ride slows setup |
| W + J | Stand-up | Escape (+1), neutral; W + U/J or W + legs on top resists |
| A/D + wide hip key (G/H/K/L) | Switch / hip heist | Scramble; win control for reversal (+2), or clear for escape (+1) |
| Other hip inputs | Build base | No points by themselves |

### 4. Scramble / funk — neither wrestler has settled control

| Keys | Action | Counter / destination |
| --- | --- | --- |
| Y / U / I | Post / frame | Reduces an opponent's roll power |
| A/D + any hip key | Roll-through / funk | Gain control; during a throw, mirror the thrower's local strafe to follow the same world-space rotation |
| W + N/M/, | Capture / finish | S + legs reduces capture power |
| S + N/M/, | Clear / disengage | If unopposed long enough, neutral; escape only if there was prior control |
| N/M/, without forward/back | Base | Lower-power positional support |
| Other hip inputs | Circle | No control gain directly |

A left cowboy (A + G+H+J) can be countered after launch by D + hips because the wrestlers face opposite directions. The thrower can keep the original hip chord held to continue the roll. The contested control meter must settle before points are paid. A successful throw can immediately expose the back; a defended throw can return to neutral or give the opponent a takedown. A scramble with no winner after four seconds restores prior control, or neutral if neither had control.

### 5. Pinning — attacker and defender

| Role | Keys | Action |
| --- | --- | --- |
| Top | U, J or M (one or more centered keys) | Cover; W adds forward pressure |
| Top | Y/I or A/D + matching wide hips | Continue the turn, not a pin count |
| Top | Wide legs | Anchor / maintain contact |
| Top | Other hips | Ride pressure |
| Bottom | M + S (or M alone) | Bridge; interrupts dominant centered pressure |
| Bottom | A/D + hips or legs | Roll out; counter the signed exposure direction for extra leverage |
| Bottom | Y/U/I | Frame / post |
| Bottom | Other hips/legs | Base |

Exposure starts at 55 on the signed turn meter; a pin requires 88 or more and 40 consecutive ticks of dominant centered cover. Breaking the count does not immediately grant an escape: clearing exposure returns both players to referee's position. Near-fall points are paid once when an exposure ends (2/3/4 seconds = 2/3/4 points). Hold W with centered cover to contest a bridge; switch sides and use the live turn meter to defend.

## Full state map

```mermaid
flowchart TD
    N["Neutral: both on feet"] -->|"Shot / throw / sprawl counter"| S["Scramble / funk"]
    S -->|"Clear or unresolved neutral exchange"| N
    S -->|"Secure control: +3 takedown or +2 reversal"| T["Referee's top"]
    S -->|"Opponent secures control"| B["Referee's bottom"]
    S -->|"Throw with exposure: +3 takedown"| P["Pinning: cover / defend"]
    T <-->|"Same position, opposite perspectives"| B
    T -->|"Turn exposes back"| P
    B -->|"Switch / hip heist"| S
    B -->|"Stand-up: +1 escape"| N
    S -->|"Previously controlled wrestler clears: +1"| N
    P -->|"Bridge / roll clears exposure; pay near fall"| T
    P -->|"Defender clears exposure"| B
    P -->|"40 continuous flat ticks"| F["Pin: match over"]
    T -->|"Boundary / physical separation"| N
    B -->|"Boundary / physical separation"| N
    S -->|"Boundary / physical separation"| N
    P -->|"Boundary / physical separation"| N
```

Top and bottom are simultaneous views of one controlled position, not independent match states. A reversal exchanges those roles. The pin, technical fall, decision and third exit are terminal results; a restart is neutral. Physical separation restarts the exchange rather than awarding an early decision. The previously controlled wrestler receives one escape point if control was broken. Existing mat, countdown, poses and leaderboard behavior remain in place.

## Playtest drills

1. **Shot / sprawl:** W+M versus D+M. The defender should gain the scramble advantage and switch to W+M to capture. No takedown before control.
2. **Cowboy / funk:** A+G+H+J versus a passive opponent; repeat with S+M before launch, then D+hips after launch. Compare results.
3. **Ride / escape:** top holds W+J while bottom tries W+J. Bottom peels or builds base; when the ride weakens, stand for one point.
4. **Switch / reversal:** bottom holds A or D with a wide hip key, then continues into the scramble. Secure control for two points.
5. **Turn / pin:** top Y/I, then W+U/J/M. Bottom M+S or rolls with A/D+legs. Watch the count reset and the near-fall payment.

### Mechanics, dynamics, aesthetics (MDA)

Mechanics: contextual chords, setup, fatigue, opposed momentum, control, exposure and scoring. Dynamics: feinting, chaining attacks, reacting to counters, changing roles and deciding when to recover. Aesthetics: the feeling of a live, competitive wrestling exchange where a player can read and react instead of memorizing a separate keyboard for each move.

## Read the pressure

A tie, shot or throw switches **both** wrestlers to an elevated sideline view. The camera stays level with the same side of the mat through scrambles, rides, throws and bridges. Only the models turn. Open neutral returns to first person after a short release window (0.4 seconds), so changing grips won't flicker the camera. Spectators keep their own view.

- **Mint** is your center of mass. **Dashed amber** is your opponent. The server rounds their position and pressure to steps of one sixth so you can read a trend without knowing their exact balance.
- **Height and depth** are separate. Follow the vertical line from each ball to its footprint on the tilted equator. The footprint shows balance over the base. The ball rises as the wrestler stands and drops as they flatten. The far edge of the equator is dashed. The rim warns red at 80% of your base.
- **White arrow** shows the direction both bodies are sliding from unequal pressure. The number is estimated pressure travel in blocks per second, excluding walking, the spacing spring and collisions. The curved arrow shows rotation. The prompts use your own keys, even on the opposite side of the mat.
- **Try it in pairs.** From top, compare W + J with W + Y or W + I. The centered drive moves the pair without winding up a turn. A shoulder grip redirects pressure across the body. Bottom can hold M to post or U to peel. Repeat after bottom has spent their stamina. A tired post gives way sooner. Once the back is exposed, switch to a centered cover to start the count.
- Pressure and sustained leverage move weight toward the edge. Breaking balance with a shot or throw starts a scramble. Win control to score. A hard ride can flatten a weak base for half a second. Post with legs or peel to recover sooner. A turn can expose the back, and a bridge can tip the covering wrestler off. A fall still takes a sustained count.
- Your stamina bar drops as you push. Holding more keys costs more and slows recovery. Release movement and grips for the fastest recovery. Try short bursts with a pause between attempts.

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

This is a classroom adaptation. It uses one period with neutral restarts and no weight classes. Physical separation beyond four blocks, a height gap over 1.65 blocks or blocked sight for 12 ticks restarts the exchange in neutral. The bottom player gets an escape if applicable. Disconnecting during a bout forfeits. Only a pin eliminates. Top three total individual points and best records (wins, then fewest losses, then points) appear on every connected TigerCraft HUD. Statistics use player UUIDs in the plugin config and update at bout completion.

## Implementation and verification

The browser sends an unsigned two-byte big-endian mask over `club:wrestle`. Bits 0–10 follow `yuighjklnm,`. Changes send immediately, holds refresh every 150 ms and Paper drops stale input after nine ticks. The client supplies no target, force, score or outcome. The 10 Hz return payload contains HUD text, optional space-separated metrics (own side, lean, lateral and forward pressure ×1000, the same four rival values ×6, stamina percent, pin ticks, contact opponent ID or −1, and rim flash 0/1/2 for none/self/rival, own and rival heights in blocks ×100 and ×6, pressure drift per tick ×100 across and forward, signed turn rate ×10, role 0/1/2 for open/top/bottom, and signed exposure), and a JSON list of active bodies separated from the metrics by a tab. A fourth field signals the browser to synthesize a whistle once at each start. Each row is [entity ID, position name, heading in Mineflayer degrees, signed exposure, reach percent, transition percent, turn direction].

At 20 Hz, Paper uses WASD along the contact line and tangent. A damped spring models balance and contact movement. The server interprets the current phase and role, resolves opposed actions, then sends the existing pose/HUD protocol. Fatigue, setup, balance and contextual counters influence progress. The model uses a damped equal-mass slide and a single roll axis. Each player’s local axes oppose the other’s. The difference in pressure produces travel. During a turn, lateral pressure above the center of mass and downward pressure off-center create a signed moment. Post strength, stamina and rotational inertia reduce angular acceleration. Exposure requires rotation to 55. The sphere is a projected pose estimate, with the original horizontal base as its scoring boundary. See [Bout.java](src/club/Bout.java).

Build with JDK 21, zip and a bootstrapped Paper 1.21.11 server using `bash build.sh /path/to/paper/libraries`. Set ECJ to an absolute Eclipse compiler JAR path if javac is unavailable. For core-only verification without Paper, run `mkdir -p build/check && javac -d build/check src/club/Bout.java src/club/Check.java && java -ea -cp build/check club.Check`. The full build runs [deterministic checks](src/club/Check.java) with assertions enabled before packaging. After changing the source, refresh the TigerCraft commit and source hashes.

For a classroom trial, verify chat and inventory release held keys, try opposite circles, break a count with a low post, reconnect a pinned player, and reset from console. Check simultaneous bouts on school hardware before a full class round.
