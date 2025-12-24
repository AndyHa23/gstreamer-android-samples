package org.freedesktop.gstreamer.tutorials.tutorial_4

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.SeekBar.OnSeekBarChangeListener
import android.widget.TextView
import android.widget.Toast
import org.freedesktop.gstreamer.GStreamer
import com.andyha.gstream.tutorial.shared.GStreamerSurfaceView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

class Tutorial4 : Activity(), SurfaceHolder.Callback, OnSeekBarChangeListener {

    // Initialize native code, build pipeline, etc
    private external fun nativeInit()
    // Destroy pipeline and shutdown native code
    private external fun nativeFinalize()
    // Set the URI of the media to play
    private external fun nativeSetUri(uri: String)
    // Set pipeline to PLAYING
    private external fun nativePlay()
    // Seek to the indicated position, in milliseconds
    private external fun nativeSetPosition(milliseconds: Int)
    // Set pipeline to PAUSED
    private external fun nativePause()
    // A new surface is available
    private external fun nativeSurfaceInit(surface: Any)
    // Surface about to be destroyed
    private external fun nativeSurfaceFinalize()

    // Native code will use this to keep private data
    // Keep name as-is for JNI compatibility
    private val nativeCustomData: Long = 0 // Native code will use this to keep private data

    // Whether the user asked to go to PLAYING
    private var isPlayingDesired: Boolean = false
    // Current position, reported by native code
    private var position: Int = 0
    // Current clip duration, reported by native code
    private var duration: Int = 0
    // Whether this clip is stored locally or is being streamed
    private var isLocalMedia: Boolean = false
    // Position where the users wants to seek to
    private var desiredPosition: Int = 0
    // URI of the clip being played
    private var mediaUri: String? = null

