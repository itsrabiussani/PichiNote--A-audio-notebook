package com.pichipie.pichinote.util

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionHelper {
    const val RECORD_AUDIO = android.Manifest.permission.RECORD_AUDIO
    const val POST_NOTIFICATIONS = android.Manifest.permission.POST_NOTIFICATIONS

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun shouldShowRationale(activity: Activity): Boolean =
        ActivityCompat.shouldShowRequestPermissionRationale(activity, RECORD_AUDIO)
}
