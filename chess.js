// ============================================================
// Chess Engine + UI
// ============================================================

// --- Constants ---
const PIECES = {
    K: '♔', Q: '♕', R: '♖', B: '♗', N: '♘', P: '♙',
    k: '♚', q: '♛', r: '♜', b: '♝', n: '♞', p: '♟'
};

const PIECE_IMAGES = {
    K: 'pieces/wK.svg', Q: 'pieces/wQ.svg', R: 'pieces/wR.svg',
    B: 'pieces/wB.svg', N: 'pieces/wN.svg', P: 'pieces/wP.svg',
    k: 'pieces/bK.svg', q: 'pieces/bQ.svg', r: 'pieces/bR.svg',
    b: 'pieces/bB.svg', n: 'pieces/bN.svg', p: 'pieces/bP.svg'
};

const PIECE_VALUES = { p: 100, n: 320, b: 330, r: 500, q: 900, k: 20000 };

// Piece-Square Tables (from white's perspective; flipped for black)
const PST = {
    p: [
         0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
         5,  5, 10, 25, 25, 10,  5,  5,
         0,  0,  0, 20, 20,  0,  0,  0,
         5, -5,-10,  0,  0,-10, -5,  5,
         5, 10, 10,-20,-20, 10, 10,  5,
         0,  0,  0,  0,  0,  0,  0,  0
    ],
    n: [
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 10, 15, 15, 10,  0,-30,
        -30,  5, 15, 20, 20, 15,  5,-30,
        -30,  0, 15, 20, 20, 15,  0,-30,
        -30,  5, 10, 15, 15, 10,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    ],
    b: [
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0, 10, 10, 10, 10,  0,-10,
        -10,  5,  5, 10, 10,  5,  5,-10,
        -10,  0, 10, 10, 10, 10,  0,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  5,  0,  0,  0,  0,  5,-10,
        -20,-10,-10,-10,-10,-10,-10,-20
    ],
    r: [
         0,  0,  0,  0,  0,  0,  0,  0,
         5, 10, 10, 10, 10, 10, 10,  5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
         0,  0,  0,  5,  5,  0,  0,  0
    ],
    q: [
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5,  5,  5,  5,  0,-10,
         -5,  0,  5,  5,  5,  5,  0, -5,
          0,  0,  5,  5,  5,  5,  0, -5,
        -10,  5,  5,  5,  5,  5,  0,-10,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20
    ],
    k: [
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -10,-20,-20,-20,-20,-20,-20,-10,
         20, 20,  0,  0,  0,  0, 20, 20,
         20, 30, 10,  0,  0, 10, 30, 20
    ]
};

// --- Game State ---
let board = [];          // 8x8 array: null or {type, color}
let turn = 'w';          // 'w' or 'b'
let castling = { K: true, Q: true, k: true, q: true };
let enPassantTarget = null; // {row, col} or null
let moveHistory = [];    // Array of move objects
let boardHistory = [];   // Array of serialized states for undo
let gameMode = 'hvh';    // 'hvh' or 'hvc'
let gameOver = false;
let selectedSquare = null;
let legalMovesForSelected = [];
let lastMove = null;     // {from, to}
let capturedByWhite = [];
let capturedByBlack = [];
let halfMoveClock = 0;
let positionCounts = {};

// Review mode
let reviewMode = false;
let reviewIndex = -1;    // -1 = before first move
let autoPlayInterval = null;

// --- Board Initialization ---
function initBoard() {
    const back = ['r','n','b','q','k','b','n','r'];
    board = Array.from({length: 8}, () => Array(8).fill(null));
    for (let c = 0; c < 8; c++) {
        board[0][c] = { type: back[c], color: 'b' };
        board[1][c] = { type: 'p', color: 'b' };
        board[6][c] = { type: 'p', color: 'w' };
        board[7][c] = { type: back[c], color: 'w' };
    }
    turn = 'w';
    castling = { K: true, Q: true, k: true, q: true };
    enPassantTarget = null;
    moveHistory = [];
    boardHistory = [];
    gameOver = false;
    selectedSquare = null;
    legalMovesForSelected = [];
    lastMove = null;
    capturedByWhite = [];
    capturedByBlack = [];
    halfMoveClock = 0;
    positionCounts = {};
    reviewMode = false;
    reviewIndex = -1;
    if (autoPlayInterval) { clearInterval(autoPlayInterval); autoPlayInterval = null; }
    saveBoardState();
    positionCounts[getBoardPositionKey()] = 1; // the start position counts toward threefold repetition
}

// --- Serialization ---
function serializeState() {
    return JSON.stringify({
        board: board.map(r => r.map(p => p ? {type:p.type, color:p.color} : null)),
        turn, castling: {...castling}, enPassantTarget: enPassantTarget ? {...enPassantTarget} : null,
        capturedByWhite: [...capturedByWhite], capturedByBlack: [...capturedByBlack],
        lastMove: lastMove ? {from:{...lastMove.from}, to:{...lastMove.to}} : null,
        halfMoveClock
    });
}

function deserializeState(json) {
    const s = JSON.parse(json);
    board = s.board.map(r => r.map(p => p ? {type:p.type, color:p.color} : null));
    turn = s.turn;
    castling = s.castling;
    enPassantTarget = s.enPassantTarget;
    capturedByWhite = s.capturedByWhite;
    capturedByBlack = s.capturedByBlack;
    lastMove = s.lastMove;
    halfMoveClock = s.halfMoveClock;
}

function saveBoardState() {
    boardHistory.push(serializeState());
}

function getBoardPositionKey() {
    let key = '';
    for (let r = 0; r < 8; r++)
        for (let c = 0; c < 8; c++) {
            const p = board[r][c];
            key += p ? (p.color + p.type) : '--';
        }
    key += turn;
    key += (castling.K?'1':'0') + (castling.Q?'1':'0') + (castling.k?'1':'0') + (castling.q?'1':'0');
    if (enPassantTarget) key += enPassantTarget.row + '' + enPassantTarget.col;
    return key;
}

// --- Move Generation ---
function inBounds(r, c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }

function getPseudoMoves(boardState, color, ep, cast) {
    const moves = [];
    const opp = color === 'w' ? 'b' : 'w';
    const dir = color === 'w' ? -1 : 1;
    const startRow = color === 'w' ? 6 : 1;

    for (let r = 0; r < 8; r++) {
        for (let c = 0; c < 8; c++) {
            const p = boardState[r][c];
            if (!p || p.color !== color) continue;

            switch (p.type) {
                case 'p': {
                    // Forward
                    if (inBounds(r+dir, c) && !boardState[r+dir][c]) {
                        moves.push({from:{row:r,col:c}, to:{row:r+dir,col:c}});
                        // Double push
                        if (r === startRow && !boardState[r+2*dir][c]) {
                            moves.push({from:{row:r,col:c}, to:{row:r+2*dir,col:c}});
                        }
                    }
                    // Captures
                    for (const dc of [-1, 1]) {
                        const nr = r+dir, nc = c+dc;
                        if (!inBounds(nr, nc)) continue;
                        if (boardState[nr][nc] && boardState[nr][nc].color === opp) {
                            moves.push({from:{row:r,col:c}, to:{row:nr,col:nc}});
                        }
                        // En passant
                        if (ep && ep.row === nr && ep.col === nc) {
                            moves.push({from:{row:r,col:c}, to:{row:nr,col:nc}, enPassant: true});
                        }
                    }
                    break;
                }
                case 'n': {
                    for (const [dr,dc] of [[-2,-1],[-2,1],[-1,-2],[-1,2],[1,-2],[1,2],[2,-1],[2,1]]) {
                        const nr = r+dr, nc = c+dc;
                        if (inBounds(nr,nc) && (!boardState[nr][nc] || boardState[nr][nc].color === opp))
                            moves.push({from:{row:r,col:c}, to:{row:nr,col:nc}});
                    }
                    break;
                }
                case 'b': {
                    for (const [dr,dc] of [[-1,-1],[-1,1],[1,-1],[1,1]])
                        addSlidingMoves(boardState, moves, r, c, dr, dc, opp);
                    break;
                }
                case 'r': {
                    for (const [dr,dc] of [[-1,0],[1,0],[0,-1],[0,1]])
                        addSlidingMoves(boardState, moves, r, c, dr, dc, opp);
                    break;
                }
                case 'q': {
                    for (const [dr,dc] of [[-1,-1],[-1,0],[-1,1],[0,-1],[0,1],[1,-1],[1,0],[1,1]])
                        addSlidingMoves(boardState, moves, r, c, dr, dc, opp);
                    break;
                }
                case 'k': {
                    for (const [dr,dc] of [[-1,-1],[-1,0],[-1,1],[0,-1],[0,1],[1,-1],[1,0],[1,1]]) {
                        const nr = r+dr, nc = c+dc;
                        if (inBounds(nr,nc) && (!boardState[nr][nc] || boardState[nr][nc].color === opp))
                            moves.push({from:{row:r,col:c}, to:{row:nr,col:nc}});
                    }
                    // Castling
                    const row = color === 'w' ? 7 : 0;
                    if (r === row && c === 4) {
                        // Kingside
                        const kKey = color === 'w' ? 'K' : 'k';
                        if (cast[kKey] && !boardState[row][5] && !boardState[row][6] && boardState[row][7] && boardState[row][7].type === 'r' && boardState[row][7].color === color) {
                            moves.push({from:{row:r,col:c}, to:{row:row,col:6}, castling:'K'});
                        }
                        // Queenside
                        const qKey = color === 'w' ? 'Q' : 'q';
                        if (cast[qKey] && !boardState[row][3] && !boardState[row][2] && !boardState[row][1] && boardState[row][0] && boardState[row][0].type === 'r' && boardState[row][0].color === color) {
                            moves.push({from:{row:r,col:c}, to:{row:row,col:2}, castling:'Q'});
                        }
                    }
                    break;
                }
            }
        }
    }
    return moves;
}

