package com.mhuang.multiplymonsters.domain

/**
 * Static learning content: facts 1x1..10x10 and the 55 creatures they belong to.
 * 3x7 and 7x3 are two ordered facts sharing one creature.
 */
object Catalog {
    const val MAX_FACTOR = 10
    const val FACT_COUNT = 100
    const val CREATURE_COUNT = 55

    /** Order in which new tables are introduced. */
    val tableOrder: List<Int> = listOf(1, 2, 10, 5, 3, 4, 6, 7, 8, 9)

    data class Fact(val id: Int, val a: Int, val b: Int, val creatureId: Int) {
        val answer: Int get() = a * b
    }

    data class Creature(val id: Int, val a: Int, val b: Int) {
        /** Both orders of the fact; a=b has a single fact. */
        val factIds: List<Int>
            get() = if (a == b) listOf(factId(a, b)) else listOf(factId(a, b), factId(b, a))
    }

    fun factId(a: Int, b: Int): Int = (a - 1) * MAX_FACTOR + (b - 1)

    val creatures: List<Creature> = buildList {
        for (lo in 1..MAX_FACTOR) {
            for (hi in lo..MAX_FACTOR) {
                add(Creature(id = size, a = lo, b = hi))
            }
        }
    }

    private val creatureByPair: Map<Pair<Int, Int>, Int> =
        creatures.associate { (minOf(it.a, it.b) to maxOf(it.a, it.b)) to it.id }

    val facts: List<Fact> = buildList {
        for (a in 1..MAX_FACTOR) {
            for (b in 1..MAX_FACTOR) {
                add(Fact(factId(a, b), a, b, creatureByPair.getValue(minOf(a, b) to maxOf(a, b))))
            }
        }
    }

    fun fact(id: Int): Fact = facts[id]

    fun creature(id: Int): Creature = creatures[id]

    /**
     * All 100 facts ordered for introduction: table 1, then table 2, then 10,
     * 5, 3, 4, 6, 7, 8, 9; inside a table, factors 1..10.
     */
    fun newFactSequence(): List<Int> = buildList {
        for (table in tableOrder) {
            for (other in 1..MAX_FACTOR) {
                add(factId(table, other))
            }
        }
    }
}
