//////////////////////package com.dsai352.cv_bonus
//////////////////////
//////////////////////import android.Manifest
//////////////////////import android.content.Intent
//////////////////////import android.content.pm.PackageManager
//////////////////////import android.graphics.Bitmap
//////////////////////import android.graphics.Matrix
//////////////////////import android.media.MediaMetadataRetriever
//////////////////////import android.net.Uri
//////////////////////import android.os.Bundle
//////////////////////import android.os.SystemClock
//////////////////////import android.provider.MediaStore
//////////////////////import android.util.Log
//////////////////////import android.view.View
//////////////////////import android.widget.Toast
//////////////////////import androidx.activity.result.contract.ActivityResultContracts
//////////////////////import androidx.appcompat.app.AppCompatActivity
//////////////////////import androidx.camera.core.*
//////////////////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////////////////import androidx.camera.video.*
//////////////////////import androidx.core.app.ActivityCompat
//////////////////////import androidx.core.content.ContextCompat
//////////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////////////////import java.io.File
//////////////////////import java.text.SimpleDateFormat
//////////////////////import java.util.*
//////////////////////import java.util.concurrent.ExecutorService
//////////////////////import java.util.concurrent.Executors
//////////////////////
//////////////////////class MainActivity : AppCompatActivity() {
//////////////////////
//////////////////////    private lateinit var binding: ActivityMainBinding
//////////////////////    private lateinit var detector: Detector
//////////////////////    private lateinit var tracker: BowlingTracker
//////////////////////    private lateinit var cameraExecutor: ExecutorService
//////////////////////
//////////////////////    private var isRecording = false
//////////////////////    private var recording: Recording? = null
//////////////////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////////////////    private var recordingStartMs = 0L
//////////////////////    private var isLiveMode = true
//////////////////////
//////////////////////    private val videoPickerLauncher =
//////////////////////        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//////////////////////            if (result.resultCode == RESULT_OK) {
//////////////////////                val uri: Uri? = result.data?.data
//////////////////////                uri?.let { processSelectedVideo(it) }
//////////////////////            }
//////////////////////        }
//////////////////////
//////////////////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////////////////        super.onCreate(savedInstanceState)
//////////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////////////////        setContentView(binding.root)
//////////////////////
//////////////////////        detector = Detector(this)
//////////////////////        tracker  = BowlingTracker()
//////////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////////////////
//////////////////////        if (allPermissionsGranted()) {
//////////////////////            startCamera()
//////////////////////        } else {
//////////////////////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////////////////        }
//////////////////////
//////////////////////        setupButtons()
//////////////////////    }
//////////////////////
//////////////////////    override fun onDestroy() {
//////////////////////        super.onDestroy()
//////////////////////        detector.close()
//////////////////////        cameraExecutor.shutdown()
//////////////////////    }
//////////////////////
//////////////////////    private fun setupButtons() {
//////////////////////        binding.btnModeLive.setOnClickListener   { switchToLiveMode() }
//////////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////////////////
//////////////////////        binding.btnRecord.setOnClickListener {
//////////////////////            if (isLiveMode) toggleRecording()
//////////////////////            else pickVideo()
//////////////////////        }
//////////////////////
//////////////////////        binding.btnReset.setOnClickListener { resetSession() }
//////////////////////        switchToLiveMode()
//////////////////////    }
//////////////////////
//////////////////////    private fun switchToLiveMode() {
//////////////////////        isLiveMode = true
//////////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////////        binding.btnRecord.text = "Start Recording"
//////////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////////        binding.previewView.visibility = View.VISIBLE
//////////////////////    }
//////////////////////
//////////////////////    private fun switchToUploadMode() {
//////////////////////        isLiveMode = false
//////////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////////        if (isRecording) stopRecording()
//////////////////////        binding.btnRecord.text = "Upload Video"
//////////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////////        // Ben-khaby el-camera preview f-el-upload 3shan n-show results el-video
//////////////////////        binding.previewView.visibility = View.INVISIBLE
//////////////////////    }
//////////////////////
//////////////////////    private fun startCamera() {
//////////////////////        detector.setup()
//////////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////////////////        cameraProviderFuture.addListener({
//////////////////////            val cameraProvider = cameraProviderFuture.get()
//////////////////////
//////////////////////            val preview = Preview.Builder().build().also {
//////////////////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
//////////////////////            }
//////////////////////
//////////////////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////////////////                .build()
//////////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////////////////
//////////////////////            val recorder = Recorder.Builder()
//////////////////////                .setQualitySelector(QualitySelector.from(Quality.HD))
//////////////////////                .build()
//////////////////////            videoCapture = VideoCapture.withOutput(recorder)
//////////////////////
//////////////////////            try {
//////////////////////                cameraProvider.unbindAll()
//////////////////////                cameraProvider.bindToLifecycle(
//////////////////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
//////////////////////                    preview, imageAnalyzer, videoCapture
//////////////////////                )
//////////////////////            } catch (e: Exception) {
//////////////////////                Log.e(TAG, "Camera bind failed", e)
//////////////////////            }
//////////////////////        }, ContextCompat.getMainExecutor(this))
//////////////////////    }
//////////////////////
//////////////////////    private fun processFrame(imageProxy: ImageProxy) {
//////////////////////        if (!isLiveMode) {
//////////////////////            imageProxy.close()
//////////////////////            return
//////////////////////        }
//////////////////////
//////////////////////        val bitmap  = imageProxy.toBitmap()
//////////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////////////////        imageProxy.close()
//////////////////////
//////////////////////        val detections = detector.detect(rotated)
//////////////////////        val output     = tracker.update(detections, SystemClock.elapsedRealtime())
//////////////////////
//////////////////////        runOnUiThread {
//////////////////////            // SYNC FIX: OverlayView now handles the scaling from normalized results
//////////////////////            binding.overlayView.setResults(output)
//////////////////////        }
//////////////////////    }
//////////////////////
//////////////////////    private fun toggleRecording() {
//////////////////////        if (!isRecording) startRecording() else stopRecording()
//////////////////////    }
//////////////////////
//////////////////////    private fun startRecording() {
//////////////////////        val vc = videoCapture ?: return
//////////////////////        tracker.reset()
//////////////////////        recordingStartMs = SystemClock.elapsedRealtime()
//////////////////////
//////////////////////        val outputFile = File(
//////////////////////            getExternalFilesDir(null),
//////////////////////            "bowling_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
//////////////////////        )
//////////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////////////////
//////////////////////        recording = vc.output
//////////////////////            .prepareRecording(this, outputOptions)
//////////////////////            .start(ContextCompat.getMainExecutor(this)) { event ->
//////////////////////                when (event) {
//////////////////////                    is VideoRecordEvent.Start -> {
//////////////////////                        isRecording = true
//////////////////////                        binding.btnRecord.text = "Stop Recording"
//////////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////////////////                    }
//////////////////////                    is VideoRecordEvent.Finalize -> {
//////////////////////                        isRecording = false
//////////////////////                        binding.btnRecord.text = "Start Recording"
//////////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////////                        showFinalScore()
//////////////////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
//////////////////////                    }
//////////////////////                }
//////////////////////            }
//////////////////////    }
//////////////////////
//////////////////////    private fun stopRecording() {
//////////////////////        recording?.stop()
//////////////////////        recording = null
//////////////////////    }
//////////////////////
//////////////////////    private fun pickVideo() {
//////////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////////////////        videoPickerLauncher.launch(intent)
//////////////////////    }
//////////////////////
//////////////////////    private fun processSelectedVideo(uri: Uri) {
//////////////////////        tracker.reset()
//////////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////////        binding.processingOverlay.visibility = View.VISIBLE
//////////////////////        binding.btnRecord.isEnabled = false
//////////////////////
//////////////////////        Thread {
//////////////////////            val retriever = MediaMetadataRetriever()
//////////////////////            try {
//////////////////////                retriever.setDataSource(this, uri)
//////////////////////                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
//////////////////////                val durationMs  = durationStr?.toLong() ?: 0L
//////////////////////
//////////////////////                if (durationMs == 0L) {
//////////////////////                    runOnUiThread {
//////////////////////                        binding.processingOverlay.visibility = View.GONE
//////////////////////                        binding.btnRecord.isEnabled = true
//////////////////////                    }
//////////////////////                    return@Thread
//////////////////////                }
//////////////////////
//////////////////////                val stepMs = 150L
//////////////////////                var t = 0L
//////////////////////                while (t < durationMs) {
//////////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
//////////////////////                    frame?.let {
//////////////////////                        val detections = detector.detect(it)
//////////////////////                        val output     = tracker.update(detections, t)
//////////////////////
//////////////////////                        runOnUiThread {
//////////////////////                            binding.overlayView.setResults(output)
//////////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
//////////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////////////////                        }
//////////////////////                    }
//////////////////////                    t += stepMs
//////////////////////                }
//////////////////////
//////////////////////                runOnUiThread {
//////////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////////                    binding.btnRecord.isEnabled = true
//////////////////////                    showFinalScore()
//////////////////////                }
//////////////////////            } catch (e: Exception) {
//////////////////////                Log.e(TAG, "Video error", e)
//////////////////////                runOnUiThread {
//////////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////////                    binding.btnRecord.isEnabled = true
//////////////////////                }
//////////////////////            } finally {
//////////////////////                retriever.release()
//////////////////////            }
//////////////////////        }.start()
//////////////////////    }
//////////////////////
//////////////////////    private fun showFinalScore() {
//////////////////////        val lastOutput = tracker.getLastOutput() ?: return
//////////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////////////////    }
//////////////////////
//////////////////////    private fun resetSession() {
//////////////////////        if (isRecording) stopRecording()
//////////////////////        tracker.reset()
//////////////////////        binding.overlayView.clear()
//////////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////////        binding.processingOverlay.visibility = View.GONE
//////////////////////        binding.btnRecord.isEnabled = true
//////////////////////    }
//////////////////////
//////////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////////////////        if (degrees == 0f) return bitmap
//////////////////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////////////////    }
//////////////////////
//////////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////////////////    }
//////////////////////
//////////////////////    companion object {
//////////////////////        private const val TAG = "BowlingCV"
//////////////////////        private const val REQUEST_CODE = 10
//////////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////////////////    }
//////////////////////}
////////////////////
////////////////////package com.dsai352.cv_bonus
////////////////////
////////////////////import android.Manifest
////////////////////import android.content.Intent
////////////////////import android.content.pm.PackageManager
////////////////////import android.graphics.Bitmap
////////////////////import android.graphics.Matrix
////////////////////import android.media.MediaMetadataRetriever
////////////////////import android.net.Uri
////////////////////import android.os.Bundle
////////////////////import android.os.SystemClock
////////////////////import android.provider.MediaStore
////////////////////import android.util.Log
////////////////////import android.view.View
////////////////////import android.widget.Toast
////////////////////import androidx.activity.result.contract.ActivityResultContracts
////////////////////import androidx.appcompat.app.AppCompatActivity
////////////////////import androidx.camera.core.*
////////////////////import androidx.camera.lifecycle.ProcessCameraProvider
////////////////////import androidx.camera.video.*
////////////////////import androidx.core.app.ActivityCompat
////////////////////import androidx.core.content.ContextCompat
////////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////////////////import java.io.File
////////////////////import java.text.SimpleDateFormat
////////////////////import java.util.*
////////////////////import java.util.concurrent.ExecutorService
////////////////////import java.util.concurrent.Executors
////////////////////
////////////////////class MainActivity : AppCompatActivity() {
////////////////////
////////////////////    private lateinit var binding: ActivityMainBinding
////////////////////    private lateinit var detector: Detector
////////////////////    private lateinit var tracker: BowlingTracker
////////////////////    private lateinit var cameraExecutor: ExecutorService
////////////////////
////////////////////    private var isRecording = false
////////////////////    private var recording: Recording? = null
////////////////////    private var videoCapture: VideoCapture<Recorder>? = null
////////////////////    private var recordingStartMs = 0L
////////////////////    private var isLiveMode = true
////////////////////
////////////////////    private val videoPickerLauncher =
////////////////////        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
////////////////////            if (result.resultCode == RESULT_OK) {
////////////////////                val uri: Uri? = result.data?.data
////////////////////                uri?.let { processSelectedVideo(it) }
////////////////////            }
////////////////////        }
////////////////////
////////////////////    override fun onCreate(savedInstanceState: Bundle?) {
////////////////////        super.onCreate(savedInstanceState)
////////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////////////////        setContentView(binding.root)
////////////////////
////////////////////        detector = Detector(this)
////////////////////        tracker  = BowlingTracker()
////////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////////////////
////////////////////        if (allPermissionsGranted()) {
////////////////////            startCamera()
////////////////////        } else {
////////////////////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////////////////        }
////////////////////
////////////////////        setupButtons()
////////////////////    }
////////////////////
////////////////////    override fun onDestroy() {
////////////////////        super.onDestroy()
////////////////////        detector.close()
////////////////////        cameraExecutor.shutdown()
////////////////////    }
////////////////////
////////////////////    private fun setupButtons() {
////////////////////        binding.btnModeLive.setOnClickListener   { switchToLiveMode() }
////////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////////////////
////////////////////        binding.btnRecord.setOnClickListener {
////////////////////            if (isLiveMode) toggleRecording()
////////////////////            else pickVideo()
////////////////////        }
////////////////////
////////////////////        binding.btnReset.setOnClickListener { resetSession() }
////////////////////        switchToLiveMode()
////////////////////    }
////////////////////
////////////////////    private fun switchToLiveMode() {
////////////////////        isLiveMode = true
////////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////////        binding.btnRecord.text = "Start Recording"
////////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////////
////////////////////        // Switch views
////////////////////        binding.previewView.visibility = View.VISIBLE
////////////////////        binding.videoFrameView.visibility = View.GONE
////////////////////    }
////////////////////
////////////////////    private fun switchToUploadMode() {
////////////////////        isLiveMode = false
////////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////////
////////////////////        if (isRecording) stopRecording()
////////////////////
////////////////////        binding.btnRecord.text = "Upload Video"
////////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////////
////////////////////        // Switch views
////////////////////        binding.previewView.visibility = View.INVISIBLE
////////////////////        binding.videoFrameView.visibility = View.VISIBLE
////////////////////    }
////////////////////
////////////////////    private fun startCamera() {
////////////////////        detector.setup()
////////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////////////////        cameraProviderFuture.addListener({
////////////////////            val cameraProvider = cameraProviderFuture.get()
////////////////////
////////////////////            val preview = Preview.Builder().build().also {
////////////////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
////////////////////            }
////////////////////
////////////////////            val imageAnalyzer = ImageAnalysis.Builder()
////////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////////////////                .build()
////////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////////////////
////////////////////            val recorder = Recorder.Builder()
////////////////////                .setQualitySelector(QualitySelector.from(Quality.HD))
////////////////////                .build()
////////////////////            videoCapture = VideoCapture.withOutput(recorder)
////////////////////
////////////////////            try {
////////////////////                cameraProvider.unbindAll()
////////////////////                cameraProvider.bindToLifecycle(
////////////////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
////////////////////                    preview, imageAnalyzer, videoCapture
////////////////////                )
////////////////////            } catch (e: Exception) {
////////////////////                Log.e(TAG, "Camera bind failed", e)
////////////////////            }
////////////////////        }, ContextCompat.getMainExecutor(this))
////////////////////    }
////////////////////
////////////////////    private fun processFrame(imageProxy: ImageProxy) {
////////////////////        if (!isLiveMode) {
////////////////////            imageProxy.close()
////////////////////            return
////////////////////        }
////////////////////
////////////////////        val bitmap  = imageProxy.toBitmap()
////////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////////////////        imageProxy.close()
////////////////////
////////////////////        val detections = detector.detect(rotated)
////////////////////        val output     = tracker.update(detections, SystemClock.elapsedRealtime())
////////////////////
////////////////////        runOnUiThread {
////////////////////            binding.overlayView.setResults(output)
////////////////////        }
////////////////////    }
////////////////////
////////////////////    private fun toggleRecording() {
////////////////////        if (!isRecording) startRecording() else stopRecording()
////////////////////    }
////////////////////
////////////////////    private fun startRecording() {
////////////////////        val vc = videoCapture ?: return
////////////////////        tracker.reset()
////////////////////        recordingStartMs = SystemClock.elapsedRealtime()
////////////////////
////////////////////        val outputFile = File(
////////////////////            getExternalFilesDir(null),
////////////////////            "bowling_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
////////////////////        )
////////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////////////////
////////////////////        recording = vc.output
////////////////////            .prepareRecording(this, outputOptions)
////////////////////            .start(ContextCompat.getMainExecutor(this)) { event ->
////////////////////                when (event) {
////////////////////                    is VideoRecordEvent.Start -> {
////////////////////                        isRecording = true
////////////////////                        binding.btnRecord.text = "Stop Recording"
////////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////////////////                    }
////////////////////                    is VideoRecordEvent.Finalize -> {
////////////////////                        isRecording = false
////////////////////                        binding.btnRecord.text = "Start Recording"
////////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////////                        showFinalScore()
////////////////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
////////////////////                    }
////////////////////                }
////////////////////            }
////////////////////    }
////////////////////
////////////////////    private fun stopRecording() {
////////////////////        recording?.stop()
////////////////////        recording = null
////////////////////    }
////////////////////
////////////////////    private fun pickVideo() {
////////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////////////////        videoPickerLauncher.launch(intent)
////////////////////    }
////////////////////
////////////////////    private fun processSelectedVideo(uri: Uri) {
////////////////////        tracker.reset()
////////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////////        binding.processingOverlay.visibility = View.VISIBLE
////////////////////        binding.btnRecord.isEnabled = false
////////////////////
////////////////////        Thread {
////////////////////            val retriever = MediaMetadataRetriever()
////////////////////            try {
////////////////////                retriever.setDataSource(this, uri)
////////////////////                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
////////////////////                val durationMs  = durationStr?.toLong() ?: 0L
////////////////////
////////////////////                if (durationMs == 0L) {
////////////////////                    runOnUiThread {
////////////////////                        binding.processingOverlay.visibility = View.GONE
////////////////////                        binding.btnRecord.isEnabled = true
////////////////////                    }
////////////////////                    return@Thread
////////////////////                }
////////////////////
////////////////////                // Step 100ms for smoother visual playback
////////////////////                val stepMs = 100L
////////////////////                var t = 0L
////////////////////                while (t < durationMs) {
////////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
////////////////////
////////////////////                    frame?.let {
////////////////////                        val detections = detector.detect(it)
////////////////////                        val output     = tracker.update(detections, t)
////////////////////
////////////////////                        runOnUiThread {
////////////////////                            // Update the ImageView with the current frame
////////////////////                            binding.videoFrameView.setImageBitmap(it)
////////////////////                            // Update the Overlay with detections/path
////////////////////                            binding.overlayView.setResults(output)
////////////////////
////////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
////////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////////////////                        }
////////////////////                    }
////////////////////
////////////////////                    // Artificial delay to mimic video playback speed (Adjust as needed)
////////////////////                    Thread.sleep(40)
////////////////////                    t += stepMs
////////////////////                }
////////////////////
////////////////////                runOnUiThread {
////////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////////                    binding.btnRecord.isEnabled = true
////////////////////                    showFinalScore()
////////////////////                }
////////////////////            } catch (e: Exception) {
////////////////////                Log.e(TAG, "Video error", e)
////////////////////                runOnUiThread {
////////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////////                    binding.btnRecord.isEnabled = true
////////////////////                }
////////////////////            } finally {
////////////////////                retriever.release()
////////////////////            }
////////////////////        }.start()
////////////////////    }
////////////////////
////////////////////    private fun showFinalScore() {
////////////////////        val lastOutput = tracker.getLastOutput() ?: return
////////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
////////////////////    }
////////////////////
////////////////////    private fun resetSession() {
////////////////////        if (isRecording) stopRecording()
////////////////////        tracker.reset()
////////////////////        binding.overlayView.clear()
////////////////////        binding.videoFrameView.setImageDrawable(null)
////////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////////        binding.processingOverlay.visibility = View.GONE
////////////////////        binding.btnRecord.isEnabled = true
////////////////////    }
////////////////////
////////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////////////////        if (degrees == 0f) return bitmap
////////////////////        val matrix = Matrix().apply { postRotate(degrees) }
////////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////////////////    }
////////////////////
////////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////////////////    }
////////////////////
////////////////////    companion object {
////////////////////        private const val TAG = "BowlingCV"
////////////////////        private const val REQUEST_CODE = 10
////////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////////////////    }
////////////////////}
//////////////////
//////////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.Manifest
//////////////////import android.content.Intent
//////////////////import android.content.pm.PackageManager
//////////////////import android.graphics.Bitmap
//////////////////import android.graphics.Matrix
//////////////////import android.media.MediaMetadataRetriever
//////////////////import android.net.Uri
//////////////////import android.os.Bundle
//////////////////import android.os.SystemClock
//////////////////import android.provider.MediaStore
//////////////////import android.util.Log
//////////////////import android.view.View
//////////////////import androidx.activity.result.contract.ActivityResultContracts
//////////////////import androidx.appcompat.app.AppCompatActivity
//////////////////import androidx.camera.core.*
//////////////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////////////import androidx.camera.video.*
//////////////////import androidx.core.app.ActivityCompat
//////////////////import androidx.core.content.ContextCompat
//////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////////////import java.io.File
//////////////////import java.text.SimpleDateFormat
//////////////////import java.util.*
//////////////////import java.util.concurrent.ExecutorService
//////////////////import java.util.concurrent.Executors
//////////////////
//////////////////class MainActivity : AppCompatActivity() {
//////////////////
//////////////////    private lateinit var binding: ActivityMainBinding
//////////////////    private lateinit var detector: Detector
//////////////////    private lateinit var tracker: BowlingTracker
//////////////////    private lateinit var cameraExecutor: ExecutorService
//////////////////
//////////////////    private var isRecording = false
//////////////////    private var recording: Recording? = null
//////////////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////////////    private var isLiveMode = true
//////////////////
//////////////////    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//////////////////        if (result.resultCode == RESULT_OK) {
//////////////////            val uri: Uri? = result.data?.data
//////////////////            uri?.let { processSelectedVideo(it) }
//////////////////        }
//////////////////    }
//////////////////
//////////////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////////////        super.onCreate(savedInstanceState)
//////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////////////        setContentView(binding.root)
//////////////////
//////////////////        detector = Detector(this)
//////////////////        tracker = BowlingTracker()
//////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////////////
//////////////////        if (allPermissionsGranted()) startCamera()
//////////////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////////////
//////////////////        setupButtons()
//////////////////    }
//////////////////
//////////////////    private fun setupButtons() {
//////////////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
//////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
//////////////////        binding.btnReset.setOnClickListener { resetSession() }
//////////////////        switchToLiveMode()
//////////////////    }
//////////////////
//////////////////    private fun switchToLiveMode() {
//////////////////        isLiveMode = true
//////////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////        binding.previewView.visibility = View.VISIBLE
//////////////////        binding.videoFrameView.visibility = View.GONE
//////////////////        binding.btnRecord.text = "Start Recording"
//////////////////    }
//////////////////
//////////////////    private fun switchToUploadMode() {
//////////////////        isLiveMode = false
//////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////        binding.previewView.visibility = View.GONE
//////////////////        binding.videoFrameView.visibility = View.VISIBLE
//////////////////        binding.btnRecord.text = "Upload Video"
//////////////////    }
//////////////////
//////////////////    private fun startCamera() {
//////////////////        detector.setup()
//////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////////////        cameraProviderFuture.addListener({
//////////////////            val cameraProvider = cameraProviderFuture.get()
//////////////////            val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }
//////////////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////////////                .build()
//////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////////////
//////////////////            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
//////////////////            videoCapture = VideoCapture.withOutput(recorder)
//////////////////
//////////////////            try {
//////////////////                cameraProvider.unbindAll()
//////////////////                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer, videoCapture)
//////////////////            } catch (e: Exception) { Log.e("BowlingCV", "Camera bind failed", e) }
//////////////////        }, ContextCompat.getMainExecutor(this))
//////////////////    }
//////////////////
//////////////////    private fun processFrame(imageProxy: ImageProxy) {
//////////////////        if (!isLiveMode) { imageProxy.close(); return }
//////////////////        val bitmap = imageProxy.toBitmap()
//////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////////////        imageProxy.close()
//////////////////
//////////////////        val detections = detector.detect(rotated)
//////////////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
//////////////////        runOnUiThread { binding.overlayView.setResults(output) }
//////////////////    }
//////////////////
//////////////////    private fun processSelectedVideo(uri: Uri) {
//////////////////        tracker.reset()
//////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////        binding.processingOverlay.visibility = View.VISIBLE
//////////////////        binding.btnRecord.isEnabled = false
//////////////////
//////////////////        Thread {
//////////////////            val retriever = MediaMetadataRetriever()
//////////////////            try {
//////////////////                retriever.setDataSource(this, uri)
//////////////////                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
//////////////////                var t = 0L
//////////////////                while (t < durationMs) {
//////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
//////////////////                    frame?.let {
//////////////////                        // Detection on original frame
//////////////////                        val detections = detector.detect(it)
//////////////////                        val output = tracker.update(detections, t)
//////////////////
//////////////////                        runOnUiThread {
//////////////////                            binding.videoFrameView.setImageBitmap(it)
//////////////////                            binding.overlayView.setResults(output)
//////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
//////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////////////                        }
//////////////////                    }
//////////////////                    t += 100L
//////////////////                    Thread.sleep(33) // ~30 FPS feel
//////////////////                }
//////////////////                runOnUiThread {
//////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////                    binding.btnRecord.isEnabled = true
//////////////////                    showFinalScore()
//////////////////                }
//////////////////            } catch (e: Exception) { Log.e("BowlingCV", "Video Error", e) }
//////////////////            finally { retriever.release() }
//////////////////        }.start()
//////////////////    }
//////////////////
//////////////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
//////////////////
//////////////////    private fun startRecording() {
//////////////////        val vc = videoCapture ?: return
//////////////////        tracker.reset()
//////////////////        val outputFile = File(getExternalFilesDir(null), "bowling_${System.currentTimeMillis()}.mp4")
//////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////////////
//////////////////        recording = vc.output.prepareRecording(this, outputOptions).start(ContextCompat.getMainExecutor(this)) { event ->
//////////////////            if (event is VideoRecordEvent.Start) {
//////////////////                isRecording = true
//////////////////                binding.btnRecord.text = "Stop Recording"
//////////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////////////            } else if (event is VideoRecordEvent.Finalize) {
//////////////////                isRecording = false
//////////////////                binding.btnRecord.text = "Start Recording"
//////////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////                showFinalScore()
//////////////////            }
//////////////////        }
//////////////////    }
//////////////////
//////////////////    private fun stopRecording() { recording?.stop(); recording = null }
//////////////////
//////////////////    private fun showFinalScore() {
//////////////////        val lastOutput = tracker.getLastOutput() ?: return
//////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////////////    }
//////////////////
//////////////////    private fun resetSession() {
//////////////////        tracker.reset()
//////////////////        binding.overlayView.clear()
//////////////////        binding.videoFrameView.setImageDrawable(null)
//////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////        binding.processingOverlay.visibility = View.GONE
//////////////////    }
//////////////////
//////////////////    private fun pickVideo() {
//////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////////////        videoPickerLauncher.launch(intent)
//////////////////    }
//////////////////
//////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////////////        if (degrees == 0f) return bitmap
//////////////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////////////    }
//////////////////
//////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////////////    }
//////////////////
//////////////////    companion object {
//////////////////        private const val REQUEST_CODE = 10
//////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////////////    }
//////////////////}
////////////////
////////////////
////////////////package com.dsai352.cv_bonus
////////////////
////////////////import android.Manifest
////////////////import android.content.Intent
////////////////import android.content.pm.PackageManager
////////////////import android.graphics.Bitmap
////////////////import android.graphics.Matrix
////////////////import android.media.MediaMetadataRetriever
////////////////import android.net.Uri
////////////////import android.os.Bundle
////////////////import android.os.SystemClock
////////////////import android.provider.MediaStore
////////////////import android.util.Log
////////////////import android.view.View
////////////////import androidx.activity.result.contract.ActivityResultContracts
////////////////import androidx.appcompat.app.AppCompatActivity
////////////////import androidx.camera.core.*
////////////////import androidx.camera.lifecycle.ProcessCameraProvider
////////////////import androidx.camera.video.*
////////////////import androidx.core.app.ActivityCompat
////////////////import androidx.core.content.ContextCompat
////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////////////import java.io.File
////////////////import java.util.concurrent.ExecutorService
////////////////import java.util.concurrent.Executors
////////////////
////////////////class MainActivity : AppCompatActivity() {
////////////////
////////////////    private lateinit var binding: ActivityMainBinding
////////////////    private lateinit var detector: Detector
////////////////    private lateinit var tracker: BowlingTracker
////////////////    private lateinit var cameraExecutor: ExecutorService
////////////////
////////////////    private var isRecording = false
////////////////    private var recording: Recording? = null
////////////////    private var videoCapture: VideoCapture<Recorder>? = null
////////////////    private var isLiveMode = true
////////////////
////////////////    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
////////////////        if (result.resultCode == RESULT_OK) {
////////////////            val uri: Uri? = result.data?.data
////////////////            uri?.let { processSelectedVideo(it) }
////////////////        }
////////////////    }
////////////////
////////////////    override fun onCreate(savedInstanceState: Bundle?) {
////////////////        super.onCreate(savedInstanceState)
////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////////////        setContentView(binding.root)
////////////////
////////////////        detector = Detector(this)
////////////////        tracker = BowlingTracker()
////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////////////
////////////////        if (allPermissionsGranted()) startCamera()
////////////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////////////
////////////////        setupButtons()
////////////////    }
////////////////
////////////////    private fun setupButtons() {
////////////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
////////////////        binding.btnReset.setOnClickListener { resetSession() }
////////////////        switchToLiveMode()
////////////////    }
////////////////
////////////////    private fun switchToLiveMode() {
////////////////        isLiveMode = true
////////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////        binding.previewView.visibility = View.VISIBLE
////////////////        binding.videoFrameView.visibility = View.GONE
////////////////        binding.btnRecord.text = "Start Recording"
////////////////        tracker.reset()
////////////////    }
////////////////
////////////////    private fun switchToUploadMode() {
////////////////        isLiveMode = false
////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////        binding.previewView.visibility = View.GONE
////////////////        binding.videoFrameView.visibility = View.VISIBLE
////////////////        binding.btnRecord.text = "Upload Video"
////////////////        tracker.reset()
////////////////    }
////////////////
////////////////    private fun startCamera() {
////////////////        detector.setup()
////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////////////        cameraProviderFuture.addListener({
////////////////            val cameraProvider = cameraProviderFuture.get()
////////////////            val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }
////////////////            val imageAnalyzer = ImageAnalysis.Builder()
////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////////////                .build()
////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////////////
////////////////            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
////////////////            videoCapture = VideoCapture.withOutput(recorder)
////////////////
////////////////            try {
////////////////                cameraProvider.unbindAll()
////////////////                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer, videoCapture)
////////////////            } catch (e: Exception) { Log.e("BowlingCV", "Camera bind failed", e) }
////////////////        }, ContextCompat.getMainExecutor(this))
////////////////    }
////////////////
////////////////    private fun processFrame(imageProxy: ImageProxy) {
////////////////        if (!isLiveMode) { imageProxy.close(); return }
////////////////        val bitmap = imageProxy.toBitmap()
////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////////////        imageProxy.close()
////////////////
////////////////        val detections = detector.detect(rotated)
////////////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
////////////////        runOnUiThread { binding.overlayView.setResults(output) }
////////////////    }
////////////////
////////////////    private fun processSelectedVideo(uri: Uri) {
////////////////        tracker.reset()
////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////        binding.processingOverlay.visibility = View.VISIBLE
////////////////        binding.btnRecord.isEnabled = false
////////////////
////////////////        Thread {
////////////////            val retriever = MediaMetadataRetriever()
////////////////            try {
////////////////                retriever.setDataSource(this, uri)
////////////////                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
////////////////                var t = 0L
////////////////                val stepMs = 100L
////////////////
////////////////                while (t < durationMs) {
////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
////////////////                    frame?.let {
////////////////                        val detections = detector.detect(it)
////////////////                        val output = tracker.update(detections, t)
////////////////
////////////////                        runOnUiThread {
////////////////                            binding.videoFrameView.setImageBitmap(it)
////////////////                            binding.overlayView.setResults(output)
////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////////////                        }
////////////////                    }
////////////////                    t += stepMs
////////////////                    Thread.sleep(30)
////////////////                }
////////////////                runOnUiThread {
////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////                    binding.btnRecord.isEnabled = true
////////////////                    showFinalScore()
////////////////                }
////////////////            } catch (e: Exception) { Log.e("BowlingCV", "Video Error: ${e.message}") }
////////////////            finally { retriever.release() }
////////////////        }.start()
////////////////    }
////////////////
////////////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
////////////////
////////////////    private fun startRecording() {
////////////////        val vc = videoCapture ?: return
////////////////        tracker.reset()
////////////////        val outputFile = File(getExternalFilesDir(null), "bowling_${System.currentTimeMillis()}.mp4")
////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////////////
////////////////        recording = vc.output.prepareRecording(this, outputOptions).start(ContextCompat.getMainExecutor(this)) { event ->
////////////////            if (event is VideoRecordEvent.Start) {
////////////////                isRecording = true
////////////////                binding.btnRecord.text = "Stop Recording"
////////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////////////            } else if (event is VideoRecordEvent.Finalize) {
////////////////                isRecording = false
////////////////                binding.btnRecord.text = "Start Recording"
////////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////                showFinalScore()
////////////////            }
////////////////        }
////////////////    }
////////////////
////////////////    private fun stopRecording() { recording?.stop(); recording = null }
////////////////
////////////////    private fun showFinalScore() {
////////////////        val lastOutput = tracker.getLastOutput() ?: return
////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
////////////////    }
////////////////
////////////////    private fun resetSession() {
////////////////        tracker.reset()
////////////////        binding.overlayView.clear()
////////////////        binding.videoFrameView.setImageDrawable(null)
////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////        binding.processingOverlay.visibility = View.GONE
////////////////        binding.btnRecord.isEnabled = true
////////////////    }
////////////////
////////////////    private fun pickVideo() {
////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////////////        videoPickerLauncher.launch(intent)
////////////////    }
////////////////
////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////////////        if (degrees == 0f) return bitmap
////////////////        val matrix = Matrix().apply { postRotate(degrees) }
////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////////////    }
////////////////
////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////////////    }
////////////////
////////////////    companion object {
////////////////        private const val REQUEST_CODE = 10
////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////////////    }
////////////////}
//////////////
////////////////////package com.dsai352.cv_bonus
////////////////////
////////////////////import android.Manifest
////////////////////import android.content.Intent
////////////////////import android.content.pm.PackageManager
////////////////////import android.graphics.Bitmap
////////////////////import android.graphics.Matrix
////////////////////import android.media.MediaMetadataRetriever
////////////////////import android.net.Uri
////////////////////import android.os.Bundle
////////////////////import android.os.SystemClock
////////////////////import android.provider.MediaStore
////////////////////import android.util.Log
////////////////////import android.view.View
////////////////////import android.widget.Toast
////////////////////import androidx.activity.result.contract.ActivityResultContracts
////////////////////import androidx.appcompat.app.AppCompatActivity
////////////////////import androidx.camera.core.*
////////////////////import androidx.camera.lifecycle.ProcessCameraProvider
////////////////////import androidx.camera.video.*
////////////////////import androidx.core.app.ActivityCompat
////////////////////import androidx.core.content.ContextCompat
////////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////////////////import java.io.File
////////////////////import java.text.SimpleDateFormat
////////////////////import java.util.*
////////////////////import java.util.concurrent.ExecutorService
////////////////////import java.util.concurrent.Executors
////////////////////
////////////////////class MainActivity : AppCompatActivity() {
////////////////////
////////////////////    private lateinit var binding: ActivityMainBinding
////////////////////    private lateinit var detector: Detector
////////////////////    private lateinit var tracker: BowlingTracker
////////////////////    private lateinit var cameraExecutor: ExecutorService
////////////////////
////////////////////    private var isRecording = false
////////////////////    private var recording: Recording? = null
////////////////////    private var videoCapture: VideoCapture<Recorder>? = null
////////////////////    private var recordingStartMs = 0L
////////////////////    private var isLiveMode = true
////////////////////
////////////////////    private val videoPickerLauncher =
////////////////////        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
////////////////////            if (result.resultCode == RESULT_OK) {
////////////////////                val uri: Uri? = result.data?.data
////////////////////                uri?.let { processSelectedVideo(it) }
////////////////////            }
////////////////////        }
////////////////////
////////////////////    override fun onCreate(savedInstanceState: Bundle?) {
////////////////////        super.onCreate(savedInstanceState)
////////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////////////////        setContentView(binding.root)
////////////////////
////////////////////        detector = Detector(this)
////////////////////        tracker  = BowlingTracker()
////////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////////////////
////////////////////        if (allPermissionsGranted()) {
////////////////////            startCamera()
////////////////////        } else {
////////////////////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////////////////        }
////////////////////
////////////////////        setupButtons()
////////////////////    }
////////////////////
////////////////////    override fun onDestroy() {
////////////////////        super.onDestroy()
////////////////////        detector.close()
////////////////////        cameraExecutor.shutdown()
////////////////////    }
////////////////////
////////////////////    private fun setupButtons() {
////////////////////        binding.btnModeLive.setOnClickListener   { switchToLiveMode() }
////////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////////////////
////////////////////        binding.btnRecord.setOnClickListener {
////////////////////            if (isLiveMode) toggleRecording()
////////////////////            else pickVideo()
////////////////////        }
////////////////////
////////////////////        binding.btnReset.setOnClickListener { resetSession() }
////////////////////        switchToLiveMode()
////////////////////    }
////////////////////
////////////////////    private fun switchToLiveMode() {
////////////////////        isLiveMode = true
////////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////////        binding.btnRecord.text = "Start Recording"
////////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////////        binding.previewView.visibility = View.VISIBLE
////////////////////    }
////////////////////
////////////////////    private fun switchToUploadMode() {
////////////////////        isLiveMode = false
////////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////////        if (isRecording) stopRecording()
////////////////////        binding.btnRecord.text = "Upload Video"
////////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////////        // Ben-khaby el-camera preview f-el-upload 3shan n-show results el-video
////////////////////        binding.previewView.visibility = View.INVISIBLE
////////////////////    }
////////////////////
////////////////////    private fun startCamera() {
////////////////////        detector.setup()
////////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////////////////        cameraProviderFuture.addListener({
////////////////////            val cameraProvider = cameraProviderFuture.get()
////////////////////
////////////////////            val preview = Preview.Builder().build().also {
////////////////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
////////////////////            }
////////////////////
////////////////////            val imageAnalyzer = ImageAnalysis.Builder()
////////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////////////////                .build()
////////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////////////////
////////////////////            val recorder = Recorder.Builder()
////////////////////                .setQualitySelector(QualitySelector.from(Quality.HD))
////////////////////                .build()
////////////////////            videoCapture = VideoCapture.withOutput(recorder)
////////////////////
////////////////////            try {
////////////////////                cameraProvider.unbindAll()
////////////////////                cameraProvider.bindToLifecycle(
////////////////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
////////////////////                    preview, imageAnalyzer, videoCapture
////////////////////                )
////////////////////            } catch (e: Exception) {
////////////////////                Log.e(TAG, "Camera bind failed", e)
////////////////////            }
////////////////////        }, ContextCompat.getMainExecutor(this))
////////////////////    }
////////////////////
////////////////////    private fun processFrame(imageProxy: ImageProxy) {
////////////////////        if (!isLiveMode) {
////////////////////            imageProxy.close()
////////////////////            return
////////////////////        }
////////////////////
////////////////////        val bitmap  = imageProxy.toBitmap()
////////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////////////////        imageProxy.close()
////////////////////
////////////////////        val detections = detector.detect(rotated)
////////////////////        val output     = tracker.update(detections, SystemClock.elapsedRealtime())
////////////////////
////////////////////        runOnUiThread {
////////////////////            // SYNC FIX: OverlayView now handles the scaling from normalized results
////////////////////            binding.overlayView.setResults(output)
////////////////////        }
////////////////////    }
////////////////////
////////////////////    private fun toggleRecording() {
////////////////////        if (!isRecording) startRecording() else stopRecording()
////////////////////    }
////////////////////
////////////////////    private fun startRecording() {
////////////////////        val vc = videoCapture ?: return
////////////////////        tracker.reset()
////////////////////        recordingStartMs = SystemClock.elapsedRealtime()
////////////////////
////////////////////        val outputFile = File(
////////////////////            getExternalFilesDir(null),
////////////////////            "bowling_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
////////////////////        )
////////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////////////////
////////////////////        recording = vc.output
////////////////////            .prepareRecording(this, outputOptions)
////////////////////            .start(ContextCompat.getMainExecutor(this)) { event ->
////////////////////                when (event) {
////////////////////                    is VideoRecordEvent.Start -> {
////////////////////                        isRecording = true
////////////////////                        binding.btnRecord.text = "Stop Recording"
////////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////////////////                    }
////////////////////                    is VideoRecordEvent.Finalize -> {
////////////////////                        isRecording = false
////////////////////                        binding.btnRecord.text = "Start Recording"
////////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////////                        showFinalScore()
////////////////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
////////////////////                    }
////////////////////                }
////////////////////            }
////////////////////    }
////////////////////
////////////////////    private fun stopRecording() {
////////////////////        recording?.stop()
////////////////////        recording = null
////////////////////    }
////////////////////
////////////////////    private fun pickVideo() {
////////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////////////////        videoPickerLauncher.launch(intent)
////////////////////    }
////////////////////
////////////////////    private fun processSelectedVideo(uri: Uri) {
////////////////////        tracker.reset()
////////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////////        binding.processingOverlay.visibility = View.VISIBLE
////////////////////        binding.btnRecord.isEnabled = false
////////////////////
////////////////////        Thread {
////////////////////            val retriever = MediaMetadataRetriever()
////////////////////            try {
////////////////////                retriever.setDataSource(this, uri)
////////////////////                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
////////////////////                val durationMs  = durationStr?.toLong() ?: 0L
////////////////////
////////////////////                if (durationMs == 0L) {
////////////////////                    runOnUiThread {
////////////////////                        binding.processingOverlay.visibility = View.GONE
////////////////////                        binding.btnRecord.isEnabled = true
////////////////////                    }
////////////////////                    return@Thread
////////////////////                }
////////////////////
////////////////////                val stepMs = 150L
////////////////////                var t = 0L
////////////////////                while (t < durationMs) {
////////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
////////////////////                    frame?.let {
////////////////////                        val detections = detector.detect(it)
////////////////////                        val output     = tracker.update(detections, t)
////////////////////
////////////////////                        runOnUiThread {
////////////////////                            binding.overlayView.setResults(output)
////////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
////////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////////////////                        }
////////////////////                    }
////////////////////                    t += stepMs
////////////////////                }
////////////////////
////////////////////                runOnUiThread {
////////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////////                    binding.btnRecord.isEnabled = true
////////////////////                    showFinalScore()
////////////////////                }
////////////////////            } catch (e: Exception) {
////////////////////                Log.e(TAG, "Video error", e)
////////////////////                runOnUiThread {
////////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////////                    binding.btnRecord.isEnabled = true
////////////////////                }
////////////////////            } finally {
////////////////////                retriever.release()
////////////////////            }
////////////////////        }.start()
////////////////////    }
////////////////////
////////////////////    private fun showFinalScore() {
////////////////////        val lastOutput = tracker.getLastOutput() ?: return
////////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
////////////////////    }
////////////////////
////////////////////    private fun resetSession() {
////////////////////        if (isRecording) stopRecording()
////////////////////        tracker.reset()
////////////////////        binding.overlayView.clear()
////////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////////        binding.processingOverlay.visibility = View.GONE
////////////////////        binding.btnRecord.isEnabled = true
////////////////////    }
////////////////////
////////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////////////////        if (degrees == 0f) return bitmap
////////////////////        val matrix = Matrix().apply { postRotate(degrees) }
////////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////////////////    }
////////////////////
////////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////////////////    }
////////////////////
////////////////////    companion object {
////////////////////        private const val TAG = "BowlingCV"
////////////////////        private const val REQUEST_CODE = 10
////////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////////////////    }
////////////////////}
//////////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.Manifest
//////////////////import android.content.Intent
//////////////////import android.content.pm.PackageManager
//////////////////import android.graphics.Bitmap
//////////////////import android.graphics.Matrix
//////////////////import android.media.MediaMetadataRetriever
//////////////////import android.net.Uri
//////////////////import android.os.Bundle
//////////////////import android.os.SystemClock
//////////////////import android.provider.MediaStore
//////////////////import android.util.Log
//////////////////import android.view.View
//////////////////import android.widget.Toast
//////////////////import androidx.activity.result.contract.ActivityResultContracts
//////////////////import androidx.appcompat.app.AppCompatActivity
//////////////////import androidx.camera.core.*
//////////////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////////////import androidx.camera.video.*
//////////////////import androidx.core.app.ActivityCompat
//////////////////import androidx.core.content.ContextCompat
//////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////////////import java.io.File
//////////////////import java.text.SimpleDateFormat
//////////////////import java.util.*
//////////////////import java.util.concurrent.ExecutorService
//////////////////import java.util.concurrent.Executors
//////////////////
//////////////////class MainActivity : AppCompatActivity() {
//////////////////
//////////////////    private lateinit var binding: ActivityMainBinding
//////////////////    private lateinit var detector: Detector
//////////////////    private lateinit var tracker: BowlingTracker
//////////////////    private lateinit var cameraExecutor: ExecutorService
//////////////////
//////////////////    private var isRecording = false
//////////////////    private var recording: Recording? = null
//////////////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////////////    private var recordingStartMs = 0L
//////////////////    private var isLiveMode = true
//////////////////
//////////////////    private val videoPickerLauncher =
//////////////////        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//////////////////            if (result.resultCode == RESULT_OK) {
//////////////////                val uri: Uri? = result.data?.data
//////////////////                uri?.let { processSelectedVideo(it) }
//////////////////            }
//////////////////        }
//////////////////
//////////////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////////////        super.onCreate(savedInstanceState)
//////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////////////        setContentView(binding.root)
//////////////////
//////////////////        detector = Detector(this)
//////////////////        tracker  = BowlingTracker()
//////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////////////
//////////////////        if (allPermissionsGranted()) {
//////////////////            startCamera()
//////////////////        } else {
//////////////////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////////////        }
//////////////////
//////////////////        setupButtons()
//////////////////    }
//////////////////
//////////////////    override fun onDestroy() {
//////////////////        super.onDestroy()
//////////////////        detector.close()
//////////////////        cameraExecutor.shutdown()
//////////////////    }
//////////////////
//////////////////    private fun setupButtons() {
//////////////////        binding.btnModeLive.setOnClickListener   { switchToLiveMode() }
//////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////////////
//////////////////        binding.btnRecord.setOnClickListener {
//////////////////            if (isLiveMode) toggleRecording()
//////////////////            else pickVideo()
//////////////////        }
//////////////////
//////////////////        binding.btnReset.setOnClickListener { resetSession() }
//////////////////        switchToLiveMode()
//////////////////    }
//////////////////
//////////////////    private fun switchToLiveMode() {
//////////////////        isLiveMode = true
//////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////        binding.btnRecord.text = "Start Recording"
//////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////
//////////////////        // Switch views
//////////////////        binding.previewView.visibility = View.VISIBLE
//////////////////        binding.videoFrameView.visibility = View.GONE
//////////////////    }
//////////////////
//////////////////    private fun switchToUploadMode() {
//////////////////        isLiveMode = false
//////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////
//////////////////        if (isRecording) stopRecording()
//////////////////
//////////////////        binding.btnRecord.text = "Upload Video"
//////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////
//////////////////        // Switch views
//////////////////        binding.previewView.visibility = View.INVISIBLE
//////////////////        binding.videoFrameView.visibility = View.VISIBLE
//////////////////    }
//////////////////
//////////////////    private fun startCamera() {
//////////////////        detector.setup()
//////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////////////        cameraProviderFuture.addListener({
//////////////////            val cameraProvider = cameraProviderFuture.get()
//////////////////
//////////////////            val preview = Preview.Builder().build().also {
//////////////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
//////////////////            }
//////////////////
//////////////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////////////                .build()
//////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////////////
//////////////////            val recorder = Recorder.Builder()
//////////////////                .setQualitySelector(QualitySelector.from(Quality.HD))
//////////////////                .build()
//////////////////            videoCapture = VideoCapture.withOutput(recorder)
//////////////////
//////////////////            try {
//////////////////                cameraProvider.unbindAll()
//////////////////                cameraProvider.bindToLifecycle(
//////////////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
//////////////////                    preview, imageAnalyzer, videoCapture
//////////////////                )
//////////////////            } catch (e: Exception) {
//////////////////                Log.e(TAG, "Camera bind failed", e)
//////////////////            }
//////////////////        }, ContextCompat.getMainExecutor(this))
//////////////////    }
//////////////////
//////////////////    private fun processFrame(imageProxy: ImageProxy) {
//////////////////        if (!isLiveMode) {
//////////////////            imageProxy.close()
//////////////////            return
//////////////////        }
//////////////////
//////////////////        val bitmap  = imageProxy.toBitmap()
//////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////////////        imageProxy.close()
//////////////////
//////////////////        val detections = detector.detect(rotated)
//////////////////        val output     = tracker.update(detections, SystemClock.elapsedRealtime())
//////////////////
//////////////////        runOnUiThread {
//////////////////            binding.overlayView.setResults(output)
//////////////////        }
//////////////////    }
//////////////////
//////////////////    private fun toggleRecording() {
//////////////////        if (!isRecording) startRecording() else stopRecording()
//////////////////    }
//////////////////
//////////////////    private fun startRecording() {
//////////////////        val vc = videoCapture ?: return
//////////////////        tracker.reset()
//////////////////        recordingStartMs = SystemClock.elapsedRealtime()
//////////////////
//////////////////        val outputFile = File(
//////////////////            getExternalFilesDir(null),
//////////////////            "bowling_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
//////////////////        )
//////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////////////
//////////////////        recording = vc.output
//////////////////            .prepareRecording(this, outputOptions)
//////////////////            .start(ContextCompat.getMainExecutor(this)) { event ->
//////////////////                when (event) {
//////////////////                    is VideoRecordEvent.Start -> {
//////////////////                        isRecording = true
//////////////////                        binding.btnRecord.text = "Stop Recording"
//////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////////////                    }
//////////////////                    is VideoRecordEvent.Finalize -> {
//////////////////                        isRecording = false
//////////////////                        binding.btnRecord.text = "Start Recording"
//////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////                        showFinalScore()
//////////////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
//////////////////                    }
//////////////////                }
//////////////////            }
//////////////////    }
//////////////////
//////////////////    private fun stopRecording() {
//////////////////        recording?.stop()
//////////////////        recording = null
//////////////////    }
//////////////////
//////////////////    private fun pickVideo() {
//////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////////////        videoPickerLauncher.launch(intent)
//////////////////    }
//////////////////
//////////////////    private fun processSelectedVideo(uri: Uri) {
//////////////////        tracker.reset()
//////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////        binding.processingOverlay.visibility = View.VISIBLE
//////////////////        binding.btnRecord.isEnabled = false
//////////////////
//////////////////        Thread {
//////////////////            val retriever = MediaMetadataRetriever()
//////////////////            try {
//////////////////                retriever.setDataSource(this, uri)
//////////////////                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
//////////////////                val durationMs  = durationStr?.toLong() ?: 0L
//////////////////
//////////////////                if (durationMs == 0L) {
//////////////////                    runOnUiThread {
//////////////////                        binding.processingOverlay.visibility = View.GONE
//////////////////                        binding.btnRecord.isEnabled = true
//////////////////                    }
//////////////////                    return@Thread
//////////////////                }
//////////////////
//////////////////                // Step 100ms for smoother visual playback
//////////////////                val stepMs = 100L
//////////////////                var t = 0L
//////////////////                while (t < durationMs) {
//////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
//////////////////
//////////////////                    frame?.let {
//////////////////                        val detections = detector.detect(it)
//////////////////                        val output     = tracker.update(detections, t)
//////////////////
//////////////////                        runOnUiThread {
//////////////////                            // Update the ImageView with the current frame
//////////////////                            binding.videoFrameView.setImageBitmap(it)
//////////////////                            // Update the Overlay with detections/path
//////////////////                            binding.overlayView.setResults(output)
//////////////////
//////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
//////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////////////                        }
//////////////////                    }
//////////////////
//////////////////                    // Artificial delay to mimic video playback speed (Adjust as needed)
//////////////////                    Thread.sleep(40)
//////////////////                    t += stepMs
//////////////////                }
//////////////////
//////////////////                runOnUiThread {
//////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////                    binding.btnRecord.isEnabled = true
//////////////////                    showFinalScore()
//////////////////                }
//////////////////            } catch (e: Exception) {
//////////////////                Log.e(TAG, "Video error", e)
//////////////////                runOnUiThread {
//////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////                    binding.btnRecord.isEnabled = true
//////////////////                }
//////////////////            } finally {
//////////////////                retriever.release()
//////////////////            }
//////////////////        }.start()
//////////////////    }
//////////////////
//////////////////    private fun showFinalScore() {
//////////////////        val lastOutput = tracker.getLastOutput() ?: return
//////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////////////    }
//////////////////
//////////////////    private fun resetSession() {
//////////////////        if (isRecording) stopRecording()
//////////////////        tracker.reset()
//////////////////        binding.overlayView.clear()
//////////////////        binding.videoFrameView.setImageDrawable(null)
//////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////        binding.processingOverlay.visibility = View.GONE
//////////////////        binding.btnRecord.isEnabled = true
//////////////////    }
//////////////////
//////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////////////        if (degrees == 0f) return bitmap
//////////////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////////////    }
//////////////////
//////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////////////    }
//////////////////
//////////////////    companion object {
//////////////////        private const val TAG = "BowlingCV"
//////////////////        private const val REQUEST_CODE = 10
//////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////////////    }
//////////////////}
////////////////
////////////////
////////////////package com.dsai352.cv_bonus
////////////////
////////////////import android.Manifest
////////////////import android.content.Intent
////////////////import android.content.pm.PackageManager
////////////////import android.graphics.Bitmap
////////////////import android.graphics.Matrix
////////////////import android.media.MediaMetadataRetriever
////////////////import android.net.Uri
////////////////import android.os.Bundle
////////////////import android.os.SystemClock
////////////////import android.provider.MediaStore
////////////////import android.util.Log
////////////////import android.view.View
////////////////import androidx.activity.result.contract.ActivityResultContracts
////////////////import androidx.appcompat.app.AppCompatActivity
////////////////import androidx.camera.core.*
////////////////import androidx.camera.lifecycle.ProcessCameraProvider
////////////////import androidx.camera.video.*
////////////////import androidx.core.app.ActivityCompat
////////////////import androidx.core.content.ContextCompat
////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////////////import java.io.File
////////////////import java.text.SimpleDateFormat
////////////////import java.util.*
////////////////import java.util.concurrent.ExecutorService
////////////////import java.util.concurrent.Executors
////////////////
////////////////class MainActivity : AppCompatActivity() {
////////////////
////////////////    private lateinit var binding: ActivityMainBinding
////////////////    private lateinit var detector: Detector
////////////////    private lateinit var tracker: BowlingTracker
////////////////    private lateinit var cameraExecutor: ExecutorService
////////////////
////////////////    private var isRecording = false
////////////////    private var recording: Recording? = null
////////////////    private var videoCapture: VideoCapture<Recorder>? = null
////////////////    private var isLiveMode = true
////////////////
////////////////    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
////////////////        if (result.resultCode == RESULT_OK) {
////////////////            val uri: Uri? = result.data?.data
////////////////            uri?.let { processSelectedVideo(it) }
////////////////        }
////////////////    }
////////////////
////////////////    override fun onCreate(savedInstanceState: Bundle?) {
////////////////        super.onCreate(savedInstanceState)
////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////////////        setContentView(binding.root)
////////////////
////////////////        detector = Detector(this)
////////////////        tracker = BowlingTracker()
////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////////////
////////////////        if (allPermissionsGranted()) startCamera()
////////////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////////////
////////////////        setupButtons()
////////////////    }
////////////////
////////////////    private fun setupButtons() {
////////////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
////////////////        binding.btnReset.setOnClickListener { resetSession() }
////////////////        switchToLiveMode()
////////////////    }
////////////////
////////////////    private fun switchToLiveMode() {
////////////////        isLiveMode = true
////////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////        binding.previewView.visibility = View.VISIBLE
////////////////        binding.videoFrameView.visibility = View.GONE
////////////////        binding.btnRecord.text = "Start Recording"
////////////////    }
////////////////
////////////////    private fun switchToUploadMode() {
////////////////        isLiveMode = false
////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////        binding.previewView.visibility = View.GONE
////////////////        binding.videoFrameView.visibility = View.VISIBLE
////////////////        binding.btnRecord.text = "Upload Video"
////////////////    }
////////////////
////////////////    private fun startCamera() {
////////////////        detector.setup()
////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////////////        cameraProviderFuture.addListener({
////////////////            val cameraProvider = cameraProviderFuture.get()
////////////////            val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }
////////////////            val imageAnalyzer = ImageAnalysis.Builder()
////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////////////                .build()
////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////////////
////////////////            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
////////////////            videoCapture = VideoCapture.withOutput(recorder)
////////////////
////////////////            try {
////////////////                cameraProvider.unbindAll()
////////////////                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer, videoCapture)
////////////////            } catch (e: Exception) { Log.e("BowlingCV", "Camera bind failed", e) }
////////////////        }, ContextCompat.getMainExecutor(this))
////////////////    }
////////////////
////////////////    private fun processFrame(imageProxy: ImageProxy) {
////////////////        if (!isLiveMode) { imageProxy.close(); return }
////////////////        val bitmap = imageProxy.toBitmap()
////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////////////        imageProxy.close()
////////////////
////////////////        val detections = detector.detect(rotated)
////////////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
////////////////        runOnUiThread { binding.overlayView.setResults(output) }
////////////////    }
////////////////
////////////////    private fun processSelectedVideo(uri: Uri) {
////////////////        tracker.reset()
////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////        binding.processingOverlay.visibility = View.VISIBLE
////////////////        binding.btnRecord.isEnabled = false
////////////////
////////////////        Thread {
////////////////            val retriever = MediaMetadataRetriever()
////////////////            try {
////////////////                retriever.setDataSource(this, uri)
////////////////                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
////////////////                var t = 0L
////////////////                while (t < durationMs) {
////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
////////////////                    frame?.let {
////////////////                        // Detection on original frame
////////////////                        val detections = detector.detect(it)
////////////////                        val output = tracker.update(detections, t)
////////////////
////////////////                        runOnUiThread {
////////////////                            binding.videoFrameView.setImageBitmap(it)
////////////////                            binding.overlayView.setResults(output)
////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////////////                        }
////////////////                    }
////////////////                    t += 100L
////////////////                    Thread.sleep(33) // ~30 FPS feel
////////////////                }
////////////////                runOnUiThread {
////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////                    binding.btnRecord.isEnabled = true
////////////////                    showFinalScore()
////////////////                }
////////////////            } catch (e: Exception) { Log.e("BowlingCV", "Video Error", e) }
////////////////            finally { retriever.release() }
////////////////        }.start()
////////////////    }
////////////////
////////////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
////////////////
////////////////    private fun startRecording() {
////////////////        val vc = videoCapture ?: return
////////////////        tracker.reset()
////////////////        val outputFile = File(getExternalFilesDir(null), "bowling_${System.currentTimeMillis()}.mp4")
////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////////////
////////////////        recording = vc.output.prepareRecording(this, outputOptions).start(ContextCompat.getMainExecutor(this)) { event ->
////////////////            if (event is VideoRecordEvent.Start) {
////////////////                isRecording = true
////////////////                binding.btnRecord.text = "Stop Recording"
////////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////////////            } else if (event is VideoRecordEvent.Finalize) {
////////////////                isRecording = false
////////////////                binding.btnRecord.text = "Start Recording"
////////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////                showFinalScore()
////////////////            }
////////////////        }
////////////////    }
////////////////
////////////////    private fun stopRecording() { recording?.stop(); recording = null }
////////////////
////////////////    private fun showFinalScore() {
////////////////        val lastOutput = tracker.getLastOutput() ?: return
////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
////////////////    }
////////////////
////////////////    private fun resetSession() {
////////////////        tracker.reset()
////////////////        binding.overlayView.clear()
////////////////        binding.videoFrameView.setImageDrawable(null)
////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////        binding.processingOverlay.visibility = View.GONE
////////////////    }
////////////////
////////////////    private fun pickVideo() {
////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////////////        videoPickerLauncher.launch(intent)
////////////////    }
////////////////
////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////////////        if (degrees == 0f) return bitmap
////////////////        val matrix = Matrix().apply { postRotate(degrees) }
////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////////////    }
////////////////
////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////////////    }
////////////////
////////////////    companion object {
////////////////        private const val REQUEST_CODE = 10
////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////////////    }
////////////////}
//////////////
//////////////
//////////////package com.dsai352.cv_bonus
//////////////
//////////////import android.Manifest
//////////////import android.content.Intent
//////////////import android.content.pm.PackageManager
//////////////import android.graphics.Bitmap
//////////////import android.graphics.Matrix
//////////////import android.media.MediaMetadataRetriever
//////////////import android.net.Uri
//////////////import android.os.Bundle
//////////////import android.os.SystemClock
//////////////import android.provider.MediaStore
//////////////import android.util.Log
//////////////import android.view.View
//////////////import androidx.activity.result.contract.ActivityResultContracts
//////////////import androidx.appcompat.app.AppCompatActivity
//////////////import androidx.camera.core.*
//////////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////////import androidx.camera.video.*
//////////////import androidx.core.app.ActivityCompat
//////////////import androidx.core.content.ContextCompat
//////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////////import java.io.File
//////////////import java.util.concurrent.ExecutorService
//////////////import java.util.concurrent.Executors
//////////////
//////////////class MainActivity : AppCompatActivity() {
//////////////
//////////////    private lateinit var binding: ActivityMainBinding
//////////////    private lateinit var detector: Detector
//////////////    private lateinit var tracker: BowlingTracker
//////////////    private lateinit var cameraExecutor: ExecutorService
//////////////
//////////////    private var isRecording = false
//////////////    private var recording: Recording? = null
//////////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////////    private var isLiveMode = true
//////////////
//////////////    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//////////////        if (result.resultCode == RESULT_OK) {
//////////////            val uri: Uri? = result.data?.data
//////////////            uri?.let { processSelectedVideo(it) }
//////////////        }
//////////////    }
//////////////
//////////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////////        super.onCreate(savedInstanceState)
//////////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////////        setContentView(binding.root)
//////////////
//////////////        detector = Detector(this)
//////////////        tracker = BowlingTracker()
//////////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////////
//////////////        if (allPermissionsGranted()) startCamera()
//////////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////////
//////////////        setupButtons()
//////////////    }
//////////////
//////////////    private fun setupButtons() {
//////////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
//////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
//////////////        binding.btnReset.setOnClickListener { resetSession() }
//////////////        switchToLiveMode()
//////////////    }
//////////////
//////////////    private fun switchToLiveMode() {
//////////////        isLiveMode = true
//////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////        binding.previewView.visibility = View.VISIBLE
//////////////        binding.videoFrameView.visibility = View.GONE
//////////////        binding.btnRecord.text = "Start Recording"
//////////////        tracker.reset()
//////////////    }
//////////////
//////////////    private fun switchToUploadMode() {
//////////////        isLiveMode = false
//////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////        binding.previewView.visibility = View.GONE
//////////////        binding.videoFrameView.visibility = View.VISIBLE
//////////////        binding.btnRecord.text = "Upload Video"
//////////////        tracker.reset()
//////////////    }
//////////////
//////////////    private fun startCamera() {
//////////////        detector.setup()
//////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////////        cameraProviderFuture.addListener({
//////////////            val cameraProvider = cameraProviderFuture.get()
//////////////            val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }
//////////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////////                .build()
//////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////////
//////////////            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
//////////////            videoCapture = VideoCapture.withOutput(recorder)
//////////////
//////////////            try {
//////////////                cameraProvider.unbindAll()
//////////////                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer, videoCapture)
//////////////            } catch (e: Exception) { Log.e("BowlingCV", "Camera bind failed", e) }
//////////////        }, ContextCompat.getMainExecutor(this))
//////////////    }
//////////////
//////////////    private fun processFrame(imageProxy: ImageProxy) {
//////////////        if (!isLiveMode) { imageProxy.close(); return }
//////////////        val bitmap = imageProxy.toBitmap()
//////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////////        imageProxy.close()
//////////////
//////////////        val detections = detector.detect(rotated)
//////////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
//////////////        runOnUiThread { binding.overlayView.setResults(output) }
//////////////    }
//////////////
//////////////    private fun processSelectedVideo(uri: Uri) {
//////////////        tracker.reset()
//////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////        binding.processingOverlay.visibility = View.VISIBLE
//////////////        binding.btnRecord.isEnabled = false
//////////////
//////////////        Thread {
//////////////            val retriever = MediaMetadataRetriever()
//////////////            try {
//////////////                retriever.setDataSource(this, uri)
//////////////                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
//////////////                var t = 0L
//////////////                val stepMs = 100L
//////////////
//////////////                while (t < durationMs) {
//////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
//////////////                    frame?.let {
//////////////                        val detections = detector.detect(it)
//////////////                        val output = tracker.update(detections, t)
//////////////
//////////////                        runOnUiThread {
//////////////                            binding.videoFrameView.setImageBitmap(it)
//////////////                            binding.overlayView.setResults(output)
//////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
//////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////////                        }
//////////////                    }
//////////////                    t += stepMs
//////////////                    Thread.sleep(30)
//////////////                }
//////////////                runOnUiThread {
//////////////                    binding.processingOverlay.visibility = View.GONE
//////////////                    binding.btnRecord.isEnabled = true
//////////////                    showFinalScore()
//////////////                }
//////////////            } catch (e: Exception) { Log.e("BowlingCV", "Video Error: ${e.message}") }
//////////////            finally { retriever.release() }
//////////////        }.start()
//////////////    }
//////////////
//////////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
//////////////
//////////////    private fun startRecording() {
//////////////        val vc = videoCapture ?: return
//////////////        tracker.reset()
//////////////        val outputFile = File(getExternalFilesDir(null), "bowling_${System.currentTimeMillis()}.mp4")
//////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////////
//////////////        recording = vc.output.prepareRecording(this, outputOptions).start(ContextCompat.getMainExecutor(this)) { event ->
//////////////            if (event is VideoRecordEvent.Start) {
//////////////                isRecording = true
//////////////                binding.btnRecord.text = "Stop Recording"
//////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////////            } else if (event is VideoRecordEvent.Finalize) {
//////////////                isRecording = false
//////////////                binding.btnRecord.text = "Start Recording"
//////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////                showFinalScore()
//////////////            }
//////////////        }
//////////////    }
//////////////
//////////////    private fun stopRecording() { recording?.stop(); recording = null }
//////////////
//////////////    private fun showFinalScore() {
//////////////        val lastOutput = tracker.getLastOutput() ?: return
//////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////////    }
//////////////
//////////////    private fun resetSession() {
//////////////        tracker.reset()
//////////////        binding.overlayView.clear()
//////////////        binding.videoFrameView.setImageDrawable(null)
//////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////        binding.processingOverlay.visibility = View.GONE
//////////////        binding.btnRecord.isEnabled = true
//////////////    }
//////////////
//////////////    private fun pickVideo() {
//////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////////        videoPickerLauncher.launch(intent)
//////////////    }
//////////////
//////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////////        if (degrees == 0f) return bitmap
//////////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////////    }
//////////////
//////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////////    }
//////////////
//////////////    companion object {
//////////////        private const val REQUEST_CODE = 10
//////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////////    }
//////////////}
////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.Manifest
//////////////////import android.content.Intent
//////////////////import android.content.pm.PackageManager
//////////////////import android.graphics.Bitmap
//////////////////import android.graphics.Matrix
//////////////////import android.media.MediaMetadataRetriever
//////////////////import android.net.Uri
//////////////////import android.os.Bundle
//////////////////import android.os.SystemClock
//////////////////import android.provider.MediaStore
//////////////////import android.util.Log
//////////////////import android.view.View
//////////////////import android.widget.Toast
//////////////////import androidx.activity.result.contract.ActivityResultContracts
//////////////////import androidx.appcompat.app.AppCompatActivity
//////////////////import androidx.camera.core.*
//////////////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////////////import androidx.camera.video.*
//////////////////import androidx.core.app.ActivityCompat
//////////////////import androidx.core.content.ContextCompat
//////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////////////import java.io.File
//////////////////import java.text.SimpleDateFormat
//////////////////import java.util.*
//////////////////import java.util.concurrent.ExecutorService
//////////////////import java.util.concurrent.Executors
//////////////////
//////////////////class MainActivity : AppCompatActivity() {
//////////////////
//////////////////    private lateinit var binding: ActivityMainBinding
//////////////////    private lateinit var detector: Detector
//////////////////    private lateinit var tracker: BowlingTracker
//////////////////    private lateinit var cameraExecutor: ExecutorService
//////////////////
//////////////////    private var isRecording = false
//////////////////    private var recording: Recording? = null
//////////////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////////////    private var recordingStartMs = 0L
//////////////////    private var isLiveMode = true
//////////////////
//////////////////    private val videoPickerLauncher =
//////////////////        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//////////////////            if (result.resultCode == RESULT_OK) {
//////////////////                val uri: Uri? = result.data?.data
//////////////////                uri?.let { processSelectedVideo(it) }
//////////////////            }
//////////////////        }
//////////////////
//////////////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////////////        super.onCreate(savedInstanceState)
//////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////////////        setContentView(binding.root)
//////////////////
//////////////////        detector = Detector(this)
//////////////////        tracker  = BowlingTracker()
//////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////////////
//////////////////        if (allPermissionsGranted()) {
//////////////////            startCamera()
//////////////////        } else {
//////////////////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////////////        }
//////////////////
//////////////////        setupButtons()
//////////////////    }
//////////////////
//////////////////    override fun onDestroy() {
//////////////////        super.onDestroy()
//////////////////        detector.close()
//////////////////        cameraExecutor.shutdown()
//////////////////    }
//////////////////
//////////////////    private fun setupButtons() {
//////////////////        binding.btnModeLive.setOnClickListener   { switchToLiveMode() }
//////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////////////
//////////////////        binding.btnRecord.setOnClickListener {
//////////////////            if (isLiveMode) toggleRecording()
//////////////////            else pickVideo()
//////////////////        }
//////////////////
//////////////////        binding.btnReset.setOnClickListener { resetSession() }
//////////////////        switchToLiveMode()
//////////////////    }
//////////////////
//////////////////    private fun switchToLiveMode() {
//////////////////        isLiveMode = true
//////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////        binding.btnRecord.text = "Start Recording"
//////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////        binding.previewView.visibility = View.VISIBLE
//////////////////    }
//////////////////
//////////////////    private fun switchToUploadMode() {
//////////////////        isLiveMode = false
//////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////////        if (isRecording) stopRecording()
//////////////////        binding.btnRecord.text = "Upload Video"
//////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////////        // Ben-khaby el-camera preview f-el-upload 3shan n-show results el-video
//////////////////        binding.previewView.visibility = View.INVISIBLE
//////////////////    }
//////////////////
//////////////////    private fun startCamera() {
//////////////////        detector.setup()
//////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////////////        cameraProviderFuture.addListener({
//////////////////            val cameraProvider = cameraProviderFuture.get()
//////////////////
//////////////////            val preview = Preview.Builder().build().also {
//////////////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
//////////////////            }
//////////////////
//////////////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////////////                .build()
//////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////////////
//////////////////            val recorder = Recorder.Builder()
//////////////////                .setQualitySelector(QualitySelector.from(Quality.HD))
//////////////////                .build()
//////////////////            videoCapture = VideoCapture.withOutput(recorder)
//////////////////
//////////////////            try {
//////////////////                cameraProvider.unbindAll()
//////////////////                cameraProvider.bindToLifecycle(
//////////////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
//////////////////                    preview, imageAnalyzer, videoCapture
//////////////////                )
//////////////////            } catch (e: Exception) {
//////////////////                Log.e(TAG, "Camera bind failed", e)
//////////////////            }
//////////////////        }, ContextCompat.getMainExecutor(this))
//////////////////    }
//////////////////
//////////////////    private fun processFrame(imageProxy: ImageProxy) {
//////////////////        if (!isLiveMode) {
//////////////////            imageProxy.close()
//////////////////            return
//////////////////        }
//////////////////
//////////////////        val bitmap  = imageProxy.toBitmap()
//////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////////////        imageProxy.close()
//////////////////
//////////////////        val detections = detector.detect(rotated)
//////////////////        val output     = tracker.update(detections, SystemClock.elapsedRealtime())
//////////////////
//////////////////        runOnUiThread {
//////////////////            // SYNC FIX: OverlayView now handles the scaling from normalized results
//////////////////            binding.overlayView.setResults(output)
//////////////////        }
//////////////////    }
//////////////////
//////////////////    private fun toggleRecording() {
//////////////////        if (!isRecording) startRecording() else stopRecording()
//////////////////    }
//////////////////
//////////////////    private fun startRecording() {
//////////////////        val vc = videoCapture ?: return
//////////////////        tracker.reset()
//////////////////        recordingStartMs = SystemClock.elapsedRealtime()
//////////////////
//////////////////        val outputFile = File(
//////////////////            getExternalFilesDir(null),
//////////////////            "bowling_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
//////////////////        )
//////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////////////
//////////////////        recording = vc.output
//////////////////            .prepareRecording(this, outputOptions)
//////////////////            .start(ContextCompat.getMainExecutor(this)) { event ->
//////////////////                when (event) {
//////////////////                    is VideoRecordEvent.Start -> {
//////////////////                        isRecording = true
//////////////////                        binding.btnRecord.text = "Stop Recording"
//////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////////////                    }
//////////////////                    is VideoRecordEvent.Finalize -> {
//////////////////                        isRecording = false
//////////////////                        binding.btnRecord.text = "Start Recording"
//////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////////                        showFinalScore()
//////////////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
//////////////////                    }
//////////////////                }
//////////////////            }
//////////////////    }
//////////////////
//////////////////    private fun stopRecording() {
//////////////////        recording?.stop()
//////////////////        recording = null
//////////////////    }
//////////////////
//////////////////    private fun pickVideo() {
//////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////////////        videoPickerLauncher.launch(intent)
//////////////////    }
//////////////////
//////////////////    private fun processSelectedVideo(uri: Uri) {
//////////////////        tracker.reset()
//////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////        binding.processingOverlay.visibility = View.VISIBLE
//////////////////        binding.btnRecord.isEnabled = false
//////////////////
//////////////////        Thread {
//////////////////            val retriever = MediaMetadataRetriever()
//////////////////            try {
//////////////////                retriever.setDataSource(this, uri)
//////////////////                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
//////////////////                val durationMs  = durationStr?.toLong() ?: 0L
//////////////////
//////////////////                if (durationMs == 0L) {
//////////////////                    runOnUiThread {
//////////////////                        binding.processingOverlay.visibility = View.GONE
//////////////////                        binding.btnRecord.isEnabled = true
//////////////////                    }
//////////////////                    return@Thread
//////////////////                }
//////////////////
//////////////////                val stepMs = 150L
//////////////////                var t = 0L
//////////////////                while (t < durationMs) {
//////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
//////////////////                    frame?.let {
//////////////////                        val detections = detector.detect(it)
//////////////////                        val output     = tracker.update(detections, t)
//////////////////
//////////////////                        runOnUiThread {
//////////////////                            binding.overlayView.setResults(output)
//////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
//////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////////////                        }
//////////////////                    }
//////////////////                    t += stepMs
//////////////////                }
//////////////////
//////////////////                runOnUiThread {
//////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////                    binding.btnRecord.isEnabled = true
//////////////////                    showFinalScore()
//////////////////                }
//////////////////            } catch (e: Exception) {
//////////////////                Log.e(TAG, "Video error", e)
//////////////////                runOnUiThread {
//////////////////                    binding.processingOverlay.visibility = View.GONE
//////////////////                    binding.btnRecord.isEnabled = true
//////////////////                }
//////////////////            } finally {
//////////////////                retriever.release()
//////////////////            }
//////////////////        }.start()
//////////////////    }
//////////////////
//////////////////    private fun showFinalScore() {
//////////////////        val lastOutput = tracker.getLastOutput() ?: return
//////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////////////    }
//////////////////
//////////////////    private fun resetSession() {
//////////////////        if (isRecording) stopRecording()
//////////////////        tracker.reset()
//////////////////        binding.overlayView.clear()
//////////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////////        binding.processingOverlay.visibility = View.GONE
//////////////////        binding.btnRecord.isEnabled = true
//////////////////    }
//////////////////
//////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////////////        if (degrees == 0f) return bitmap
//////////////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////////////    }
//////////////////
//////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////////////    }
//////////////////
//////////////////    companion object {
//////////////////        private const val TAG = "BowlingCV"
//////////////////        private const val REQUEST_CODE = 10
//////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////////////    }
//////////////////}
////////////////
////////////////package com.dsai352.cv_bonus
////////////////
////////////////import android.Manifest
////////////////import android.content.Intent
////////////////import android.content.pm.PackageManager
////////////////import android.graphics.Bitmap
////////////////import android.graphics.Matrix
////////////////import android.media.MediaMetadataRetriever
////////////////import android.net.Uri
////////////////import android.os.Bundle
////////////////import android.os.SystemClock
////////////////import android.provider.MediaStore
////////////////import android.util.Log
////////////////import android.view.View
////////////////import android.widget.Toast
////////////////import androidx.activity.result.contract.ActivityResultContracts
////////////////import androidx.appcompat.app.AppCompatActivity
////////////////import androidx.camera.core.*
////////////////import androidx.camera.lifecycle.ProcessCameraProvider
////////////////import androidx.camera.video.*
////////////////import androidx.core.app.ActivityCompat
////////////////import androidx.core.content.ContextCompat
////////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////////////import java.io.File
////////////////import java.text.SimpleDateFormat
////////////////import java.util.*
////////////////import java.util.concurrent.ExecutorService
////////////////import java.util.concurrent.Executors
////////////////
////////////////class MainActivity : AppCompatActivity() {
////////////////
////////////////    private lateinit var binding: ActivityMainBinding
////////////////    private lateinit var detector: Detector
////////////////    private lateinit var tracker: BowlingTracker
////////////////    private lateinit var cameraExecutor: ExecutorService
////////////////
////////////////    private var isRecording = false
////////////////    private var recording: Recording? = null
////////////////    private var videoCapture: VideoCapture<Recorder>? = null
////////////////    private var recordingStartMs = 0L
////////////////    private var isLiveMode = true
////////////////
////////////////    private val videoPickerLauncher =
////////////////        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
////////////////            if (result.resultCode == RESULT_OK) {
////////////////                val uri: Uri? = result.data?.data
////////////////                uri?.let { processSelectedVideo(it) }
////////////////            }
////////////////        }
////////////////
////////////////    override fun onCreate(savedInstanceState: Bundle?) {
////////////////        super.onCreate(savedInstanceState)
////////////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////////////        setContentView(binding.root)
////////////////
////////////////        detector = Detector(this)
////////////////        tracker  = BowlingTracker()
////////////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////////////
////////////////        if (allPermissionsGranted()) {
////////////////            startCamera()
////////////////        } else {
////////////////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////////////        }
////////////////
////////////////        setupButtons()
////////////////    }
////////////////
////////////////    override fun onDestroy() {
////////////////        super.onDestroy()
////////////////        detector.close()
////////////////        cameraExecutor.shutdown()
////////////////    }
////////////////
////////////////    private fun setupButtons() {
////////////////        binding.btnModeLive.setOnClickListener   { switchToLiveMode() }
////////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////////////
////////////////        binding.btnRecord.setOnClickListener {
////////////////            if (isLiveMode) toggleRecording()
////////////////            else pickVideo()
////////////////        }
////////////////
////////////////        binding.btnReset.setOnClickListener { resetSession() }
////////////////        switchToLiveMode()
////////////////    }
////////////////
////////////////    private fun switchToLiveMode() {
////////////////        isLiveMode = true
////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////        binding.btnRecord.text = "Start Recording"
////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////
////////////////        // Switch views
////////////////        binding.previewView.visibility = View.VISIBLE
////////////////        binding.videoFrameView.visibility = View.GONE
////////////////    }
////////////////
////////////////    private fun switchToUploadMode() {
////////////////        isLiveMode = false
////////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////        binding.btnModeLive.backgroundTintList   = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////////
////////////////        if (isRecording) stopRecording()
////////////////
////////////////        binding.btnRecord.text = "Upload Video"
////////////////        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////////
////////////////        // Switch views
////////////////        binding.previewView.visibility = View.INVISIBLE
////////////////        binding.videoFrameView.visibility = View.VISIBLE
////////////////    }
////////////////
////////////////    private fun startCamera() {
////////////////        detector.setup()
////////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////////////        cameraProviderFuture.addListener({
////////////////            val cameraProvider = cameraProviderFuture.get()
////////////////
////////////////            val preview = Preview.Builder().build().also {
////////////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
////////////////            }
////////////////
////////////////            val imageAnalyzer = ImageAnalysis.Builder()
////////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////////////                .build()
////////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////////////
////////////////            val recorder = Recorder.Builder()
////////////////                .setQualitySelector(QualitySelector.from(Quality.HD))
////////////////                .build()
////////////////            videoCapture = VideoCapture.withOutput(recorder)
////////////////
////////////////            try {
////////////////                cameraProvider.unbindAll()
////////////////                cameraProvider.bindToLifecycle(
////////////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
////////////////                    preview, imageAnalyzer, videoCapture
////////////////                )
////////////////            } catch (e: Exception) {
////////////////                Log.e(TAG, "Camera bind failed", e)
////////////////            }
////////////////        }, ContextCompat.getMainExecutor(this))
////////////////    }
////////////////
////////////////    private fun processFrame(imageProxy: ImageProxy) {
////////////////        if (!isLiveMode) {
////////////////            imageProxy.close()
////////////////            return
////////////////        }
////////////////
////////////////        val bitmap  = imageProxy.toBitmap()
////////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////////////        imageProxy.close()
////////////////
////////////////        val detections = detector.detect(rotated)
////////////////        val output     = tracker.update(detections, SystemClock.elapsedRealtime())
////////////////
////////////////        runOnUiThread {
////////////////            binding.overlayView.setResults(output)
////////////////        }
////////////////    }
////////////////
////////////////    private fun toggleRecording() {
////////////////        if (!isRecording) startRecording() else stopRecording()
////////////////    }
////////////////
////////////////    private fun startRecording() {
////////////////        val vc = videoCapture ?: return
////////////////        tracker.reset()
////////////////        recordingStartMs = SystemClock.elapsedRealtime()
////////////////
////////////////        val outputFile = File(
////////////////            getExternalFilesDir(null),
////////////////            "bowling_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
////////////////        )
////////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////////////
////////////////        recording = vc.output
////////////////            .prepareRecording(this, outputOptions)
////////////////            .start(ContextCompat.getMainExecutor(this)) { event ->
////////////////                when (event) {
////////////////                    is VideoRecordEvent.Start -> {
////////////////                        isRecording = true
////////////////                        binding.btnRecord.text = "Stop Recording"
////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////////////                    }
////////////////                    is VideoRecordEvent.Finalize -> {
////////////////                        isRecording = false
////////////////                        binding.btnRecord.text = "Start Recording"
////////////////                        binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////////                        showFinalScore()
////////////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
////////////////                    }
////////////////                }
////////////////            }
////////////////    }
////////////////
////////////////    private fun stopRecording() {
////////////////        recording?.stop()
////////////////        recording = null
////////////////    }
////////////////
////////////////    private fun pickVideo() {
////////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////////////        videoPickerLauncher.launch(intent)
////////////////    }
////////////////
////////////////    private fun processSelectedVideo(uri: Uri) {
////////////////        tracker.reset()
////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////        binding.processingOverlay.visibility = View.VISIBLE
////////////////        binding.btnRecord.isEnabled = false
////////////////
////////////////        Thread {
////////////////            val retriever = MediaMetadataRetriever()
////////////////            try {
////////////////                retriever.setDataSource(this, uri)
////////////////                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
////////////////                val durationMs  = durationStr?.toLong() ?: 0L
////////////////
////////////////                if (durationMs == 0L) {
////////////////                    runOnUiThread {
////////////////                        binding.processingOverlay.visibility = View.GONE
////////////////                        binding.btnRecord.isEnabled = true
////////////////                    }
////////////////                    return@Thread
////////////////                }
////////////////
////////////////                // Step 100ms for smoother visual playback
////////////////                val stepMs = 100L
////////////////                var t = 0L
////////////////                while (t < durationMs) {
////////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
////////////////
////////////////                    frame?.let {
////////////////                        val detections = detector.detect(it)
////////////////                        val output     = tracker.update(detections, t)
////////////////
////////////////                        runOnUiThread {
////////////////                            // Update the ImageView with the current frame
////////////////                            binding.videoFrameView.setImageBitmap(it)
////////////////                            // Update the Overlay with detections/path
////////////////                            binding.overlayView.setResults(output)
////////////////
////////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
////////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////////////                        }
////////////////                    }
////////////////
////////////////                    // Artificial delay to mimic video playback speed (Adjust as needed)
////////////////                    Thread.sleep(40)
////////////////                    t += stepMs
////////////////                }
////////////////
////////////////                runOnUiThread {
////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////                    binding.btnRecord.isEnabled = true
////////////////                    showFinalScore()
////////////////                }
////////////////            } catch (e: Exception) {
////////////////                Log.e(TAG, "Video error", e)
////////////////                runOnUiThread {
////////////////                    binding.processingOverlay.visibility = View.GONE
////////////////                    binding.btnRecord.isEnabled = true
////////////////                }
////////////////            } finally {
////////////////                retriever.release()
////////////////            }
////////////////        }.start()
////////////////    }
////////////////
////////////////    private fun showFinalScore() {
////////////////        val lastOutput = tracker.getLastOutput() ?: return
////////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
////////////////    }
////////////////
////////////////    private fun resetSession() {
////////////////        if (isRecording) stopRecording()
////////////////        tracker.reset()
////////////////        binding.overlayView.clear()
////////////////        binding.videoFrameView.setImageDrawable(null)
////////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////////        binding.processingOverlay.visibility = View.GONE
////////////////        binding.btnRecord.isEnabled = true
////////////////    }
////////////////
////////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////////////        if (degrees == 0f) return bitmap
////////////////        val matrix = Matrix().apply { postRotate(degrees) }
////////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////////////    }
////////////////
////////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////////////    }
////////////////
////////////////    companion object {
////////////////        private const val TAG = "BowlingCV"
////////////////        private const val REQUEST_CODE = 10
////////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////////////    }
////////////////}
//////////////
//////////////
//////////////package com.dsai352.cv_bonus
//////////////
//////////////import android.Manifest
//////////////import android.content.Intent
//////////////import android.content.pm.PackageManager
//////////////import android.graphics.Bitmap
//////////////import android.graphics.Matrix
//////////////import android.media.MediaMetadataRetriever
//////////////import android.net.Uri
//////////////import android.os.Bundle
//////////////import android.os.SystemClock
//////////////import android.provider.MediaStore
//////////////import android.util.Log
//////////////import android.view.View
//////////////import androidx.activity.result.contract.ActivityResultContracts
//////////////import androidx.appcompat.app.AppCompatActivity
//////////////import androidx.camera.core.*
//////////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////////import androidx.camera.video.*
//////////////import androidx.core.app.ActivityCompat
//////////////import androidx.core.content.ContextCompat
//////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////////import java.io.File
//////////////import java.text.SimpleDateFormat
//////////////import java.util.*
//////////////import java.util.concurrent.ExecutorService
//////////////import java.util.concurrent.Executors
//////////////
//////////////class MainActivity : AppCompatActivity() {
//////////////
//////////////    private lateinit var binding: ActivityMainBinding
//////////////    private lateinit var detector: Detector
//////////////    private lateinit var tracker: BowlingTracker
//////////////    private lateinit var cameraExecutor: ExecutorService
//////////////
//////////////    private var isRecording = false
//////////////    private var recording: Recording? = null
//////////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////////    private var isLiveMode = true
//////////////
//////////////    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//////////////        if (result.resultCode == RESULT_OK) {
//////////////            val uri: Uri? = result.data?.data
//////////////            uri?.let { processSelectedVideo(it) }
//////////////        }
//////////////    }
//////////////
//////////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////////        super.onCreate(savedInstanceState)
//////////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////////        setContentView(binding.root)
//////////////
//////////////        detector = Detector(this)
//////////////        tracker = BowlingTracker()
//////////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////////
//////////////        if (allPermissionsGranted()) startCamera()
//////////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////////
//////////////        setupButtons()
//////////////    }
//////////////
//////////////    private fun setupButtons() {
//////////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
//////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
//////////////        binding.btnReset.setOnClickListener { resetSession() }
//////////////        switchToLiveMode()
//////////////    }
//////////////
//////////////    private fun switchToLiveMode() {
//////////////        isLiveMode = true
//////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////        binding.previewView.visibility = View.VISIBLE
//////////////        binding.videoFrameView.visibility = View.GONE
//////////////        binding.btnRecord.text = "Start Recording"
//////////////    }
//////////////
//////////////    private fun switchToUploadMode() {
//////////////        isLiveMode = false
//////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////////        binding.previewView.visibility = View.GONE
//////////////        binding.videoFrameView.visibility = View.VISIBLE
//////////////        binding.btnRecord.text = "Upload Video"
//////////////    }
//////////////
//////////////    private fun startCamera() {
//////////////        detector.setup()
//////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////////        cameraProviderFuture.addListener({
//////////////            val cameraProvider = cameraProviderFuture.get()
//////////////            val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }
//////////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////////                .build()
//////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////////
//////////////            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
//////////////            videoCapture = VideoCapture.withOutput(recorder)
//////////////
//////////////            try {
//////////////                cameraProvider.unbindAll()
//////////////                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer, videoCapture)
//////////////            } catch (e: Exception) { Log.e("BowlingCV", "Camera bind failed", e) }
//////////////        }, ContextCompat.getMainExecutor(this))
//////////////    }
//////////////
//////////////    private fun processFrame(imageProxy: ImageProxy) {
//////////////        if (!isLiveMode) { imageProxy.close(); return }
//////////////        val bitmap = imageProxy.toBitmap()
//////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////////        imageProxy.close()
//////////////
//////////////        val detections = detector.detect(rotated)
//////////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
//////////////        runOnUiThread { binding.overlayView.setResults(output) }
//////////////    }
//////////////
//////////////    private fun processSelectedVideo(uri: Uri) {
//////////////        tracker.reset()
//////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////        binding.processingOverlay.visibility = View.VISIBLE
//////////////        binding.btnRecord.isEnabled = false
//////////////
//////////////        Thread {
//////////////            val retriever = MediaMetadataRetriever()
//////////////            try {
//////////////                retriever.setDataSource(this, uri)
//////////////                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
//////////////                var t = 0L
//////////////                while (t < durationMs) {
//////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
//////////////                    frame?.let {
//////////////                        // Detection on original frame
//////////////                        val detections = detector.detect(it)
//////////////                        val output = tracker.update(detections, t)
//////////////
//////////////                        runOnUiThread {
//////////////                            binding.videoFrameView.setImageBitmap(it)
//////////////                            binding.overlayView.setResults(output)
//////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
//////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////////                        }
//////////////                    }
//////////////                    t += 100L
//////////////                    Thread.sleep(33) // ~30 FPS feel
//////////////                }
//////////////                runOnUiThread {
//////////////                    binding.processingOverlay.visibility = View.GONE
//////////////                    binding.btnRecord.isEnabled = true
//////////////                    showFinalScore()
//////////////                }
//////////////            } catch (e: Exception) { Log.e("BowlingCV", "Video Error", e) }
//////////////            finally { retriever.release() }
//////////////        }.start()
//////////////    }
//////////////
//////////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
//////////////
//////////////    private fun startRecording() {
//////////////        val vc = videoCapture ?: return
//////////////        tracker.reset()
//////////////        val outputFile = File(getExternalFilesDir(null), "bowling_${System.currentTimeMillis()}.mp4")
//////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////////
//////////////        recording = vc.output.prepareRecording(this, outputOptions).start(ContextCompat.getMainExecutor(this)) { event ->
//////////////            if (event is VideoRecordEvent.Start) {
//////////////                isRecording = true
//////////////                binding.btnRecord.text = "Stop Recording"
//////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////////            } else if (event is VideoRecordEvent.Finalize) {
//////////////                isRecording = false
//////////////                binding.btnRecord.text = "Start Recording"
//////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////////                showFinalScore()
//////////////            }
//////////////        }
//////////////    }
//////////////
//////////////    private fun stopRecording() { recording?.stop(); recording = null }
//////////////
//////////////    private fun showFinalScore() {
//////////////        val lastOutput = tracker.getLastOutput() ?: return
//////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////////    }
//////////////
//////////////    private fun resetSession() {
//////////////        tracker.reset()
//////////////        binding.overlayView.clear()
//////////////        binding.videoFrameView.setImageDrawable(null)
//////////////        binding.finalScoreOverlay.visibility = View.GONE
//////////////        binding.processingOverlay.visibility = View.GONE
//////////////    }
//////////////
//////////////    private fun pickVideo() {
//////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////////        videoPickerLauncher.launch(intent)
//////////////    }
//////////////
//////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////////        if (degrees == 0f) return bitmap
//////////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////////    }
//////////////
//////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////////    }
//////////////
//////////////    companion object {
//////////////        private const val REQUEST_CODE = 10
//////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////////    }
//////////////}
////////////
////////////
////////////package com.dsai352.cv_bonus
////////////
////////////import android.Manifest
////////////import android.content.Intent
////////////import android.content.pm.PackageManager
////////////import android.graphics.Bitmap
////////////import android.graphics.Matrix
////////////import android.media.MediaMetadataRetriever
////////////import android.net.Uri
////////////import android.os.Bundle
////////////import android.os.SystemClock
////////////import android.provider.MediaStore
////////////import android.util.Log
////////////import android.view.View
////////////import androidx.activity.result.contract.ActivityResultContracts
////////////import androidx.appcompat.app.AppCompatActivity
////////////import androidx.camera.core.*
////////////import androidx.camera.lifecycle.ProcessCameraProvider
////////////import androidx.camera.video.*
////////////import androidx.core.app.ActivityCompat
////////////import androidx.core.content.ContextCompat
////////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////////import java.io.File
////////////import java.util.concurrent.ExecutorService
////////////import java.util.concurrent.Executors
////////////
////////////class MainActivity : AppCompatActivity() {
////////////
////////////    private lateinit var binding: ActivityMainBinding
////////////    private lateinit var detector: Detector
////////////    private lateinit var tracker: BowlingTracker
////////////    private lateinit var cameraExecutor: ExecutorService
////////////
////////////    private var isRecording = false
////////////    private var recording: Recording? = null
////////////    private var videoCapture: VideoCapture<Recorder>? = null
////////////    private var isLiveMode = true
////////////
////////////    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
////////////        if (result.resultCode == RESULT_OK) {
////////////            val uri: Uri? = result.data?.data
////////////            uri?.let { processSelectedVideo(it) }
////////////        }
////////////    }
////////////
////////////    override fun onCreate(savedInstanceState: Bundle?) {
////////////        super.onCreate(savedInstanceState)
////////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////////        setContentView(binding.root)
////////////
////////////        detector = Detector(this)
////////////        tracker = BowlingTracker()
////////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////////
////////////        if (allPermissionsGranted()) startCamera()
////////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////////
////////////        setupButtons()
////////////    }
////////////
////////////    private fun setupButtons() {
////////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
////////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
////////////        binding.btnReset.setOnClickListener { resetSession() }
////////////        switchToLiveMode()
////////////    }
////////////
////////////    private fun switchToLiveMode() {
////////////        isLiveMode = true
////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////        binding.previewView.visibility = View.VISIBLE
////////////        binding.videoFrameView.visibility = View.GONE
////////////        binding.btnRecord.text = "Start Recording"
////////////        tracker.reset()
////////////    }
////////////
////////////    private fun switchToUploadMode() {
////////////        isLiveMode = false
////////////        binding.btnModeUpload.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////////        binding.btnModeLive.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////////        binding.previewView.visibility = View.GONE
////////////        binding.videoFrameView.visibility = View.VISIBLE
////////////        binding.btnRecord.text = "Upload Video"
////////////        tracker.reset()
////////////    }
////////////
////////////    private fun startCamera() {
////////////        detector.setup()
////////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////////        cameraProviderFuture.addListener({
////////////            val cameraProvider = cameraProviderFuture.get()
////////////            val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }
////////////            val imageAnalyzer = ImageAnalysis.Builder()
////////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////////                .build()
////////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////////
////////////            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
////////////            videoCapture = VideoCapture.withOutput(recorder)
////////////
////////////            try {
////////////                cameraProvider.unbindAll()
////////////                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer, videoCapture)
////////////            } catch (e: Exception) { Log.e("BowlingCV", "Camera bind failed", e) }
////////////        }, ContextCompat.getMainExecutor(this))
////////////    }
////////////
////////////    private fun processFrame(imageProxy: ImageProxy) {
////////////        if (!isLiveMode) { imageProxy.close(); return }
////////////        val bitmap = imageProxy.toBitmap()
////////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////////        imageProxy.close()
////////////
////////////        val detections = detector.detect(rotated)
////////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
////////////        runOnUiThread { binding.overlayView.setResults(output) }
////////////    }
////////////
////////////    private fun processSelectedVideo(uri: Uri) {
////////////        tracker.reset()
////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////        binding.processingOverlay.visibility = View.VISIBLE
////////////        binding.btnRecord.isEnabled = false
////////////
////////////        Thread {
////////////            val retriever = MediaMetadataRetriever()
////////////            try {
////////////                retriever.setDataSource(this, uri)
////////////                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
////////////                var t = 0L
////////////                val stepMs = 100L
////////////
////////////                while (t < durationMs) {
////////////                    val frame = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
////////////                    frame?.let {
////////////                        val detections = detector.detect(it)
////////////                        val output = tracker.update(detections, t)
////////////
////////////                        runOnUiThread {
////////////                            binding.videoFrameView.setImageBitmap(it)
////////////                            binding.overlayView.setResults(output)
////////////                            binding.progressBar.progress = ((t.toFloat() / durationMs) * 100).toInt()
////////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////////                        }
////////////                    }
////////////                    t += stepMs
////////////                    Thread.sleep(30)
////////////                }
////////////                runOnUiThread {
////////////                    binding.processingOverlay.visibility = View.GONE
////////////                    binding.btnRecord.isEnabled = true
////////////                    showFinalScore()
////////////                }
////////////            } catch (e: Exception) { Log.e("BowlingCV", "Video Error: ${e.message}") }
////////////            finally { retriever.release() }
////////////        }.start()
////////////    }
////////////
////////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
////////////
////////////    private fun startRecording() {
////////////        val vc = videoCapture ?: return
////////////        tracker.reset()
////////////        val outputFile = File(getExternalFilesDir(null), "bowling_${System.currentTimeMillis()}.mp4")
////////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////////
////////////        recording = vc.output.prepareRecording(this, outputOptions).start(ContextCompat.getMainExecutor(this)) { event ->
////////////            if (event is VideoRecordEvent.Start) {
////////////                isRecording = true
////////////                binding.btnRecord.text = "Stop Recording"
////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////////            } else if (event is VideoRecordEvent.Finalize) {
////////////                isRecording = false
////////////                binding.btnRecord.text = "Start Recording"
////////////                binding.btnRecord.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////////                showFinalScore()
////////////            }
////////////        }
////////////    }
////////////
////////////    private fun stopRecording() { recording?.stop(); recording = null }
////////////
////////////    private fun showFinalScore() {
////////////        val lastOutput = tracker.getLastOutput() ?: return
////////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
////////////
////////////        // Fallen pin timestamps
////////////        val fallen = lastOutput.pinStates
////////////            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
////////////            .sortedBy { it.fallOrder }
////////////        if (fallen.isNotEmpty()) {
////////////            val sb = StringBuilder()
////////////            for (pin in fallen) {
////////////                // 1. Ne-7seb el-waqt f-variable barra el-string 3shan el-format may-darabsh
////////////                val formattedTime = "%.1f".format(pin.fallenAtSeconds ?: 0f)
////////////
////////////                // 2. Ne-append el-string mn gher mashakel
////////////                sb.append("Pin #${pin.fallOrder}  →  ${formattedTime}s\n")
////////////            }
////////////            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
////////////            binding.tvFinalTimestamps.visibility = View.VISIBLE
////////////        } else {
////////////            binding.tvFinalTimestamps.visibility = View.GONE
////////////        }
////////////    }
////////////
////////////    private fun resetSession() {
////////////        tracker.reset()
////////////        binding.overlayView.clear()
////////////        binding.videoFrameView.setImageDrawable(null)
////////////        binding.finalScoreOverlay.visibility = View.GONE
////////////        binding.processingOverlay.visibility = View.GONE
////////////        binding.btnRecord.isEnabled = true
////////////    }
////////////
////////////    private fun pickVideo() {
////////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////////        videoPickerLauncher.launch(intent)
////////////    }
////////////
////////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////////        if (degrees == 0f) return bitmap
////////////        val matrix = Matrix().apply { postRotate(degrees) }
////////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////////    }
////////////
////////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////////    }
////////////
////////////    companion object {
////////////        private const val REQUEST_CODE = 10
////////////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////////    }
////////////}
//////////
//////////package com.dsai352.cv_bonus
//////////
//////////import android.Manifest
//////////import android.content.Intent
//////////import android.content.pm.PackageManager
//////////import android.graphics.Bitmap
//////////import android.graphics.Matrix
//////////import android.media.MediaMetadataRetriever
//////////import android.net.Uri
//////////import android.os.Bundle
//////////import android.os.SystemClock
//////////import android.provider.MediaStore
//////////import android.util.Log
//////////import android.view.View
//////////import androidx.activity.result.contract.ActivityResultContracts
//////////import androidx.appcompat.app.AppCompatActivity
//////////import androidx.camera.core.*
//////////import androidx.camera.lifecycle.ProcessCameraProvider
//////////import androidx.camera.video.*
//////////import androidx.core.app.ActivityCompat
//////////import androidx.core.content.ContextCompat
//////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////////import java.io.File
//////////import java.util.concurrent.ExecutorService
//////////import java.util.concurrent.Executors
//////////
//////////class MainActivity : AppCompatActivity() {
//////////
//////////    private lateinit var binding: ActivityMainBinding
//////////    private lateinit var detector: Detector
//////////    private lateinit var tracker: BowlingTracker
//////////    private lateinit var cameraExecutor: ExecutorService
//////////
//////////    private var isRecording = false
//////////    private var recording: Recording? = null
//////////    private var videoCapture: VideoCapture<Recorder>? = null
//////////    private var isLiveMode = true
//////////
//////////    private val videoPickerLauncher = registerForActivityResult(
//////////        ActivityResultContracts.StartActivityForResult()
//////////    ) { result ->
//////////        if (result.resultCode == RESULT_OK) {
//////////            val uri: Uri? = result.data?.data
//////////            uri?.let { processSelectedVideo(it) }
//////////        }
//////////    }
//////////
//////////    override fun onCreate(savedInstanceState: Bundle?) {
//////////        super.onCreate(savedInstanceState)
//////////        binding = ActivityMainBinding.inflate(layoutInflater)
//////////        setContentView(binding.root)
//////////
//////////        detector = Detector(this)
//////////        tracker = BowlingTracker()
//////////        cameraExecutor = Executors.newSingleThreadExecutor()
//////////
//////////        if (allPermissionsGranted()) startCamera()
//////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////////
//////////        setupButtons()
//////////    }
//////////
//////////    override fun onDestroy() {
//////////        super.onDestroy()
//////////        detector.close()
//////////        cameraExecutor.shutdown()
//////////    }
//////////
//////////    private fun setupButtons() {
//////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
//////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
//////////        binding.btnReset.setOnClickListener { resetSession() }
//////////        switchToLiveMode()
//////////    }
//////////
//////////    private fun switchToLiveMode() {
//////////        isLiveMode = true
//////////        binding.btnModeLive.backgroundTintList =
//////////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////        binding.btnModeUpload.backgroundTintList =
//////////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////        binding.previewView.visibility = View.VISIBLE
//////////        binding.videoFrameView.visibility = View.GONE
//////////        binding.btnRecord.text = "START RECORDING"
//////////        tracker.reset()
//////////    }
//////////
//////////    private fun switchToUploadMode() {
//////////        isLiveMode = false
//////////        binding.btnModeUpload.backgroundTintList =
//////////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////////        binding.btnModeLive.backgroundTintList =
//////////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////////        if (isRecording) stopRecording()
//////////        binding.previewView.visibility = View.GONE
//////////        binding.videoFrameView.visibility = View.VISIBLE
//////////        binding.btnRecord.text = "UPLOAD VIDEO"
//////////        tracker.reset()
//////////    }
//////////
//////////    private fun startCamera() {
//////////        detector.setup()
//////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////////        cameraProviderFuture.addListener({
//////////            val cameraProvider = cameraProviderFuture.get()
//////////            val preview = Preview.Builder().build().also {
//////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
//////////            }
//////////            val imageAnalyzer = ImageAnalysis.Builder()
//////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////////                .build()
//////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////////
//////////            val recorder = Recorder.Builder()
//////////                .setQualitySelector(QualitySelector.from(Quality.HD)).build()
//////////            videoCapture = VideoCapture.withOutput(recorder)
//////////
//////////            try {
//////////                cameraProvider.unbindAll()
//////////                cameraProvider.bindToLifecycle(
//////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
//////////                    preview, imageAnalyzer, videoCapture
//////////                )
//////////            } catch (e: Exception) { Log.e(TAG, "Camera bind failed", e) }
//////////        }, ContextCompat.getMainExecutor(this))
//////////    }
//////////
//////////    private fun processFrame(imageProxy: ImageProxy) {
//////////        if (!isLiveMode) { imageProxy.close(); return }
//////////        val bitmap = imageProxy.toBitmap()
//////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////////        imageProxy.close()
//////////
//////////        val detections = detector.detect(rotated)
//////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
//////////        runOnUiThread { binding.overlayView.setResults(output) }
//////////    }
//////////
//////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
//////////
//////////    private fun startRecording() {
//////////        val vc = videoCapture ?: return
//////////        tracker.reset()
//////////        val outputFile = File(
//////////            getExternalFilesDir(null),
//////////            "bowling_${System.currentTimeMillis()}.mp4"
//////////        )
//////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////////
//////////        recording = vc.output.prepareRecording(this, outputOptions)
//////////            .start(ContextCompat.getMainExecutor(this)) { event ->
//////////                when (event) {
//////////                    is VideoRecordEvent.Start -> {
//////////                        isRecording = true
//////////                        binding.btnRecord.text = "STOP RECORDING"
//////////                        binding.btnRecord.backgroundTintList =
//////////                            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////////                    }
//////////                    is VideoRecordEvent.Finalize -> {
//////////                        isRecording = false
//////////                        binding.btnRecord.text = "START RECORDING"
//////////                        binding.btnRecord.backgroundTintList =
//////////                            ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////////                        showFinalScore()
//////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
//////////                    }
//////////                }
//////////            }
//////////    }
//////////
//////////    private fun stopRecording() { recording?.stop(); recording = null }
//////////
//////////    private fun pickVideo() {
//////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////////        videoPickerLauncher.launch(intent)
//////////    }
//////////
//////////    private fun processSelectedVideo(uri: Uri) {
//////////        tracker.reset()
//////////        binding.finalScoreOverlay.visibility = View.GONE
//////////        binding.processingOverlay.visibility = View.VISIBLE
//////////        binding.btnRecord.isEnabled = false
//////////
//////////        Thread {
//////////            val retriever = MediaMetadataRetriever()
//////////            try {
//////////                retriever.setDataSource(this, uri)
//////////                val durationMs =
//////////                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
//////////                        ?.toLong() ?: 0L
//////////                var t = 0L
//////////                val stepMs = 100L
//////////
//////////                while (t < durationMs) {
//////////                    val frame = retriever.getFrameAtTime(
//////////                        t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
//////////                    )
//////////                    frame?.let {
//////////                        val detections = detector.detect(it)
//////////                        val output = tracker.update(detections, t)
//////////                        runOnUiThread {
//////////                            binding.videoFrameView.setImageBitmap(it)
//////////                            binding.overlayView.setResults(output)
//////////                            binding.progressBar.progress =
//////////                                ((t.toFloat() / durationMs) * 100).toInt()
//////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////////                        }
//////////                    }
//////////                    t += stepMs
//////////                    Thread.sleep(30)
//////////                }
//////////                runOnUiThread {
//////////                    binding.processingOverlay.visibility = View.GONE
//////////                    binding.btnRecord.isEnabled = true
//////////                    showFinalScore()
//////////                }
//////////            } catch (e: Exception) {
//////////                Log.e(TAG, "Video Error: ${e.message}")
//////////                runOnUiThread {
//////////                    binding.processingOverlay.visibility = View.GONE
//////////                    binding.btnRecord.isEnabled = true
//////////                }
//////////            } finally {
//////////                retriever.release()
//////////            }
//////////        }.start()
//////////    }
//////////
//////////    private fun showFinalScore() {
//////////        val lastOutput = tracker.getLastOutput() ?: return
//////////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////////        binding.tvFinalPins.text = "Pins: ${lastOutput.totalKnockedDown} knocked down"
//////////
//////////        val fallen = lastOutput.pinStates
//////////            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
//////////            .sortedBy { it.fallOrder }
//////////
//////////        if (fallen.isNotEmpty()) {
//////////            val sb = StringBuilder()
//////////            for (pin in fallen) {
//////////                val t = "%.1f".format(pin.fallenAtSeconds ?: 0f)
//////////                sb.append("Pin #${pin.fallOrder}  →  ${t}s\n")
//////////            }
//////////            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
//////////            binding.tvFinalTimestamps.visibility = View.VISIBLE
//////////        } else {
//////////            binding.tvFinalTimestamps.visibility = View.GONE
//////////        }
//////////    }
//////////
//////////    private fun resetSession() {
//////////        if (isRecording) stopRecording()
//////////        tracker.reset()
//////////        binding.overlayView.clear()
//////////        binding.videoFrameView.setImageDrawable(null)
//////////        binding.finalScoreOverlay.visibility = View.GONE
//////////        binding.processingOverlay.visibility = View.GONE
//////////        binding.btnRecord.isEnabled = true
//////////    }
//////////
//////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////////        if (degrees == 0f) return bitmap
//////////        val matrix = Matrix().apply { postRotate(degrees) }
//////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////////    }
//////////
//////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////////    }
//////////
//////////    companion object {
//////////        private const val TAG = "BowlingCV"
//////////        private const val REQUEST_CODE = 10
//////////        private val REQUIRED_PERMISSIONS =
//////////            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////////    }
//////////}
////////
////////package com.dsai352.cv_bonus
////////
////////import android.Manifest
////////import android.content.Intent
////////import android.content.pm.PackageManager
////////import android.graphics.Bitmap
////////import android.graphics.Matrix
////////import android.media.MediaMetadataRetriever
////////import android.net.Uri
////////import android.os.Bundle
////////import android.os.SystemClock
////////import android.provider.MediaStore
////////import android.util.Log
////////import android.view.View
////////import androidx.activity.result.contract.ActivityResultContracts
////////import androidx.appcompat.app.AppCompatActivity
////////import androidx.camera.core.*
////////import androidx.camera.lifecycle.ProcessCameraProvider
////////import androidx.camera.video.*
////////import androidx.core.app.ActivityCompat
////////import androidx.core.content.ContextCompat
////////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////////import java.io.File
////////import java.util.concurrent.ExecutorService
////////import java.util.concurrent.Executors
////////
////////class MainActivity : AppCompatActivity() {
////////
////////    private lateinit var binding: ActivityMainBinding
////////    private lateinit var detector: Detector
////////    private lateinit var tracker: BowlingTracker
////////    private lateinit var cameraExecutor: ExecutorService
////////
////////    private var isRecording = false
////////    private var recording: Recording? = null
////////    private var videoCapture: VideoCapture<Recorder>? = null
////////    private var isLiveMode = true
////////
////////    private val videoPickerLauncher = registerForActivityResult(
////////        ActivityResultContracts.StartActivityForResult()
////////    ) { result ->
////////        if (result.resultCode == RESULT_OK) {
////////            val uri: Uri? = result.data?.data
////////            uri?.let { processSelectedVideo(it) }
////////        }
////////    }
////////
////////    override fun onCreate(savedInstanceState: Bundle?) {
////////        super.onCreate(savedInstanceState)
////////        binding = ActivityMainBinding.inflate(layoutInflater)
////////        setContentView(binding.root)
////////
////////        detector = Detector(this)
////////        tracker = BowlingTracker()
////////        cameraExecutor = Executors.newSingleThreadExecutor()
////////
////////        if (allPermissionsGranted()) startCamera()
////////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////////
////////        setupButtons()
////////    }
////////
////////    override fun onDestroy() {
////////        super.onDestroy()
////////        detector.close()
////////        cameraExecutor.shutdown()
////////    }
////////
////////    private fun setupButtons() {
////////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
////////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
////////        binding.btnReset.setOnClickListener { resetSession() }
////////        switchToLiveMode()
////////    }
////////
////////    private fun switchToLiveMode() {
////////        isLiveMode = true
////////        binding.btnModeLive.backgroundTintList =
////////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////        binding.btnModeUpload.backgroundTintList =
////////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////        binding.previewView.visibility = View.VISIBLE
////////        binding.videoFrameView.visibility = View.GONE
////////        binding.btnRecord.text = "START RECORDING"
////////        tracker.reset()
////////    }
////////
////////    private fun switchToUploadMode() {
////////        isLiveMode = false
////////        binding.btnModeUpload.backgroundTintList =
////////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////////        binding.btnModeLive.backgroundTintList =
////////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////////        if (isRecording) stopRecording()
////////        binding.previewView.visibility = View.GONE
////////        binding.videoFrameView.visibility = View.VISIBLE
////////        binding.btnRecord.text = "UPLOAD VIDEO"
////////        tracker.reset()
////////    }
////////
////////    private fun startCamera() {
////////        detector.setup()
////////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////////        cameraProviderFuture.addListener({
////////            val cameraProvider = cameraProviderFuture.get()
////////            val preview = Preview.Builder().build().also {
////////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
////////            }
////////            val imageAnalyzer = ImageAnalysis.Builder()
////////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////////                .build()
////////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////////
////////            val recorder = Recorder.Builder()
////////                .setQualitySelector(QualitySelector.from(Quality.HD)).build()
////////            videoCapture = VideoCapture.withOutput(recorder)
////////
////////            try {
////////                cameraProvider.unbindAll()
////////                cameraProvider.bindToLifecycle(
////////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
////////                    preview, imageAnalyzer, videoCapture
////////                )
////////            } catch (e: Exception) { Log.e(TAG, "Camera bind failed", e) }
////////        }, ContextCompat.getMainExecutor(this))
////////    }
////////
////////    private fun processFrame(imageProxy: ImageProxy) {
////////        if (!isLiveMode) { imageProxy.close(); return }
////////        val bitmap = imageProxy.toBitmap()
////////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////////        imageProxy.close()
////////
////////        val detections = detector.detect(rotated)
////////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
////////        runOnUiThread { binding.overlayView.setResults(output) }
////////    }
////////
////////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
////////
////////    private fun startRecording() {
////////        val vc = videoCapture ?: return
////////        tracker.reset()
////////        val outputFile = File(
////////            getExternalFilesDir(null),
////////            "bowling_${System.currentTimeMillis()}.mp4"
////////        )
////////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////////
////////        recording = vc.output.prepareRecording(this, outputOptions)
////////            .start(ContextCompat.getMainExecutor(this)) { event ->
////////                when (event) {
////////                    is VideoRecordEvent.Start -> {
////////                        isRecording = true
////////                        binding.btnRecord.text = "STOP RECORDING"
////////                        binding.btnRecord.backgroundTintList =
////////                            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////////                    }
////////                    is VideoRecordEvent.Finalize -> {
////////                        isRecording = false
////////                        binding.btnRecord.text = "START RECORDING"
////////                        binding.btnRecord.backgroundTintList =
////////                            ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////////                        showFinalScore()
////////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
////////                    }
////////                }
////////            }
////////    }
////////
////////    private fun stopRecording() { recording?.stop(); recording = null }
////////
////////    private fun pickVideo() {
////////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////////        videoPickerLauncher.launch(intent)
////////    }
////////
////////    private fun processSelectedVideo(uri: Uri) {
////////        tracker.reset()
////////        binding.finalScoreOverlay.visibility = View.GONE
////////        binding.processingOverlay.visibility = View.VISIBLE
////////        binding.btnRecord.isEnabled = false
////////
////////        Thread {
////////            val retriever = MediaMetadataRetriever()
////////            try {
////////                retriever.setDataSource(this, uri)
////////                val durationMs =
////////                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
////////                        ?.toLong() ?: 0L
////////                var t = 0L
////////                val stepMs = 100L
////////
////////                while (t < durationMs) {
////////                    val frame = retriever.getFrameAtTime(
////////                        t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
////////                    )
////////                    frame?.let {
////////                        val detections = detector.detect(it)
////////                        val output = tracker.update(detections, t)
////////                        runOnUiThread {
////////                            binding.videoFrameView.setImageBitmap(it)
////////                            binding.overlayView.setResults(output)
////////                            binding.progressBar.progress =
////////                                ((t.toFloat() / durationMs) * 100).toInt()
////////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////////                        }
////////                    }
////////                    t += stepMs
////////                    Thread.sleep(30)
////////                }
////////                runOnUiThread {
////////                    binding.processingOverlay.visibility = View.GONE
////////                    binding.btnRecord.isEnabled = true
////////                    showFinalScore()
////////                }
////////            } catch (e: Exception) {
////////                Log.e(TAG, "Video Error: ${e.message}")
////////                runOnUiThread {
////////                    binding.processingOverlay.visibility = View.GONE
////////                    binding.btnRecord.isEnabled = true
////////                }
////////            } finally {
////////                retriever.release()
////////            }
////////        }.start()
////////    }
////////
////////    private fun showFinalScore() {
////////        val lastOutput = tracker.getLastOutput() ?: return
////////        binding.finalScoreOverlay.visibility = View.VISIBLE
////////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////////
////////        val count = lastOutput.totalKnockedDown
////////        binding.tvFinalPins.text = when (count) {
////////            0    -> "No pins down"
////////            1    -> "1 pin down"
////////            10   -> "STRIKE!  All 10 down"
////////            else -> "$count pins down"
////////        }
////////
////////        val fallen = lastOutput.pinStates
////////            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
////////            .sortedBy { it.fallOrder }
////////
////////        if (fallen.isNotEmpty()) {
////////            val sb = StringBuilder()
////////            for (pin in fallen) {
////////                val t = "%.1f".format(pin.fallenAtSeconds ?: 0f)
////////                sb.append("Pin #${pin.fallOrder}  →  ${t}s\n")
////////            }
////////            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
////////            binding.tvFinalTimestamps.visibility = View.VISIBLE
////////        } else {
////////            binding.tvFinalTimestamps.visibility = View.GONE
////////        }
////////    }
////////
////////    private fun resetSession() {
////////        if (isRecording) stopRecording()
////////        tracker.reset()
////////        binding.overlayView.clear()
////////        binding.videoFrameView.setImageDrawable(null)
////////        binding.finalScoreOverlay.visibility = View.GONE
////////        binding.processingOverlay.visibility = View.GONE
////////        binding.btnRecord.isEnabled = true
////////    }
////////
////////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////////        if (degrees == 0f) return bitmap
////////        val matrix = Matrix().apply { postRotate(degrees) }
////////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////////    }
////////
////////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////////    }
////////
////////    companion object {
////////        private const val TAG = "BowlingCV"
////////        private const val REQUEST_CODE = 10
////////        private val REQUIRED_PERMISSIONS =
////////            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////////    }
////////}
//////
//////package com.dsai352.cv_bonus
//////
//////import android.Manifest
//////import android.content.Intent
//////import android.content.pm.PackageManager
//////import android.graphics.Bitmap
//////import android.graphics.Matrix
//////import android.media.MediaMetadataRetriever
//////import android.net.Uri
//////import android.os.Bundle
//////import android.os.SystemClock
//////import android.provider.MediaStore
//////import android.util.Log
//////import android.view.View
//////import androidx.activity.result.contract.ActivityResultContracts
//////import androidx.appcompat.app.AppCompatActivity
//////import androidx.camera.core.*
//////import androidx.camera.lifecycle.ProcessCameraProvider
//////import androidx.camera.video.*
//////import androidx.core.app.ActivityCompat
//////import androidx.core.content.ContextCompat
//////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//////import java.io.File
//////import java.util.concurrent.ExecutorService
//////import java.util.concurrent.Executors
//////
//////class MainActivity : AppCompatActivity() {
//////
//////    private lateinit var binding: ActivityMainBinding
//////    private lateinit var detector: Detector
//////    private lateinit var tracker: BowlingTracker
//////    private val annotatedFrames = mutableListOf<android.graphics.Bitmap>()
//////    private var processedVideoUri: android.net.Uri? = null
//////    private lateinit var cameraExecutor: ExecutorService
//////
//////    private var isRecording = false
//////    private var recording: Recording? = null
//////    private var videoCapture: VideoCapture<Recorder>? = null
//////    private var isLiveMode = true
//////
//////    private val videoPickerLauncher = registerForActivityResult(
//////        ActivityResultContracts.StartActivityForResult()
//////    ) { result ->
//////        if (result.resultCode == RESULT_OK) {
//////            val uri: Uri? = result.data?.data
//////            uri?.let { processSelectedVideo(it) }
//////        }
//////    }
//////
//////    override fun onCreate(savedInstanceState: Bundle?) {
//////        super.onCreate(savedInstanceState)
//////        binding = ActivityMainBinding.inflate(layoutInflater)
//////        setContentView(binding.root)
//////
//////        detector = Detector(this)
//////        tracker = BowlingTracker()
//////        cameraExecutor = Executors.newSingleThreadExecutor()
//////
//////        if (allPermissionsGranted()) startCamera()
//////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//////
//////        setupButtons()
//////    }
//////
//////    override fun onDestroy() {
//////        super.onDestroy()
//////        detector.close()
//////        cameraExecutor.shutdown()
//////    }
//////
//////    private fun setupButtons() {
//////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
//////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
//////        binding.btnReset.setOnClickListener { resetSession() }
//////        switchToLiveMode()
//////    }
//////
//////    private fun switchToLiveMode() {
//////        isLiveMode = true
//////        binding.btnModeLive.backgroundTintList =
//////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////        binding.btnModeUpload.backgroundTintList =
//////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////        binding.previewView.visibility = View.VISIBLE
//////        binding.videoFrameView.visibility = View.GONE
//////        binding.btnRecord.text = "START RECORDING"
//////        tracker.reset()
//////    }
//////
//////    private fun switchToUploadMode() {
//////        isLiveMode = false
//////        binding.btnModeUpload.backgroundTintList =
//////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//////        binding.btnModeLive.backgroundTintList =
//////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//////        if (isRecording) stopRecording()
//////        binding.previewView.visibility = View.GONE
//////        binding.videoFrameView.visibility = View.VISIBLE
//////        binding.btnRecord.text = "UPLOAD VIDEO"
//////        tracker.reset()
//////    }
//////
//////    private fun startCamera() {
//////        detector.setup()
//////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//////        cameraProviderFuture.addListener({
//////            val cameraProvider = cameraProviderFuture.get()
//////            val preview = Preview.Builder().build().also {
//////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
//////            }
//////            val imageAnalyzer = ImageAnalysis.Builder()
//////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//////                .build()
//////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//////
//////            val recorder = Recorder.Builder()
//////                .setQualitySelector(QualitySelector.from(Quality.HD)).build()
//////            videoCapture = VideoCapture.withOutput(recorder)
//////
//////            try {
//////                cameraProvider.unbindAll()
//////                cameraProvider.bindToLifecycle(
//////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
//////                    preview, imageAnalyzer, videoCapture
//////                )
//////            } catch (e: Exception) { Log.e(TAG, "Camera bind failed", e) }
//////        }, ContextCompat.getMainExecutor(this))
//////    }
//////
//////    private fun processFrame(imageProxy: ImageProxy) {
//////        if (!isLiveMode) { imageProxy.close(); return }
//////        val bitmap = imageProxy.toBitmap()
//////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//////        imageProxy.close()
//////
//////        val detections = detector.detect(rotated)
//////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
//////        runOnUiThread { binding.overlayView.setResults(output) }
//////    }
//////
//////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
//////
//////    private fun startRecording() {
//////        val vc = videoCapture ?: return
//////        tracker.reset()
//////        val outputFile = File(
//////            getExternalFilesDir(null),
//////            "bowling_${System.currentTimeMillis()}.mp4"
//////        )
//////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//////
//////        recording = vc.output.prepareRecording(this, outputOptions)
//////            .start(ContextCompat.getMainExecutor(this)) { event ->
//////                when (event) {
//////                    is VideoRecordEvent.Start -> {
//////                        isRecording = true
//////                        binding.btnRecord.text = "STOP RECORDING"
//////                        binding.btnRecord.backgroundTintList =
//////                            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//////                    }
//////                    is VideoRecordEvent.Finalize -> {
//////                        isRecording = false
//////                        binding.btnRecord.text = "START RECORDING"
//////                        binding.btnRecord.backgroundTintList =
//////                            ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//////                        showFinalScore()
//////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
//////                    }
//////                }
//////            }
//////    }
//////
//////    private fun stopRecording() { recording?.stop(); recording = null }
//////
//////    private fun pickVideo() {
//////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//////        videoPickerLauncher.launch(intent)
//////    }
//////
//////    private fun processSelectedVideo(uri: Uri) {
//////        tracker.reset()
//////        annotatedFrames.clear()
//////        processedVideoUri = null
//////        binding.finalScoreOverlay.visibility = View.GONE
//////        binding.processingOverlay.visibility = View.VISIBLE
//////        binding.btnRecord.isEnabled = false
//////
//////        Thread {
//////            val retriever = MediaMetadataRetriever()
//////            try {
//////                retriever.setDataSource(this, uri)
//////                val durationMs =
//////                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
//////                        ?.toLong() ?: 0L
//////                var t = 0L
//////                val stepMs = 100L
//////
//////                while (t < durationMs) {
//////                    val frame = retriever.getFrameAtTime(
//////                        t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
//////                    )
//////                    frame?.let { bmp ->
//////                        val detections = detector.detect(bmp)
//////                        val output = tracker.update(detections, t)
//////
//////                        // Draw overlay on a copy of the frame
//////                        val annotated = bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
//////                        val canvas = android.graphics.Canvas(annotated)
//////                        // Draw overlay results onto the bitmap directly
//////                        drawOutputOnBitmap(canvas, output, annotated.width, annotated.height)
//////                        annotatedFrames.add(annotated)
//////
//////                        runOnUiThread {
//////                            binding.videoFrameView.setImageBitmap(bmp)
//////                            binding.overlayView.setResults(output)
//////                            binding.progressBar.progress =
//////                                ((t.toFloat() / durationMs) * 100).toInt()
//////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//////                        }
//////                    }
//////                    t += stepMs
//////                    Thread.sleep(10)
//////                }
//////                runOnUiThread {
//////                    binding.processingOverlay.visibility = View.GONE
//////                    binding.btnRecord.isEnabled = true
//////                    showFinalScore()
//////                }
//////            } catch (e: Exception) {
//////                Log.e(TAG, "Video Error: ${e.message}")
//////                runOnUiThread {
//////                    binding.processingOverlay.visibility = View.GONE
//////                    binding.btnRecord.isEnabled = true
//////                }
//////            } finally {
//////                retriever.release()
//////            }
//////        }.start()
//////    }
//////
//////    /** Draws detection overlay directly onto a Bitmap canvas (same logic as OverlayView) */
//////    private fun drawOutputOnBitmap(canvas: android.graphics.Canvas, output: TrackerOutput, w: Int, h: Int) {
//////        val sx = w.toFloat(); val sy = h.toFloat()
//////        val strokeW = (w * 0.007f).coerceAtLeast(4f)
//////        val txtSize = (w * 0.045f).coerceAtLeast(24f)
//////
//////        val carP = android.graphics.Paint().apply { color = android.graphics.Color.CYAN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
//////        val standP = android.graphics.Paint().apply { color = android.graphics.Color.GREEN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
//////        val fallP = android.graphics.Paint().apply { color = android.graphics.Color.RED; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
//////        val txtP = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = txtSize; typeface = android.graphics.Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK); isAntiAlias = true }
//////        val pathP = android.graphics.Paint().apply { color = android.graphics.Color.YELLOW; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND; isAntiAlias = true }
//////
//////        // Car path
//////        if (output.carPath.size >= 2) {
//////            val path = android.graphics.Path()
//////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//////            for (i in 1 until output.carPath.size) path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//////            canvas.drawPath(path, pathP)
//////        }
//////        // Car boxes
//////        for ((box, conf) in output.carBoxes) {
//////            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//////            canvas.drawRect(r, carP)
//////            canvas.drawText("car ${(conf*100).toInt()}%", r.left+4f, r.top - 6f, txtP)
//////        }
//////        // Pin boxes
//////        for (pin in output.pinStates) {
//////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//////            canvas.drawRect(r, if (pin.fallen) fallP else standP)
//////            val lbl = (if (pin.fallen) "fallen" else "standing") + " ID:${pin.trackId}"
//////            canvas.drawText(lbl, r.left+4f, r.top - 6f, txtP)
//////            if (pin.fallen) {
//////                canvas.drawText("#${pin.fallOrder}", r.centerX(), r.bottom + txtSize * 1.1f, txtP.apply { textAlign = android.graphics.Paint.Align.CENTER })
//////                pin.fallenAtSeconds?.let { ts ->
//////                    canvas.drawText("@${"%.1f".format(ts)}s", r.centerX(), r.bottom + txtSize * 2.2f, txtP)
//////                }
//////                txtP.textAlign = android.graphics.Paint.Align.LEFT
//////            }
//////        }
//////        // HUD
//////        val hudP = android.graphics.Paint().apply { color = android.graphics.Color.BLACK; alpha = 160 }
//////        canvas.drawRect(20f, 20f, 520f, 220f, hudP)
//////        txtP.color = android.graphics.Color.YELLOW; txtP.textSize = txtSize * 1.1f
//////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 40f, 90f, txtP)
//////        txtP.color = android.graphics.Color.WHITE; txtP.textSize = txtSize
//////        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 40f, 140f, txtP)
//////    }
//////
//////    /** Saves annotatedFrames as MP4 using MediaMuxer + encodeImageToH264 */
//////    private fun saveAnnotatedVideo() {
//////        if (annotatedFrames.isEmpty()) {
//////            android.widget.Toast.makeText(this, "No frames to save", android.widget.Toast.LENGTH_SHORT).show()
//////            return
//////        }
//////        binding.btnDownload.isEnabled = false
//////        binding.btnDownload.text = "Saving..."
//////
//////        Thread {
//////            try {
//////                val fps = 10
//////                val w = annotatedFrames[0].width
//////                val h = annotatedFrames[0].height
//////
//////                val fname = "bowling_result_${System.currentTimeMillis()}.mp4"
//////                val outFile = java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), fname)
//////
//////                val muxer = android.media.MediaMuxer(outFile.absolutePath, android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
//////
//////                val format = android.media.MediaFormat.createVideoFormat(android.media.MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
//////                    setInteger(android.media.MediaFormat.KEY_BIT_RATE, 4_000_000)
//////                    setInteger(android.media.MediaFormat.KEY_FRAME_RATE, fps)
//////                    setInteger(android.media.MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
//////                    setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1)
//////                }
//////
//////                val encoder = android.media.MediaCodec.createEncoderByType(android.media.MediaFormat.MIMETYPE_VIDEO_AVC)
//////                encoder.configure(format, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE)
//////                val surface = encoder.createInputSurface()
//////                encoder.start()
//////
//////                var trackIdx = -1
//////                val bufInfo = android.media.MediaCodec.BufferInfo()
//////                val usPerFrame = (1_000_000L / fps)
//////
//////                fun drainEncoder(endOfStream: Boolean) {
//////                    if (endOfStream) encoder.signalEndOfInputStream()
//////                    while (true) {
//////                        val idx = encoder.dequeueOutputBuffer(bufInfo, 10_000L)
//////                        if (idx == android.media.MediaCodec.INFO_TRY_AGAIN_LATER) { if (!endOfStream) break else continue }
//////                        if (idx == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { trackIdx = muxer.addTrack(encoder.outputFormat); muxer.start(); continue }
//////                        if (idx < 0) continue
//////                        val buf = encoder.getOutputBuffer(idx) ?: continue
//////                        if (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) { encoder.releaseOutputBuffer(idx, false); continue }
//////                        if (trackIdx >= 0 && bufInfo.size > 0) muxer.writeSampleData(trackIdx, buf, bufInfo)
//////                        encoder.releaseOutputBuffer(idx, false)
//////                        if (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
//////                    }
//////                }
//////
//////                for (bmp in annotatedFrames) {
//////                    val canvas = surface.lockHardwareCanvas()
//////                    canvas.drawBitmap(bmp, 0f, 0f, null)
//////                    surface.unlockCanvasAndPost(canvas)
//////                    drainEncoder(false)
//////                }
//////                drainEncoder(true)
//////
//////                encoder.stop(); encoder.release()
//////                muxer.stop(); muxer.release()
//////                surface.release()
//////
//////                // Make it visible in gallery
//////                val mimeType = "video/mp4"
//////                val values = android.content.ContentValues().apply {
//////                    put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, fname)
//////                    put(android.provider.MediaStore.Video.Media.MIME_TYPE, mimeType)
//////                    put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_MOVIES)
//////                }
//////                val videoUri = contentResolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
//////                videoUri?.let { destUri ->
//////                    contentResolver.openOutputStream(destUri)?.use { os ->
//////                        outFile.inputStream().use { it.copyTo(os) }
//////                    }
//////                    processedVideoUri = destUri
//////                }
//////                outFile.delete()
//////
//////                runOnUiThread {
//////                    binding.btnDownload.isEnabled = true
//////                    binding.btnDownload.text = "Download Video"
//////                    android.widget.Toast.makeText(this, "Saved to Gallery / Movies!", android.widget.Toast.LENGTH_LONG).show()
//////                }
//////            } catch (e: Exception) {
//////                Log.e(TAG, "Save video error: ${e.message}", e)
//////                runOnUiThread {
//////                    binding.btnDownload.isEnabled = true
//////                    binding.btnDownload.text = "Download Video"
//////                    android.widget.Toast.makeText(this, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
//////                }
//////            }
//////        }.start()
//////    }
//////
//////    private fun showFinalScore() {
//////        val lastOutput = tracker.getLastOutput() ?: return
//////        binding.finalScoreOverlay.visibility = View.VISIBLE
//////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//////
//////        val count = lastOutput.totalKnockedDown
//////        binding.tvFinalPins.text = when (count) {
//////            0    -> "No pins down"
//////            1    -> "1 pin down"
//////            10   -> "STRIKE!  All 10 down"
//////            else -> "$count pins down"
//////        }
//////
//////        val fallen = lastOutput.pinStates
//////            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
//////            .sortedBy { it.fallOrder }
//////
//////        if (fallen.isNotEmpty()) {
//////            val sb = StringBuilder()
//////            for (pin in fallen) {
//////                val t = "%.1f".format(pin.fallenAtSeconds ?: 0f)
//////                sb.append("Pin #${pin.fallOrder}  →  ${t}s\n")
//////            }
//////            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
//////            binding.tvFinalTimestamps.visibility = View.VISIBLE
//////        } else {
//////            binding.tvFinalTimestamps.visibility = View.GONE
//////        }
//////    }
//////
//////    private fun resetSession() {
//////        if (isRecording) stopRecording()
//////        tracker.reset()
//////        binding.overlayView.clear()
//////        binding.videoFrameView.setImageDrawable(null)
//////        binding.finalScoreOverlay.visibility = View.GONE
//////        binding.processingOverlay.visibility = View.GONE
//////        binding.btnRecord.isEnabled = true
//////    }
//////
//////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//////        if (degrees == 0f) return bitmap
//////        val matrix = Matrix().apply { postRotate(degrees) }
//////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//////    }
//////
//////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//////    }
//////
//////    companion object {
//////        private const val TAG = "BowlingCV"
//////        private const val REQUEST_CODE = 10
//////        private val REQUIRED_PERMISSIONS =
//////            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//////    }
//////}
////package com.dsai352.cv_bonus
////
////import android.Manifest
////import android.content.Intent
////import android.content.pm.PackageManager
////import android.graphics.Bitmap
////import android.graphics.Matrix
////import android.media.MediaMetadataRetriever
////import android.net.Uri
////import android.os.Bundle
////import android.os.SystemClock
////import android.provider.MediaStore
////import android.util.Log
////import android.view.View
////import androidx.activity.result.contract.ActivityResultContracts
////import androidx.appcompat.app.AppCompatActivity
////import androidx.camera.core.*
////import androidx.camera.lifecycle.ProcessCameraProvider
////import androidx.camera.video.*
////import androidx.core.app.ActivityCompat
////import androidx.core.content.ContextCompat
////import com.dsai352.cv_bonus.databinding.ActivityMainBinding
////import java.io.File
////import java.util.concurrent.ExecutorService
////import java.util.concurrent.Executors
////
////class MainActivity : AppCompatActivity() {
////
////    private lateinit var binding: ActivityMainBinding
////    private lateinit var detector: Detector
////    private lateinit var tracker: BowlingTracker
////    private val annotatedFrames = mutableListOf<android.graphics.Bitmap>()
////    private var processedVideoUri: android.net.Uri? = null
////    private lateinit var cameraExecutor: ExecutorService
////
////    private var isRecording = false
////    private var recording: Recording? = null
////    private var videoCapture: VideoCapture<Recorder>? = null
////    private var isLiveMode = true
////
////    private val videoPickerLauncher = registerForActivityResult(
////        ActivityResultContracts.StartActivityForResult()
////    ) { result ->
////        if (result.resultCode == RESULT_OK) {
////            val uri: Uri? = result.data?.data
////            uri?.let { processSelectedVideo(it) }
////        }
////    }
////
////    override fun onCreate(savedInstanceState: Bundle?) {
////        super.onCreate(savedInstanceState)
////        binding = ActivityMainBinding.inflate(layoutInflater)
////        setContentView(binding.root)
////
////        detector = Detector(this)
////        tracker = BowlingTracker()
////        cameraExecutor = Executors.newSingleThreadExecutor()
////
////        if (allPermissionsGranted()) startCamera()
////        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
////
////        setupButtons()
////    }
////
////    override fun onDestroy() {
////        super.onDestroy()
////        detector.close()
////        cameraExecutor.shutdown()
////    }
////
////    private fun setupButtons() {
////        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
////        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
////        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
////        binding.btnReset.setOnClickListener { resetSession() }
////        switchToLiveMode()
////    }
////
////    private fun switchToLiveMode() {
////        isLiveMode = true
////        binding.btnModeLive.backgroundTintList =
////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////        binding.btnModeUpload.backgroundTintList =
////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////        binding.previewView.visibility = View.VISIBLE
////        binding.videoFrameView.visibility = View.GONE
////        binding.btnRecord.text = "START RECORDING"
////        tracker.reset()
////    }
////
////    private fun switchToUploadMode() {
////        isLiveMode = false
////        binding.btnModeUpload.backgroundTintList =
////            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
////        binding.btnModeLive.backgroundTintList =
////            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
////        if (isRecording) stopRecording()
////        binding.previewView.visibility = View.GONE
////        binding.videoFrameView.visibility = View.VISIBLE
////        binding.btnRecord.text = "UPLOAD VIDEO"
////        tracker.reset()
////    }
////
////    private fun startCamera() {
////        detector.setup()
////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////        cameraProviderFuture.addListener({
////            val cameraProvider = cameraProviderFuture.get()
////            val preview = Preview.Builder().build().also {
////                it.setSurfaceProvider(binding.previewView.surfaceProvider)
////            }
////            val imageAnalyzer = ImageAnalysis.Builder()
////                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
////                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
////                .build()
////                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
////
////            val recorder = Recorder.Builder()
////                .setQualitySelector(QualitySelector.from(Quality.HD)).build()
////            videoCapture = VideoCapture.withOutput(recorder)
////
////            try {
////                cameraProvider.unbindAll()
////                cameraProvider.bindToLifecycle(
////                    this, CameraSelector.DEFAULT_BACK_CAMERA,
////                    preview, imageAnalyzer, videoCapture
////                )
////            } catch (e: Exception) { Log.e(TAG, "Camera bind failed", e) }
////        }, ContextCompat.getMainExecutor(this))
////    }
////
////    private fun processFrame(imageProxy: ImageProxy) {
////        if (!isLiveMode) { imageProxy.close(); return }
////        val bitmap = imageProxy.toBitmap()
////        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
////        imageProxy.close()
////
////        val detections = detector.detect(rotated)
////        val output = tracker.update(detections, SystemClock.elapsedRealtime())
////        runOnUiThread { binding.overlayView.setResults(output) }
////    }
////
////    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
////
////    private fun startRecording() {
////        val vc = videoCapture ?: return
////        tracker.reset()
////        val outputFile = File(
////            getExternalFilesDir(null),
////            "bowling_${System.currentTimeMillis()}.mp4"
////        )
////        val outputOptions = FileOutputOptions.Builder(outputFile).build()
////
////        recording = vc.output.prepareRecording(this, outputOptions)
////            .start(ContextCompat.getMainExecutor(this)) { event ->
////                when (event) {
////                    is VideoRecordEvent.Start -> {
////                        isRecording = true
////                        binding.btnRecord.text = "STOP RECORDING"
////                        binding.btnRecord.backgroundTintList =
////                            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
////                    }
////                    is VideoRecordEvent.Finalize -> {
////                        isRecording = false
////                        binding.btnRecord.text = "START RECORDING"
////                        binding.btnRecord.backgroundTintList =
////                            ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
////                        showFinalScore()
////                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
////                    }
////                }
////            }
////    }
////
////    private fun stopRecording() { recording?.stop(); recording = null }
////
////    private fun pickVideo() {
////        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
////        videoPickerLauncher.launch(intent)
////    }
////
////    private fun processSelectedVideo(uri: Uri) {
////        tracker.reset()
////        annotatedFrames.clear()
////        processedVideoUri = null
////        binding.finalScoreOverlay.visibility = View.GONE
////        binding.processingOverlay.visibility = View.VISIBLE
////        binding.btnRecord.isEnabled = false
////
////        Thread {
////            val retriever = MediaMetadataRetriever()
////            try {
////                retriever.setDataSource(this, uri)
////                val durationMs =
////                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
////                        ?.toLong() ?: 0L
////                var t = 0L
////                val stepMs = 100L
////
////                while (t < durationMs) {
////                    val frame = retriever.getFrameAtTime(
////                        t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
////                    )
////                    frame?.let { bmp ->
////                        val detections = detector.detect(bmp)
////                        val output = tracker.update(detections, t)
////
////                        // Draw overlay on a copy of the frame
////                        val annotated = bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
////                        val canvas = android.graphics.Canvas(annotated)
////                        // Draw overlay results onto the bitmap directly
////                        drawOutputOnBitmap(canvas, output, annotated.width, annotated.height)
////                        annotatedFrames.add(annotated)
////
////                        runOnUiThread {
////                            binding.videoFrameView.setImageBitmap(bmp)
////                            binding.overlayView.setResults(output)
////                            binding.progressBar.progress =
////                                ((t.toFloat() / durationMs) * 100).toInt()
////                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
////                        }
////                    }
////                    t += stepMs
////                    Thread.sleep(10)
////                }
////                runOnUiThread {
////                    binding.processingOverlay.visibility = View.GONE
////                    binding.btnRecord.isEnabled = true
////                    showFinalScore()
////                }
////            } catch (e: Exception) {
////                Log.e(TAG, "Video Error: ${e.message}")
////                runOnUiThread {
////                    binding.processingOverlay.visibility = View.GONE
////                    binding.btnRecord.isEnabled = true
////                }
////            } finally {
////                retriever.release()
////            }
////        }.start()
////    }
////
////    /** Draws detection overlay directly onto a Bitmap canvas (same logic as OverlayView) */
////    private fun drawOutputOnBitmap(canvas: android.graphics.Canvas, output: TrackerOutput, w: Int, h: Int) {
////        val sx = w.toFloat(); val sy = h.toFloat()
////        val strokeW = (w * 0.007f).coerceAtLeast(4f)
////        val txtSize = (w * 0.045f).coerceAtLeast(24f)
////
////        val carP = android.graphics.Paint().apply { color = android.graphics.Color.CYAN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
////        val standP = android.graphics.Paint().apply { color = android.graphics.Color.GREEN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
////        val fallP = android.graphics.Paint().apply { color = android.graphics.Color.RED; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
////        val txtP = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = txtSize; typeface = android.graphics.Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK); isAntiAlias = true }
////        val pathP = android.graphics.Paint().apply { color = android.graphics.Color.YELLOW; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND; isAntiAlias = true }
////
////        // Car path
////        if (output.carPath.size >= 2) {
////            val path = android.graphics.Path()
////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
////            for (i in 1 until output.carPath.size) path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
////            canvas.drawPath(path, pathP)
////        }
////        // Car boxes
////        for ((box, conf) in output.carBoxes) {
////            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
////            canvas.drawRect(r, carP)
////            canvas.drawText("car ${(conf*100).toInt()}%", r.left+4f, r.top - 6f, txtP)
////        }
////        // Pin boxes
////        for (pin in output.pinStates) {
////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
////            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
////            canvas.drawRect(r, if (pin.fallen) fallP else standP)
////            val lbl = (if (pin.fallen) "fallen" else "standing") + " ID:${pin.trackId}"
////            canvas.drawText(lbl, r.left+4f, r.top - 6f, txtP)
////            if (pin.fallen) {
////                canvas.drawText("#${pin.fallOrder}", r.centerX(), r.bottom + txtSize * 1.1f, txtP.apply { textAlign = android.graphics.Paint.Align.CENTER })
////                pin.fallenAtSeconds?.let { ts ->
////                    canvas.drawText("@${"%.1f".format(ts)}s", r.centerX(), r.bottom + txtSize * 2.2f, txtP)
////                }
////                txtP.textAlign = android.graphics.Paint.Align.LEFT
////            }
////        }
////        // HUD
////        val hudP = android.graphics.Paint().apply { color = android.graphics.Color.BLACK; alpha = 160 }
////        canvas.drawRect(20f, 20f, 520f, 220f, hudP)
////        txtP.color = android.graphics.Color.YELLOW; txtP.textSize = txtSize * 1.1f
////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 40f, 90f, txtP)
////        txtP.color = android.graphics.Color.WHITE; txtP.textSize = txtSize
////        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 40f, 140f, txtP)
////    }
////
////    /** Saves annotatedFrames as MP4 — fast bitmap-to-H264 via YUV pixel buffer */
////    private fun saveAnnotatedVideo() {
////        if (annotatedFrames.isEmpty()) {
////            android.widget.Toast.makeText(this, "No frames to save", android.widget.Toast.LENGTH_SHORT).show()
////            return
////        }
////        binding.btnDownload.isEnabled = false
////        binding.btnDownload.text = "Saving..."
////
////        Thread {
////            try {
////                val fps = 10
////                val w = annotatedFrames[0].width
////                val h = annotatedFrames[0].height
////
////                val fname = "bowling_result_${System.currentTimeMillis()}.mp4"
////                val outFile = java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), fname)
////
////                val muxer = android.media.MediaMuxer(outFile.absolutePath, android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
////
////                val format = android.media.MediaFormat.createVideoFormat(android.media.MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
////                    setInteger(android.media.MediaFormat.KEY_BIT_RATE, 4_000_000)
////                    setInteger(android.media.MediaFormat.KEY_FRAME_RATE, fps)
////                    setInteger(android.media.MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
////                    setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1)
////                }
////
////                val encoder = android.media.MediaCodec.createEncoderByType(android.media.MediaFormat.MIMETYPE_VIDEO_AVC)
////                encoder.configure(format, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE)
////                val surface = encoder.createInputSurface()
////                encoder.start()
////
////                var trackIdx = -1
////                val bufInfo = android.media.MediaCodec.BufferInfo()
////                val usPerFrame = (1_000_000L / fps)
////
////                fun drainEncoder(endOfStream: Boolean) {
////                    if (endOfStream) encoder.signalEndOfInputStream()
////                    while (true) {
////                        val idx = encoder.dequeueOutputBuffer(bufInfo, 10_000L)
////                        if (idx == android.media.MediaCodec.INFO_TRY_AGAIN_LATER) { if (!endOfStream) break else continue }
////                        if (idx == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { trackIdx = muxer.addTrack(encoder.outputFormat); muxer.start(); continue }
////                        if (idx < 0) continue
////                        val buf = encoder.getOutputBuffer(idx) ?: continue
////                        if (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) { encoder.releaseOutputBuffer(idx, false); continue }
////                        if (trackIdx >= 0 && bufInfo.size > 0) muxer.writeSampleData(trackIdx, buf, bufInfo)
////                        encoder.releaseOutputBuffer(idx, false)
////                        if (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
////                    }
////                }
////
////                for (bmp in annotatedFrames) {
////                    val canvas = surface.lockHardwareCanvas()
////                    canvas.drawBitmap(bmp, 0f, 0f, null)
////                    surface.unlockCanvasAndPost(canvas)
////                    drainEncoder(false)
////                }
////                drainEncoder(true)
////
////                encoder.stop(); encoder.release()
////                muxer.stop(); muxer.release()
////                surface.release()
////
////                // Make it visible in gallery
////                val mimeType = "video/mp4"
////                val values = android.content.ContentValues().apply {
////                    put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, fname)
////                    put(android.provider.MediaStore.Video.Media.MIME_TYPE, mimeType)
////                    put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_MOVIES)
////                }
////                val videoUri = contentResolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
////                videoUri?.let { destUri ->
////                    contentResolver.openOutputStream(destUri)?.use { os ->
////                        outFile.inputStream().use { it.copyTo(os) }
////                    }
////                    processedVideoUri = destUri
////                }
////                outFile.delete()
////
////                runOnUiThread {
////                    binding.btnDownload.isEnabled = true
////                    binding.btnDownload.text = "Download Video"
////                    android.widget.Toast.makeText(this, "Saved to Gallery / Movies!", android.widget.Toast.LENGTH_LONG).show()
////                }
////            } catch (e: Exception) {
////                Log.e(TAG, "Save video error: ${e.message}", e)
////                runOnUiThread {
////                    binding.btnDownload.isEnabled = true
////                    binding.btnDownload.text = "Download Video"
////                    android.widget.Toast.makeText(this, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
////                }
////            }
////        }.start()
////    }
////
////    private fun showFinalScore() {
////        val lastOutput = tracker.getLastOutput() ?: return
////        binding.finalScoreOverlay.visibility = View.VISIBLE
////        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
////
////        val count = lastOutput.totalKnockedDown
////        binding.tvFinalPins.text = when (count) {
////            0    -> "No pins down"
////            1    -> "1 pin down"
////            10   -> "STRIKE!  All 10 down"
////            else -> "$count pins down"
////        }
////
////        val fallen = lastOutput.pinStates
////            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
////            .sortedBy { it.fallOrder }
////
////        if (fallen.isNotEmpty()) {
////            val sb = StringBuilder()
////            for (pin in fallen) {
////                val t = "%.1f".format(pin.fallenAtSeconds ?: 0f)
////                sb.append("Pin #${pin.fallOrder}  →  ${t}s\n")
////            }
////            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
////            binding.tvFinalTimestamps.visibility = View.VISIBLE
////        } else {
////            binding.tvFinalTimestamps.visibility = View.GONE
////        }
////    }
////
////    private fun resetSession() {
////        if (isRecording) stopRecording()
////        tracker.reset()
////        binding.overlayView.clear()
////        binding.videoFrameView.setImageDrawable(null)
////        binding.finalScoreOverlay.visibility = View.GONE
////        binding.processingOverlay.visibility = View.GONE
////        binding.btnRecord.isEnabled = true
////    }
////
////    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
////        if (degrees == 0f) return bitmap
////        val matrix = Matrix().apply { postRotate(degrees) }
////        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
////    }
////
////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
////    }
////
////    companion object {
////        private const val TAG = "BowlingCV"
////        private const val REQUEST_CODE = 10
////        private val REQUIRED_PERMISSIONS =
////            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
////    }
////}
//package com.dsai352.cv_bonus
//
//import android.Manifest
//import android.content.Intent
//import android.content.pm.PackageManager
//import android.graphics.Bitmap
//import android.graphics.Matrix
//import android.media.MediaMetadataRetriever
//import android.net.Uri
//import android.os.Bundle
//import android.os.SystemClock
//import android.provider.MediaStore
//import android.util.Log
//import android.view.View
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.appcompat.app.AppCompatActivity
//import androidx.camera.core.*
//import androidx.camera.lifecycle.ProcessCameraProvider
//import androidx.camera.video.*
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import com.dsai352.cv_bonus.databinding.ActivityMainBinding
//import java.io.File
//import java.util.concurrent.ExecutorService
//import java.util.concurrent.Executors
//
//class MainActivity : AppCompatActivity() {
//
//    private lateinit var binding: ActivityMainBinding
//    private lateinit var detector: Detector
//    private lateinit var tracker: BowlingTracker
//    private val annotatedFrames = mutableListOf<android.graphics.Bitmap>()
//    private var processedVideoUri: android.net.Uri? = null
//    private lateinit var cameraExecutor: ExecutorService
//
//    private var isRecording = false
//    private var recording: Recording? = null
//    private var videoCapture: VideoCapture<Recorder>? = null
//    private var isLiveMode = true
//
//    private val videoPickerLauncher = registerForActivityResult(
//        ActivityResultContracts.StartActivityForResult()
//    ) { result ->
//        if (result.resultCode == RESULT_OK) {
//            val uri: Uri? = result.data?.data
//            uri?.let { processSelectedVideo(it) }
//        }
//    }
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        binding = ActivityMainBinding.inflate(layoutInflater)
//        setContentView(binding.root)
//
//        detector = Detector(this)
//        tracker = BowlingTracker()
//        cameraExecutor = Executors.newSingleThreadExecutor()
//
//        if (allPermissionsGranted()) startCamera()
//        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)
//
//        setupButtons()
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        detector.close()
//        cameraExecutor.shutdown()
//    }
//
//    private fun setupButtons() {
//        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
//        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
//        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
//        binding.btnReset.setOnClickListener { resetSession() }
//        switchToLiveMode()
//    }
//
//    private fun switchToLiveMode() {
//        isLiveMode = true
//        binding.btnModeLive.backgroundTintList =
//            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//        binding.btnModeUpload.backgroundTintList =
//            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//        binding.previewView.visibility = View.VISIBLE
//        binding.videoFrameView.visibility = View.GONE
//        binding.btnRecord.text = "START RECORDING"
//        tracker.reset()
//    }
//
//    private fun switchToUploadMode() {
//        isLiveMode = false
//        binding.btnModeUpload.backgroundTintList =
//            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
//        binding.btnModeLive.backgroundTintList =
//            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
//        if (isRecording) stopRecording()
//        binding.previewView.visibility = View.GONE
//        binding.videoFrameView.visibility = View.VISIBLE
//        binding.btnRecord.text = "UPLOAD VIDEO"
//        tracker.reset()
//    }
//
//    private fun startCamera() {
//        detector.setup()
//        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//        cameraProviderFuture.addListener({
//            val cameraProvider = cameraProviderFuture.get()
//            val preview = Preview.Builder().build().also {
//                it.setSurfaceProvider(binding.previewView.surfaceProvider)
//            }
//            val imageAnalyzer = ImageAnalysis.Builder()
//                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
//                .build()
//                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }
//
//            val recorder = Recorder.Builder()
//                .setQualitySelector(QualitySelector.from(Quality.HD)).build()
//            videoCapture = VideoCapture.withOutput(recorder)
//
//            try {
//                cameraProvider.unbindAll()
//                cameraProvider.bindToLifecycle(
//                    this, CameraSelector.DEFAULT_BACK_CAMERA,
//                    preview, imageAnalyzer, videoCapture
//                )
//            } catch (e: Exception) { Log.e(TAG, "Camera bind failed", e) }
//        }, ContextCompat.getMainExecutor(this))
//    }
//
//    private fun processFrame(imageProxy: ImageProxy) {
//        if (!isLiveMode) { imageProxy.close(); return }
//        val bitmap = imageProxy.toBitmap()
//        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
//        imageProxy.close()
//
//        val detections = detector.detect(rotated)
//        val output = tracker.update(detections, SystemClock.elapsedRealtime())
//        runOnUiThread { binding.overlayView.setResults(output) }
//    }
//
//    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }
//
//    private fun startRecording() {
//        val vc = videoCapture ?: return
//        tracker.reset()
//        val outputFile = File(
//            getExternalFilesDir(null),
//            "bowling_${System.currentTimeMillis()}.mp4"
//        )
//        val outputOptions = FileOutputOptions.Builder(outputFile).build()
//
//        recording = vc.output.prepareRecording(this, outputOptions)
//            .start(ContextCompat.getMainExecutor(this)) { event ->
//                when (event) {
//                    is VideoRecordEvent.Start -> {
//                        isRecording = true
//                        binding.btnRecord.text = "STOP RECORDING"
//                        binding.btnRecord.backgroundTintList =
//                            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
//                    }
//                    is VideoRecordEvent.Finalize -> {
//                        isRecording = false
//                        binding.btnRecord.text = "START RECORDING"
//                        binding.btnRecord.backgroundTintList =
//                            ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
//                        showFinalScore()
//                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
//                    }
//                }
//            }
//    }
//
//    private fun stopRecording() { recording?.stop(); recording = null }
//
//    private fun pickVideo() {
//        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//        videoPickerLauncher.launch(intent)
//    }
//
//    private fun processSelectedVideo(uri: Uri) {
//        tracker.reset()
//        annotatedFrames.clear()
//        processedVideoUri = null
//        binding.finalScoreOverlay.visibility = View.GONE
//        binding.processingOverlay.visibility = View.VISIBLE
//        binding.btnRecord.isEnabled = false
//
//        Thread {
//            val retriever = MediaMetadataRetriever()
//            try {
//                retriever.setDataSource(this, uri)
//                val durationMs =
//                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
//                        ?.toLong() ?: 0L
//                var t = 0L
//                val stepMs = 100L
//
//                while (t < durationMs) {
//                    val frame = retriever.getFrameAtTime(
//                        t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
//                    )
//                    frame?.let { bmp ->
//                        val detections = detector.detect(bmp)
//                        val output = tracker.update(detections, t)
//
//                        // Draw overlay on a copy of the frame
//                        val annotated = bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
//                        val canvas = android.graphics.Canvas(annotated)
//                        // Draw overlay results onto the bitmap directly
//                        drawOutputOnBitmap(canvas, output, annotated.width, annotated.height)
//                        annotatedFrames.add(annotated)
//
//                        runOnUiThread {
//                            binding.videoFrameView.setImageBitmap(bmp)
//                            binding.overlayView.setResults(output)
//                            binding.progressBar.progress =
//                                ((t.toFloat() / durationMs) * 100).toInt()
//                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
//                        }
//                    }
//                    t += stepMs
//                    Thread.sleep(10)
//                }
//                runOnUiThread {
//                    binding.processingOverlay.visibility = View.GONE
//                    binding.btnRecord.isEnabled = true
//                    showFinalScore()
//                }
//            } catch (e: Exception) {
//                Log.e(TAG, "Video Error: ${e.message}")
//                runOnUiThread {
//                    binding.processingOverlay.visibility = View.GONE
//                    binding.btnRecord.isEnabled = true
//                }
//            } finally {
//                retriever.release()
//            }
//        }.start()
//    }
//
//    /** Draws detection overlay directly onto a Bitmap canvas (same logic as OverlayView) */
//    private fun drawOutputOnBitmap(canvas: android.graphics.Canvas, output: TrackerOutput, w: Int, h: Int) {
//        val sx = w.toFloat(); val sy = h.toFloat()
//        val strokeW = (w * 0.007f).coerceAtLeast(4f)
//        val txtSize = (w * 0.045f).coerceAtLeast(24f)
//
//        val carP = android.graphics.Paint().apply { color = android.graphics.Color.CYAN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
//        val standP = android.graphics.Paint().apply { color = android.graphics.Color.GREEN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
//        val fallP = android.graphics.Paint().apply { color = android.graphics.Color.RED; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
//        val txtP = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = txtSize; typeface = android.graphics.Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK); isAntiAlias = true }
//        val pathP = android.graphics.Paint().apply { color = android.graphics.Color.YELLOW; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND; isAntiAlias = true }
//
//        // Car path
//        if (output.carPath.size >= 2) {
//            val path = android.graphics.Path()
//            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//            for (i in 1 until output.carPath.size) path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//            canvas.drawPath(path, pathP)
//        }
//        // Car boxes
//        for ((box, conf) in output.carBoxes) {
//            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//            canvas.drawRect(r, carP)
//            canvas.drawText("car ${(conf*100).toInt()}%", r.left+4f, r.top - 6f, txtP)
//        }
//        // Pin boxes
//        for (pin in output.pinStates) {
//            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//            canvas.drawRect(r, if (pin.fallen) fallP else standP)
//            val lbl = (if (pin.fallen) "fallen" else "standing") + " ID:${pin.trackId}"
//            canvas.drawText(lbl, r.left+4f, r.top - 6f, txtP)
//            if (pin.fallen) {
//                canvas.drawText("#${pin.fallOrder}", r.centerX(), r.bottom + txtSize * 1.1f, txtP.apply { textAlign = android.graphics.Paint.Align.CENTER })
//                pin.fallenAtSeconds?.let { ts ->
//                    canvas.drawText("@${"%.1f".format(ts)}s", r.centerX(), r.bottom + txtSize * 2.2f, txtP)
//                }
//                txtP.textAlign = android.graphics.Paint.Align.LEFT
//            }
//        }
//        // HUD
//        val hudP = android.graphics.Paint().apply { color = android.graphics.Color.BLACK; alpha = 160 }
//        canvas.drawRect(20f, 20f, 520f, 220f, hudP)
//        txtP.color = android.graphics.Color.YELLOW; txtP.textSize = txtSize * 1.1f
//        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 40f, 90f, txtP)
//        txtP.color = android.graphics.Color.WHITE; txtP.textSize = txtSize
//        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 40f, 140f, txtP)
//    }
//
//    /** Saves annotatedFrames as MP4 — fast bitmap-to-H264 via YUV pixel buffer */
//    private fun saveAnnotatedVideo() {
//        if (annotatedFrames.isEmpty()) {
//            android.widget.Toast.makeText(this, "No frames to save", android.widget.Toast.LENGTH_SHORT).show()
//            return
//        }
//        binding.btnDownload.isEnabled = false
//        binding.btnDownload.text = "Saving..."
//
//        Thread {
//            try {
//                val fps  = 10
//                val srcW = annotatedFrames[0].width
//                val srcH = annotatedFrames[0].height
//                val encW = if (srcW % 2 == 0) srcW else srcW - 1
//                val encH = if (srcH % 2 == 0) srcH else srcH - 1
//
//                val fname   = "bowling_result_${System.currentTimeMillis()}.mp4"
//                val outFile = java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), fname)
//
//                // ── Encoder setup (YUV420 byte-buffer mode) ──────────────────
//                val format = android.media.MediaFormat.createVideoFormat(
//                    android.media.MediaFormat.MIMETYPE_VIDEO_AVC, encW, encH
//                ).apply {
//                    setInteger(android.media.MediaFormat.KEY_BIT_RATE, 3_000_000)
//                    setInteger(android.media.MediaFormat.KEY_FRAME_RATE, fps)
//                    setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1)
//                    setInteger(android.media.MediaFormat.KEY_COLOR_FORMAT,
//                        android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
//                }
//
//                val encoder = android.media.MediaCodec.createEncoderByType(
//                    android.media.MediaFormat.MIMETYPE_VIDEO_AVC)
//                encoder.configure(format, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE)
//                encoder.start()
//
//                val muxer      = android.media.MediaMuxer(outFile.absolutePath,
//                    android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
//                var trackIdx   = -1
//                var muxStarted = false
//                val bufInfo    = android.media.MediaCodec.BufferInfo()
//                val usPerFrame = 1_000_000L / fps
//
//                // ── ARGB Bitmap → NV12 bytes ──────────────────────────────────
//                fun toNV12(bmp: android.graphics.Bitmap): ByteArray {
//                    val w = bmp.width; val h = bmp.height
//                    val px = IntArray(w * h)
//                    bmp.getPixels(px, 0, w, 0, 0, w, h)
//                    val out = ByteArray(w * h * 3 / 2)
//                    var uvOff = w * h
//                    for (row in 0 until h) {
//                        for (col in 0 until w) {
//                            val p = px[row * w + col]
//                            val r = (p shr 16) and 0xFF
//                            val g = (p shr 8)  and 0xFF
//                            val b =  p         and 0xFF
//                            out[row * w + col] = (((66*r + 129*g + 25*b + 128) shr 8) + 16)
//                                .coerceIn(0, 255).toByte()
//                            if (row % 2 == 0 && col % 2 == 0 && uvOff + 1 < out.size) {
//                                out[uvOff++] = (((-38*r - 74*g + 112*b + 128) shr 8) + 128)
//                                    .coerceIn(0, 255).toByte()
//                                out[uvOff++] = (((112*r - 94*g - 18*b + 128) shr 8) + 128)
//                                    .coerceIn(0, 255).toByte()
//                            }
//                        }
//                    }
//                    return out
//                }
//
//                // ── Drain encoder output ──────────────────────────────────────
//                fun drain(eos: Boolean) {
//                    if (eos) {
//                        val i = encoder.dequeueInputBuffer(10_000L)
//                        if (i >= 0) encoder.queueInputBuffer(i, 0, 0, 0,
//                            android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM)
//                    }
//                    while (true) {
//                        val o = encoder.dequeueOutputBuffer(bufInfo, 10_000L)
//                        when {
//                            o == android.media.MediaCodec.INFO_TRY_AGAIN_LATER ->
//                            { if (!eos) return else continue }
//                            o == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
//                                trackIdx = muxer.addTrack(encoder.outputFormat)
//                                muxer.start(); muxStarted = true
//                            }
//                            o >= 0 -> {
//                                val buf = encoder.getOutputBuffer(o)
//                                if (buf != null && muxStarted && bufInfo.size > 0 &&
//                                    bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0)
//                                    muxer.writeSampleData(trackIdx, buf, bufInfo)
//                                encoder.releaseOutputBuffer(o, false)
//                                if (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
//                            }
//                        }
//                    }
//                }
//
//                // ── Feed frames ───────────────────────────────────────────────
//                for ((idx, bmp) in annotatedFrames.withIndex()) {
//                    val scaled = if (bmp.width == encW && bmp.height == encH) bmp
//                    else android.graphics.Bitmap.createScaledBitmap(bmp, encW, encH, true)
//                    val yuv = toNV12(scaled)
//                    val inIdx = encoder.dequeueInputBuffer(100_000L)
//                    if (inIdx >= 0) {
//                        encoder.getInputBuffer(inIdx)!!.apply { clear(); put(yuv) }
//                        encoder.queueInputBuffer(inIdx, 0, yuv.size, idx * usPerFrame, 0)
//                    }
//                    drain(false)
//                    val pct = ((idx + 1) * 100) / annotatedFrames.size
//                    runOnUiThread { binding.btnDownload.text = "Saving $pct%" }
//                }
//                drain(true)
//
//                encoder.stop(); encoder.release()
//                if (muxStarted) { muxer.stop(); muxer.release() }
//
//                // ── Copy to MediaStore (Gallery) ──────────────────────────────
//                val values = android.content.ContentValues().apply {
//                    put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, fname)
//                    put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
//                    put(android.provider.MediaStore.Video.Media.RELATIVE_PATH,
//                        android.os.Environment.DIRECTORY_MOVIES)
//                }
//                val dest = contentResolver.insert(
//                    android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
//                dest?.let {
//                    contentResolver.openOutputStream(it)?.use { os ->
//                        outFile.inputStream().use { ins -> ins.copyTo(os) }
//                    }
//                    processedVideoUri = it
//                }
//                outFile.delete()
//
//                runOnUiThread {
//                    binding.btnDownload.isEnabled = true
//                    binding.btnDownload.text = "Download Video"
//                    android.widget.Toast.makeText(
//                        this, "✅ Saved to Gallery → Movies!", android.widget.Toast.LENGTH_LONG).show()
//                }
//
//            } catch (e: Exception) {
//                Log.e(TAG, "Save error: ${e.message}", e)
//                runOnUiThread {
//                    binding.btnDownload.isEnabled = true
//                    binding.btnDownload.text = "Download Video"
//                    android.widget.Toast.makeText(
//                        this, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
//                }
//            }
//        }.start()
//    }
//    private fun showFinalScore() {
//        val lastOutput = tracker.getLastOutput() ?: return
//        binding.finalScoreOverlay.visibility = View.VISIBLE
//        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"
//
//        val count = lastOutput.totalKnockedDown
//        binding.tvFinalPins.text = when (count) {
//            0    -> "No pins down"
//            1    -> "1 pin down"
//            10   -> "STRIKE!  All 10 down"
//            else -> "$count pins down"
//        }
//
//        val fallen = lastOutput.pinStates
//            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
//            .sortedBy { it.fallOrder }
//
//        if (fallen.isNotEmpty()) {
//            val sb = StringBuilder()
//            for (pin in fallen) {
//                val t = "%.1f".format(pin.fallenAtSeconds ?: 0f)
//                sb.append("Pin #${pin.fallOrder}  →  ${t}s\n")
//            }
//            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
//            binding.tvFinalTimestamps.visibility = View.VISIBLE
//        } else {
//            binding.tvFinalTimestamps.visibility = View.GONE
//        }
//    }
//
//    private fun resetSession() {
//        if (isRecording) stopRecording()
//        tracker.reset()
//        binding.overlayView.clear()
//        binding.videoFrameView.setImageDrawable(null)
//        binding.finalScoreOverlay.visibility = View.GONE
//        binding.processingOverlay.visibility = View.GONE
//        binding.btnRecord.isEnabled = true
//    }
//
//    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
//        if (degrees == 0f) return bitmap
//        val matrix = Matrix().apply { postRotate(degrees) }
//        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//    }
//
//    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
//        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
//    }
//
//    companion object {
//        private const val TAG = "BowlingCV"
//        private const val REQUEST_CODE = 10
//        private val REQUIRED_PERMISSIONS =
//            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//    }
//}

