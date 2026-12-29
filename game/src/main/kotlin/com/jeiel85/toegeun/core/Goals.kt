package com.jeiel85.toegeun.core

/** What is counted over all lines, for the goals. */
enum class Tally { TAPS, HORNS, STATIONS, MOVES, EXPRESSES, LINES, LEVELS, STARS }

/** Things to do, three at a time, in this order. Each gives stars once. */
enum class Goal(val need: Int, val stars: Int, val have: (Railway) -> Int) {
    TAP_20(20, 5, { it.tally(Tally.TAPS) }), CAR_2(2, 5, { it.most }), LEVEL_10(10, 5, { it.top }), HORN_1(1, 5, { it.tally(Tally.HORNS) }), STATION_1(1, 10, { it.tally(Tally.STATIONS) }), CAR_3(3, 10, { it.most }),
    MOVE_1(1, 10, { it.tally(Tally.MOVES) }), EXPRESS_1(1, 10, { it.tally(Tally.EXPRESSES) }), LEVEL_25(25, 10, { it.top }), CAR_4(4, 10, { it.most }), STAR_3(3, 10, { it.tally(Tally.STARS) }), STATION_4(4, 10, { it.tally(Tally.STATIONS) }),
    ITEM_4(4, 15, { it.items }), CAR_5(5, 15, { it.most }), LEVELS_150(150, 15, { it.tally(Tally.LEVELS) }), HORN_10(10, 15, { it.tally(Tally.HORNS) }), CAR_6(6, 15, { it.most }), LEVEL_50(50, 15, { it.top }), LINE_1(1, 40, { it.tally(Tally.LINES) }), EXPRESS_5(5, 20, { it.tally(Tally.EXPRESSES) }),
    CRAFT_3(3, 20, { r -> r.craft.sum() }), CAR_7(7, 20, { it.most }), STATION_15(15, 20, { it.tally(Tally.STATIONS) }), ITEM_10(10, 25, { it.items }), CAR_8(8, 25, { it.most }), LEVEL_100(100, 25, { it.top }), SHELF_1(1, 30, { it.shelves }), STAR_20(20, 25, { it.tally(Tally.STARS) }), LINE_2(2, 50, { it.tally(Tally.LINES) }),
    CAR_9(9, 30, { it.most }), LEVELS_1500(1_500, 30, { it.tally(Tally.LEVELS) }), HORN_50(50, 30, { it.tally(Tally.HORNS) }), CAR_10(10, 40, { it.most }), ITEM_18(18, 40, { it.items }), EXPRESS_25(25, 40, { it.tally(Tally.EXPRESSES) }), CAR_11(11, 50, { it.most }), LINE_4(4, 80, { it.tally(Tally.LINES) }), LEVEL_200(200, 50, { it.top }),
    CAR_12(12, 80, { it.most }), SHELF_4(4, 60, { it.shelves }), STATION_80(80, 60, { it.tally(Tally.STATIONS) }), ITEM_24(24, 100, { it.items }), LINE_8(8, 150, { it.tally(Tally.LINES) }), LEVELS_8000(8_000, 100, { it.tally(Tally.LEVELS) });
}
