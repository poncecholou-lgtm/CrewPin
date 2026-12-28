package com.example.ui.screens

import com.example.data.local.CrewMessageEntity
import kotlin.math.abs

/**
 * Pure Kotlin chess engine for live multiplayer CrewPin chat games.
 * Encodes the full 8x8 board state compactly into a chat message payload so it
 * syncs live across every crew phone with zero extra Firestore collections.
 */
enum class ChessColor {
    WHITE, BLACK;
    fun opposite(): ChessColor = if (this == WHITE) BLACK else WHITE
}

enum class ChessStatus {
    PLAYING, CHECK, CHECKMATE, STALEMATE, RESIGNED
}

const val INITIAL_CHESS_BOARD =
    "rnbqkbnr" +
    "pppppppp" +
    "........" +
    "........" +
    "........" +
    "........" +
    "PPPPPPPP" +
    "RNBQKBNR"

data class ChessGameState(
    val gameId: String,
    val whiteUid: String,
    val whiteName: String,
    val blackUid: String = "",
    val blackName: String = "",
    val board: String = INITIAL_CHESS_BOARD,
    val turn: ChessColor = ChessColor.WHITE,
    val lastFrom: Int = -1,
    val lastTo: Int = -1,
    val lastMoveLabel: String = "",
    val status: ChessStatus = ChessStatus.PLAYING,
    val winnerName: String = "",
    val moveCount: Int = 0
) {
    fun isFinished(): Boolean =
        status == ChessStatus.CHECKMATE || status == ChessStatus.STALEMATE || status == ChessStatus.RESIGNED

    fun playerLabel(color: ChessColor): String = when (color) {
        ChessColor.WHITE -> whiteName.ifBlank { "White" }
        ChessColor.BLACK -> blackName.ifBlank { "Open seat" }
    }

    fun encode(): String {
        val cleanWhite = whiteName.replace("|", " ").take(24)
        val cleanBlack = blackName.replace("|", " ").take(24)
        val cleanMove = lastMoveLabel.replace("|", " ").take(24)
        val cleanWinner = winnerName.replace("|", " ").take(24)
        return listOf(
            "V1",
            gameId,
            whiteUid,
            cleanWhite,
            blackUid,
            cleanBlack,
            board,
            turn.name,
            lastFrom.toString(),
            lastTo.toString(),
            cleanMove,
            status.name,
            cleanWinner,
            moveCount.toString()
        ).joinToString("|")
    }

    companion object {
        fun decode(raw: String): ChessGameState? {
            val parts = raw.split("|")
            if (parts.size < 14 || parts[0] != "V1") return null
            val board = parts[6]
            if (board.length != 64) return null
            val turn = runCatching { ChessColor.valueOf(parts[7]) }.getOrNull() ?: return null
            val status = runCatching { ChessStatus.valueOf(parts[11]) }.getOrNull() ?: return null
            return ChessGameState(
                gameId = parts[1],
                whiteUid = parts[2],
                whiteName = parts[3],
                blackUid = parts[4],
                blackName = parts[5],
                board = board,
                turn = turn,
                lastFrom = parts[8].toIntOrNull() ?: -1,
                lastTo = parts[9].toIntOrNull() ?: -1,
                lastMoveLabel = parts[10],
                status = status,
                winnerName = parts[12],
                moveCount = parts[13].toIntOrNull() ?: 0
            )
        }
    }
}

fun chessPieceColor(piece: Char): ChessColor? = when {
    piece in 'A'..'Z' -> ChessColor.WHITE
    piece in 'a'..'z' -> ChessColor.BLACK
    else -> null
}

fun chessPieceGlyph(piece: Char): String = when (piece) {
    'K' -> "♔"
    'Q' -> "♕"
    'R' -> "♖"
    'B' -> "♗"
    'N' -> "♘"
    'P' -> "♙"
    'k' -> "♚"
    'q' -> "♛"
    'r' -> "♜"
    'b' -> "♝"
    'n' -> "♞"
    'p' -> "♟"
    else -> ""
}

fun squareCoord(index: Int): String {
    val file = ('a' + (index % 8))
    val rank = 8 - (index / 8)
    return "$file$rank"
}

private fun inBounds(r: Int, c: Int): Boolean = r in 0..7 && c in 0..7

private fun pseudoLegalTargets(board: String, from: Int): List<Int> {
    if (from !in 0..63) return emptyList()
    val piece = board[from]
    val color = chessPieceColor(piece) ?: return emptyList()
    val r = from / 8
    val c = from % 8
    val targets = mutableListOf<Int>()

    fun addSlide(dr: Int, dc: Int) {
        var nr = r + dr
        var nc = c + dc
        while (inBounds(nr, nc)) {
            val idx = nr * 8 + nc
            val occ = chessPieceColor(board[idx])
            if (occ == null) {
                targets.add(idx)
            } else {
                if (occ != color) targets.add(idx)
                break
            }
            nr += dr
            nc += dc
        }
    }

    when (piece.lowercaseChar()) {
        'p' -> {
            val dir = if (color == ChessColor.WHITE) -1 else 1
            val startRow = if (color == ChessColor.WHITE) 6 else 1
            val oneR = r + dir
            if (inBounds(oneR, c) && board[oneR * 8 + c] == '.') {
                targets.add(oneR * 8 + c)
                val twoR = r + dir * 2
                if (r == startRow && inBounds(twoR, c) && board[twoR * 8 + c] == '.') {
                    targets.add(twoR * 8 + c)
                }
            }
            for (dc in listOf(-1, 1)) {
                val nc = c + dc
                if (inBounds(oneR, nc)) {
                    val idx = oneR * 8 + nc
                    val occ = chessPieceColor(board[idx])
                    if (occ != null && occ != color) targets.add(idx)
                }
            }
        }
        'n' -> {
            val jumps = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
            for ((dr, dc) in jumps) {
                val nr = r + dr
                val nc = c + dc
                if (inBounds(nr, nc)) {
                    val idx = nr * 8 + nc
                    if (chessPieceColor(board[idx]) != color) targets.add(idx)
                }
            }
        }
        'b' -> {
            addSlide(-1, -1); addSlide(-1, 1); addSlide(1, -1); addSlide(1, 1)
        }
        'r' -> {
            addSlide(-1, 0); addSlide(1, 0); addSlide(0, -1); addSlide(0, 1)
        }
        'q' -> {
            addSlide(-1, -1); addSlide(-1, 1); addSlide(1, -1); addSlide(1, 1)
            addSlide(-1, 0); addSlide(1, 0); addSlide(0, -1); addSlide(0, 1)
        }
        'k' -> {
            for (dr in -1..1) for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (inBounds(nr, nc)) {
                    val idx = nr * 8 + nc
                    if (chessPieceColor(board[idx]) != color) targets.add(idx)
                }
            }
        }
    }
    return targets
}