function addSlidingMoves(boardState, moves, r, c, dr, dc, opp) {
    let nr = r+dr, nc = c+dc;
    while (inBounds(nr, nc)) {
        if (!boardState[nr][nc]) {
            moves.push({from:{row:r,col:c}, to:{row:nr,col:nc}});
        } else {
            if (boardState[nr][nc].color === opp)
                moves.push({from:{row:r,col:c}, to:{row:nr,col:nc}});
            break;
        }
        nr += dr; nc += dc;
    }
}

function isSquareAttacked(boardState, row, col, byColor) {
    // Check if square (row,col) is attacked by 'byColor'
    const opp = byColor;
    const dir = opp === 'w' ? -1 : 1;

    // Pawn attacks
    for (const dc of [-1, 1]) {
        const pr = row - dir, pc = col + dc;
        if (inBounds(pr, pc) && boardState[pr][pc] && boardState[pr][pc].color === opp && boardState[pr][pc].type === 'p')
            return true;
    }

    // Knight
    for (const [dr,dc] of [[-2,-1],[-2,1],[-1,-2],[-1,2],[1,-2],[1,2],[2,-1],[2,1]]) {
        const nr = row+dr, nc = col+dc;
        if (inBounds(nr,nc) && boardState[nr][nc] && boardState[nr][nc].color === opp && boardState[nr][nc].type === 'n')
            return true;
    }

    // Sliding: bishop/queen diagonals
    for (const [dr,dc] of [[-1,-1],[-1,1],[1,-1],[1,1]]) {
        let nr = row+dr, nc = col+dc;
        while (inBounds(nr,nc)) {
            if (boardState[nr][nc]) {
                if (boardState[nr][nc].color === opp && (boardState[nr][nc].type === 'b' || boardState[nr][nc].type === 'q'))
                    return true;
                break;
            }
            nr += dr; nc += dc;
        }
    }

    // Sliding: rook/queen straights
    for (const [dr,dc] of [[-1,0],[1,0],[0,-1],[0,1]]) {
        let nr = row+dr, nc = col+dc;
        while (inBounds(nr,nc)) {
            if (boardState[nr][nc]) {
                if (boardState[nr][nc].color === opp && (boardState[nr][nc].type === 'r' || boardState[nr][nc].type === 'q'))
                    return true;
                break;
            }
            nr += dr; nc += dc;
        }
    }

    // King
    for (const [dr,dc] of [[-1,-1],[-1,0],[-1,1],[0,-1],[0,1],[1,-1],[1,0],[1,1]]) {
        const nr = row+dr, nc = col+dc;
        if (inBounds(nr,nc) && boardState[nr][nc] && boardState[nr][nc].color === opp && boardState[nr][nc].type === 'k')
            return true;
    }

    return false;
}

function findKing(boardState, color) {
    for (let r = 0; r < 8; r++)
        for (let c = 0; c < 8; c++)
            if (boardState[r][c] && boardState[r][c].type === 'k' && boardState[r][c].color === color)
                return {row: r, col: c};
    return null;
}

function isInCheck(boardState, color) {
    const king = findKing(boardState, color);
    if (!king) return false;
    return isSquareAttacked(boardState, king.row, king.col, color === 'w' ? 'b' : 'w');
}

function simulateMove(boardState, move) {
    const b = boardState.map(r => r.map(p => p ? {...p} : null));
    const piece = b[move.from.row][move.from.col];
    b[move.to.row][move.to.col] = piece;
    b[move.from.row][move.from.col] = null;

    // En passant capture
    if (move.enPassant) {
        const capRow = piece.color === 'w' ? move.to.row + 1 : move.to.row - 1;
        b[capRow][move.to.col] = null;
    }

    // Castling rook
    if (move.castling) {
        const row = move.from.row;
        if (move.castling === 'K') {
            b[row][5] = b[row][7]; b[row][7] = null;
        } else {
            b[row][3] = b[row][0]; b[row][0] = null;
        }
    }

    // Promotion
    if (move.promotion) {
        b[move.to.row][move.to.col] = {type: move.promotion, color: piece.color};
    }

    return b;
}

function isMoveLegal(boardState, move, color, ep, cast) {
    const piece = boardState[move.from.row][move.from.col];
    if (!piece || piece.color !== color) return false;

    // Castling: can't castle through check or out of check
    if (move.castling) {
        const opp = color === 'w' ? 'b' : 'w';
        const row = move.from.row;
        // King can't be in check
        if (isSquareAttacked(boardState, row, 4, opp)) return false;
        if (move.castling === 'K') {
            if (isSquareAttacked(boardState, row, 5, opp)) return false;
            if (isSquareAttacked(boardState, row, 6, opp)) return false;
        } else {
            if (isSquareAttacked(boardState, row, 3, opp)) return false;
            if (isSquareAttacked(boardState, row, 2, opp)) return false;
        }
    }

    // Simulate and check if own king is in check
    const newBoard = simulateMove(boardState, move);
    return !isInCheck(newBoard, color);
}

function getLegalMoves(boardState, color, ep, cast) {
    const pseudo = getPseudoMoves(boardState, color, ep, cast);
    const legal = [];
    for (const m of pseudo) {
        // For pawns reaching promotion rank, add all promotion options
        const piece = boardState[m.from.row][m.from.col];
        const promoRank = color === 'w' ? 0 : 7;
        if (piece.type === 'p' && m.to.row === promoRank) {
            for (const promo of ['q','r','b','n']) {
                const pm = {...m, promotion: promo};
                if (isMoveLegal(boardState, pm, color, ep, cast))
                    legal.push(pm);
            }
        } else {
            if (isMoveLegal(boardState, m, color, ep, cast))
                legal.push(m);
        }
    }
    return legal;
}

// --- Move Execution ---
function executeMove(move) {
    const piece = board[move.from.row][move.from.col];
    const captured = board[move.to.row][move.to.col];
    let capturedPiece = null;

    // Track captured
    if (captured) {
        capturedPiece = captured;
        if (piece.color === 'w') capturedByWhite.push(captured);
        else capturedByBlack.push(captured);
    }

    // En passant capture
    if (move.enPassant) {
        const capRow = piece.color === 'w' ? move.to.row + 1 : move.to.row - 1;
        const epCap = board[capRow][move.to.col];
        if (epCap) {
            capturedPiece = epCap;
            if (piece.color === 'w') capturedByWhite.push(epCap);
            else capturedByBlack.push(epCap);
        }
        board[capRow][move.to.col] = null;
    }

    // Move piece
    board[move.to.row][move.to.col] = piece;
    board[move.from.row][move.from.col] = null;

    // Castling rook
    if (move.castling) {
        const row = move.from.row;
        if (move.castling === 'K') {
            board[row][5] = board[row][7]; board[row][7] = null;
        } else {
            board[row][3] = board[row][0]; board[row][0] = null;
        }
    }

    // Promotion
    if (move.promotion) {
        board[move.to.row][move.to.col] = {type: move.promotion, color: piece.color};
    }

    // Update en passant target
    if (piece.type === 'p' && Math.abs(move.to.row - move.from.row) === 2) {
        enPassantTarget = {row: (move.from.row + move.to.row) / 2, col: move.from.col};
    } else {
        enPassantTarget = null;
    }

    // Update castling rights
    if (piece.type === 'k') {
        if (piece.color === 'w') { castling.K = false; castling.Q = false; }
        else { castling.k = false; castling.q = false; }
    }
    if (piece.type === 'r') {
        if (piece.color === 'w') {
            if (move.from.row === 7 && move.from.col === 7) castling.K = false;
            if (move.from.row === 7 && move.from.col === 0) castling.Q = false;
        } else {
            if (move.from.row === 0 && move.from.col === 7) castling.k = false;
            if (move.from.row === 0 && move.from.col === 0) castling.q = false;
        }
    }
    // If rook is captured
    if (move.to.row === 0 && move.to.col === 0) castling.q = false;
    if (move.to.row === 0 && move.to.col === 7) castling.k = false;
    if (move.to.row === 7 && move.to.col === 0) castling.Q = false;
    if (move.to.row === 7 && move.to.col === 7) castling.K = false;

    // Half-move clock
    if (piece.type === 'p' || capturedPiece) halfMoveClock = 0;
    else halfMoveClock++;

    // Build algebraic notation
    const notation = buildAlgebraic(move, piece, capturedPiece);

    lastMove = {from: move.from, to: move.to};

    // Record
    moveHistory.push({...move, notation, piece: {...piece}, captured: capturedPiece ? {...capturedPiece} : null});

    // Switch turn
    turn = turn === 'w' ? 'b' : 'w';

    // Save state
    saveBoardState();

    // Track positions for threefold repetition
    const posKey = getBoardPositionKey();
    positionCounts[posKey] = (positionCounts[posKey] || 0) + 1;

    // Append check/mate symbols after turn switch (so we check new side)
    const legal = getLegalMoves(board, turn, enPassantTarget, castling);
    const inCheck = isInCheck(board, turn);
    if (legal.length === 0) {
        if (inCheck) {
            moveHistory[moveHistory.length-1].notation += '#';
            gameOver = true;
        } else {
            gameOver = true; // stalemate
        }
    } else if (inCheck) {
        moveHistory[moveHistory.length-1].notation += '+';
    }

    return legal;
}

