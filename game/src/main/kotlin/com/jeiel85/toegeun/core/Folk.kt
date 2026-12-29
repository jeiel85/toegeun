package com.jeiel85.toegeun.core

/** Who gets on at the stations. Each stays until the end of the line; one that is taken again counts once more. */
enum class Folk { BEAR, CAT, TURTLE, RABBIT, OWL, ROOSTER, PENGUIN, FOX, SLOTH, DOG, RACCOON, DEER, HIPPO, MOLE, PARROT, OTTER }

/** What lasts from line to line, bought with the stamps that the end of a line gives. `most` is how often. */
enum class Craft(val first: Int, val step: Double, val most: Int) {
    ENGINE(2, 1.5, 40), HEADSTART(3, 1.8, 8), PILOT(4, 1.0, 1), PLANNER(3, 1.0, 1), NIGHTSHIFT(2, 1.6, 8), HORN(2, 1.6, 8), RAILS(3, 1.7, 12), CLERK(8, 1.0, 1);
    fun price(level: Int) = Math.round(first * Math.pow(step, level.toDouble())).toInt()
}

/** Where the train runs. Each has a picture and a water of its own. */
enum class Land { CITY, PADDY, SEA, SNOW, BLOSSOM, SALT }

/** The lost and found: six shelves of four. A full shelf gives something for good. */
object Lost { const val SHELVES = 6; const val EACH = 4; const val ALL = SHELVES * EACH }

/** An express sent out while its owner works: how many hours it is away, and how many boxes it brings. */
enum class Express(val seconds: Long, val boxes: Int) { LUNCH(1_800, 1), HALF(4 * 3_600, 3), SHIFT(9 * 3_600, 6) }