package com.dsai352.cv_bonus

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.dsai352.cv_bonus.databinding.ActivityMainBinding
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var detector: Detector
    private lateinit var tracker: BowlingTracker
    private val annotatedFrames = mutableListOf<android.graphics.Bitmap>()
    private var processedVideoUri: android.net.Uri? = null
    private lateinit var cameraExecutor: ExecutorService

    private var isRecording = false
    private var recording: Recording? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var isLiveMode = true

    private val videoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri: Uri? = result.data?.data
            uri?.let { processSelectedVideo(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        detector = Detector(this)
        tracker = BowlingTracker()
        cameraExecutor = Executors.newSingleThreadExecutor()

        if (allPermissionsGranted()) startCamera()
        else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE)

        setupButtons()
    }

    override fun onDestroy() {
        super.onDestroy()
        detector.close()
        cameraExecutor.shutdown()
    }

    private fun setupButtons() {
        binding.btnModeLive.setOnClickListener { switchToLiveMode() }
        binding.btnModeUpload.setOnClickListener { switchToUploadMode() }
        binding.btnRecord.setOnClickListener { if (isLiveMode) toggleRecording() else pickVideo() }
        binding.btnReset.setOnClickListener { resetSession() }
        binding.btnDownload.setOnClickListener { saveAnnotatedVideo() }
        switchToLiveMode()
    }

    private fun switchToLiveMode() {
        isLiveMode = true
        binding.btnModeLive.backgroundTintList =
            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
        binding.btnModeUpload.backgroundTintList =
            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
        binding.previewView.visibility = View.VISIBLE
        binding.videoFrameView.visibility = View.GONE
        binding.btnRecord.text = "START RECORDING"
        tracker.reset()
    }

    private fun switchToUploadMode() {
        isLiveMode = false
        binding.btnModeUpload.backgroundTintList =
            ContextCompat.getColorStateList(this, android.R.color.holo_blue_dark)
        binding.btnModeLive.backgroundTintList =
            ContextCompat.getColorStateList(this, android.R.color.darker_gray)
        if (isRecording) stopRecording()
        binding.previewView.visibility = View.GONE
        binding.videoFrameView.visibility = View.VISIBLE
        binding.btnRecord.text = "UPLOAD VIDEO"
        tracker.reset()
    }

    private fun startCamera() {
        detector.setup()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also { it.setAnalyzer(cameraExecutor) { image -> processFrame(image) } }

            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HD)).build()
            videoCapture = VideoCapture.withOutput(recorder)

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_BACK_CAMERA,
                    preview, imageAnalyzer, videoCapture
                )
            } catch (e: Exception) { Log.e(TAG, "Camera bind failed", e) }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun processFrame(imageProxy: ImageProxy) {
        if (!isLiveMode) { imageProxy.close(); return }
        val bitmap = imageProxy.toBitmap()
        val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
        imageProxy.close()

        val detections = detector.detect(rotated)
        val output = tracker.update(detections, SystemClock.elapsedRealtime())
        runOnUiThread { binding.overlayView.setResults(output) }
    }

    private fun toggleRecording() { if (!isRecording) startRecording() else stopRecording() }

    private fun startRecording() {
        val vc = videoCapture ?: return
        tracker.reset()
        val outputFile = File(
            getExternalFilesDir(null),
            "bowling_${System.currentTimeMillis()}.mp4"
        )
        val outputOptions = FileOutputOptions.Builder(outputFile).build()

        recording = vc.output.prepareRecording(this, outputOptions)
            .start(ContextCompat.getMainExecutor(this)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        isRecording = true
                        binding.btnRecord.text = "STOP RECORDING"
                        binding.btnRecord.backgroundTintList =
                            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)
                    }
                    is VideoRecordEvent.Finalize -> {
                        isRecording = false
                        binding.btnRecord.text = "START RECORDING"
                        binding.btnRecord.backgroundTintList =
                            ContextCompat.getColorStateList(this, android.R.color.holo_green_dark)
                        showFinalScore()
                        if (event.hasError()) Log.e(TAG, "Recording error: ${event.error}")
                    }
                }
            }
    }

    private fun stopRecording() { recording?.stop(); recording = null }

    private fun pickVideo() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
        videoPickerLauncher.launch(intent)
    }

    private fun processSelectedVideo(uri: Uri) {
        tracker.reset()
        annotatedFrames.clear()
        processedVideoUri = null
        binding.finalScoreOverlay.visibility = View.GONE
        binding.processingOverlay.visibility = View.VISIBLE
        binding.btnRecord.isEnabled = false

        Thread {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this, uri)
                val durationMs =
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLong() ?: 0L
                var t = 0L
                val stepMs = 100L

                while (t < durationMs) {
                    val frame = retriever.getFrameAtTime(
                        t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
                    )
                    frame?.let { bmp ->
                        val detections = detector.detect(bmp)
                        val output = tracker.update(detections, t)

                        val annotated = bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                        val canvas = android.graphics.Canvas(annotated)
                        drawOutputOnBitmap(canvas, output, annotated.width, annotated.height)
                        annotatedFrames.add(annotated)

                        runOnUiThread {
                            binding.videoFrameView.setImageBitmap(bmp)
                            binding.overlayView.setResults(output)
                            binding.progressBar.progress =
                                ((t.toFloat() / durationMs) * 100).toInt()
                            binding.tvProgressPercent.text = "${binding.progressBar.progress}%"
                        }
                    }
                    t += stepMs
                    Thread.sleep(10)
                }
                runOnUiThread {
                    binding.processingOverlay.visibility = View.GONE
                    binding.btnRecord.isEnabled = true
                    showFinalScore()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Video Error: ${e.message}")
                runOnUiThread {
                    binding.processingOverlay.visibility = View.GONE
                    binding.btnRecord.isEnabled = true
                }
            } finally {
                retriever.release()
            }
        }.start()
    }

    private fun drawOutputOnBitmap(canvas: android.graphics.Canvas, output: TrackerOutput, w: Int, h: Int) {
        val sx = w.toFloat(); val sy = h.toFloat()
        val strokeW = (w * 0.007f).coerceAtLeast(4f)
        val txtSize = (w * 0.045f).coerceAtLeast(24f)

        val carP = android.graphics.Paint().apply { color = android.graphics.Color.CYAN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
        val standP = android.graphics.Paint().apply { color = android.graphics.Color.GREEN; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
        val fallP = android.graphics.Paint().apply { color = android.graphics.Color.RED; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; isAntiAlias = true }
        val txtP = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = txtSize; typeface = android.graphics.Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK); isAntiAlias = true }
        val pathP = android.graphics.Paint().apply { color = android.graphics.Color.YELLOW; style = android.graphics.Paint.Style.STROKE; strokeWidth = strokeW; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND; isAntiAlias = true }

        if (output.carPath.size >= 2) {
            val path = android.graphics.Path()
            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
            for (i in 1 until output.carPath.size) path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
            canvas.drawPath(path, pathP)
        }
        for ((box, conf) in output.carBoxes) {
            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
            canvas.drawRect(r, carP)
            canvas.drawText("car ${(conf*100).toInt()}%", r.left+4f, r.top - 6f, txtP)
        }
        for (pin in output.pinStates) {
            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
            val r = android.graphics.RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
            canvas.drawRect(r, if (pin.fallen) fallP else standP)
            val lbl = (if (pin.fallen) "fallen" else "standing") + " ID:${pin.trackId}"
            canvas.drawText(lbl, r.left+4f, r.top - 6f, txtP)
            if (pin.fallen) {
                canvas.drawText("#${pin.fallOrder}", r.centerX(), r.bottom + txtSize * 1.1f, txtP.apply { textAlign = android.graphics.Paint.Align.CENTER })
                pin.fallenAtSeconds?.let { ts ->
                    canvas.drawText("@${"%.1f".format(ts)}s", r.centerX(), r.bottom + txtSize * 2.2f, txtP)
                }
                txtP.textAlign = android.graphics.Paint.Align.LEFT
            }
        }
        val hudP = android.graphics.Paint().apply { color = android.graphics.Color.BLACK; alpha = 160 }
        canvas.drawRect(20f, 20f, 520f, 220f, hudP)
        txtP.color = android.graphics.Color.YELLOW; txtP.textSize = txtSize * 1.1f
        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 40f, 90f, txtP)
        txtP.color = android.graphics.Color.WHITE; txtP.textSize = txtSize
        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 40f, 140f, txtP)
    }

    private fun saveAnnotatedVideo() {
        if (annotatedFrames.isEmpty()) {
            android.widget.Toast.makeText(this, "No frames to save", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnDownload.isEnabled = false
        binding.btnDownload.text = "Saving..."

        Thread {
            try {
                val fps  = 10
                val srcW = annotatedFrames[0].width
                val srcH = annotatedFrames[0].height
                val encW = if (srcW % 2 == 0) srcW else srcW - 1
                val encH = if (srcH % 2 == 0) srcH else srcH - 1

                val fname   = "bowling_result_${System.currentTimeMillis()}.mp4"
                val outFile = java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), fname)

                val format = android.media.MediaFormat.createVideoFormat(
                    android.media.MediaFormat.MIMETYPE_VIDEO_AVC, encW, encH
                ).apply {
                    setInteger(android.media.MediaFormat.KEY_BIT_RATE, 3_000_000)
                    setInteger(android.media.MediaFormat.KEY_FRAME_RATE, fps)
                    setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                    setInteger(android.media.MediaFormat.KEY_COLOR_FORMAT,
                        android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                }

                val encoder = android.media.MediaCodec.createEncoderByType(
                    android.media.MediaFormat.MIMETYPE_VIDEO_AVC)
                encoder.configure(format, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE)
                encoder.start()

                val muxer      = android.media.MediaMuxer(outFile.absolutePath,
                    android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                var trackIdx   = -1
                var muxStarted = false
                val bufInfo    = android.media.MediaCodec.BufferInfo()
                val usPerFrame = 1_000_000L / fps

                fun toNV12(bmp: android.graphics.Bitmap): ByteArray {
                    val w = bmp.width; val h = bmp.height
                    val px = IntArray(w * h)
                    bmp.getPixels(px, 0, w, 0, 0, w, h)
                    val out = ByteArray(w * h * 3 / 2)
                    var uvOff = w * h
                    for (row in 0 until h) {
                        for (col in 0 until w) {
                            val p = px[row * w + col]
                            val r = (p shr 16) and 0xFF
                            val g = (p shr 8)  and 0xFF
                            val b =  p         and 0xFF
                            out[row * w + col] = (((66*r + 129*g + 25*b + 128) shr 8) + 16)
                                .coerceIn(0, 255).toByte()
                            if (row % 2 == 0 && col % 2 == 0 && uvOff + 1 < out.size) {
                                out[uvOff++] = (((-38*r - 74*g + 112*b + 128) shr 8) + 128)
                                    .coerceIn(0, 255).toByte()
                                out[uvOff++] = (((112*r - 94*g - 18*b + 128) shr 8) + 128)
                                    .coerceIn(0, 255).toByte()
                            }
                        }
                    }
                    return out
                }

                fun drain(eos: Boolean) {
                    if (eos) {
                        val i = encoder.dequeueInputBuffer(10_000L)
                        if (i >= 0) encoder.queueInputBuffer(i, 0, 0, 0,
                            android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                    while (true) {
                        val o = encoder.dequeueOutputBuffer(bufInfo, 10_000L)
                        when {
                            o == android.media.MediaCodec.INFO_TRY_AGAIN_LATER ->
                            { if (!eos) return else continue }
                            o == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                trackIdx = muxer.addTrack(encoder.outputFormat)
                                muxer.start(); muxStarted = true
                            }
                            o >= 0 -> {
                                val buf = encoder.getOutputBuffer(o)
                                if (buf != null && muxStarted && bufInfo.size > 0 &&
                                    bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0)
                                    muxer.writeSampleData(trackIdx, buf, bufInfo)
                                encoder.releaseOutputBuffer(o, false)
                                if (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                            }
                        }
                    }
                }

                for ((idx, bmp) in annotatedFrames.withIndex()) {
                    val scaled = if (bmp.width == encW && bmp.height == encH) bmp
                    else android.graphics.Bitmap.createScaledBitmap(bmp, encW, encH, true)
                    val yuv = toNV12(scaled)
                    val inIdx = encoder.dequeueInputBuffer(100_000L)
                    if (inIdx >= 0) {
                        encoder.getInputBuffer(inIdx)!!.apply { clear(); put(yuv) }
                        encoder.queueInputBuffer(inIdx, 0, yuv.size, idx * usPerFrame, 0)
                    }
                    drain(false)
                    val pct = ((idx + 1) * 100) / annotatedFrames.size
                    runOnUiThread { binding.btnDownload.text = "Saving $pct%" }
                }
                drain(true)

                encoder.stop(); encoder.release()
                if (muxStarted) { muxer.stop(); muxer.release() }

                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, fname)
                    put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(android.provider.MediaStore.Video.Media.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_MOVIES)
                }
                val dest = contentResolver.insert(
                    android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                dest?.let {
                    contentResolver.openOutputStream(it)?.use { os ->
                        outFile.inputStream().use { ins -> ins.copyTo(os) }
                    }
                    processedVideoUri = it
                }
                outFile.delete()

                runOnUiThread {
                    binding.btnDownload.isEnabled = true
                    binding.btnDownload.text = "Download Video"
                    android.widget.Toast.makeText(
                        this, "✅ Saved to Gallery → Movies!", android.widget.Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Save error: ${e.message}", e)
                runOnUiThread {
                    binding.btnDownload.isEnabled = true
                    binding.btnDownload.text = "Download Video"
                    android.widget.Toast.makeText(
                        this, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun showFinalScore() {
        val lastOutput = tracker.getLastOutput() ?: return
        binding.finalScoreOverlay.visibility = View.VISIBLE
        binding.tvFinalTime.text = "Time: ${"%.1f".format(lastOutput.elapsedSeconds)}s"

        val count = lastOutput.totalKnockedDown
        binding.tvFinalPins.text = when (count) {
            0    -> "No pins down"
            1    -> "1 pin down"
            10   -> "STRIKE!  All 10 down"
            else -> "$count pins down"
        }

        val fallen = lastOutput.pinStates
            .filter { it.fallen && it.fallOrder != null && it.fallenAtSeconds != null }
            .sortedBy { it.fallOrder }

        if (fallen.isNotEmpty()) {
            val sb = StringBuilder()
            for (pin in fallen) {
                val t = "%.1f".format(pin.fallenAtSeconds ?: 0f)
                sb.append("Pin #${pin.fallOrder}  →  ${t}s\n")
            }
            binding.tvFinalTimestamps.text = sb.toString().trimEnd()
            binding.tvFinalTimestamps.visibility = View.VISIBLE
        } else {
            binding.tvFinalTimestamps.visibility = View.GONE
        }
    }

    private fun resetSession() {
        if (isRecording) stopRecording()
        tracker.reset()
        binding.overlayView.clear()
        binding.videoFrameView.setImageDrawable(null)
        binding.finalScoreOverlay.visibility = View.GONE
        binding.processingOverlay.visibility = View.GONE
        binding.btnRecord.isEnabled = true
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val TAG = "BowlingCV"
        private const val REQUEST_CODE = 10
        private val REQUIRED_PERMISSIONS =
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    }
}