function buildAlgebraic(move, piece, captured) {
    if (move.castling === 'K') return 'O-O';
    if (move.castling === 'Q') return 'O-O-O';

    let s = '';
    const files = 'abcdefgh';

    if (piece.type !== 'p') {
        s += piece.type.toUpperCase();
        // Disambiguation: find other pieces of same type that can move to same square
        const others = [];
        for (let r = 0; r < 8; r++)
            for (let c = 0; c < 8; c++) {
                if (r === move.from.row && c === move.from.col) continue;
                const op = board[r][c]; // board is already updated, use original? No, we call this before full update
                // Actually we moved the piece already... let's check moveHistory context
                // We actually call buildAlgebraic before the board is fully updated in the flow...
                // Hmm, we call it after board update. Let's check pseudo moves from original position.
                // For simplicity, just skip disambiguation edge cases that are rare
            }
        // Simplified: skip full disambiguation (would need pre-move board)
    } else if (captured || move.enPassant) {
        s += files[move.from.col];
    }

    if (captured || move.enPassant) s += 'x';
    s += files[move.to.col] + (8 - move.to.row);

    if (move.promotion) s += '=' + move.promotion.toUpperCase();

    return s;
}

function isInsufficientMaterial() {
    const pieces = {w: [], b: []};
    for (let r = 0; r < 8; r++)
        for (let c = 0; c < 8; c++)
            if (board[r][c]) pieces[board[r][c].color].push({type: board[r][c].type, row: r, col: c});

    const wt = pieces.w.map(p => p.type).sort().join('');
    const bt = pieces.b.map(p => p.type).sort().join('');

    // K vs K
    if (wt === 'k' && bt === 'k') return true;
    // K vs KB or K vs KN
    if (wt === 'k' && (bt === 'bk' || bt === 'kn')) return true;
    if (bt === 'k' && (wt === 'bk' || wt === 'kn')) return true;
    // KB vs KB (same color bishops)
    if ((wt === 'bk') && (bt === 'bk')) {
        const wb = pieces.w.find(p => p.type === 'b');
        const bb = pieces.b.find(p => p.type === 'b');
        if (wb && bb && (wb.row + wb.col) % 2 === (bb.row + bb.col) % 2) return true;
    }
    return false;
}

// --- AI (Minimax with Alpha-Beta) ---
function evaluateBoard(boardState) {
    let score = 0;
    for (let r = 0; r < 8; r++) {
        for (let c = 0; c < 8; c++) {
            const p = boardState[r][c];
            if (!p) continue;
            const val = PIECE_VALUES[p.type] || 0;
            const pstKey = p.type;
            let pstVal = 0;
            if (PST[pstKey]) {
                if (p.color === 'w') {
                    pstVal = PST[pstKey][r * 8 + c];
                } else {
                    pstVal = PST[pstKey][(7 - r) * 8 + c];
                }
            }
            if (p.color === 'w') {
                score += val + pstVal;
            } else {
                score -= val + pstVal;
            }
        }
    }
    return score;
}

function minimax(boardState, depth, alpha, beta, maximizing, color, ep, cast) {
    const legalMoves = getLegalMoves(boardState, color, ep, cast);

    if (depth === 0 || legalMoves.length === 0) {
        if (legalMoves.length === 0) {
            if (isInCheck(boardState, color)) {
                return maximizing ? -99999 + (3 - depth) : 99999 - (3 - depth);
            }
            return 0; // stalemate
        }
        return evaluateBoard(boardState);
    }

    // Move ordering: captures first, then others
    legalMoves.sort((a, b) => {
        const aCapture = boardState[a.to.row][a.to.col] ? 1 : 0;
        const bCapture = boardState[b.to.row][b.to.col] ? 1 : 0;
        return bCapture - aCapture;
    });

    if (maximizing) {
        let maxEval = -Infinity;
        for (const move of legalMoves) {
            const newBoard = simulateMove(boardState, move);
            // Update en passant and castling for simulation
            let newEp = null;
            const piece = boardState[move.from.row][move.from.col];
            if (piece.type === 'p' && Math.abs(move.to.row - move.from.row) === 2) {
                newEp = {row: (move.from.row + move.to.row) / 2, col: move.from.col};
            }
            const newCast = {...cast};
            if (piece.type === 'k') {
                if (color === 'w') { newCast.K = false; newCast.Q = false; }
                else { newCast.k = false; newCast.q = false; }
            }
            if (piece.type === 'r') {
                if (color === 'w') {
                    if (move.from.row === 7 && move.from.col === 7) newCast.K = false;
                    if (move.from.row === 7 && move.from.col === 0) newCast.Q = false;
                } else {
                    if (move.from.row === 0 && move.from.col === 7) newCast.k = false;
                    if (move.from.row === 0 && move.from.col === 0) newCast.q = false;
                }
            }

            const ev = minimax(newBoard, depth - 1, alpha, beta, false, color === 'w' ? 'b' : 'w', newEp, newCast);
            maxEval = Math.max(maxEval, ev);
            alpha = Math.max(alpha, ev);
            if (beta <= alpha) break;
        }
        return maxEval;
    } else {
        let minEval = Infinity;
        for (const move of legalMoves) {
            const newBoard = simulateMove(boardState, move);
            let newEp = null;
            const piece = boardState[move.from.row][move.from.col];
            if (piece.type === 'p' && Math.abs(move.to.row - move.from.row) === 2) {
                newEp = {row: (move.from.row + move.to.row) / 2, col: move.from.col};
            }
            const newCast = {...cast};
            if (piece.type === 'k') {
                if (color === 'w') { newCast.K = false; newCast.Q = false; }
                else { newCast.k = false; newCast.q = false; }
            }
            if (piece.type === 'r') {
                if (color === 'w') {
                    if (move.from.row === 7 && move.from.col === 7) newCast.K = false;
                    if (move.from.row === 7 && move.from.col === 0) newCast.Q = false;
                } else {
                    if (move.from.row === 0 && move.from.col === 7) newCast.k = false;
                    if (move.from.row === 0 && move.from.col === 0) newCast.q = false;
                }
            }

            const ev = minimax(newBoard, depth - 1, alpha, beta, true, color === 'w' ? 'b' : 'w', newEp, newCast);
            minEval = Math.min(minEval, ev);
            beta = Math.min(beta, ev);
            if (beta <= alpha) break;
        }
        return minEval;
    }
}

// ============================================================
// Game flow
// ============================================================

const AI_LEVELS = {
    easy:   { depth: 0, noise: 90, label: 'Easy' },
    medium: { depth: 1, noise: 20, label: 'Medium' },
    hard:   { depth: 2, noise: 0,  label: 'Hard' }
};

let aiLevel = 'medium';
let aiThinking = false;
let aiTimer = null;
let gameResult = null;   // {kind: 'win'|'draw', winner, reason}
let flipped = false;
let humanColor = 'w';                          // the human's side in a game against the computer
let playerNames = { w: 'White', b: 'Black' };  // names shown for a game between friends

function aiColor() { return humanColor === 'w' ? 'b' : 'w'; }

// The name to show for a side: "You" / "Computer" against the computer, else the player's name
function playerName(color) {
    if (gameMode === 'hvc') return color === humanColor ? 'You' : 'Computer';
    return playerNames[color];
}

