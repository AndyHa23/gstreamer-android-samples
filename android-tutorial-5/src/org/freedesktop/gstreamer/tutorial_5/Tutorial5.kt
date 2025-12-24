package org.freedesktop.gstreamer.tutorials.tutorial_5

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.SeekBar.OnSeekBarChangeListener
import android.widget.TextView
import android.widget.Toast
import com.lamerman.FileDialog
import com.andyha.gstream.tutorial.shared.GStreamerSurfaceView
import org.freedesktop.gstreamer.GStreamer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

class Tutorial5 : Activity(), SurfaceHolder.Callback, OnSeekBarChangeListener {

    // Native method definitions
    private external fun nativeInit() // Initialize native code, build pipeline, etc
    private external fun nativeFinalize() // Destroy pipeline and shutdown native code
    private external fun nativeSetUri(uri: String) // Set the URI of the media to play
    private external fun nativePlay() // Set pipeline to PLAYING
    private external fun nativeSetPosition(milliseconds: Int) // Seek to the indicated position, in milliseconds
    private external fun nativePause() // Set pipeline to PAUSED
    private external fun nativeSurfaceInit(surface: Any) // A new surface is available
    private external fun nativeSurfaceFinalize() // Surface about to be destroyed

    // Field names must match JNI C code expectations exactly
    private var nativeCustomData: Long = 0 // Native code will use this to keep private data
    private var isPlayingDesired: Boolean = false // Whether the user asked to go to PLAYING
    private var position: Int = 0 // Current position, reported by native code
    private var duration: Int = 0 // Current clip duration, reported by native code
    private var isLocalMedia: Boolean = false // Whether this clip is stored locally or is being streamed
    private var desiredPosition: Int = 0 // Position where the users wants to seek to
    private var mediaUri: String? = null // URI of the clip being played

    private val defaultMediaUri = "https://download.blender.org/peach/bigbuckbunny_movies/BigBuckBunny_320x180.mp4"
    private var lastFolder: String? = null

    private lateinit var wakeLock: PowerManager.WakeLock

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

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.FULL_WAKE_LOCK, "GStreamer tutorial 5")
        wakeLock.setReferenceCounted(false)

        val play = this.findViewById<ImageButton>(R.id.button_play)
        play.setOnClickListener {
            isPlayingDesired = true
            wakeLock.acquire()
            nativePlay()
        }

        val pause = this.findViewById<ImageButton>(R.id.button_stop)
        pause.setOnClickListener {
            isPlayingDesired = false
            if (wakeLock.isHeld) wakeLock.release()
            nativePause()
        }

        val select = this.findViewById<ImageButton>(R.id.button_select)
        select.setOnClickListener {
            val i = Intent(baseContext, FileDialog::class.java)
            i.putExtra(FileDialog.START_PATH, lastFolder)
            startActivityForResult(i, PICK_FILE_CODE)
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
            lastFolder = savedInstanceState.getString("lastFolder")
            Log.i("GStreamer", "Activity created with saved state:")
        } else {
            isPlayingDesired = false
            duration = 0
            position = 0
            lastFolder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).absolutePath

            val intent = intent
            val uri = intent.data
            if (uri == null) {
                mediaUri = defaultMediaUri
            } else {
                Log.i("GStreamer", "Received URI: $uri")
                if (uri.scheme == "content") {
                    val cursor = contentResolver.query(uri, null, null, null, null)
                    cursor?.use {
                        it.moveToFirst()
                        // Note: DATA column is deprecated in newer Android versions but kept here for direct translation
                        val index = it.getColumnIndex(MediaStore.Video.Media.DATA)
                        if (index != -1) {
                            mediaUri = "file://" + it.getString(index)
                        }
                    }
                } else {
                    mediaUri = uri.toString()
                }
            }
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
        outState.putString("lastFolder", lastFolder)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        nativeFinalize()
        if (::wakeLock.isInitialized && wakeLock.isHeld) {
            wakeLock.release()
        }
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
            wakeLock.acquire()
        } else {
            nativePause()
            if (wakeLock.isHeld) wakeLock.release()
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
            sb.isEnabled = duration != 0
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
        // Note: Assuming GStreamerSurfaceView is defined in your project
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

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && requestCode == PICK_FILE_CODE && data != null) {
            val path = data.getStringExtra(FileDialog.RESULT_PATH)
            if (path != null) {
                mediaUri = "file://$path"
                position = 0
                lastFolder = File(path).parent
                Log.i("GStreamer", "Setting lastFolder to $lastFolder")
                setMediaUri()
            }
        }
    }

    companion object {
        private const val PICK_FILE_CODE = 1

        @JvmStatic
        private external fun nativeClassInit(): Boolean

        init {
            System.loadLibrary("gstreamer_android")
            System.loadLibrary("tutorial-5")
            nativeClassInit()
        }
    }
}