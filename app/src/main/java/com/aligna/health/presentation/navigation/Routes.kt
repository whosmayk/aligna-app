package com.aligna.health.presentation.navigation

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val RECOVERY = "recovery"
    const val ONBOARDING = "onboarding"
    const val MODE_SELECTION = "mode_selection"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val EXERCISE_DETAIL = "exercise_detail/{exerciseId}"
    const val LIVE_SESSION = "live_session/{exerciseId}"
    const val CAMERA_SESSION = "camera_session/{exerciseId}"
    const val SUMMARY = "summary/{exerciseId}/{reps}"
    const val HISTORY = "history"
    const val PLANS = "plans"
    const val SETTINGS = "settings"
    const val CONTACT = "contact"
    const val RATE = "rate"
    const val PROFILE = "profile"
    const val TERMS = "terms"
    const val HELP = "help"

    fun exerciseDetail(id: String) = "exercise_detail/$id"
    fun liveSession(id: String) = "live_session/$id"
    fun cameraSession(id: String) = "camera_session/$id"
    fun summary(id: String, reps: Int) = "summary/$id/$reps"
}
