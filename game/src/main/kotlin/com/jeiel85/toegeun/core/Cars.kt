package com.jeiel85.toegeun.core

/** The carriages, in the order they come up for sale. `fare` is what one earns a second at its first level, `price` what that level costs. The noisy ones trouble some of the others. */
enum class Car(val price: Double, val fare: Double, val noisy: Boolean = false) {
    COMMUTE(10.0, 1.0), SNACK(170.0, 6.3), LIBRARY(3300.0, 40.0), ARCADE(65000.0, 250.0, true), MAIL(1.4e06, 1600.0), BATH(3.1e07, 10000.0),
    SLEEP(7.5e08, 64000.0), GARDEN(1.9e10, 410000.0), KARAOKE(5.3e11, 2.6e06, true), CATS(1.6e13, 1.6e07), DINER(4.9e14, 1e08), STAR(1.6e16, 6.6e08)
}

/** What a place in the train makes of a carriage. This is the one thing to think about in the game: everything else only grows. */
object Order {
    /** By how much each carriage of a train earns more (or less) for where it stands, front first. */
    fun of(train: List<Car>): DoubleArray {
        val n = train.size; val m = DoubleArray(n) { 1.0 }
        for (i in 0 until n) {
            val sides = listOfNotNull(train.getOrNull(i - 1), train.getOrNull(i + 1)); val loud = sides.count { it.noisy }
            m[i] *= when (train[i]) {
                Car.COMMUTE -> 1 + .12 * (n - 1 - i)
                Car.SNACK, Car.CATS -> 1.0
                Car.LIBRARY -> if (loud == 0) 2.0 else 1.0
                Car.ARCADE -> 1 + .8 * loud
                Car.MAIL -> if (i == 0 || i == n - 1) 2.5 else 1.0
                Car.BATH -> if (Car.SLEEP in sides) 2.5 else 1.0
                Car.SLEEP -> (if (n - i <= 3) 2.2 else 1.0) * (if (loud > 0) .5 else 1.0)
                Car.GARDEN -> if (Car.SNACK in sides || Car.DINER in sides) 2.2 else 1.0
                Car.KARAOKE -> if (sides.all { it.noisy }) 2.5 else 1.0
                Car.DINER -> if (Car.GARDEN in sides) 2.0 else 1.0
                Car.STAR -> if (i == n - 1) 3.0 else 1.0
            }
            // What it does for others.
            if (train[i] == Car.SNACK) for (k in listOf(i - 1, i + 1)) if (k in 0 until n) m[k] *= 1.4
            if (train[i] == Car.DINER) for (k in listOf(i - 1, i + 1)) if (k in 0 until n) m[k] *= 1.25
            if (train[i] == Car.CATS) for (k in i + 1 until n) m[k] *= 1.08
        }
        return m
    }

    /** The best order found by moving one carriage at a time, from a few beginnings. `worth` is what each carriage earns before its place counts. */
    fun best(train: List<Car>, worth: (Car) -> Double): List<Car> {
        fun sum(t: List<Car>): Double { val m = of(t); var s = 0.0; for (i in t.indices) s += m[i] * worth(t[i]); return s }
        var top = train; var most = sum(train)
        for (from in listOf(train, train.sortedBy(worth), train.sortedByDescending(worth))) {
            var now = from; var at = sum(now); var better = true
            while (better) {
                better = false
                for (i in now.indices) for (j in now.indices) if (i != j) { val t = now.toMutableList(); t.add(j, t.removeAt(i)); val s = sum(t); if (s > at * 1.0000001) { now = t; at = s; better = true } }
            }
            if (at > most * 1.0000001) { most = at; top = now }
        }
        return top
    }
}
