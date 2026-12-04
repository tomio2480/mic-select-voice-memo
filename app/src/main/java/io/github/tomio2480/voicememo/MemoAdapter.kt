package io.github.tomio2480.voicememo

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

/** 録音一覧の 1 行ずつを作る． */
class MemoAdapter(private val context: Context) : BaseAdapter() {

    private var memos: List<Memo> = emptyList()

    /** 再生パネルに出している録音．再生していなければ null． */
    var playingUri: Uri? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    /** playingUri の録音の再生状態．再生していなければ null． */
    var playbackState: PlaybackState? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    fun setMemos(newMemos: List<Memo>) {
        memos = newMemos
        notifyDataSetChanged()
    }

    /** 一覧に載っている録音の現在の名前．載っていなければ null． */
    fun nameOf(uri: Uri): String? = memos.firstOrNull { it.uri == uri }?.name

    override fun getCount(): Int = memos.size

    override fun getItem(position: Int): Memo = memos[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view =
            convertView ?: LayoutInflater.from(context).inflate(R.layout.item_memo, parent, false)
        val memo = memos[position]
        view.findViewById<TextView>(R.id.memo_name).text = memo.name
        view.findViewById<TextView>(R.id.memo_detail).text = detailText(memo)
        return view
    }

    private fun detailText(memo: Memo): String {
        val parts = mutableListOf<String>()
        memo.durationMillis?.let { parts += Formatters.elapsed(it) }
        val state = playbackState
        if (memo.uri == playingUri && state != null) {
            parts += context.getString(stateLabel(state))
        }
        return parts.joinToString("　")
    }

    private fun stateLabel(state: PlaybackState): Int = when (state) {
        PlaybackState.PLAYING -> R.string.playing
        PlaybackState.PAUSED -> R.string.paused
    }
}
