package com.kbyai.facerecognition

import android.graphics.Bitmap

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.util.Size
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.kbyai.facesdk.FaceDetectionParam
import com.kbyai.facesdk.FaceSDK
import io.fotoapparat.Fotoapparat
import io.fotoapparat.parameter.Resolution
import io.fotoapparat.preview.Frame
import io.fotoapparat.preview.FrameProcessor
import io.fotoapparat.selector.front
import io.fotoapparat.selector.back
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class CameraActivityKt : AppCompatActivity() {
    private lateinit var faceView: FaceView
    private lateinit var statusView: TextView
    private lateinit var fotoapparat: Fotoapparat
    private val processing = AtomicBoolean(false)
    private val recognized = AtomicBoolean(false)
    private val epoch = AtomicInteger(0)
    private val stabilizer = MatchStabilizer(3)
    @Volatile private var running = false
    private var cameraStarted = false
    private var lastUpdate = 0L
    private var lastMessage = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera_kt)
        faceView = findViewById(R.id.faceView)
        statusView = findViewById(R.id.textCameraStatus)
        if (!SdkState.ready || DBManager.snapshot().isEmpty()) {
            statusView.setText(if (!SdkState.ready) R.string.sdk_not_ready else R.string.no_profiles)
            return
        }
        fotoapparat = Fotoapparat.with(this)
            .into(findViewById(R.id.preview))
            .lensPosition(if (SettingsActivity.getCameraLens(this) == CameraSelector.LENS_FACING_BACK) back() else front())
            .frameProcessor(FaceFrameProcessor())
            .cameraErrorCallback { runOnUiThread { if (!isFinishing) statusView.setText(R.string.camera_error) } }
            .build()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 1)
    }

    override fun onResume() {
        super.onResume()
        epoch.incrementAndGet(); recognized.set(false); stabilizer.reset(); running = true
        startCameraIfAllowed()
    }
    private fun startCameraIfAllowed() {
        if (!running || cameraStarted || !::fotoapparat.isInitialized) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        try { fotoapparat.start(); cameraStarted = true; statusView.setText(R.string.camera_waiting) }
        catch (error: Exception) { statusView.setText(R.string.camera_error) }
    }
    override fun onPause() {
        running = false; epoch.incrementAndGet(); stabilizer.reset()
        if (cameraStarted) { fotoapparat.stop(); cameraStarted = false }
        faceView.setFaceBoxes(null)
        super.onPause()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 1) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startCameraIfAllowed()
        else {
            statusView.setText(R.string.camera_permission_message)
            AlertDialog.Builder(this).setTitle(R.string.camera_permission_title)
                .setMessage(R.string.camera_permission_message)
                .setNegativeButton(R.string.back_action) { _, _ -> finish() }
                .setPositiveButton(R.string.open_settings) { _, _ ->
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                }.show()
        }
    }
    private fun showStatus(text: String, session: Int) {
        runOnUiThread {
            if (!running || session != epoch.get() || isFinishing || isDestroyed) return@runOnUiThread
            val now = SystemClock.elapsedRealtime()
            if (text != lastMessage && now - lastUpdate >= 250) {
                statusView.text = text; lastMessage = text; lastUpdate = now
            }
        }
    }
    inner class FaceFrameProcessor : FrameProcessor {
        override fun process(frame: Frame) {
            if (!running || recognized.get() || !processing.compareAndSet(false, true)) return
            val session = epoch.get()
            val started = SystemClock.elapsedRealtimeNanos()
            try {
                val mode = if (SettingsActivity.getCameraLens(this@CameraActivityKt) == CameraSelector.LENS_FACING_BACK) 6 else 7
                val bitmap = FaceSDK.yuv2Bitmap(frame.image, frame.size.width, frame.size.height, mode)
                try {
                    val params = FaceDetectionParam().apply {
                        check_liveness = true
                        check_liveness_level = SettingsActivity.getLivenessLevel(this@CameraActivityKt)
                    }
                    val faces = FaceSDK.faceDetection(bitmap, params).orEmpty()
                    if (!running || session != epoch.get()) return
                    val frameSize = Size(bitmap.width, bitmap.height)
                    runOnUiThread {
                        if (running && session == epoch.get()) {
                            faceView.setFrameSize(frameSize); faceView.setFaceBoxes(faces)
                        }
                    }
                    val profiles = DBManager.snapshot()
                    var best: Person? = null
                    var bestScore = 0f
                    val face = faces.singleOrNull()
                    val liveThreshold = SettingsActivity.getLivenessThreshold(this@CameraActivityKt)
                    val identifyThreshold = SettingsActivity.getIdentifyThreshold(this@CameraActivityKt)
                    if (face != null && face.liveness.isFinite() && face.liveness > liveThreshold && profiles.isNotEmpty()) {
                        val template = FaceSDK.templateExtraction(bitmap, face)
                        for (person in profiles) {
                            val score = FaceSDK.similarityCalculation(template, person.templates)
                            if (score.isFinite() && score in 0f..1f && score > bestScore) { bestScore = score; best = person }
                        }
                    }
                    if (!running || session != epoch.get()) return
                    val decision = RecognitionPolicy.decide(profiles.size, faces.size, face?.liveness ?: 0f,
                        bestScore, liveThreshold, identifyThreshold)
                    val elapsed = (SystemClock.elapsedRealtimeNanos()-started)/1_000_000.0
                    val message = when (decision) {
                        RecognitionPolicy.State.NO_PROFILES -> R.string.no_profiles
                        RecognitionPolicy.State.NO_FACE -> R.string.no_face_detected
                        RecognitionPolicy.State.MULTIPLE_FACES -> R.string.multiple_face_detected
                        RecognitionPolicy.State.INVALID_SCORE -> R.string.invalid_sdk_score
                        RecognitionPolicy.State.NOT_LIVE -> R.string.liveness_check_failed
                        RecognitionPolicy.State.UNKNOWN -> R.string.unknown_face
                        RecognitionPolicy.State.MATCH -> R.string.hold_still
                    }
                    showStatus(getString(message)+" · "+getString(R.string.frame_latency, elapsed), session)
                    val matched = best
                    val stable = stabilizer.observe(if (decision == RecognitionPolicy.State.MATCH) matched?.name else null)
                    if (stable && matched != null && face != null && recognized.compareAndSet(false,true)) {
                        val crop = Utils.cropFace(bitmap, face)
                        val cropped = if (crop === bitmap) bitmap.copy(Bitmap.Config.ARGB_8888, false) else crop
                        runOnUiThread {
                            if (running && session == epoch.get() && !isFinishing && !isDestroyed) {
                                val result = Intent(this@CameraActivityKt, ResultActivity::class.java)
                                    .putExtra("identified_face",cropped).putExtra("enrolled_face",matched.face)
                                    .putExtra("identified_name",matched.name).putExtra("similarity",bestScore)
                                    .putExtra("liveness",face.liveness).putExtra("yaw",face.yaw)
                                    .putExtra("roll",face.roll).putExtra("pitch",face.pitch)
                                    .putExtra("latency_ms",elapsed)
                                startActivity(result)
                            }
                        }
                    }
                } finally { bitmap.recycle() }
            } catch (error: Exception) {
                stabilizer.reset(); recognized.set(false)
                showStatus(getString(R.string.camera_processing_error), session)
            } finally { processing.set(false) }
        }
    }
}