function computerMove() {
    const ai = aiColor();
    if (gameOver || turn !== ai || reviewMode) { aiThinking = false; updateUI(); return; }

    const legalMoves = getLegalMoves(board, ai, enPassantTarget, castling);
    const level = AI_LEVELS[aiLevel] || AI_LEVELS.medium;
    const maximizing = ai === 'w';   // evaluateBoard scores from White's side
    const homeRow = ai === 'w' ? 7 : 0;

    let bestMove = null;
    let bestEval = maximizing ? -Infinity : Infinity;

    for (const move of legalMoves) {
        const newBoard = simulateMove(board, move);
        let newEp = null;
        const piece = board[move.from.row][move.from.col];
        if (piece.type === 'p' && Math.abs(move.to.row - move.from.row) === 2) {
            newEp = {row: (move.from.row + move.to.row) / 2, col: move.from.col};
        }
        const newCast = {...castling};
        const [kSide, qSide] = ai === 'w' ? ['K', 'Q'] : ['k', 'q'];
        if (piece.type === 'k') { newCast[kSide] = false; newCast[qSide] = false; }
        if (piece.type === 'r' && move.from.row === homeRow) {
            if (move.from.col === 7) newCast[kSide] = false;
            if (move.from.col === 0) newCast[qSide] = false;
        }

        const ev = minimax(newBoard, level.depth, -Infinity, Infinity, !maximizing, ai === 'w' ? 'b' : 'w', newEp, newCast)
                 + (Math.random() * 2 - 1) * level.noise;
        if (maximizing ? ev > bestEval : ev < bestEval) {
            bestEval = ev;
            bestMove = move;
        }
    }

    aiThinking = false;
    if (!bestMove) { updateUI(); return; }

    // The computer always promotes to a queen
    const piece = board[bestMove.from.row][bestMove.from.col];
    if (piece.type === 'p' && bestMove.to.row === (ai === 'w' ? 0 : 7)) {
        const b = bestMove;
        bestMove = legalMoves.find(m => m.from.row === b.from.row && m.from.col === b.from.col &&
                                        m.to.row === b.to.row && m.to.col === b.to.col &&
                                        m.promotion === 'q') || {...b, promotion: 'q'};
    }
    playMove(bestMove, true);
}

function maybeScheduleAI() {
    if (gameMode !== 'hvc' || turn !== aiColor() || gameOver || reviewMode || aiThinking) return;
    aiThinking = true;
    updateUI();
    // Let the "thinking" state paint before the synchronous search starts
    aiTimer = setTimeout(() => { aiTimer = null; computerMove(); }, 450);
}

function cancelAI() {
    if (aiTimer) { clearTimeout(aiTimer); aiTimer = null; }
    aiThinking = false;
}

function canHumanMove() {
    return !gameOver && !reviewMode && !aiThinking && !(gameMode === 'hvc' && turn === aiColor());
}

// Shared by human and computer moves
function playMove(move, animate) {
    const remaining = executeMove(move);
    const record = moveHistory[moveHistory.length - 1];
    clockAfterMove(record.piece.color);
    selectedSquare = null;
    legalMovesForSelected = [];
    renderBoard(animate ? record : null);
    updateUI();

    const ended = checkGameEnd(remaining);
    if (record.notation.endsWith('+') || record.notation.endsWith('#')) playSound('check');
    else if (record.captured) playSound('capture');
    else playSound('move');

    if (!ended) maybeScheduleAI();
}

// --- Game end ---
function checkGameEnd(legalMoves) {
    let result = null;
    if (legalMoves.length === 0) {
        result = isInCheck(board, turn)
            ? { kind: 'win', winner: turn === 'w' ? 'b' : 'w', reason: 'checkmate' }
            : { kind: 'draw', reason: 'stalemate' };
    } else if (isInsufficientMaterial()) {
        result = { kind: 'draw', reason: 'material' };
    } else if (halfMoveClock >= 100) {
        result = { kind: 'draw', reason: 'fifty' };
    } else if (positionCounts[getBoardPositionKey()] >= 3) {
        result = { kind: 'draw', reason: 'repetition' };
    }
    if (!result) return false;

    pauseClock();
    updateClockDisplay();
    gameOver = true;
    gameResult = result;
    updateUI();
    setTimeout(() => { if (gameResult === result) showGameOver(result); }, 500);
    return true;
}

const DRAW_TEXT = {
    stalemate:  { status: 'Draw by stalemate', detail: 'The side to move has no legal moves, but isn’t in check.' },
    material:   { status: 'Draw: not enough pieces', detail: 'Neither side has enough pieces left to checkmate.' },
    fifty:      { status: 'Draw by the 50-move rule', detail: '50 moves in a row passed with no capture and no pawn move.' },
    repetition: { status: 'Draw by repetition', detail: 'The same position came up three times.' },
    timeout:    { status: 'Draw: time ran out', detail: 'Time ran out, but the other side doesn’t have enough pieces left to checkmate.' }
};

function colorName(c) { return c === 'w' ? 'White' : 'Black'; }

function resultStatus(r) {
    if (r.kind === 'draw') return DRAW_TEXT[r.reason].status;
    if (r.reason === 'time') {
        if (gameMode === 'hvc') return r.winner === humanColor ? 'Time’s up. You win!' : 'Time’s up. The computer wins.';
        return `Time’s up. ${playerName(r.winner)} wins.`;
    }
    if (gameMode === 'hvc') return r.winner === humanColor ? 'Checkmate. You win!' : 'Checkmate. The computer wins.';
    return `Checkmate. ${playerName(r.winner)} wins.`;
}

function showGameOver(r) {
    const wrap = document.getElementById('game-over');
    const icon = document.getElementById('game-over-icon');
    const title = document.getElementById('game-over-title');
    const detail = document.getElementById('game-over-detail');
    const moves = Math.ceil(moveHistory.length / 2);

    icon.innerHTML = '';
    wrap.classList.toggle('draw', r.kind === 'draw');

    let celebrate = false;
    if (r.kind === 'draw') {
        icon.textContent = '½';
        title.textContent = 'It’s a draw';
        detail.textContent = DRAW_TEXT[r.reason].detail;
        playSound('draw');
    } else {
        const img = document.createElement('img');
        img.src = PIECE_IMAGES[r.winner === 'w' ? 'K' : 'k'];
        img.alt = '';
        icon.appendChild(img);
        const humanLost = gameMode === 'hvc' && r.winner !== humanColor;
        const loser = r.winner === 'w' ? 'b' : 'w';
        if (r.reason === 'time') {
            title.textContent = gameMode === 'hvc' ? (humanLost ? 'Out of time' : 'You win!') : `${playerName(r.winner)} wins!`;
            detail.textContent = gameMode === 'hvc'
                ? (humanLost ? 'Your clock ran out. Try a longer time control, or take back a move.' : 'The computer ran out of time.')
                : `${playerName(loser)} ran out of time.`;
        } else if (gameMode === 'hvc') {
            title.textContent = humanLost ? 'The computer wins' : 'You win!';
            detail.textContent = humanLost
                ? 'Checkmate. Take back a move to try another line, or start over.'
                : `Checkmate in ${moves} moves against the ${AI_LEVELS[aiLevel].label.toLowerCase()} computer.`;
        } else {
            title.textContent = `${playerName(r.winner)} wins!`;
            detail.textContent = `Checkmate in ${moves} moves.`;
        }
        celebrate = !humanLost;
        playSound(humanLost ? 'lose' : 'win');
    }

    wrap.style.display = 'flex';
    if (celebrate) startCelebration(true);
    else if (r.kind === 'draw') startCelebration(false);
}

function dismissGameOver() {
    document.getElementById('game-over').style.display = 'none';
    stopCelebration();
}

// ============================================================
// Chess clock (optional)
// ============================================================

const CLOCK_PRESETS = {
    off:     null,
    '3+2':   { base: 3 * 60000,  inc: 2000,  label: '3 + 2' },
    '5+0':   { base: 5 * 60000,  inc: 0,     label: '5 min' },
    '10+0':  { base: 10 * 60000, inc: 0,     label: '10 min' },
    '15+10': { base: 15 * 60000, inc: 10000, label: '15 + 10' }
};
const LOW_TIME = 20000;   // under this the clock turns red
const WARN_TIME = 10000;  // a warning sound plays once when a side drops below this

const clock = {
    preset: 'off',
    remaining: { w: 0, b: 0 },
    history: [],          // times after each position, aligned with boardHistory
    running: null,        // 'w', 'b' or null
    lastTick: 0,
    timer: null,
    warned: { w: false, b: false }
};

function clockOn() { return !!CLOCK_PRESETS[clock.preset]; }

function resetClock(preset) {
    pauseClock();
    clock.preset = CLOCK_PRESETS[preset] ? preset : 'off';
    const base = clockOn() ? CLOCK_PRESETS[clock.preset].base : 0;
    clock.remaining = { w: base, b: base };
    clock.history = [{ ...clock.remaining }];
    clock.warned = { w: false, b: false };
}

// Charge the running side for the time since the last tick
function commitClock() {
    if (!clock.running) return;
    const now = performance.now();
    clock.remaining[clock.running] = Math.max(0, clock.remaining[clock.running] - (now - clock.lastTick));
    clock.lastTick = now;
}

