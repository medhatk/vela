package org.medhatk.vela.extras

import android.service.notification.NotificationListenerService

/**
 * Strictly opt-in NotificationListenerService used solely as the authorization token
 * for [android.media.session.MediaSessionManager.getActiveSessions] so Vela can display
 * external Now Playing metadata and transport controls when enabled by the user.
 */
class VelaMediaListenerService : NotificationListenerService()