    private val defaultMediaUri = "https://download.blender.org/peach/bigbuckbunny_movies/BigBuckBunny_320x180.mp4"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize GStreamer and warn if it fails
        try {
            GStreamer.init(this)
        } catch (e: Exception) {
            Toast.makeText(this, e.message, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setContentView(R.layout.main)

        val play = this.findViewById<ImageButton>(R.id.button_play)
        play.setOnClickListener {
            isPlayingDesired = true
            nativePlay()
        }

        val pause = this.findViewById<ImageButton>(R.id.button_stop)
        pause.setOnClickListener {
            isPlayingDesired = false
            nativePause()
        }

        val sv = this.findViewById<SurfaceView>(R.id.surface_video)
        val sh = sv.holder
        sh.addCallback(this)

        val sb = this.findViewById<SeekBar>(R.id.seek_bar)
        sb.setOnSeekBarChangeListener(this)

        // Retrieve our previous state, or initialize it to default values
        if (savedInstanceState != null) {
            isPlayingDesired = savedInstanceState.getBoolean("playing")
            position = savedInstanceState.getInt("position")
            duration = savedInstanceState.getInt("duration")
            mediaUri = savedInstanceState.getString("mediaUri")
            Log.i("GStreamer", "Activity created with saved state:")
        } else {
            isPlayingDesired = false
            duration = 0
            position = 0
            mediaUri = defaultMediaUri
            Log.i("GStreamer", "Activity created with no saved state:")
        }
        isLocalMedia = false
        Log.i(
            "GStreamer", "  playing:" + isPlayingDesired + " position:" + position +
                    " duration: " + duration + " uri: " + mediaUri
        )

        // Start with disabled buttons, until native code is initialized
        this.findViewById<View>(R.id.button_play).isEnabled = false
        this.findViewById<View>(R.id.button_stop).isEnabled = false

        nativeInit()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        Log.d(
            "GStreamer", "Saving state, playing:" + isPlayingDesired + " position:" + position +
                    " duration: " + duration + " uri: " + mediaUri
        )
        outState.putBoolean("playing", isPlayingDesired)
        outState.putInt("position", position)
        outState.putInt("duration", duration)
        outState.putString("mediaUri", mediaUri)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        nativeFinalize()
        super.onDestroy()
    }

    // Called from native code. This sets the content of the TextView from the UI thread.
    private fun setMessage(message: String) {
        val tv = this.findViewById<TextView>(R.id.textview_message)
        runOnUiThread { tv.text = message }
    }

    // Set the URI to play, and record whether it is a local or remote file
    private fun setMediaUri() {
        mediaUri?.let {
            nativeSetUri(it)
            isLocalMedia = it.startsWith("file://")
        }
    }

    // Called from native code. Native code calls this once it has created its pipeline and
    // the main loop is running, so it is ready to accept commands.
    private fun onGStreamerInitialized() {
        Log.i("GStreamer", "GStreamer initialized:")
        Log.i(
            "GStreamer",
            "  playing:" + isPlayingDesired + " position:" + position + " uri: " + mediaUri
        )

        // Restore previous playing state
        setMediaUri()
        nativeSetPosition(position)
        if (isPlayingDesired) {
            nativePlay()
        } else {
            nativePause()
        }

        // Re-enable buttons, now that GStreamer is initialized
        runOnUiThread {
            findViewById<View>(R.id.button_play).isEnabled = true
            findViewById<View>(R.id.button_stop).isEnabled = true
        }
    }

    // The text widget acts as an slave for the seek bar, so it reflects what the seek bar shows, whether
    // it is an actual pipeline position or the position the user is currently dragging to.
    private fun updateTimeWidget() {
        val tv = this.findViewById<TextView>(R.id.textview_time)
        val sb = this.findViewById<SeekBar>(R.id.seek_bar)
        val pos = sb.progress

        val df = SimpleDateFormat("HH:mm:ss")
        df.timeZone = TimeZone.getTimeZone("UTC")
        val message = df.format(Date(pos.toLong())) + " / " + df.format(Date(duration.toLong()))
        tv.text = message
    }

    // Called from native code
    private fun setCurrentPosition(position: Int, duration: Int) {
        val sb = this.findViewById<SeekBar>(R.id.seek_bar)

        // Ignore position messages from the pipeline if the seek bar is being dragged
        if (sb.isPressed) return

        runOnUiThread {
            sb.max = duration
            sb.progress = position
            updateTimeWidget()
        }
        this.position = position
        this.duration = duration
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        Log.d(
            "GStreamer", "Surface changed to format " + format + " width "
                    + width + " height " + height
        )
        nativeSurfaceInit(holder.surface)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        Log.d("GStreamer", "Surface created: " + holder.surface)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        Log.d("GStreamer", "Surface destroyed")
        nativeSurfaceFinalize()
    }

    // Called from native code when the size of the media changes or is first detected.
    // Inform the video surface about the new size and recalculate the layout.
    private fun onMediaSizeChanged(width: Int, height: Int) {
        Log.i("GStreamer", "Media size changed to " + width + "x" + height)
        val gsv = this.findViewById<GStreamerSurfaceView>(R.id.surface_video)
        gsv.mediaWidth = width
        gsv.mediaHeight = height
        runOnUiThread { gsv.requestLayout() }
    }

    // The Seek Bar thumb has moved, either because the user dragged it or we have called setProgress()
    override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
        if (!fromUser) return
        desiredPosition = progress
        // If this is a local file, allow scrub seeking, this is, seek as soon as the slider is moved.
        if (isLocalMedia) nativeSetPosition(desiredPosition)
        updateTimeWidget()
    }

    // The user started dragging the Seek Bar thumb
    override fun onStartTrackingTouch(sb: SeekBar) {
        nativePause()
    }

    // The user released the Seek Bar thumb
    override fun onStopTrackingTouch(sb: SeekBar) {
        // If this is a remote file, scrub seeking is probably not going to work smoothly enough.
        // Therefore, perform only the seek when the slider is released.
        if (!isLocalMedia) nativeSetPosition(desiredPosition)
        if (isPlayingDesired) nativePlay()
    }

    companion object {
        // Initialize native class: cache Method IDs for callbacks
        @JvmStatic
        private external fun nativeClassInit(): Boolean

        init {
            System.loadLibrary("gstreamer_android")
            System.loadLibrary("tutorial-4")
            nativeClassInit()
        }
    }
}