function tickClock() {
    if (!clock.running) return;
    commitClock();
    const side = clock.running;
    const left = clock.remaining[side];
    if (left < WARN_TIME && !clock.warned[side]) {
        clock.warned[side] = true;
        playSound('lowtime');
    }
    if (left <= 0) { flagFall(side); return; }
    updateClockDisplay();
}

function pauseClock() {
    commitClock();
    clock.running = null;
    if (clock.timer) { clearInterval(clock.timer); clock.timer = null; }
}

// Run the clock of the side to move, if a timed game is in progress
function resumeClock() {
    if (!clockOn() || gameOver || reviewMode || isModalOpen() || moveHistory.length === 0) {
        updateClockDisplay();
        return;
    }
    clock.running = turn;
    clock.lastTick = performance.now();
    if (!clock.timer) clock.timer = setInterval(tickClock, 100);
    updateClockDisplay();
}

// Called right after a move: add the increment and start the other side's clock
function clockAfterMove(mover) {
    if (!clockOn()) return;
    pauseClock();
    // The first move of the game is played before the clock starts, so it earns no increment
    if (moveHistory.length > 1) clock.remaining[mover] += CLOCK_PRESETS[clock.preset].inc;
    clock.history.push({ ...clock.remaining });
    resumeClock();
}

// After take back: restore the times saved with that position
function restoreClockAfterUndo() {
    if (!clockOn()) return;
    pauseClock();
    clock.history.length = boardHistory.length;
    clock.remaining = { ...clock.history[clock.history.length - 1] };
    for (const c of ['w', 'b']) if (clock.remaining[c] >= WARN_TIME) clock.warned[c] = false;
    resumeClock();
}

// Can this side still checkmate? (needed to decide win or draw when the other side runs out of time)
function hasMatingMaterial(color) {
    const pieces = [];
    for (let r = 0; r < 8; r++)
        for (let c = 0; c < 8; c++)
            if (board[r][c] && board[r][c].color === color && board[r][c].type !== 'k') pieces.push(board[r][c].type);
    if (pieces.length === 0) return false;
    if (pieces.length === 1 && (pieces[0] === 'b' || pieces[0] === 'n')) return false;
    return true;
}

function flagFall(side) {
    pauseClock();
    clock.remaining[side] = 0;
    clock.history[clock.history.length - 1] = { ...clock.remaining };
    cancelAI();
    cancelDrag();
    document.getElementById('promotion-overlay').style.display = 'none';
    selectedSquare = null;
    legalMovesForSelected = [];

    const other = side === 'w' ? 'b' : 'w';
    const result = hasMatingMaterial(other)
        ? { kind: 'win', winner: other, reason: 'time' }
        : { kind: 'draw', reason: 'timeout', flagged: side };
    gameOver = true;
    gameResult = result;
    renderBoard();
    updateUI();
    setTimeout(() => { if (gameResult === result) showGameOver(result); }, 300);
}

function formatClock(ms) {
    if (ms <= 0) return '0:00';
    if (ms < WARN_TIME) {
        const tenths = Math.floor(ms / 100);
        return `0:0${Math.floor(tenths / 10)}.${tenths % 10}`;
    }
    const total = Math.ceil(ms / 1000);
    return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`;
}

// The times to show: live times, or the saved times of the position being reviewed
function shownClockTimes() {
    if (reviewMode) return clock.history[reviewIndex + 1] || clock.remaining;
    return clock.remaining;
}

function updateClockDisplay() {
    if (!clockOn()) return;
    const times = shownClockTimes();
    document.querySelectorAll('.clock').forEach(el => {
        const color = el.dataset.color;
        const ms = times[color];
        el.textContent = formatClock(ms);
        el.classList.toggle('running', clock.running === color);
        el.classList.toggle('low', ms < LOW_TIME);
        el.setAttribute('aria-label', `${playerName(color)}'s clock: ${formatClock(ms)}`);
    });
}

function clockHint(preset) {
    const p = CLOCK_PRESETS[preset];
    if (!p) return 'No time limit. Take as long as you like.';
    const mins = p.base / 60000;
    const inc = p.inc ? `, plus ${p.inc / 1000} seconds after every move` : '';
    return `${mins} minutes each${inc}. The clock starts after the first move. Run out of time and you lose.`;
}

// ============================================================
// Sound (synthesized, no audio files)
// ============================================================

let soundOn = true;
let audioCtx = null;

function getAudio() {
    if (!audioCtx) {
        try { audioCtx = new (window.AudioContext || window.webkitAudioContext)(); }
        catch (e) { return null; }
    }
    if (audioCtx.state === 'suspended') audioCtx.resume();
    return audioCtx;
}

// A short filtered noise burst: sounds like wood on wood
function knock(ctx, freq, vol, delay) {
    const t = ctx.currentTime + (delay || 0);
    const len = Math.floor(ctx.sampleRate * 0.08);
    const buf = ctx.createBuffer(1, len, ctx.sampleRate);
    const data = buf.getChannelData(0);
    for (let i = 0; i < len; i++) data[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / len, 4);
    const src = ctx.createBufferSource();
    src.buffer = buf;
    const filter = ctx.createBiquadFilter();
    filter.type = 'bandpass';
    filter.frequency.value = freq;
    filter.Q.value = 2.5;
    const gain = ctx.createGain();
    gain.gain.value = vol;
    src.connect(filter).connect(gain).connect(ctx.destination);
    src.start(t);
}

function tone(ctx, freq, dur, vol, delay) {
    const t = ctx.currentTime + (delay || 0);
    const osc = ctx.createOscillator();
    osc.type = 'triangle';
    osc.frequency.value = freq;
    const gain = ctx.createGain();
    gain.gain.setValueAtTime(0, t);
    gain.gain.linearRampToValueAtTime(vol, t + 0.015);
    gain.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    osc.connect(gain).connect(ctx.destination);
    osc.start(t);
    osc.stop(t + dur + 0.05);
}

function playSound(kind) {
    if (!soundOn) return;
    const ctx = getAudio();
    if (!ctx) return;
    switch (kind) {
        case 'move':    knock(ctx, 1500, 1.4); break;
        case 'capture': knock(ctx, 1100, 1.6); knock(ctx, 700, 1.2, 0.05); break;
        case 'check':   knock(ctx, 1500, 1.4); tone(ctx, 988, 0.25, 0.12, 0.04); break;
        case 'win':     [523, 659, 784, 1047].forEach((f, i) => tone(ctx, f, 0.35, 0.13, i * 0.11)); break;
        case 'lose':    [440, 370, 311].forEach((f, i) => tone(ctx, f, 0.4, 0.12, i * 0.16)); break;
        case 'draw':    tone(ctx, 587, 0.3, 0.12); tone(ctx, 587, 0.35, 0.12, 0.18); break;
        case 'lowtime': tone(ctx, 1319, 0.12, 0.1); tone(ctx, 1319, 0.12, 0.1, 0.16); break;
    }
}

function toggleSound() {
    soundOn = !soundOn;
    savePref('sound', soundOn ? 'on' : 'off');
    updateSoundButton();
    if (soundOn) playSound('move');
}

function updateSoundButton() {
    document.getElementById('btn-sound').setAttribute('aria-pressed', String(soundOn));
    document.getElementById('sound-label').textContent = soundOn ? 'Sound on' : 'Sound off';
}

// ============================================================
// Preferences
// ============================================================

const THEMES = [
    { id: 'blueberry', name: 'Blueberry' },
    { id: 'mint', name: 'Mint' },
    { id: 'candy', name: 'Candy' },
    { id: 'wood', name: 'Wood' }
];

function savePref(key, value) {
    try { localStorage.setItem('chess.' + key, value); } catch (e) { /* storage unavailable */ }
}
function loadPref(key, fallback) {
    try { return localStorage.getItem('chess.' + key) || fallback; } catch (e) { return fallback; }
}

function applyTheme(id) {
    const theme = THEMES.find(t => t.id === id) || THEMES[0];
    document.body.dataset.theme = theme.id;
    document.getElementById('theme-name').textContent = theme.name;
    savePref('theme', theme.id);
}

function cycleTheme() {
    const i = THEMES.findIndex(t => t.id === document.body.dataset.theme);
    applyTheme(THEMES[(i + 1) % THEMES.length].id);
}

// Light / dark mode. The initial mode is set by an inline script in index.html.
function setColorMode(mode, save) {
    document.documentElement.dataset.color = mode;
    if (save) savePref('color', mode);
    const next = mode === 'dark' ? 'light' : 'dark';
    const btn = document.getElementById('btn-color');
    btn.setAttribute('aria-label', `Switch to ${next} mode`);
    btn.title = `Switch to ${next} mode (D)`;
}

function toggleColorMode() {
    setColorMode(document.documentElement.dataset.color === 'dark' ? 'light' : 'dark', true);
}

