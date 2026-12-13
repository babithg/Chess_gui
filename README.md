# Chess

A chess game that runs in the browser. Play a friend on the same device, or play the computer at three strengths. It's plain HTML, CSS and JavaScript: no build step, no dependencies.

## Features

- **Two ways to play:** take turns with a friend (enter both names), or play the computer on Easy, Medium or Hard.
- **Pick your side:** White, Black, or a coin toss. When you play Black against the computer, the board flips so your pieces are at the bottom.
- **Optional chess clock:** 3 + 2, 5 min, 10 min, or 15 + 10. It starts after the first move and pauses while you review. If you run out of time, you lose, or it's a draw when your opponent can't checkmate.
- **Full rules:** castling, en passant, promotion (you choose the piece), check, checkmate, stalemate, the 50-move rule, threefold repetition and insufficient material.
- **Easy to use:** drag pieces or tap to move, with highlighted legal moves, animated moves and a take-back button.
- **Look back over the game:** step through any move, or replay the whole game.
- **Make it yours:** light and dark mode (follows your system by default), four board colours (Blueberry, Mint, Candy, Wood) and sounds you can turn off.
- **Remembers your setup:** mode, side, strength, clock, names, theme and sound are saved in your browser.

## Run it

Open `index.html` in a browser, or serve the folder locally:

```bash
python -m http.server 8080
```

Then open <http://localhost:8080>.

Any static file server works, and the folder can be hosted as-is on GitHub Pages or a similar service. The only external request is the Fredoka font from Google Fonts. Without it, the game falls back to a system font.

## Keyboard shortcuts

| Key | Action |
| --- | --- |
| Ctrl + Z | Take back a move |
| ← / → | Step back / forward through the moves |
| Home / End | Jump to the first / latest move |
| F | Flip the board |
| D | Switch light / dark mode |
| Esc | Cancel a selection, leave review, or close a dialog |

## Project layout

| File | What it holds |
| --- | --- |
| `index.html` | Page structure, dialogs, and the script that sets light/dark mode before the page draws |
| `style.css` | All styling. Colours are CSS variables, with a dark-mode set and one set per board theme |
| `chess.js` | Rules engine and computer opponent (top), game flow, clock, input and rendering (bottom) |
| `celebrate.js` | Confetti for the end of a game |
| `pieces/` | Piece images (only the SVGs are used) |

The computer is a minimax search with alpha-beta pruning, scoring positions by material and piece-square tables. Each strength sets the search depth and how much randomness goes into its choices.
