package io.github.tomio2480.voicememo

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.IOException

class MainActivity : Activity() {

    private lateinit var audioManager: AudioManager
    private lateinit var prefs: SharedPreferences
    private lateinit var store: MemoStore
    private lateinit var micGroup: RadioGroup
    private lateinit var micNotice: TextView
    private lateinit var recordButton: Button
    private lateinit var statusText: TextView
    private lateinit var levelBar: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var memoAdapter: MemoAdapter
    private lateinit var playerPanel: View
    private lateinit var playerTitle: TextView
    private lateinit var playerSeek: SeekBar
    private lateinit var playerTime: TextView
    private lateinit var pauseButton: Button

    private val handler = Handler(Looper.getMainLooper())
    private var recordingService: RecordingService? = null
    private var player: MediaPlayer? = null

    /** 再生パネルの録音の状態．再生していなければ null． */
    private var playbackState: PlaybackState? = null

    /** シークバーを指で動かしている間は，再生位置で上書きしない． */
    private var isSeeking = false

    /** ラジオボタンの id と，それが表すマイク（自動は null）の対応． */
    private val micByButtonId = mutableMapOf<Int, InputMic?>()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            val service = (binder as RecordingService.LocalBinder).service
            service.onFinished = { reloadMemos() }
            recordingService = service
            updateRecordingViews()
        }

        override fun onServiceDisconnected(name: ComponentName) {
            recordingService = null
            updateRecordingViews()
        }
    }

    /** 登録した直後にも接続済みの機器について呼ばれるため，初回の一覧作成もここで行う． */
    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = reloadMics()

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) =
            reloadMics()
    }

    private val ticker = object : Runnable {
        override fun run() {
            updateRecordingViews()
            updatePlaybackViews()
            handler.postDelayed(this, TICK_MILLIS)
        }
    }

    private val seekListener = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
            if (fromUser) {
                playerTime.text =
                    Formatters.playbackPosition(progress.toLong(), seekBar.max.toLong())
            }
        }

        override fun onStartTrackingTouch(seekBar: SeekBar) {
            isSeeking = true
        }

        override fun onStopTrackingTouch(seekBar: SeekBar) {
            isSeeking = false
            player?.seekTo(seekBar.progress.toLong(), MediaPlayer.SEEK_CLOSEST)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        audioManager = getSystemService(AudioManager::class.java)
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        store = MemoStore(contentResolver)

        micGroup = findViewById(R.id.mic_group)
        micNotice = findViewById(R.id.mic_notice)
        recordButton = findViewById(R.id.record_button)
        statusText = findViewById(R.id.status_text)
        levelBar = findViewById(R.id.level_bar)
        emptyText = findViewById(R.id.memo_empty)
        playerPanel = findViewById(R.id.player_panel)
        playerTitle = findViewById(R.id.player_title)
        playerSeek = findViewById(R.id.player_seek)
        playerTime = findViewById(R.id.player_time)
        pauseButton = findViewById(R.id.pause_button)
        pauseButton.setOnClickListener { togglePause() }
        playerSeek.setOnSeekBarChangeListener(seekListener)
        applySystemBarInsets(findViewById(R.id.root))

        memoAdapter = MemoAdapter(this)
        val memoList = findViewById<ListView>(R.id.memo_list)
        memoList.adapter = memoAdapter
        memoList.setOnItemClickListener { _, _, position, _ ->
            togglePlayback(memoAdapter.getItem(position))
        }
        memoList.setOnItemLongClickListener { _, _, position, _ ->
            showMemoActions(memoAdapter.getItem(position))
            true
        }
        recordButton.setOnClickListener { onRecordButtonClicked() }
    }

    override fun onStart() {
        super.onStart()
        bindService(Intent(this, RecordingService::class.java), serviceConnection, BIND_AUTO_CREATE)
        audioManager.registerAudioDeviceCallback(deviceCallback, handler)
        reloadMemos()
        handler.post(ticker)
    }

    override fun onStop() {
        handler.removeCallbacks(ticker)
        audioManager.unregisterAudioDeviceCallback(deviceCallback)
        recordingService?.onFinished = null
        recordingService = null
        unbindService(serviceConnection)
        stopPlayback()
        super.onStop()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_PERMISSIONS) {
            return
        }
        // 通知の権限は任意．マイクの権限だけで録音を始める．
        val micPermission = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
        if (micPermission == PackageManager.PERMISSION_GRANTED) {
            startRecording()
        } else {
            toast(getString(R.string.error_permission))
        }
    }

    private fun applySystemBarInsets(root: View) {
        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            view.setPadding(
                left + bars.left,
                top + bars.top,
                right + bars.right,
                bottom + bars.bottom
            )
            WindowInsets.CONSUMED
        }
    }

    private fun reloadMics() {
        val mics = audioManager.inputMics()
        val savedKey = prefs.getString(KEY_MIC, null)
        val selected = MicSelection.restore(savedKey, mics)

        micGroup.setOnCheckedChangeListener(null)
        micGroup.removeAllViews()
        micByButtonId.clear()
        addMicButton(getString(R.string.mic_auto), mic = null, isChecked = selected == null)
        MicLabels.labelsFor(mics).zip(mics).forEach { (label, mic) ->
            addMicButton(label, mic, isChecked = mic == selected)
        }
        micGroup.setOnCheckedChangeListener { _, buttonId -> onMicChosen(buttonId) }

        // 保存したマイクが外れているときは知らせるだけで，保存内容は残す．再接続すれば元に戻る．
        val isSavedMicMissing = savedKey != null && selected == null
        micNotice.visibility = if (isSavedMicMissing) View.VISIBLE else View.GONE
        updateRecordingViews()
    }

    private fun addMicButton(label: String, mic: InputMic?, isChecked: Boolean) {
        val button = RadioButton(this).apply {
            id = View.generateViewId()
            text = label
        }
        micGroup.addView(button)
        micByButtonId[button.id] = mic
        if (isChecked) {
            micGroup.check(button.id)
        }
    }

    private fun onMicChosen(buttonId: Int) {
        if (!micByButtonId.containsKey(buttonId)) {
            return
        }
        // 自動（null）を選んだ場合は保存内容を消す．
        prefs.edit().putString(KEY_MIC, micByButtonId[buttonId]?.key).apply()
        micNotice.visibility = View.GONE
    }

    private fun selectedMic(): InputMic? = micByButtonId[micGroup.checkedRadioButtonId]

    private fun onRecordButtonClicked() {
        val service = recordingService ?: return
        if (service.isRecording) {
            service.stopRecording()
            updateRecordingViews()
            return
        }
        val missing = requiredPermissions().filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), REQUEST_PERMISSIONS)
            return
        }
        startRecording()
    }

    private fun requiredPermissions(): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return listOf(Manifest.permission.RECORD_AUDIO)
        }
        return listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun startRecording() {
        stopPlayback()
        val intent = Intent(this, RecordingService::class.java)
        intent.action = RecordingService.ACTION_START
        selectedMic()?.let { intent.putExtra(RecordingService.EXTRA_DEVICE_ID, it.id) }
        startForegroundService(intent)
    }

    private fun updateRecordingViews() {
        val service = recordingService
        val isRecording = service?.isRecording == true
        recordButton.isEnabled = service != null
        recordButton.setText(if (isRecording) R.string.stop_recording else R.string.start_recording)
        for (index in 0 until micGroup.childCount) {
            micGroup.getChildAt(index).isEnabled = !isRecording
        }
        if (service == null || !isRecording) {
            statusText.setText(R.string.status_idle)
            levelBar.progress = 0
            return
        }
        val routedLabel = service.routedDevice()?.toInputMic()?.let(MicLabels::labelFor)
            ?: getString(R.string.mic_unknown)
        statusText.text = getString(
            R.string.status_recording,
            Formatters.elapsed(service.elapsedMillis()),
            routedLabel
        )
        levelBar.progress = LevelMeter.percent(service.currentAmplitude())
    }

    private fun reloadMemos() {
        val memos = try {
            store.list()
        } catch (e: IOException) {
            toast(getString(R.string.error_list, e.message))
            emptyList()
        }
        memoAdapter.setMemos(memos)
        emptyText.visibility = if (memos.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun togglePlayback(memo: Memo) {
        val wasPlaying = memoAdapter.playingUri == memo.uri
        stopPlayback()
        if (wasPlaying) {
            return
        }
        val newPlayer = MediaPlayer()
        try {
            newPlayer.setDataSource(this, memo.uri)
            newPlayer.setOnCompletionListener { stopPlayback() }
            newPlayer.prepare()
            newPlayer.start()
        } catch (e: IOException) {
            newPlayer.release()
            toast(getString(R.string.error_play, e.message))
            return
        }
        player = newPlayer
        memoAdapter.playingUri = memo.uri
        setPlaybackState(PlaybackState.PLAYING)
        playerTitle.text = memo.name
        playerSeek.max = newPlayer.duration.coerceAtLeast(0)
        playerPanel.visibility = View.VISIBLE
        updatePlaybackViews()
    }

    private fun stopPlayback() {
        player?.release()
        player = null
        isSeeking = false
        memoAdapter.playingUri = null
        setPlaybackState(null)
        playerPanel.visibility = View.GONE
    }

    private fun togglePause() {
        val current = player ?: return
        val state = playbackState ?: return
        when (state) {
            PlaybackState.PLAYING -> current.pause()
            PlaybackState.PAUSED -> current.start()
        }
        setPlaybackState(state.toggled())
    }

    private fun setPlaybackState(state: PlaybackState?) {
        playbackState = state
        memoAdapter.playbackState = state
        pauseButton.setText(if (state == PlaybackState.PAUSED) R.string.resume else R.string.pause)
    }

    private fun updatePlaybackViews() {
        val current = player ?: return
        if (isSeeking) {
            return
        }
        val position = current.currentPosition
        playerSeek.progress = position
        playerTime.text = Formatters.playbackPosition(position.toLong(), playerSeek.max.toLong())
    }

    private fun showMemoActions(memo: Memo) {
        val actions = listOf(
            getString(R.string.rename) to { showRenameDialog(memo) },
            getString(R.string.share) to { share(memo) },
            getString(R.string.delete) to { confirmDelete(memo) }
        )
        val labels = actions.map { it.first }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(memo.name)
            .setItems(labels) { _, which -> actions[which].second() }
            .show()
    }

    private fun showRenameDialog(memo: Memo) {
        val input = EditText(this).apply {
            setText(MemoNames.editableName(memo.name))
            isSingleLine = true
            selectAll()
        }
        val margin = (DIALOG_MARGIN_DP * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(margin, margin / 2, margin, 0)
            addView(input)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.rename)
            .setView(container)
            .setPositiveButton(R.string.rename_confirm, null)
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        dialog.show()
        input.requestFocus()
        // 入力に誤りがあるときはダイアログを閉じずに理由を示すため，ボタンの動作を差し替える．
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            when (val result = MemoNames.validate(input.text.toString())) {
                is RenameResult.Invalid -> input.error = invalidNameMessage(result.reason)

                is RenameResult.Valid -> {
                    rename(memo, result.fileName)
                    dialog.dismiss()
                }
            }
        }
    }

    private fun invalidNameMessage(reason: InvalidName): String = when (reason) {
        InvalidName.EMPTY -> getString(R.string.error_name_empty)

        InvalidName.FORBIDDEN_CHARACTER ->
            getString(
                R.string.error_name_forbidden,
                MemoNames.FORBIDDEN_CHARACTERS.toList().joinToString(" ")
            )

        InvalidName.TOO_LONG -> getString(R.string.error_name_too_long)
    }

    private fun rename(memo: Memo, fileName: String) {
        try {
            store.rename(memo.uri, fileName)
        } catch (e: IOException) {
            toast(getString(R.string.error_rename, e.message))
        } catch (e: RuntimeException) {
            // MediaStore は改名に失敗すると IllegalStateException などを投げる．
            toast(getString(R.string.error_rename, e.message))
        }
        reloadMemos()
        if (memoAdapter.playingUri == memo.uri) {
            playerTitle.text = memoAdapter.nameOf(memo.uri) ?: fileName
        }
    }

    private fun share(memo: Memo) {
        val send = Intent(Intent.ACTION_SEND)
            .setType(contentResolver.getType(memo.uri) ?: "audio/*")
            .putExtra(Intent.EXTRA_STREAM, memo.uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, memo.name))
    }

    private fun confirmDelete(memo: Memo) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.confirm_delete, memo.name))
            .setPositiveButton(R.string.delete) { _, _ -> delete(memo) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun delete(memo: Memo) {
        if (memoAdapter.playingUri == memo.uri) {
            stopPlayback()
        }
        if (!store.delete(memo.uri)) {
            toast(getString(R.string.error_delete))
        }
        reloadMemos()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val PREFS_NAME = "settings"
        private const val KEY_MIC = "selected_mic"
        private const val REQUEST_PERMISSIONS = 1
        private const val TICK_MILLIS = 200L
        private const val DIALOG_MARGIN_DP = 24
    }
}