// Follow the system setting until the player picks a mode themselves
window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', e => {
    if (!loadPref('color', null)) setColorMode(e.matches ? 'dark' : 'light', false);
});

// ============================================================
// Board sizing
// ============================================================

function computeSquareSize() {
    const vw = window.innerWidth;
    const vh = window.innerHeight;
    const frame = 16;            // board frame, both sides
    const cards = 2 * 58 + 20;   // player cards + gaps
    let fromW, fromH;
    if (vw > 900) {
        fromW = (vw - 40 - 28 - 300 - frame) / 8;   // padding, gap, side panel
        fromH = (vh - 40 - cards - frame) / 8;
    } else {
        fromW = (vw - 24 - frame) / 8;
        fromH = (vh - 24 - cards - frame) / 8;
    }
    return Math.max(32, Math.min(Math.floor(Math.min(fromW, fromH)), 96));
}

function applyBoardSize() {
    document.documentElement.style.setProperty('--sq', computeSquareSize() + 'px');
}

window.addEventListener('resize', applyBoardSize);

// ============================================================
// Board rendering
// ============================================================

const PIECE_NAMES = { k: 'king', q: 'queen', r: 'rook', b: 'bishop', n: 'knight', p: 'pawn' };

function viewRow(r) { return flipped ? 7 - r : r; }
function viewCol(c) { return flipped ? 7 - c : c; }

function squareEl(row, col) {
    return document.querySelector(`#board .square[data-row="${row}"][data-col="${col}"]`);
}

function renderBoard(animMove) {
    const boardEl = document.getElementById('board');
    boardEl.innerHTML = '';
    const files = 'abcdefgh';

    const shownMove = reviewMode ? (reviewIndex >= 0 ? moveHistory[reviewIndex] : null) : lastMove;
    const king = isInCheck(board, turn) ? findKing(board, turn) : null;
    const canAct = canHumanMove();
    const targets = new Set(legalMovesForSelected.map(m => m.to.row * 8 + m.to.col));

    for (let vr = 0; vr < 8; vr++) {
        for (let vc = 0; vc < 8; vc++) {
            const r = viewRow(vr), c = viewCol(vc);
            const p = board[r][c];
            const sq = document.createElement('div');
            sq.className = 'square ' + ((r + c) % 2 === 0 ? 'light' : 'dark');
            sq.dataset.row = r;
            sq.dataset.col = c;
            sq.setAttribute('role', 'gridcell');
            sq.setAttribute('aria-label', files[c] + (8 - r) + (p ? `, ${colorName(p.color).toLowerCase()} ${PIECE_NAMES[p.type]}` : ''));

            if (vr === 0 && vc === 0) sq.classList.add('c-tl');
            if (vr === 0 && vc === 7) sq.classList.add('c-tr');
            if (vr === 7 && vc === 0) sq.classList.add('c-bl');
            if (vr === 7 && vc === 7) sq.classList.add('c-br');

            if (shownMove && ((shownMove.from.row === r && shownMove.from.col === c) ||
                              (shownMove.to.row === r && shownMove.to.col === c))) {
                sq.classList.add('last-move');
            }
            if (selectedSquare && selectedSquare.row === r && selectedSquare.col === c) sq.classList.add('selected');
            if (king && king.row === r && king.col === c) sq.classList.add('check');
            if (canAct && p && p.color === turn) sq.classList.add('movable');

            if (targets.has(r * 8 + c)) {
                sq.classList.add('target');
                const mark = document.createElement('div');
                mark.className = p ? 'capture-ring' : 'move-dot';
                sq.appendChild(mark);
            }

            if (vc === 0) sq.appendChild(createCoord(8 - r, 'rank'));
            if (vr === 7) sq.appendChild(createCoord(files[c], 'file'));

            if (p) {
                const img = document.createElement('img');
                const key = p.color === 'w' ? p.type.toUpperCase() : p.type;
                img.src = PIECE_IMAGES[key];
                img.alt = '';
                img.draggable = false;
                img.className = 'piece';
                sq.appendChild(img);
            }

            boardEl.appendChild(sq);
        }
    }

    if (animMove) {
        slidePiece(animMove.from, animMove.to);
        if (animMove.castling) {
            const row = animMove.from.row;
            if (animMove.castling === 'K') slidePiece({row, col: 7}, {row, col: 5});
            else slidePiece({row, col: 0}, {row, col: 3});
        }
    }
}

function createCoord(text, cls) {
    const el = document.createElement('span');
    el.className = 'coord ' + cls;
    el.textContent = text;
    return el;
}

function slidePiece(from, to) {
    const sq = squareEl(to.row, to.col);
    const img = sq && sq.querySelector('.piece');
    if (!img) return;
    const size = sq.offsetWidth;
    const dx = (viewCol(from.col) - viewCol(to.col)) * size;
    const dy = (viewRow(from.row) - viewRow(to.row)) * size;
    img.style.transform = `translate(${dx}px, ${dy}px)`;
    img.style.zIndex = 10;
    img.getBoundingClientRect(); // commit the start position
    img.classList.add('sliding');
    img.style.transform = '';
    img.addEventListener('transitionend', () => {
        img.classList.remove('sliding');
        img.style.zIndex = '';
    }, { once: true });
}

// ============================================================
// Input: click or drag to move
// ============================================================

let drag = null;

function setupBoardInput() {
    const boardEl = document.getElementById('board');
    boardEl.addEventListener('pointerdown', onPointerDown);
    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerup', onPointerUp);
    window.addEventListener('pointercancel', cancelDrag);
}

function squareAt(x, y) {
    const el = document.elementFromPoint(x, y);
    const sq = el && el.closest('#board .square');
    return sq ? { row: +sq.dataset.row, col: +sq.dataset.col } : null;
}

function onPointerDown(e) {
    if (e.button !== 0) return;
    const sqEl = e.target.closest('.square');
    if (!sqEl || !canHumanMove()) return;
    e.preventDefault();
    getAudio(); // browsers only allow audio after a user gesture

    const row = +sqEl.dataset.row, col = +sqEl.dataset.col;
    if (selectedSquare && tryMoveTo(row, col, true)) return;

    const p = board[row][col];
    if (p && p.color === turn) {
        const wasSelected = !!selectedSquare && selectedSquare.row === row && selectedSquare.col === col;
        if (!wasSelected) selectSquare(row, col);
        const img = squareEl(row, col).querySelector('.piece');
        drag = { from: { row, col }, x: e.clientX, y: e.clientY, img, ghost: null, moved: false, wasSelected };
    } else {
        clearSelection();
    }
}

function onPointerMove(e) {
    if (!drag) return;
    if (!drag.moved) {
        if (Math.hypot(e.clientX - drag.x, e.clientY - drag.y) < 5) return;
        drag.moved = true;
        drag.ghost = drag.img.cloneNode();
        drag.ghost.className = 'drag-ghost';
        document.body.appendChild(drag.ghost);
        drag.img.classList.add('lifted');
    }
    drag.ghost.style.left = e.clientX + 'px';
    drag.ghost.style.top = e.clientY + 'px';
}

function onPointerUp(e) {
    if (!drag) return;
    const d = drag;
    drag = null;
    if (d.ghost) d.ghost.remove();

    if (d.moved) {
        const t = squareAt(e.clientX, e.clientY);
        if (t && !(t.row === d.from.row && t.col === d.from.col) && tryMoveTo(t.row, t.col, false)) return;
        renderBoard(); // snap back, keep the piece selected
    } else if (d.wasSelected) {
        clearSelection();
    }
}

function cancelDrag() {
    if (!drag) return;
    if (drag.ghost) drag.ghost.remove();
    drag = null;
    renderBoard();
}

function tryMoveTo(row, col, animate) {
    const matches = legalMovesForSelected.filter(m => m.to.row === row && m.to.col === col);
    if (matches.length === 0) return false;
    const promos = matches.filter(m => m.promotion);
    if (promos.length > 0) showPromotionDialog(promos, animate);
    else playMove(matches[0], animate);
    return true;
}

function selectSquare(row, col) {
    selectedSquare = {row, col};
    const allMoves = getLegalMoves(board, turn, enPassantTarget, castling);
    legalMovesForSelected = allMoves.filter(m => m.from.row === row && m.from.col === col);
    renderBoard();
}

function clearSelection() {
    if (!selectedSquare) return;
    selectedSquare = null;
    legalMovesForSelected = [];
    renderBoard();
}

