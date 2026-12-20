# How game replay works

[Replay home](README.md) · [Developer reference contents](../README.md#developer-reference) · [Player guide](guide.md) · [Checks and recovery](operations.md)

At [7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6),
replay is a view of the existing local game. It needs no separate service,
engine, file format or copy of the position history.

## Components and data flow

```mermaid
flowchart TD
    M["MainView · menus and tabs"] -->|pause| N["NotationPane · move table and controls"]
    N -->|start, pause, seek| P["GamePlayback · one FX delay"]
    N -->|numbered jump| G["GameViewModel · review cursor"]
    P -->|browse| G
    G -->|rows and selection| N
    S["LocalGameSession · played line and clock"] -->|positions, moves and time| G
    G -->|displayed position and markings| B["MainView · ChessBoard"]
```

<details>
<summary>Class relationships and the JavaFX timer</summary>

```mermaid
classDiagram
    MainView *-- NotationPane
    MainView *-- ChessBoard
    MainView --> GameViewModel
    NotationPane *-- GamePlayback
    NotationPane --> GameViewModel
    NotationPane --> NotationRow
    GamePlayback *-- PauseTransition
    GamePlayback --> GameViewModel
    GameViewModel *-- LocalGameSession
    GameViewModel --> NotationRow
    class GamePlayback {
        toggle()
        interval(double seconds)
        seek(int ply)
        pause()
        advance()
    }
    class GameViewModel {
        browse(int ply)
        jump(String text)
        displayedPly()
        plyCount()
    }
```

</details>

The [session and view model](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L55-L93) keep the
live state separate from the selected position. [Publishing a snapshot](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L819-L855)
chooses the board and last-move marker by displayed ply. It takes the clock
and result from the live session. It also disables input, undo and redo
while reviewing. A [computer reply](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L559-L596) can
extend the line without moving a cursor on an earlier position.

## Cursor and timer
<!-- doc: id=replay.timer kind=implementation audience=developer -->
<!-- relates: REPLAY-02 REPLAY-03 REPLAY-04 REPLAY-06 -->

The [cursor](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L348-L369) uses `-1` to follow the
latest position. If the game contains `n` half-moves, review positions
range from `0` (the initial board) to `n − 1`. A request at or beyond `n`
returns to the current position. This also handles a game that ended.

| Event | Cursor | Automatic advancement |
| --- | --- | --- |
| Start from current with moves | Go to zero | Schedule one delay |
| Resume in review | Keep the cursor | Schedule one delay |
| Change speed | Keep the cursor | Replace a pending delay with the new interval |
| Delay expires | Visit the next position | Schedule again only if still advancing |
| Pause | Keep the cursor | Cancel the delay |
| Seek | Visit the requested position | Cancel before browsing |
| Return to current or start another game | Follow the latest position | Cancel on a negative cursor |

[GamePlayback](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L22-L91) runs on the JavaFX thread.
The cursor listener stops playback synchronously during the final step.
The second check inside `advance()` prevents the timer from being armed
again. [Starting a new game](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L486-L493) also resets
the cursor. The [game clock control](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L493-L511) calls
[togglePause](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L205-L221) independently.

## Move selection and jumps
<!-- doc: id=replay.selection kind=implementation audience=developer -->
<!-- relates: REPLAY-01 REPLAY-04 REPLAY-05 -->

[NotationRow](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationRow.java#L3-L30) pairs moves by turn. For a Black
start, the first row has `whitePly = 0` and the Black cell selects ply one.
[Row construction](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L777-L817) uses the starting side
and the position's full-move number. The [selection listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L85-L134)
rejects number cells and absent moves. [Updating the highlight](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L151-L174)
suppresses feedback into the listener.

The [jump field](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L230-L263) pauses replay on focus
and submission. [GameViewModel.jump](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L378-L394)
trims whitespace and accepts a positive decimal without leading zeroes,
optionally followed by one or three periods. It compares each position
**before** the move and displays the position **after** the match. A failed
lookup never calls `browse`. Editing the input clears the error indication.

## Interruptions
<!-- doc: id=replay.interruptions kind=implementation audience=developer -->
<!-- relates: REPLAY-04 ABOUT-01 -->

| Trigger | Code path |
| --- | --- |
| **Datei** or **Hilfe** starts showing | [Both menu callbacks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L277-L284) call [pausePlayback](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L203-L206). The [About action](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L258-L276) runs separately. See [A2](README.md#menu-interruption). |
| Table press, practice menu or toolbar action | [Notation controls](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L70-L88) and [toolbar filters](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L243-L247) stop replay. |
| A nonempty drawing appears | [Board listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L83-L90) stops replay. |
| Switch from Notation to another tab | [Tab listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L118-L133) stops replay and suspends the local game. Returning leaves a suspended timed game paused. |

For the menu layout and window lifecycle, see the [About reference](../about/implementation.md#menu-and-window-lifecycle).
