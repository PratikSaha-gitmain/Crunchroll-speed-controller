package com.example

import android.service.notification.NotificationListenerService

class SpeedNotificationListenerService : NotificationListenerService() {
    // This service just needs to exist and be enabled by the user 
    // so we can use MediaSessionManager.getActiveSessions()
}
