package com.example.core.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object MediaPermissionHelper {
  fun requiredPermission(type: MediaPermissionType): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      when (type) {
        MediaPermissionType.AUDIO -> Manifest.permission.READ_MEDIA_AUDIO
        MediaPermissionType.VIDEO -> Manifest.permission.READ_MEDIA_VIDEO
      }
    } else {
      Manifest.permission.READ_EXTERNAL_STORAGE
    }
  }

  fun hasPermission(context: Context, type: MediaPermissionType): Boolean {
    val permission = requiredPermission(type)
    return ContextCompat.checkSelfPermission(context, permission) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun resolveStatusAfterResult(
    context: Context,
    type: MediaPermissionType,
    granted: Boolean,
  ): MediaPermissionStatus {
    if (granted) return MediaPermissionStatus.Granted
    val activity = context.findActivity()
    val permission = requiredPermission(type)
    val shouldShowRationale =
      activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    return if (shouldShowRationale) {
      MediaPermissionStatus.Denied
    } else {
      MediaPermissionStatus.PermanentlyDenied
    }
  }

  fun openAppSettings(context: Context) {
    val intent =
      Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(intent)
  }

  private tailrec fun Context.findActivity(): Activity? =
    when (this) {
      is Activity -> this
      is ContextWrapper -> baseContext.findActivity()
      else -> null
    }
}
