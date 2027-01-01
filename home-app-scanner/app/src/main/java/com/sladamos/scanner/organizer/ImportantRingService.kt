package com.sladamos.scanner.organizer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.sladamos.scanner.R

/** Plays the chosen sound, or the phone ringtone, on the alarm volume for an important reminder, for at most a minute. */
class ImportantRingService : Service() {

    companion object {
        const val TITLE_EXTRA = "title"
        const val STOP_ACTION = "com.sladamos.homeapp.scanner.STOP_RINGING"
    }

    private val channelId = "organizer-ringing"
    private val notificationId = 4
    private val longestRingMillis = 60_000L
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP_ACTION) {
            stopSelf()
            return START_NOT_STICKY
        }
        val title = intent?.getStringExtra(TITLE_EXTRA).orEmpty()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, notificationId, ringingNotification(title), type)
        playChosenSound()
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stopSelf() }, longestRingMillis)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun playChosenSound() {
        player?.release()
        player = null
        val chosen = PreferencesReminderChoiceStore(this).read().importantSound?.let { sound -> Uri.parse(sound.uri) }
        val ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = chosen?.let(::playerOf) ?: ringtone?.let(::playerOf)
    }

    private fun playerOf(sound: Uri): MediaPlayer? {
        val alarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val soundPlayer = MediaPlayer()
        return try {
            soundPlayer.setAudioAttributes(alarm)
            soundPlayer.setDataSource(this, sound)
            soundPlayer.isLooping = true
            soundPlayer.prepare()
            soundPlayer.start()
            soundPlayer
        } catch (unplayable: Exception) {
            // The chosen file was moved, deleted or cannot be read any more; the ringtone plays instead.
            soundPlayer.release()
            null
        }
    }

    private fun ringingNotification(title: String): Notification {
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(channelId, getString(R.string.organizer_ringing_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val stopping = PendingIntent.getService(
            this,
            0,
            Intent(this, ImportantRingService::class.java).setAction(STOP_ACTION),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentIntent(stopping)
            .setDeleteIntent(stopping)
            .addAction(0, getString(R.string.organizer_stop_ringing), stopping)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSilent(true)
            .build()
    }
}
