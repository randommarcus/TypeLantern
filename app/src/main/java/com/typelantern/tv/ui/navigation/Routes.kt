package com.typelantern.tv.ui.navigation

object Routes {
    const val HOME = "home"
    const val LEARN = "learn"
    const val REVIEW = "review"
    const val TESTS = "tests"
    const val GAMES = "games"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val PROFILES = "profiles"
    const val RENAME = "profiles/rename/{id}"
    fun rename(id: Long) = "profiles/rename/$id"

    const val COURSE = "course/{courseId}"
    const val LESSON = "lesson/{courseId}/{lessonId}"
    const val REVIEW_PICK = "review/custom"
    const val REVIEW_PLAY = "review/play/{mode}/{keys}"
    const val TEST_PLAY = "test/{minutes}"
    const val DIPLOMA = "diploma"

    fun test(minutes: Int) = "test/$minutes"

    const val GAME_PLAY = "game/{gameId}/{all}"
    fun game(id: String, allKeys: Boolean) = "game/$id/$allKeys"

    fun course(id: String) = "course/$id"
    fun lesson(courseId: String, lessonId: String) = "lesson/$courseId/$lessonId"

    /** Custom keys travel as comma-separated char codes, since symbols are awkward in URLs. */
    fun reviewPlay(mode: String, keys: List<Char> = emptyList()) =
        "review/play/$mode/" + keys.joinToString(",") { it.code.toString() }.ifEmpty { "-" }
}
