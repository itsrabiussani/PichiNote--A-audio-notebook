package com.pichipie.pichinote.ui.navigation

/** All screens in the app with their route strings. */
sealed class Screen(val route: String) {
    object Splash          : Screen("splash")
    object Onboarding      : Screen("onboarding")
    object AppLock         : Screen("app_lock")
    object Home            : Screen("home")
    object Profile         : Screen("profile")
    object Recording       : Screen("recording")
    object SaveRecording   : Screen("save_recording/{tempFilePath}/{durationMs}/{quality}") {
        fun createRoute(tempFilePath: String, durationMs: Long, quality: String) =
            "save_recording/${encode(tempFilePath)}/$durationMs/$quality"
        private fun encode(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
    }
    object RecordingDetail : Screen("recording_detail/{recordingId}") {
        fun createRoute(id: String) = "recording_detail/$id"
    }
    object Search          : Screen("search")
    object Library         : Screen("library")
    object Settings        : Screen("settings")
    object Storage         : Screen("storage")
    object BackupRestore   : Screen("backup_restore")
    object Security        : Screen("security")
}