private fun applyRawMove(board: String, from: Int, to: Int): String {
    val chars = board.toCharArray()
    var piece = chars[from]
    chars[from] = '.'
    // Auto-queen pawn promotion on the final rank
    if (piece == 'P' && to / 8 == 0) piece = 'Q'
    if (piece == 'p' && to / 8 == 7) piece = 'q'
    chars[to] = piece
    return String(chars)
}

fun isKingInCheck(board: String, color: ChessColor): Boolean {
    val kingChar = if (color == ChessColor.WHITE) 'K' else 'k'
    val kingIdx = board.indexOf(kingChar)
    if (kingIdx < 0) return false
    val attacker = color.opposite()
    for (i in 0..63) {
        if (chessPieceColor(board[i]) == attacker) {
            if (kingIdx in pseudoLegalTargets(board, i)) return true
        }
    }
    return false
}

fun legalChessMoves(board: String, from: Int, turn: ChessColor): List<Int> {
    if (from !in 0..63 || chessPieceColor(board[from]) != turn) return emptyList()
    return pseudoLegalTargets(board, from).filter { to ->
        val next = applyRawMove(board, from, to)
        !isKingInCheck(next, turn)
    }
}

fun hasAnyLegalMove(board: String, color: ChessColor): Boolean {
    for (i in 0..63) {
        if (chessPieceColor(board[i]) == color && legalChessMoves(board, i, color).isNotEmpty()) {
            return true
        }
    }
    return false
}

fun applyChessMove(
    state: ChessGameState,
    from: Int,
    to: Int,
    actorUid: String,
    actorName: String
): ChessGameState? {
    if (state.isFinished()) return null
    val legal = legalChessMoves(state.board, from, state.turn)
    if (to !in legal) return null

    val nextBoard = applyRawMove(state.board, from, to)
    val nextTurn = state.turn.opposite()
    val inCheck = isKingInCheck(nextBoard, nextTurn)
    val hasMoves = hasAnyLegalMove(nextBoard, nextTurn)
    val nextStatus = when {
        inCheck && !hasMoves -> ChessStatus.CHECKMATE
        !inCheck && !hasMoves -> ChessStatus.STALEMATE
        inCheck -> ChessStatus.CHECK
        else -> ChessStatus.PLAYING
    }

    val whiteUid = state.whiteUid
    val whiteName = state.whiteName
    val blackUid = if (state.turn == ChessColor.BLACK && state.blackUid.isBlank()) actorUid else state.blackUid
    val blackName = if (state.turn == ChessColor.BLACK && state.blackName.isBlank()) actorName else state.blackName
    val winner = if (nextStatus == ChessStatus.CHECKMATE) {
        if (state.turn == ChessColor.WHITE) whiteName else blackName.ifBlank { actorName }
    } else ""

    val moveLabel = "${squareCoord(from)} → ${squareCoord(to)}"
    return state.copy(
        whiteUid = whiteUid,
        whiteName = whiteName,
        blackUid = blackUid,
        blackName = blackName,
        board = nextBoard,
        turn = nextTurn,
        lastFrom = from,
        lastTo = to,
        lastMoveLabel = moveLabel,
        status = nextStatus,
        winnerName = winner,
        moveCount = state.moveCount + 1
    )
}

fun resignChessGame(state: ChessGameState, resigningColor: ChessColor): ChessGameState {
    if (state.isFinished()) return state
    val winner = if (resigningColor == ChessColor.WHITE) {
        state.blackName.ifBlank { "Black" }
    } else {
        state.whiteName.ifBlank { "White" }
    }
    return state.copy(status = ChessStatus.RESIGNED, winnerName = winner)
}

fun latestChessStatesByGameId(messages: List<CrewMessageEntity>): Map<String, ChessGameState> {
    val map = mutableMapOf<String, ChessGameState>()
    // Messages are sorted ascending by createdAtMs, so later entries overwrite older ones.
    for (msg in messages) {
        val gameId = chessGameIdFromRef(msg.refLabel) ?: continue
        val state = ChessGameState.decode(msg.content) ?: continue
        val existing = map[gameId]
        if (existing == null || state.moveCount >= existing.moveCount || state.isFinished()) {
            map[gameId] = state
        }
    }
    return map
}

@Suppress("unused")
internal fun isDiagonalStep(from: Int, to: Int): Boolean =
    abs(from / 8 - to / 8) == abs(from % 8 - to % 8)
