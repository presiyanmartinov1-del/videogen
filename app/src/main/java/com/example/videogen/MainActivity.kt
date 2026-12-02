package com.example.videogen

import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var player: VideoView
    private var picked: List<Uri> = emptyList()

    private val pickImages =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            picked = uris
            status.text = "${uris.size} photos selected"
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
        }
        val pickBtn = Button(this).apply { text = "1. Pick photos" }
        val makeBtn = Button(this).apply { text = "2. Generate video" }
        status = TextView(this).apply { text = "Pick some photos to start" }
        player = VideoView(this)
        root.addView(pickBtn)
        root.addView(makeBtn)
        root.addView(status)
        root.addView(player, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 900))
        setContentView(root)
        pickBtn.setOnClickListener { pickImages.launch("image/*") }
        makeBtn.setOnClickListener { generateVideo() }
    }

    private fun generateVideo() {
        if (picked.isEmpty()) { status.text = "Pick photos first"; return }
        val items = picked.map { uri ->
            EditedMediaItem.Builder(MediaItem.fromUri(uri))
                .setDurationUs(3_000_000L)
                .setFrameRate(30)
                .build()
        }
        val composition = Composition.Builder(EditedMediaItemSequence(items)).build()
        val outFile = File(getExternalFilesDir(null), "video_${System.currentTimeMillis()}.mp4")
        val transformer = Transformer.Builder(this)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    status.text = "Done! Saved: ${outFile.absolutePath}"
                    player.setVideoURI(Uri.fromFile(outFile))
                    player.start()
                }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    status.text = "Error: ${exportException.message}"
                }
            }).build()
        status.text = "Generating..."
        transformer.start(composition, outFile.absolutePath)
    }
}