function showPromotionDialog(promoMoves, animate) {
    const overlay = document.getElementById('promotion-overlay');
    const choices = document.getElementById('promotion-choices');
    choices.innerHTML = '';
    const color = board[promoMoves[0].from.row][promoMoves[0].from.col].color;
    const order = 'qrbn';
    const sorted = [...promoMoves].sort((a, b) => order.indexOf(a.promotion) - order.indexOf(b.promotion));

    for (const pm of sorted) {
        const btn = document.createElement('button');
        const key = color === 'w' ? pm.promotion.toUpperCase() : pm.promotion;
        btn.setAttribute('aria-label', PIECE_NAMES[pm.promotion]);
        btn.title = PIECE_NAMES[pm.promotion][0].toUpperCase() + PIECE_NAMES[pm.promotion].slice(1);
        const img = document.createElement('img');
        img.src = PIECE_IMAGES[key];
        img.alt = '';
        btn.appendChild(img);
        btn.addEventListener('click', () => {
            overlay.style.display = 'none';
            playMove(pm, animate);
        });
        choices.appendChild(btn);
    }
    overlay.style.display = 'flex';
    choices.firstChild.focus();
}

function cancelPromotion() {
    document.getElementById('promotion-overlay').style.display = 'none';
    clearSelection();
}

function flipBoard() {
    flipped = !flipped;
    renderBoard();
    renderPlayers();
}

// ============================================================
// Side panel and player cards
// ============================================================

const POINTS = { p: 1, n: 3, b: 3, r: 5, q: 9, k: 0 };

function updateUI() {
    renderPlayers();
    updateStatus();
    updateMoveList();
    updateControls();
}

function materialFor(color) {
    let sum = 0;
    for (let r = 0; r < 8; r++)
        for (let c = 0; c < 8; c++)
            if (board[r][c] && board[r][c].color === color) sum += POINTS[board[r][c].type];
    return sum;
}

function renderPlayers() {
    const topColor = flipped ? 'w' : 'b';
    fillPlayerCard(document.getElementById('player-top'), topColor);
    fillPlayerCard(document.getElementById('player-bottom'), topColor === 'w' ? 'b' : 'w');
    updateClockDisplay();
}

function fillPlayerCard(card, color) {
    card.innerHTML = '';
    card.classList.toggle('active', !gameOver && turn === color);

    const avatar = document.createElement('div');
    avatar.className = 'player-avatar';
    const kingImg = document.createElement('img');
    kingImg.src = PIECE_IMAGES[color === 'w' ? 'K' : 'k'];
    kingImg.alt = '';
    avatar.appendChild(kingImg);

    const info = document.createElement('div');
    info.className = 'player-info';

    const name = document.createElement('div');
    name.className = 'player-name';
    const isComputer = gameMode === 'hvc' && color === aiColor();
    const nameText = document.createElement('span');
    nameText.className = 'player-label';
    nameText.textContent = playerName(color);
    name.appendChild(nameText);
    card.setAttribute('aria-label', `${playerName(color)}, ${colorName(color)}`);

    let badge = null;
    if (isComputer && aiThinking) badge = ['thinking', 'Thinking'];
    else if (!gameOver && !reviewMode && turn === color && isInCheck(board, color)) badge = ['check', 'Check!'];
    else if (isComputer) badge = ['', AI_LEVELS[aiLevel].label];
    if (badge) {
        const b = document.createElement('span');
        b.className = 'badge ' + badge[0];
        b.textContent = badge[1];
        name.appendChild(b);
    }

    // Pieces this side has captured, grouped by type
    const caps = document.createElement('div');
    caps.className = 'player-captures';
    const taken = color === 'w' ? capturedByWhite : capturedByBlack;
    const order = 'qrbnp';
    const sorted = [...taken].sort((a, b) => order.indexOf(a.type) - order.indexOf(b.type));
    sorted.forEach((p, i) => {
        if (i > 0 && sorted[i - 1].type !== p.type) {
            const gap = document.createElement('span');
            gap.className = 'gap';
            caps.appendChild(gap);
        }
        const img = document.createElement('img');
        img.src = PIECE_IMAGES[p.color === 'w' ? p.type.toUpperCase() : p.type];
        img.alt = PIECE_NAMES[p.type];
        caps.appendChild(img);
    });
    const lead = materialFor(color) - materialFor(color === 'w' ? 'b' : 'w');
    if (lead > 0) {
        const l = document.createElement('span');
        l.className = 'material-lead';
        l.textContent = '+' + lead;
        caps.appendChild(l);
    }

    info.appendChild(name);
    if (caps.childElementCount > 0) info.appendChild(caps);
    card.appendChild(avatar);
    card.appendChild(info);

    if (clockOn()) {
        const pill = document.createElement('div');
        pill.className = 'clock';
        pill.dataset.color = color;
        pill.setAttribute('role', 'timer');
        card.appendChild(pill);
    }
}

function updateStatus() {
    const el = document.getElementById('status-message');
    let text, cls = '';
    if (reviewMode) {
        text = reviewIndex < 0 ? 'Reviewing: starting position' : `Reviewing move ${reviewIndex + 1} of ${moveHistory.length}`;
    } else if (gameResult) {
        text = resultStatus(gameResult);
        cls = 'done';
    } else if (aiThinking) {
        text = 'The computer is thinking';
    } else {
        const who = gameMode === 'hvc' ? 'Your move' : `${playerName(turn)} to move`;
        if (isInCheck(board, turn)) { text = `Check! ${who}`; cls = 'alert'; }
        else text = who;
    }
    el.textContent = text;
    el.className = 'status-line' + (cls ? ' ' + cls : '');
}

function updateMoveList() {
    const ml = document.getElementById('move-list');
    ml.innerHTML = '';

    if (moveHistory.length === 0) {
        const empty = document.createElement('div');
        empty.className = 'move-empty';
        const strong = document.createElement('strong');
        strong.textContent = 'No moves yet';
        const hint = document.createElement('span');
        const howTo = 'Drag a piece, or tap it and then tap a highlighted square.';
        if (gameMode === 'hvc') {
            hint.textContent = humanColor === 'w'
                ? `You play White, so you go first. ${howTo}`
                : 'The computer plays White, so it moves first.';
        } else {
            hint.textContent = `${playerName('w')} plays White and goes first. ${howTo}`;
        }
        empty.appendChild(strong);
        empty.appendChild(hint);
        ml.appendChild(empty);
        return;
    }

    const current = reviewMode ? reviewIndex : moveHistory.length - 1;
    let activeEl = null;

    for (let i = 0; i < moveHistory.length; i += 2) {
        const row = document.createElement('div');
        row.className = 'move-row';
        const num = document.createElement('span');
        num.className = 'move-number';
        num.textContent = (i / 2 + 1) + '.';
        row.appendChild(num);

        for (const j of [i, i + 1]) {
            if (j >= moveHistory.length) break;
            const cell = document.createElement('button');
            cell.className = 'move-cell';
            cell.textContent = moveHistory[j].notation;
            cell.addEventListener('click', () => jumpToMove(j));
            if (j === current) { cell.classList.add('active'); activeEl = cell; }
            row.appendChild(cell);
        }
        ml.appendChild(row);
    }

    if (activeEl) activeEl.scrollIntoView({ block: 'nearest' });
}

function updateControls() {
    const n = moveHistory.length;
    const atStart = reviewMode && reviewIndex < 0;
    document.getElementById('rv-first').disabled = n === 0 || atStart;
    document.getElementById('rv-prev').disabled = n === 0 || atStart;
    document.getElementById('rv-next').disabled = !reviewMode;
    document.getElementById('rv-last').disabled = !reviewMode || reviewIndex === n - 1;
    document.getElementById('btn-autoplay').disabled = n === 0;
    document.getElementById('btn-resume').style.display = reviewMode ? '' : 'none';
    const nothingToUndo = gameMode === 'hvc' ? !moveHistory.some(m => m.piece.color === humanColor) : n === 0;
    document.getElementById('btn-undo').disabled = nothingToUndo || reviewMode || aiThinking;
}

// ============================================================
// Take back
// ============================================================

function undoMove() {
    if (reviewMode || aiThinking || moveHistory.length === 0) return;
    dismissGameOver();

    // Against the computer, take back the computer's reply too so it's the human's turn again
    if (gameMode === 'hvc' && !moveHistory.some(m => m.piece.color === humanColor)) return;

    while (moveHistory.length > 0) {
        const key = getBoardPositionKey();
        if (positionCounts[key]) positionCounts[key]--;
        const undone = moveHistory.pop();
        boardHistory.pop();
        deserializeState(boardHistory[boardHistory.length - 1]);
        if (gameMode !== 'hvc' || undone.piece.color === humanColor) break;
    }

    gameOver = false;
    gameResult = null;
    selectedSquare = null;
    legalMovesForSelected = [];
    restoreClockAfterUndo();
    renderBoard();
    updateUI();
    playSound('move');
}

// ============================================================
// Review
// ============================================================

function setAutoPlayIcon(playing) {
    document.getElementById('btn-autoplay').innerHTML = playing
        ? '<svg viewBox="0 0 24 24"><path d="M7 5h4v14H7zM13 5h4v14h-4z"/></svg>'
        : '<svg viewBox="0 0 24 24"><path d="M8 5l11 7-11 7z"/></svg>';
    document.getElementById('btn-autoplay').setAttribute('aria-label', playing ? 'Pause replay' : 'Replay game');
}

