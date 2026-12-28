package com.bibliapura.app.domain

import com.bibliapura.app.model.Book
import com.bibliapura.app.model.PlanChapterRef
import com.bibliapura.app.model.ReadingPlanType

/**
 * Deterministic offline Reading Plan scheduler covering all 66 books (1,189 chapters)
 * plus curated Critical-Text Daily Verse rotation.
 */
object ReadingPlanEngine {

    /**
     * Curated bank of verified Critical-Text verses spanning Genesis to Revelation
     * (100% free of omitted scribal additions).
     */
    val DAILY_VERSE_COORDS: List<Triple<Int, Int, Int>> = listOf(
        Triple(1, 1, 1),    // Génesis 1:1
        Triple(4, 6, 24),   // Números 6:24
        Triple(5, 31, 6),   // Deuteronomio 31:6
        Triple(6, 1, 9),    // Josué 1:9
        Triple(19, 1, 2),   // Salmos 1:2
        Triple(19, 19, 1),  // Salmos 19:1
        Triple(19, 23, 1),  // Salmos 23:1
        Triple(19, 27, 1),  // Salmos 27:1
        Triple(19, 34, 8),  // Salmos 34:8
        Triple(19, 37, 4),  // Salmos 37:4
        Triple(19, 46, 1),  // Salmos 46:1
        Triple(19, 51, 10), // Salmos 51:10
        Triple(19, 91, 1),  // Salmos 91:1
        Triple(19, 100, 5), // Salmos 100:5
        Triple(19, 103, 2), // Salmos 103:2
        Triple(19, 118, 24),// Salmos 118:24
        Triple(19, 119, 105),// Salmos 119:105
        Triple(19, 121, 1), // Salmos 121:1
        Triple(19, 139, 14),// Salmos 139:14
        Triple(20, 3, 5),   // Proverbios 3:5
        Triple(20, 4, 23),  // Proverbios 4:23
        Triple(20, 16, 3),  // Proverbios 16:3
        Triple(20, 18, 10), // Proverbios 18:10
        Triple(23, 26, 3),  // Isaías 26:3
        Triple(23, 40, 31), // Isaías 40:31
        Triple(23, 41, 10), // Isaías 41:10
        Triple(23, 55, 8),  // Isaías 55:8
        Triple(24, 29, 11), // Jeremías 29:11
        Triple(25, 3, 22),  // Lamentaciones 3:22
        Triple(33, 6, 8),   // Miqueas 6:8
        Triple(40, 5, 14),  // Mateo 5:14
        Triple(40, 6, 33),  // Mateo 6:33
        Triple(40, 7, 7),   // Mateo 7:7
        Triple(40, 11, 28), // Mateo 11:28
        Triple(40, 28, 20), // Mateo 28:20
        Triple(43, 1, 1),   // Juan 1:1
        Triple(43, 3, 16),  // Juan 3:16
        Triple(43, 8, 12),  // Juan 8:12
        Triple(43, 10, 11), // Juan 10:11
        Triple(43, 13, 34), // Juan 13:34
        Triple(43, 14, 6),  // Juan 14:6
        Triple(43, 14, 27), // Juan 14:27
        Triple(43, 15, 5),  // Juan 15:5
        Triple(43, 16, 33), // Juan 16:33
        Triple(45, 5, 8),   // Romanos 5:8
        Triple(45, 8, 28),  // Romanos 8:28
        Triple(45, 8, 38),  // Romanos 8:38
        Triple(45, 12, 2),  // Romanos 12:2
        Triple(45, 15, 13), // Romanos 15:13
        Triple(46, 13, 4),  // 1 Corintios 13:4
        Triple(46, 16, 14), // 1 Corintios 16:14
        Triple(47, 5, 17),  // 2 Corintios 5:17
        Triple(48, 5, 22),  // Gálatas 5:22
        Triple(49, 2, 8),   // Efesios 2:8
        Triple(50, 4, 6),   // Filipenses 4:6
        Triple(50, 4, 13),  // Filipenses 4:13
        Triple(51, 3, 23),  // Colosenses 3:23
        Triple(55, 1, 7),   // 2 Timoteo 1:7
        Triple(58, 11, 1),  // Hebreos 11:1
        Triple(58, 12, 2),  // Hebreos 12:2
        Triple(59, 1, 5),   // Santiago 1:5
        Triple(60, 5, 7),   // 1 Pedro 5:7
        Triple(62, 4, 8),   // 1 Juan 4:8
        Triple(66, 21, 4),  // Apocalipsis 21:4
    )

    fun pickDailyVerseCoord(dayIndex: Int): Triple<Int, Int, Int> {
        val safeIdx = ((dayIndex % DAILY_VERSE_COORDS.size) + DAILY_VERSE_COORDS.size) % DAILY_VERSE_COORDS.size
        return DAILY_VERSE_COORDS[safeIdx]
    }

    /**
     * Returns the ordered list of all chapters belonging to a reading plan.
     */
    fun getAllChaptersForPlan(plan: ReadingPlanType, books: List<Book>): List<PlanChapterRef> {
        val selectedBooks = when (plan) {
            ReadingPlanType.FULL_BIBLE_365 -> books.sortedBy { it.id }
            ReadingPlanType.NEW_TESTAMENT_90 -> books.filter { it.id >= 40 }.sortedBy { it.id }
            ReadingPlanType.WISDOM_60 -> books.filter { it.id == 19 || it.id == 20 }.sortedBy { it.id }
        }
        val list = ArrayList<PlanChapterRef>(1200)
        for (book in selectedBooks) {
            for (ch in 1..book.chapterCount) {
                list.add(PlanChapterRef(bookId = book.id, bookName = book.name, chapter = ch))
            }
        }
        return list
    }

    /**
     * Evenly distributes all chapters of the plan across `plan.totalDays` (1-indexed dayNumber).
     */
    fun getChaptersForDay(
        plan: ReadingPlanType,
        dayNumber: Int,
        books: List<Book>,
        readChapterKeys: Set<String> = emptySet(),
    ): List<PlanChapterRef> {
        val all = getAllChaptersForPlan(plan, books)
        if (all.isEmpty()) return emptyList()
        val safeDay = dayNumber.coerceIn(1, plan.totalDays)
        val total = all.size
        val startIdx = ((safeDay - 1) * total) / plan.totalDays
        val endIdx = (safeDay * total) / plan.totalDays
        val sliceEnd = endIdx.coerceAtLeast(startIdx + 1).coerceAtMost(total)
        return all.subList(startIdx, sliceEnd).map { ref ->
            ref.copy(isRead = ref.chapterKey in readChapterKeys)
        }
    }

    /**
     * Computes consecutive daily streak ending today or yesterday (epoch-day integers).
     */
    fun calculateStreak(readEpochDaysDesc: List<Long>, todayEpochDay: Long): Int {
        if (readEpochDaysDesc.isEmpty()) return 0
        val distinctDays = readEpochDaysDesc.distinct().sortedDescending()
        val latest = distinctDays.first()
        if (latest < todayEpochDay - 1L) return 0
        var streak = 0
        var expected = latest
        for (d in distinctDays) {
            if (d == expected) {
                streak++
                expected--
            } else if (d < expected) {
                break
            }
        }
        return streak
    }
}
