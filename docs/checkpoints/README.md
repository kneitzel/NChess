# Local game checkpoints

[Contents](../README.md) · [Player instructions](guide.md) · [Design](implementation.md) · [Checks and recovery](operations.md)

A checkpoint saves the played game and its clock state on this computer.
PGN exchange, the engine process and the active replay cursor are outside this scope.

## Functional specification

Scope · Local game files in the development build. See [the handbook](../README.md) for other formats.

| ID | Starting state and action | Expected outcome |
| --- | --- | --- |
| SAVE-01 | Save an ongoing timed game, wait and open the file. | The played position, active side and remaining times are restored. The clock stays paused until resumed. Time spent away is free. |
| SAVE-02 | Open an unsupported or inconsistent checkpoint during a game. | Invalid data is rejected before replacing the game. The desktop reports the failure. |
| SAVE-03 | Save to a destination that cannot be replaced. | The application reports failure. A failed replacement of a nonempty directory leaves its existing file intact. |

## Worked example

The clock test gives each player ten seconds and a two-second increment.
White spends three seconds on **1. e4** and has nine left. Black spends
two seconds before the save. After a simulated day away the position
still has Black to move with eight seconds remaining. After resuming and
spending one second on **1... e5**, Black has nine seconds left.

See [verification by rule](operations.md#verification-by-rule) for the distinction between model and UI evidence.
