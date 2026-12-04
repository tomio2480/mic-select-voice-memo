package io.github.tomio2480.voicememo

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Binder
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.widget.Toast
import java.io.IOException
import java.time.LocalDateTime

/**
 * 録音を担うフォアグラウンドサービス．
 * 画面を消したりほかのアプリに切り替えたりしても録音を続けるために使う．
 */
class RecordingService : Service() {

    inner class LocalBinder : Binder() {
        val service: RecordingService
            get() = this@RecordingService
    }

    private class Session(
        val recorder: MediaRecorder,
        val file: ParcelFileDescriptor,
        val uri: Uri,
        val startedAtMillis: Long,
        val usesCommunicationRoute: Boolean
    )

    private val binder = LocalBinder()
    private lateinit var audioManager: AudioManager
    private lateinit var store: MemoStore
    private var session: Session? = null

    /** 録音が終わったことを画面へ知らせる．画面が無いときは null． */
    var onFinished: (() -> Unit)? = null

    val isRecording: Boolean
        get() = session != null

    fun elapsedMillis(): Long {
        val current = session ?: return 0
        return SystemClock.elapsedRealtime() - current.startedAtMillis
    }

    /** 前回呼び出してからの最大振幅．録音していなければ 0． */
    fun currentAmplitude(): Int = session?.recorder?.maxAmplitude ?: 0

    /** 実際に音を拾っている入力デバイス． */
    fun routedDevice(): AudioDeviceInfo? = session?.recorder?.routedDevice

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AudioManager::class.java)
        store = MemoStore(contentResolver)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (session != null) {
            stopRecording()
        }
        super.onDestroy()
    }

    fun stopRecording() {
        finishSession(failureMessage = getString(R.string.error_no_audio))
    }

    private fun start(intent: Intent) {
        val isAuto = !intent.hasExtra(EXTRA_DEVICE_ID)
        val device = if (isAuto) null else findInputDevice(intent.getIntExtra(EXTRA_DEVICE_ID, 0))
        val micLabel =
            device?.toInputMic()?.let(MicLabels::labelFor) ?: getString(R.string.mic_auto)

        // startForegroundService() で起動された以上，失敗する場合でも先に startForeground() を呼ぶ必要がある．
        startForeground(
            NOTIFICATION_ID,
            buildNotification(micLabel),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        )
        if (session != null) {
            return
        }
        if (!isAuto && device == null) {
            abort(getString(R.string.error_mic_missing))
            return
        }
        try {
            session = openSession(device, Formatters.recordingFileName(LocalDateTime.now()))
        } catch (e: IOException) {
            abort(getString(R.string.error_start, e.message))
        } catch (e: RuntimeException) {
            // MediaRecorder は開始に失敗すると IllegalStateException などの RuntimeException を投げる．
            abort(getString(R.string.error_start, e.message))
        }
    }

    private fun findInputDevice(deviceId: Int): AudioDeviceInfo? =
        audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull { it.id == deviceId }

    private fun openSession(device: AudioDeviceInfo?, fileName: String): Session {
        val kind = device?.let { MicCatalog.kindOf(it.type) }
        val usesCommunicationRoute = device != null &&
            kind?.needsCommunicationRoute == true &&
            routeCommunicationTo(device)
        val uri = store.createPending(fileName)
        var file: ParcelFileDescriptor? = null
        val recorder = MediaRecorder(this)
        try {
            file = store.openForWrite(uri)
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioChannels(1)
            recorder.setAudioSamplingRate(SAMPLE_RATE_HZ)
            recorder.setAudioEncodingBitRate(BIT_RATE_BPS)
            recorder.setOutputFile(file.fileDescriptor)
            if (device != null) {
                recorder.setPreferredDevice(device)
            }
            recorder.setOnErrorListener { _, what, extra ->
                finishSession(failureMessage = getString(R.string.error_recorder, what, extra))
            }
            recorder.prepare()
            recorder.start()
            return Session(
                recorder,
                file,
                uri,
                SystemClock.elapsedRealtime(),
                usesCommunicationRoute
            )
        } catch (e: Exception) {
            recorder.release()
            file?.close()
            // 書き込み中のファイルは MediaStore が一定期間後に自動で消すため，削除の成否は問わない．
            store.delete(uri)
            if (usesCommunicationRoute) {
                audioManager.clearCommunicationDevice()
            }
            throw e
        }
    }

    /**
     * Bluetooth のマイクは通話用の経路を開かないと音が届かない．
     * 入力デバイスと同じ機器の出力側を通話用デバイスに指定する．
     *
     * @return 経路を切り替えた場合は true．
     */
    private fun routeCommunicationTo(input: AudioDeviceInfo): Boolean {
        val output = audioManager.availableCommunicationDevices.firstOrNull {
            it.type == input.type && it.address == input.address
        } ?: return false
        return audioManager.setCommunicationDevice(output)
    }

    private fun finishSession(failureMessage: String) {
        val current = session
        if (current == null) {
            stopService()
            return
        }
        session = null

        // stop() は有効な音声データが無いと RuntimeException を投げる（Android の仕様）．
        val hasAudio = try {
            current.recorder.stop()
            true
        } catch (e: RuntimeException) {
            false
        }
        current.recorder.release()
        current.file.close()
        if (current.usesCommunicationRoute) {
            audioManager.clearCommunicationDevice()
        }

        if (hasAudio) {
            publish(current.uri)
        } else {
            store.delete(current.uri)
            toast(failureMessage)
        }
        stopService()
        onFinished?.invoke()
    }

    private fun publish(uri: Uri) {
        try {
            store.publish(uri)
            toast(getString(R.string.saved, MemoStore.RELATIVE_PATH))
        } catch (e: IOException) {
            toast(getString(R.string.error_publish, e.message))
        }
    }

    private fun abort(message: String) {
        toast(message)
        stopService()
    }

    private fun stopService() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun buildNotification(micLabel: String): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this,
            0,
            Intent(this, RecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_stat_stop),
            getString(R.string.stop),
            stop
        ).build()
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mic)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(micLabel)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setContentIntent(openApp)
            .addAction(stopAction)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val ACTION_START = "io.github.tomio2480.voicememo.action.START"
        const val ACTION_STOP = "io.github.tomio2480.voicememo.action.STOP"

        /** 録音に使う入力デバイスの id．指定が無ければ Android の既定に任せる． */
        const val EXTRA_DEVICE_ID = "device_id"

        private const val CHANNEL_ID = "recording"
        private const val NOTIFICATION_ID = 1

        /** 音声メモ向けの設定．AAC モノラル 96 kbps でおよそ 43 MB/時． */
        private const val SAMPLE_RATE_HZ = 44_100
        private const val BIT_RATE_BPS = 96_000
    }
}