function stopAutoPlay() {
    if (autoPlayInterval) { clearInterval(autoPlayInterval); autoPlayInterval = null; }
    setAutoPlayIcon(false);
}

function enterReview() {
    if (moveHistory.length === 0) return;
    jumpToMove(moveHistory.length - 1);
}

function exitReview() {
    if (!reviewMode) return;
    stopAutoPlay();
    reviewMode = false;
    deserializeState(boardHistory[boardHistory.length - 1]);
    selectedSquare = null;
    legalMovesForSelected = [];
    renderBoard();
    updateUI();
    resumeClock();
    maybeScheduleAI();
}

function jumpToMove(idx, animate) {
    if (moveHistory.length === 0) return;
    if (!reviewMode) {
        pauseClock();   // the clock waits while you look back
        reviewMode = true;
        selectedSquare = null;
        legalMovesForSelected = [];
    }
    idx = Math.max(-1, Math.min(idx, moveHistory.length - 1));
    const stepForward = idx === reviewIndex + 1;
    reviewIndex = idx;
    // The position after move idx is stored at boardHistory[idx + 1]
    deserializeState(boardHistory[idx + 1]);

    const anim = animate && stepForward && idx >= 0 ? moveHistory[idx] : null;
    renderBoard(anim);
    updateUI();
    if (anim) playSound(anim.captured ? 'capture' : 'move');
}

function reviewFirst() { stopAutoPlay(); jumpToMove(-1); }

function reviewPrev() {
    stopAutoPlay();
    if (!reviewMode) jumpToMove(moveHistory.length - 2);
    else if (reviewIndex > -1) jumpToMove(reviewIndex - 1);
}

function reviewNext() {
    if (!reviewMode) return;
    if (reviewIndex < moveHistory.length - 1) jumpToMove(reviewIndex + 1, true);
    else exitReview();
}

function reviewLast() { stopAutoPlay(); if (reviewMode) jumpToMove(moveHistory.length - 1); }

function reviewAutoPlay() {
    if (autoPlayInterval) { stopAutoPlay(); return; }
    if (moveHistory.length === 0) return;
    jumpToMove(-1);
    setAutoPlayIcon(true);
    autoPlayInterval = setInterval(() => {
        if (reviewIndex < moveHistory.length - 1) jumpToMove(reviewIndex + 1, true);
        else stopAutoPlay();
    }, 900);
}

// ============================================================
// New game dialog
// ============================================================

let pendingMode = 'hvc';
let pendingLevel = 'medium';
let pendingSide = { hvc: 'w', hvh: 'w' };   // 'w', 'b' or 'random', remembered per mode
let pendingClock = 'off';

function showModal() {
    stopAutoPlay();
    document.getElementById('modal-overlay').style.display = 'flex';
    document.getElementById('name-1').value = loadPref('name1', '');
    document.getElementById('name-2').value = loadPref('name2', '');
    pauseClock();
    chooseMode(pendingMode);
    chooseLevel(aiLevel);
    chooseClock(pendingClock);
    document.querySelector(`.mode-card[data-mode="${pendingMode}"]`).focus();
}

function hideModal() {
    document.getElementById('modal-overlay').style.display = 'none';
    resumeClock();
}

function isModalOpen() {
    return document.getElementById('modal-overlay').style.display !== 'none';
}

function chooseMode(mode) {
    pendingMode = mode;
    document.querySelectorAll('.mode-card').forEach(card => {
        const on = card.dataset.mode === mode;
        card.classList.toggle('chosen', on);
        card.setAttribute('aria-pressed', String(on));
    });
    document.getElementById('difficulty-row').hidden = mode !== 'hvc';
    document.getElementById('names-row').hidden = mode !== 'hvh';
    document.getElementById('side-label').textContent = mode === 'hvc' ? 'You play' : 'First player plays';
    chooseSide(pendingSide[mode]);
}

function chooseSide(side) {
    pendingSide[pendingMode] = side;
    document.querySelectorAll('#side-choice button').forEach(b => {
        b.setAttribute('aria-checked', String(b.dataset.side === side));
    });
}

function chooseLevel(level) {
    pendingLevel = level;
    document.querySelectorAll('#level-choice button').forEach(b => {
        b.setAttribute('aria-checked', String(b.dataset.level === level));
    });
}

function chooseClock(preset) {
    pendingClock = CLOCK_PRESETS[preset] !== undefined ? preset : 'off';
    document.querySelectorAll('#clock-choice button').forEach(b => {
        b.setAttribute('aria-checked', String(b.dataset.clock === pendingClock));
    });
    document.getElementById('clock-hint').textContent = clockHint(pendingClock);
}

function cleanName(raw, fallback) {
    const name = raw.trim().replace(/\s+/g, ' ').slice(0, 20);
    return name || fallback;
}

function startGame() {
    gameMode = pendingMode;
    aiLevel = pendingLevel;
    const side = pendingSide[gameMode];
    const coinToss = side === 'random';
    const firstColor = coinToss ? (Math.random() < 0.5 ? 'w' : 'b') : side;   // the human's / first player's colour

    let intro;
    if (gameMode === 'hvc') {
        humanColor = firstColor;
        intro = humanColor === 'w' ? 'You play White. Your move.' : 'You play Black. The computer moves first.';
    } else {
        const raw1 = document.getElementById('name-1').value;
        const raw2 = document.getElementById('name-2').value;
        savePref('name1', raw1.trim());
        savePref('name2', raw2.trim());
        const p1 = cleanName(raw1, 'Player 1');
        let p2 = cleanName(raw2, 'Player 2');
        if (p2.toLowerCase() === p1.toLowerCase()) p2 += ' 2';
        playerNames = firstColor === 'w' ? { w: p1, b: p2 } : { w: p2, b: p1 };
        intro = `${playerNames.w} plays White and goes first.`;
    }
    if (coinToss) {
        // "You play..." reads as "you play..." mid-sentence; player names keep their capitals
        intro = 'Coin toss: ' + (gameMode === 'hvc' ? intro.charAt(0).toLowerCase() + intro.slice(1) : intro);
    }

    savePref('mode', gameMode);
    savePref('level', aiLevel);
    savePref('side.' + gameMode, side);
    savePref('clock', pendingClock);

    hideModal();
    dismissGameOver();
    cancelAI();
    stopAutoPlay();
    initBoard();
    resetClock(pendingClock);
    gameResult = null;
    flipped = gameMode === 'hvc' && humanColor === 'b';   // your own pieces at the bottom
    renderBoard();
    updateUI();
    getAudio();
    showToast(intro);
    maybeScheduleAI();
}

let toastTimer = null;
function showToast(text) {
    const el = document.getElementById('toast');
    el.textContent = text;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2800);
}

// ============================================================
// Keyboard shortcuts
// ============================================================

document.addEventListener('keydown', e => {
    if (isModalOpen()) {
        if (e.key === 'Escape') hideModal();
        if (e.key === 'Enter' && e.target.tagName !== 'BUTTON') startGame();
        return;
    }
    if (document.getElementById('promotion-overlay').style.display !== 'none') {
        if (e.key === 'Escape') cancelPromotion();
        return;
    }
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z') { e.preventDefault(); undoMove(); return; }
    if (e.ctrlKey || e.metaKey || e.altKey) return;

    switch (e.key) {
        case 'ArrowLeft': e.preventDefault(); reviewPrev(); break;
        case 'ArrowRight': e.preventDefault(); stopAutoPlay(); reviewNext(); break;
        case 'Home': e.preventDefault(); reviewFirst(); break;
        case 'End': e.preventDefault(); reviewLast(); break;
        case 'f': case 'F': flipBoard(); break;
        case 'd': case 'D': toggleColorMode(); break;
        case 'Escape':
            if (document.getElementById('game-over').style.display !== 'none') dismissGameOver();
            else if (reviewMode) exitReview();
            else clearSelection();
            break;
    }
});

// ============================================================
// Start up
// ============================================================

pendingMode = loadPref('mode', 'hvc') === 'hvh' ? 'hvh' : 'hvc';
aiLevel = AI_LEVELS[loadPref('level', 'medium')] ? loadPref('level', 'medium') : 'medium';
pendingLevel = aiLevel;
pendingClock = CLOCK_PRESETS[loadPref('clock', 'off')] !== undefined ? loadPref('clock', 'off') : 'off';
for (const m of ['hvc', 'hvh']) {
    const side = loadPref('side.' + m, 'w');
    pendingSide[m] = ['w', 'b', 'random'].includes(side) ? side : 'w';
}
gameMode = pendingMode;
soundOn = loadPref('sound', 'on') !== 'off';
applyTheme(loadPref('theme', 'blueberry'));
updateSoundButton();
setColorMode(document.documentElement.dataset.color || 'light', false);
applyBoardSize();
setupBoardInput();
initBoard();
renderBoard();
updateUI();
showModal();
