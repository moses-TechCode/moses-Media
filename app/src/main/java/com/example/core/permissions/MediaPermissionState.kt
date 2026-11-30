package com.example.core.permissions

enum class MediaPermissionType {
  AUDIO,
  VIDEO,
}

sealed interface MediaPermissionStatus {
  data object NotRequested : MediaPermissionStatus

  data object Granted : MediaPermissionStatus

  data object Denied : MediaPermissionStatus

  data object PermanentlyDenied : MediaPermissionStatus
}
