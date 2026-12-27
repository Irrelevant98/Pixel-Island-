package com.example.graphics

/**
 * Pure Kotlin bounded undo/redo history stack for pixel-art editing.
 *
 * Pushing a new pre-edit snapshot clears the redo branch so history stays linear
 * when the user draws a new stroke after undoing.
 */
class PixelUndoRedoStack<T>(
    private val maxDepth: Int = 50
) {
    init {
        require(maxDepth > 0) { "maxDepth must be positive" }
    }

    private val undoDeque = ArrayDeque<T>()
    private val redoDeque = ArrayDeque<T>()

    val undoCount: Int get() = undoDeque.size
    val redoCount: Int get() = redoDeque.size
    val canUndo: Boolean get() = undoDeque.isNotEmpty()
    val canRedo: Boolean get() = redoDeque.isNotEmpty()

    /**
     * Records the snapshot captured *before* a mutating action.
     * Clears any redo entries and drops the oldest undo entry when exceeding [maxDepth].
     */
    fun push(previousState: T) {
        undoDeque.addLast(previousState)
        while (undoDeque.size > maxDepth) {
            undoDeque.removeFirst()
        }
        redoDeque.clear()
    }

    /**
     * Reverts to the most recent undo snapshot, pushing [currentState] onto the redo stack.
     * Returns null if there is nothing to undo.
     */
    fun undo(currentState: T): T? {
        if (undoDeque.isEmpty()) return null
        val previous = undoDeque.removeLast()
        redoDeque.addLast(currentState)
        return previous
    }

    /**
     * Reapplies the most recent undone snapshot, pushing [currentState] onto the undo stack.
     * Returns null if there is nothing to redo.
     */
    fun redo(currentState: T): T? {
        if (redoDeque.isEmpty()) return null
        val next = redoDeque.removeLast()
        undoDeque.addLast(currentState)
        return next
    }

    fun clear() {
        undoDeque.clear()
        redoDeque.clear()
    }
}
