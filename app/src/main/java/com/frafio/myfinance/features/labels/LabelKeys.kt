package com.frafio.myfinance.features.labels

/** List keys that follow a label through a rename, so that its row is updated instead of replaced. */
class LabelKeys {
    private var keys = emptyMap<String, Int>()
    private val oldNames = mutableMapOf<String, String>()
    private var nextKey = 0

    fun onRename(oldName: String, newName: String) {
        oldNames[newName] = oldName
    }

    /** One distinct key for each of the [labels]. */
    fun keysFor(labels: List<String>): Map<String, Int> {
        val shown = labels.toSet()
        keys = shown.associateWith { label ->
            keys[label] ?: oldNames.remove(label)?.takeIf { it !in shown }?.let { keys[it] } ?: nextKey++
        }
        return keys
    }
}
