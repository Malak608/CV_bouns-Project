////////////////////////package com.dsai352.cv_bonus
////////////////////////
////////////////////////import android.content.Context
////////////////////////import android.graphics.*
////////////////////////import android.util.AttributeSet
////////////////////////import android.view.View
////////////////////////
////////////////////////class OverlayView @JvmOverloads constructor(
////////////////////////    context: Context, attrs: AttributeSet? = null
////////////////////////) : View(context, attrs) {
////////////////////////
////////////////////////    private var results: TrackerOutput? = null
////////////////////////    private var imageWidth = 1
////////////////////////    private var imageHeight = 1
////////////////////////
////////////////////////    private val standingPaint = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 5f }
////////////////////////    private val fallenPaint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 5f }
////////////////////////    private val textPaint = Paint().apply { color = Color.WHITE; textSize = 40f; typeface = Typeface.DEFAULT_BOLD }
////////////////////////    private val pathPaint = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 8f }
////////////////////////
////////////////////////    fun setResults(output: TrackerOutput, imgW: Int, imgH: Int) {
////////////////////////        results = output
////////////////////////        imageWidth = imgW
////////////////////////        imageHeight = imgH
////////////////////////        invalidate()
////////////////////////    }
////////////////////////
////////////////////////    fun clear() { results = null; invalidate() }
////////////////////////
////////////////////////    override fun onDraw(canvas: Canvas) {
////////////////////////        super.onDraw(canvas)
////////////////////////        val output = results ?: return
////////////////////////
////////////////////////        val sx = width.toFloat() / imageWidth
////////////////////////        val sy = height.toFloat() / imageHeight
////////////////////////
////////////////////////        for (pin in output.pinStates) {
////////////////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
////////////////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
////////////////////////
////////////////////////            canvas.drawRoundRect(rect, 10f, 10f, if (pin.fallen) fallenPaint else standingPaint)
////////////////////////            canvas.drawText("ID:${pin.trackId}", rect.left, rect.top - 10f, textPaint)
////////////////////////
////////////////////////            if (pin.fallen) {
////////////////////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 40f, textPaint)
////////////////////////            }
////////////////////////        }
////////////////////////
////////////////////////        if (output.carPath.size >= 2) {
////////////////////////            val path = Path()
////////////////////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
////////////////////////            for (i in 1 until output.carPath.size) {
////////////////////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
////////////////////////            }
////////////////////////            canvas.drawPath(path, pathPaint)
////////////////////////        }
////////////////////////
////////////////////////        canvas.drawText("Score: ${output.totalKnockedDown}/10", 50f, 100f, textPaint.apply { textSize = 60f })
////////////////////////        canvas.drawText("Time: %.1fs".format(output.elapsedSeconds), 50f, 170f, textPaint.apply { textSize = 50f })
////////////////////////    }
////////////////////////}
//////////////////////
//////////////////////package com.dsai352.cv_bonus
//////////////////////
//////////////////////import android.content.Context
//////////////////////import android.graphics.*
//////////////////////import android.util.AttributeSet
//////////////////////import android.view.View
//////////////////////
//////////////////////class OverlayView @JvmOverloads constructor(
//////////////////////    context: Context, attrs: AttributeSet? = null
//////////////////////) : View(context, attrs) {
//////////////////////
//////////////////////    private var results: TrackerOutput? = null
//////////////////////    private val standingPaint = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 8f }
//////////////////////    private val fallenPaint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 8f }
//////////////////////    private val textPaint = Paint().apply { color = Color.YELLOW; textSize = 45f; typeface = Typeface.DEFAULT_BOLD }
//////////////////////
//////////////////////    fun setResults(output: TrackerOutput) {
//////////////////////        results = output
//////////////////////        invalidate()
//////////////////////    }
//////////////////////
//////////////////////    fun clear() { results = null; invalidate() }
//////////////////////
//////////////////////    override fun onDraw(canvas: Canvas) {
//////////////////////        super.onDraw(canvas)
//////////////////////        val output = results ?: return
//////////////////////
//////////////////////        // Mapping men Normalized [0-1] le Pixels el-shasha
//////////////////////        val sx = width.toFloat()
//////////////////////        val sy = height.toFloat()
//////////////////////
//////////////////////        for (pin in output.pinStates) {
//////////////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////////////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
//////////////////////
//////////////////////            canvas.drawRoundRect(rect, 15f, 15f, if (pin.fallen) fallenPaint else standingPaint)
//////////////////////            canvas.drawText("ID:${pin.trackId}", rect.left, rect.top - 15f, textPaint)
//////////////////////        }
//////////////////////
//////////////////////        // Score display
//////////////////////        val scorePaint = Paint().apply { color = Color.WHITE; textSize = 70f; typeface = Typeface.DEFAULT_BOLD }
//////////////////////        canvas.drawText("Score: ${output.totalKnockedDown}/10", 60f, 120f, scorePaint)
//////////////////////    }
//////////////////////}
////////////////////
////////////////////package com.dsai352.cv_bonus
////////////////////
////////////////////import android.content.Context
////////////////////import android.graphics.*
////////////////////import android.util.AttributeSet
////////////////////import android.view.View
////////////////////
////////////////////class OverlayView @JvmOverloads constructor(
////////////////////    context: Context, attrs: AttributeSet? = null
////////////////////) : View(context, attrs) {
////////////////////
////////////////////    private var results: TrackerOutput? = null
////////////////////
////////////////////    // Setup el-alwan wel-stlyes
////////////////////    private val standingPaint = Paint().apply {
////////////////////        color = Color.GREEN
////////////////////        style = Paint.Style.STROKE
////////////////////        strokeWidth = 8f
////////////////////    }
////////////////////    private val fallenPaint = Paint().apply {
////////////////////        color = Color.RED
////////////////////        style = Paint.Style.STROKE
////////////////////        strokeWidth = 8f
////////////////////    }
////////////////////    private val pathPaint = Paint().apply {
////////////////////        color = Color.CYAN
////////////////////        style = Paint.Style.STROKE
////////////////////        strokeWidth = 10f
////////////////////        strokeCap = Paint.Cap.ROUND
////////////////////    }
////////////////////    private val textPaint = Paint().apply {
////////////////////        color = Color.YELLOW
////////////////////        textSize = 45f
////////////////////        typeface = Typeface.DEFAULT_BOLD
////////////////////        setShadowLayer(5f, 0f, 0f, Color.BLACK) // 3shan el-klam yban f-el-video
////////////////////    }
////////////////////
////////////////////    fun setResults(output: TrackerOutput) {
////////////////////        results = output
////////////////////        invalidate()
////////////////////    }
////////////////////
////////////////////    fun clear() {
////////////////////        results = null
////////////////////        invalidate()
////////////////////    }
////////////////////
////////////////////    override fun onDraw(canvas: Canvas) {
////////////////////        super.onDraw(canvas)
////////////////////        val output = results ?: return
////////////////////
////////////////////        // Mapping men Normalized [0-1] le Pixels el-shasha el-7alya
////////////////////        val sx = width.toFloat()
////////////////////        val sy = height.toFloat()
////////////////////
////////////////////        // 1. Draw Pins (Standing & Fallen)
////////////////////        for (pin in output.pinStates) {
////////////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
////////////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
////////////////////
////////////////////            // Rasm el-Box
////////////////////            canvas.drawRoundRect(rect, 15f, 15f, if (pin.fallen) fallenPaint else standingPaint)
////////////////////
////////////////////            // Rasm el-ID
////////////////////            canvas.drawText("ID:${pin.trackId}", rect.left, rect.top - 15f, textPaint)
////////////////////
////////////////////            // Law el-pin we2e3, ersmi el-raqam bta3o (Fall Order)
////////////////////            if (pin.fallen) {
////////////////////                val orderPaint = Paint(textPaint).apply { color = Color.RED; textSize = 50f }
////////////////////                canvas.drawText("#${pin.fallOrder}", rect.centerX() - 20f, rect.bottom + 50f, orderPaint)
////////////////////            }
////////////////////        }
////////////////////
////////////////////        // 2. Draw Car Path (El-khat el-cyan)
////////////////////        if (output.carPath.size >= 2) {
////////////////////            val path = Path()
////////////////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
////////////////////            for (i in 1 until output.carPath.size) {
////////////////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
////////////////////            }
////////////////////            canvas.drawPath(path, pathPaint)
////////////////////        }
////////////////////
////////////////////        // 3. Score & Time Display
////////////////////        val scorePaint = Paint().apply {
////////////////////            color = Color.WHITE
////////////////////            textSize = 70f
////////////////////            typeface = Typeface.DEFAULT_BOLD
////////////////////            setShadowLayer(10f, 0f, 0f, Color.BLACK)
////////////////////        }
////////////////////
////////////////////        canvas.drawText("Score: ${output.totalKnockedDown}/10", 60f, 120f, scorePaint)
////////////////////
////////////////////        val timePaint = Paint(scorePaint).apply { textSize = 50f; color = Color.LTGRAY }
////////////////////        canvas.drawText("Time: %.1fs".format(output.elapsedSeconds), 60f, 190f, timePaint)
////////////////////    }
////////////////////}
////////////////////
//////////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.content.Context
//////////////////import android.graphics.*
//////////////////import android.util.AttributeSet
//////////////////import android.view.View
//////////////////
//////////////////class OverlayView @JvmOverloads constructor(
//////////////////    context: Context, attrs: AttributeSet? = null
//////////////////) : View(context, attrs) {
//////////////////
//////////////////    private var results: TrackerOutput? = null
//////////////////
//////////////////    // Paints metza6ata lel-professional look
//////////////////    private val standingPaint = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 5f }
//////////////////    private val fallenPaint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 5f }
//////////////////    private val pathPaint = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND }
//////////////////    private val textPaint = Paint().apply { color = Color.YELLOW; textSize = 30f; typeface = Typeface.MONOSPACE; setShadowLayer(5f, 0f, 0f, Color.BLACK) }
//////////////////
//////////////////    fun setResults(output: TrackerOutput) {
//////////////////        results = output
//////////////////        invalidate()
//////////////////    }
//////////////////
//////////////////    fun clear() { results = null; invalidate() }
//////////////////
//////////////////    override fun onDraw(canvas: Canvas) {
//////////////////        super.onDraw(canvas)
//////////////////        val output = results ?: return
//////////////////
//////////////////        // --- KEY FIX: Calculate Video Bounds to match ImageView's "fitCenter" ---
//////////////////        val viewWidth = width.toFloat()
//////////////////        val viewHeight = height.toFloat()
//////////////////
//////////////////        // We assume 16:9 or similar, but for simplicity, we map 0-1 to view size
//////////////////        // with a small padding check if needed.
//////////////////        val sx = viewWidth
//////////////////        val sy = viewHeight
//////////////////
//////////////////        // 1. Draw Car Path (Under pins)
//////////////////        if (output.carPath.size >= 2) {
//////////////////            val path = Path()
//////////////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//////////////////            for (i in 1 until output.carPath.size) {
//////////////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//////////////////            }
//////////////////            canvas.drawPath(path, pathPaint)
//////////////////        }
//////////////////
//////////////////        // 2. Draw Pins with Labeling zay el-PC
//////////////////        for (pin in output.pinStates) {
//////////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
//////////////////
//////////////////            canvas.drawRect(rect, if (pin.fallen) fallenPaint else standingPaint)
//////////////////
//////////////////            val label = "ID:${pin.trackId} ${if(pin.fallen) "FALLEN" else "STANDING"}"
//////////////////            canvas.drawText(label, rect.left, rect.top - 10f, textPaint)
//////////////////
//////////////////            if (pin.fallen) {
//////////////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 35f,
//////////////////                    Paint(textPaint).apply { color = Color.RED; textAlign = Paint.Align.CENTER })
//////////////////            }
//////////////////        }
//////////////////
//////////////////        // 3. Score HUD (Top Left) zay el-PC screenshot
//////////////////        drawHUD(canvas, output)
//////////////////    }
//////////////////
//////////////////    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
//////////////////        val hudPaint = Paint().apply { color = Color.BLACK; alpha = 160 }
//////////////////        canvas.drawRect(40f, 40f, 450f, 220f, hudPaint)
//////////////////
//////////////////        val hText = Paint().apply { color = Color.YELLOW; textSize = 45f; typeface = Typeface.DEFAULT_BOLD }
//////////////////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 60f, 100f, hText)
//////////////////        canvas.drawText("TIME: %.2fs".format(output.elapsedSeconds), 60f, 155f, hText.apply { textSize = 35f; color = Color.WHITE })
//////////////////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 60f, 195f, hText.apply { textSize = 30f; color = Color.CYAN })
//////////////////    }
//////////////////}
////////////////
//////////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.content.Context
//////////////////import android.graphics.*
//////////////////import android.util.AttributeSet
//////////////////import android.view.View
//////////////////
//////////////////class OverlayView @JvmOverloads constructor(
//////////////////    context: Context, attrs: AttributeSet? = null
//////////////////) : View(context, attrs) {
//////////////////
//////////////////    private var results: TrackerOutput? = null
//////////////////
//////////////////    private val standingPaint = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 6f }
//////////////////    private val fallenPaint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 6f }
//////////////////    private val pathPaint = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND }
//////////////////    private val textPaint = Paint().apply { color = Color.YELLOW; textSize = 35f; typeface = Typeface.MONOSPACE; setShadowLayer(5f, 0f, 0f, Color.BLACK) }
//////////////////
//////////////////    fun setResults(output: TrackerOutput) {
//////////////////        results = output
//////////////////        invalidate()
//////////////////    }
//////////////////
//////////////////    fun clear() { results = null; invalidate() }
//////////////////
//////////////////    override fun onDraw(canvas: Canvas) {
//////////////////        super.onDraw(canvas)
//////////////////        val output = results ?: return
//////////////////
//////////////////        val sx = width.toFloat()
//////////////////        val sy = height.toFloat()
//////////////////
//////////////////        // 1. Draw Car Path
//////////////////        if (output.carPath.size >= 2) {
//////////////////            val path = Path()
//////////////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//////////////////            for (i in 1 until output.carPath.size) {
//////////////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//////////////////            }
//////////////////            canvas.drawPath(path, pathPaint)
//////////////////        }
//////////////////
//////////////////        // 2. Draw Pins
//////////////////        for (pin in output.pinStates) {
//////////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
//////////////////
//////////////////            canvas.drawRect(rect, if (pin.fallen) fallenPaint else standingPaint)
//////////////////
//////////////////            val label = "ID:${pin.trackId}"
//////////////////            canvas.drawText(label, rect.left, rect.top - 10f, textPaint)
//////////////////
//////////////////            if (pin.fallen) {
//////////////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 40f,
//////////////////                    Paint(textPaint).apply { color = Color.RED; textAlign = Paint.Align.CENTER; textSize = 40f })
//////////////////            }
//////////////////        }
//////////////////
//////////////////        // 3. Score HUD
//////////////////        drawHUD(canvas, output)
//////////////////    }
//////////////////
//////////////////    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
//////////////////        val hudPaint = Paint().apply { color = Color.BLACK; alpha = 170 }
//////////////////        canvas.drawRect(30f, 30f, 500f, 230f, hudPaint)
//////////////////
//////////////////        val hText = Paint().apply { color = Color.YELLOW; textSize = 45f; typeface = Typeface.DEFAULT_BOLD }
//////////////////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 50f, 90f, hText)
//////////////////        canvas.drawText("TIME: %.2fs".format(output.elapsedSeconds), 50f, 150f, hText.apply { textSize = 35f; color = Color.WHITE })
//////////////////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 50f, 200f, hText.apply { textSize = 32f; color = Color.CYAN })
//////////////////    }
//////////////////}
////////////////
////////////////
////////////////package com.dsai352.cv_bonus
////////////////
////////////////import android.content.Context
////////////////import android.graphics.Bitmap
////////////////import android.graphics.RectF
////////////////import android.util.Log
////////////////import org.tensorflow.lite.Interpreter
////////////////import java.io.FileInputStream
////////////////import java.nio.ByteBuffer
////////////////import java.nio.ByteOrder
////////////////import java.nio.MappedByteBuffer
////////////////import java.nio.channels.FileChannel
////////////////
////////////////data class Detection(
////////////////    val boundingBox: RectF,
////////////////    val classId: Int,
////////////////    val label: String,
////////////////    val confidence: Float
////////////////)
////////////////
////////////////class Detector(private val context: Context) {
////////////////
////////////////    // Et-2akedy en el-ism dah mazbout f-folder el-assets
////////////////    private val modelPath = "bowling_model_final.tflite"
////////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
////////////////    private var inputSize = 320
////////////////    private lateinit var interpreter: Interpreter
////////////////
////////////////    fun setup() {
////////////////        try {
////////////////            val options = Interpreter.Options().setNumThreads(4)
////////////////            interpreter = Interpreter(loadModel(), options)
////////////////
////////////////            // Bey-shoof el-model 3ayez input kam (ghaleban 320)
////////////////            val inputShape = interpreter.getInputTensor(0).shape()
////////////////            inputSize = inputShape[1]
////////////////            Log.d("Detector", "Model Loaded: ${inputSize}x${inputSize}")
////////////////        } catch (e: Exception) {
////////////////            Log.e("Detector", "Setup Error: ${e.message}")
////////////////        }
////////////////    }
////////////////
////////////////    fun detect(bitmap: Bitmap): List<Detection> {
////////////////        if (!::interpreter.isInitialized) return emptyList()
////////////////
////////////////        // 1. Resize el-soura
////////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
////////////////
////////////////        // 2. Prepare Buffer (Float32: 4 bytes per channel)
////////////////        // Dah el-hal le-moshkelt el-1228800 bytes
////////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
////////////////        buffer.order(ByteOrder.nativeOrder())
////////////////
////////////////        val pixels = IntArray(inputSize * inputSize)
////////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
////////////////
////////////////        for (pixel in pixels) {
////////////////            // Normalization men 0-255 le 0.0-1.0 (Float)
////////////////            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f) // Red
////////////////            buffer.putFloat(((pixel shr 8) and 0xFF) / 255.0f)  // Green
////////////////            buffer.putFloat((pixel and 0xFF) / 255.0f)         // Blue
////////////////        }
////////////////        buffer.rewind()
////////////////
////////////////        // 3. Prepare 4 Outputs (NMS Model Structure)
////////////////        val outBoxes = Array(1) { Array(100) { FloatArray(4) } }   // Bounding Boxes
////////////////        val outClasses = Array(1) { FloatArray(100) }              // Class IDs
////////////////        val outScores = Array(1) { FloatArray(100) }               // Confidence Scores
////////////////        val outCount = FloatArray(1)                               // Number of detections
////////////////
////////////////        val outputMap = mapOf(
////////////////            0 to outBoxes,
////////////////            1 to outClasses,
////////////////            2 to outScores,
////////////////            3 to outCount
////////////////        )
////////////////
////////////////        // 4. Run Inference
////////////////        try {
////////////////            interpreter.runForMultipleInputsOutputs(arrayOf(buffer), outputMap)
////////////////        } catch (e: Exception) {
////////////////            Log.e("Detector", "Inference Error: ${e.message}")
////////////////            return emptyList()
////////////////        }
////////////////
////////////////        // 5. Post-Process (Results are already Normalized 0.0 to 1.0)
////////////////        val detections = mutableListOf<Detection>()
////////////////        val count = outCount[0].toInt().coerceAtMost(100)
////////////////
////////////////        for (i in 0 until count) {
////////////////            val confidence = outScores[0][i]
////////////////            if (confidence > 0.40f) { // Threshold
////////////////                val classIdx = outClasses[0][i].toInt()
////////////////                val label = labels.getOrElse(classIdx) { "unknown" }
////////////////                val box = outBoxes[0][i] // Format: [yMin, xMin, yMax, xMax]
////////////////
////////////////                // YOLO NMS Export: RectF(left, top, right, bottom)
////////////////                // We map [yMin, xMin, yMax, xMax] -> [xMin, yMin, xMax, yMax]
////////////////                detections.add(Detection(
////////////////                    RectF(box[1], box[0], box[3], box[2]),
////////////////                    classIdx,
////////////////                    label,
////////////////                    confidence
////////////////                ))
////////////////            }
////////////////        }
////////////////        return detections
////////////////    }
////////////////
////////////////    private fun loadModel(): MappedByteBuffer {
////////////////        val fd = context.assets.openFd(modelPath)
////////////////        val stream = FileInputStream(fd.fileDescriptor)
////////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
////////////////    }
////////////////
////////////////    fun close() {
////////////////        if (::interpreter.isInitialized) {
////////////////            interpreter.close()
////////////////        }
////////////////    }
////////////////}
//////////////
//////////////
//////////////package com.dsai352.cv_bonus
//////////////
//////////////import android.content.Context
//////////////import android.graphics.*
//////////////import android.util.AttributeSet
//////////////import android.view.View
//////////////
//////////////class OverlayView @JvmOverloads constructor(
//////////////    context: Context, attrs: AttributeSet? = null
//////////////) : View(context, attrs) {
//////////////
//////////////    private var results: TrackerOutput? = null
//////////////
//////////////    private val standingPaint = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 5f }
//////////////    private val fallenPaint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 5f }
//////////////    private val pathPaint = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND }
//////////////    private val textPaint = Paint().apply { color = Color.YELLOW; textSize = 30f; typeface = Typeface.MONOSPACE; setShadowLayer(5f, 0f, 0f, Color.BLACK) }
//////////////
//////////////    fun setResults(output: TrackerOutput) {
//////////////        results = output
//////////////        invalidate()
//////////////    }
//////////////
//////////////    fun clear() { results = null; invalidate() }
//////////////
//////////////    override fun onDraw(canvas: Canvas) {
//////////////        super.onDraw(canvas)
//////////////        val output = results ?: return
//////////////
//////////////        val sx = width.toFloat()
//////////////        val sy = height.toFloat()
//////////////
//////////////        // 1. Draw Car Path
//////////////        if (output.carPath.size >= 2) {
//////////////            val path = Path()
//////////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//////////////            for (i in 1 until output.carPath.size) {
//////////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//////////////            }
//////////////            canvas.drawPath(path, pathPaint)
//////////////        }
//////////////
//////////////        // 2. Draw Pins
//////////////        for (pin in output.pinStates) {
//////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
//////////////
//////////////            canvas.drawRect(rect, if (pin.fallen) fallenPaint else standingPaint)
//////////////
//////////////            val label = "ID:${pin.trackId}"
//////////////            canvas.drawText(label, rect.left, rect.top - 10f, textPaint)
//////////////
//////////////            if (pin.fallen) {
//////////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 35f,
//////////////                    Paint(textPaint).apply { color = Color.RED; textAlign = Paint.Align.CENTER })
//////////////            }
//////////////        }
//////////////
//////////////        // 3. Score HUD
//////////////        drawHUD(canvas, output)
//////////////    }
//////////////
//////////////    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
//////////////        val hudPaint = Paint().apply { color = Color.BLACK; alpha = 160 }
//////////////        canvas.drawRect(40f, 40f, 450f, 220f, hudPaint)
//////////////
//////////////        val hText = Paint().apply { color = Color.YELLOW; textSize = 45f; typeface = Typeface.DEFAULT_BOLD }
//////////////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 60f, 100f, hText)
//////////////        canvas.drawText("TIME: %.2fs".format(output.elapsedSeconds), 60f, 155f, hText.apply { textSize = 35f; color = Color.WHITE })
//////////////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 60f, 195f, hText.apply { textSize = 30f; color = Color.CYAN })
//////////////    }
//////////////}
////////////
////////////package com.dsai352.cv_bonus
////////////
////////////import android.content.Context
////////////import android.graphics.*
////////////import android.util.AttributeSet
////////////import android.view.View
////////////
////////////class OverlayView @JvmOverloads constructor(
////////////    context: Context, attrs: AttributeSet? = null
////////////) : View(context, attrs) {
////////////
////////////    private var results: TrackerOutput? = null
////////////
////////////    private val standingPaint = Paint().apply {
////////////        color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 6f
////////////    }
////////////    private val fallenPaint = Paint().apply {
////////////        color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 6f
////////////    }
////////////    private val pathPaint = Paint().apply {
////////////        color = Color.CYAN; style = Paint.Style.STROKE
////////////        strokeWidth = 8f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
////////////    }
////////////    private val textPaint = Paint().apply {
////////////        color = Color.YELLOW; textSize = 32f
////////////        typeface = Typeface.MONOSPACE; setShadowLayer(4f, 0f, 0f, Color.BLACK)
////////////    }
////////////    private val fallOrderPaint = Paint().apply {
////////////        color = Color.RED; textSize = 38f
////////////        typeface = Typeface.DEFAULT_BOLD
////////////        textAlign = Paint.Align.CENTER; setShadowLayer(4f, 0f, 0f, Color.BLACK)
////////////    }
////////////
////////////    fun setResults(output: TrackerOutput) { results = output; invalidate() }
////////////    fun clear() { results = null; invalidate() }
////////////
////////////    override fun onDraw(canvas: Canvas) {
////////////        super.onDraw(canvas)
////////////        val output = results ?: return
////////////
////////////        // coords are normalized [0,1] → multiply by view size
////////////        val sx = width.toFloat()
////////////        val sy = height.toFloat()
////////////
////////////        // 1. Car Path
////////////        if (output.carPath.size >= 2) {
////////////            val path = Path()
////////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
////////////            for (i in 1 until output.carPath.size)
////////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
////////////            canvas.drawPath(path, pathPaint)
////////////        }
////////////
////////////        // 2. Pin Boxes
////////////        for (pin in output.pinStates) {
////////////            val box = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
////////////            val rect = RectF(box.left * sx, box.top * sy, box.right * sx, box.bottom * sy)
////////////            canvas.drawRect(rect, if (pin.fallen) fallenPaint else standingPaint)
////////////            canvas.drawText("ID:${pin.trackId}", rect.left + 4f, rect.top - 8f, textPaint)
////////////            if (pin.fallen)
////////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 40f, fallOrderPaint)
////////////        }
////////////
////////////        // 3. HUD
////////////        drawHUD(canvas, output)
////////////    }
////////////
////////////    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
////////////        val bgPaint = Paint().apply { color = Color.BLACK; alpha = 160 }
////////////        canvas.drawRect(30f, 30f, 520f, 235f, bgPaint)
////////////
////////////        val scoreText = Paint().apply {
////////////            color = Color.YELLOW; textSize = 50f
////////////            typeface = Typeface.DEFAULT_BOLD; setShadowLayer(6f, 0f, 0f, Color.BLACK)
////////////        }
////////////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 100f, scoreText)
////////////        canvas.drawText("TIME: %.1fs".format(output.elapsedSeconds), 55f, 150f,
////////////            Paint(scoreText).apply { textSize = 38f; color = Color.WHITE })
////////////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 200f,
////////////            Paint(scoreText).apply { textSize = 34f; color = Color.CYAN })
////////////    }
////////////}
//////////
//////////package com.dsai352.cv_bonus
//////////
//////////import android.content.Context
//////////import android.graphics.*
//////////import android.util.AttributeSet
//////////import android.view.View
//////////
//////////class OverlayView @JvmOverloads constructor(
//////////    context: Context, attrs: AttributeSet? = null
//////////) : View(context, attrs) {
//////////
//////////    private var results: TrackerOutput? = null
//////////
//////////    // Car box — distinct color
//////////    private val carPaint = Paint().apply {
//////////        color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 7f
//////////    }
//////////    private val standingPaint = Paint().apply {
//////////        color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 6f
//////////    }
//////////    private val fallenPaint = Paint().apply {
//////////        color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 6f
//////////    }
//////////    private val pathPaint = Paint().apply {
//////////        color = Color.YELLOW; style = Paint.Style.STROKE
//////////        strokeWidth = 6f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
//////////    }
//////////    private val textPaint = Paint().apply {
//////////        color = Color.WHITE; textSize = 30f
//////////        typeface = Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 0f, Color.BLACK)
//////////    }
//////////    private val fallOrderPaint = Paint().apply {
//////////        color = Color.RED; textSize = 36f
//////////        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
//////////        setShadowLayer(4f, 0f, 0f, Color.BLACK)
//////////    }
//////////
//////////    fun setResults(output: TrackerOutput) { results = output; invalidate() }
//////////    fun clear() { results = null; invalidate() }
//////////
//////////    override fun onDraw(canvas: Canvas) {
//////////        super.onDraw(canvas)
//////////        val output = results ?: return
//////////
//////////        val sx = width.toFloat()
//////////        val sy = height.toFloat()
//////////
//////////        // 1. Car Path
//////////        if (output.carPath.size >= 2) {
//////////            val path = Path()
//////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//////////            for (i in 1 until output.carPath.size)
//////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//////////            canvas.drawPath(path, pathPaint)
//////////        }
//////////
//////////        // 2. Pin Boxes
//////////        for (pin in output.pinStates) {
//////////            val box  = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////////            val rect = RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//////////            val paint = if (pin.fallen) fallenPaint else standingPaint
//////////
//////////            canvas.drawRect(rect, paint)
//////////            canvas.drawText("ID:${pin.trackId}", rect.left + 4f, rect.top - 6f, textPaint)
//////////            if (pin.fallen)
//////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 38f, fallOrderPaint)
//////////        }
//////////
//////////        // 3. HUD
//////////        drawHUD(canvas, output)
//////////    }
//////////
//////////    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
//////////        val bg = Paint().apply { color = Color.BLACK; alpha = 170 }
//////////        canvas.drawRect(30f, 30f, 530f, 240f, bg)
//////////
//////////        val p = Paint().apply { typeface = Typeface.DEFAULT_BOLD; setShadowLayer(5f,0f,0f,Color.BLACK) }
//////////
//////////        p.color = Color.YELLOW; p.textSize = 52f
//////////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 100f, p)
//////////
//////////        p.color = Color.WHITE; p.textSize = 38f
//////////        canvas.drawText("TIME: %.1fs".format(output.elapsedSeconds), 55f, 152f, p)
//////////
//////////        p.color = Color.CYAN; p.textSize = 34f
//////////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 200f, p)
//////////    }
//////////}
////////package com.dsai352.cv_bonus
////////
////////import android.content.Context
////////import android.graphics.*
////////import android.util.AttributeSet
////////import android.view.View
////////
////////class OverlayView @JvmOverloads constructor(
////////    context: Context, attrs: AttributeSet? = null
////////) : View(context, attrs) {
////////
////////    private var results: TrackerOutput? = null
////////
////////    private val carPaint = Paint().apply {
////////        color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 7f; isAntiAlias = true
////////    }
////////    private val standingPaint = Paint().apply {
////////        color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
////////    }
////////    private val fallenPaint = Paint().apply {
////////        color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
////////    }
////////    private val pathPaint = Paint().apply {
////////        color = Color.YELLOW; style = Paint.Style.STROKE
////////        strokeWidth = 6f; strokeCap = Paint.Cap.ROUND
////////        strokeJoin = Paint.Join.ROUND; isAntiAlias = true
////////    }
////////    private val labelPaint = Paint().apply {
////////        color = Color.WHITE; textSize = 30f
////////        typeface = Typeface.DEFAULT_BOLD
////////        setShadowLayer(4f, 0f, 0f, Color.BLACK); isAntiAlias = true
////////    }
////////    private val fallOrderPaint = Paint().apply {
////////        color = Color.RED; textSize = 36f
////////        typeface = Typeface.DEFAULT_BOLD
////////        textAlign = Paint.Align.CENTER
////////        setShadowLayer(4f, 0f, 0f, Color.BLACK); isAntiAlias = true
////////    }
////////    private val hudBgPaint = Paint().apply { color = Color.BLACK; alpha = 170 }
////////    private val hudPaint = Paint().apply {
////////        typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
////////        setShadowLayer(5f, 0f, 0f, Color.BLACK)
////////    }
////////
////////    fun setResults(output: TrackerOutput) { results = output; invalidate() }
////////    fun clear() { results = null; invalidate() }
////////
////////    override fun onDraw(canvas: Canvas) {
////////        super.onDraw(canvas)
////////        val output = results ?: return
////////
////////        val sx = width.toFloat()
////////        val sy = height.toFloat()
////////
////////        // 1. Car Path
////////        if (output.carPath.size >= 2) {
////////            val path = Path()
////////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
////////            for (i in 1 until output.carPath.size)
////////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
////////            canvas.drawPath(path, pathPaint)
////////        }
////////
////////        // 2. Car Bounding Boxes
////////        for (carBox in output.carBoxes) {
////////            val rect = RectF(carBox.left*sx, carBox.top*sy, carBox.right*sx, carBox.bottom*sy)
////////            canvas.drawRect(rect, carPaint)
////////            canvas.drawText("car", rect.left + 4f, rect.top - 6f, labelPaint)
////////        }
////////
////////        // 3. Pin Boxes
////////        for (pin in output.pinStates) {
////////            val box  = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
////////            val rect = RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
////////            canvas.drawRect(rect, if (pin.fallen) fallenPaint else standingPaint)
////////            canvas.drawText("ID:${pin.trackId}", rect.left + 4f, rect.top - 6f, labelPaint)
////////            if (pin.fallen)
////////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 38f, fallOrderPaint)
////////        }
////////
////////        // 4. HUD
////////        canvas.drawRect(30f, 30f, 530f, 240f, hudBgPaint)
////////        hudPaint.color = Color.YELLOW; hudPaint.textSize = 52f
////////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 100f, hudPaint)
////////        hudPaint.color = Color.WHITE; hudPaint.textSize = 38f
////////        canvas.drawText("TIME: %.1fs".format(output.elapsedSeconds), 55f, 152f, hudPaint)
////////        hudPaint.color = Color.CYAN; hudPaint.textSize = 34f
////////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 200f, hudPaint)
////////    }
////////}
//////
//////package com.dsai352.cv_bonus
//////
//////import android.content.Context
//////import android.graphics.*
//////import android.util.AttributeSet
//////import android.view.View
//////
//////class OverlayView @JvmOverloads constructor(
//////    context: Context, attrs: AttributeSet? = null
//////) : View(context, attrs) {
//////
//////    private var results: TrackerOutput? = null
//////
//////    // Car box — cyan
//////    private val carPaint = Paint().apply {
//////        color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 7f; isAntiAlias = true
//////    }
//////    // Standing pins — green
//////    private val standingPaint = Paint().apply {
//////        color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
//////    }
//////    // Fallen pins — red
//////    private val fallenPaint = Paint().apply {
//////        color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
//////    }
//////    // Car path — yellow
//////    private val pathPaint = Paint().apply {
//////        color = Color.YELLOW; style = Paint.Style.STROKE
//////        strokeWidth = 6f; strokeCap = Paint.Cap.ROUND
//////        strokeJoin = Paint.Join.ROUND; isAntiAlias = true
//////    }
//////    // Label text
//////    private val labelPaint = Paint().apply {
//////        color = Color.WHITE; textSize = 28f
//////        typeface = Typeface.DEFAULT_BOLD
//////        setShadowLayer(4f, 0f, 0f, Color.BLACK); isAntiAlias = true
//////    }
//////    // Fall order (#1, #2 …)
//////    private val fallOrderPaint = Paint().apply {
//////        color = Color.RED; textSize = 34f
//////        typeface = Typeface.DEFAULT_BOLD
//////        textAlign = Paint.Align.CENTER
//////        setShadowLayer(4f, 0f, 0f, Color.BLACK); isAntiAlias = true
//////    }
//////    // Timestamp text under fallen pin
//////    private val tsPaint = Paint().apply {
//////        color = Color.YELLOW; textSize = 24f
//////        typeface = Typeface.DEFAULT_BOLD
//////        textAlign = Paint.Align.CENTER
//////        setShadowLayer(3f, 0f, 0f, Color.BLACK); isAntiAlias = true
//////    }
//////    // HUD
//////    private val hudBgPaint = Paint().apply { color = Color.BLACK; alpha = 170 }
//////    private val hudPaint = Paint().apply {
//////        typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
//////        setShadowLayer(5f, 0f, 0f, Color.BLACK)
//////    }
//////
//////    fun setResults(output: TrackerOutput) { results = output; invalidate() }
//////    fun clear() { results = null; invalidate() }
//////
//////    override fun onDraw(canvas: Canvas) {
//////        super.onDraw(canvas)
//////        val output = results ?: return
//////
//////        val sx = width.toFloat()
//////        val sy = height.toFloat()
//////
//////        // 1. Car Path
//////        if (output.carPath.size >= 2) {
//////            val path = Path()
//////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//////            for (i in 1 until output.carPath.size)
//////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//////            canvas.drawPath(path, pathPaint)
//////        }
//////
//////        // 2. Car Boxes  →  label = "car  XX%"
//////        for ((carBox, conf) in output.carBoxes) {
//////            val rect = RectF(carBox.left*sx, carBox.top*sy, carBox.right*sx, carBox.bottom*sy)
//////            canvas.drawRect(rect, carPaint)
//////            val lbl = "car  ${(conf*100).toInt()}%"
//////            canvas.drawText(lbl, rect.left + 4f, rect.top - 6f, labelPaint)
//////        }
//////
//////        // 3. Pin Boxes
//////        for (pin in output.pinStates) {
//////            val box   = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//////            val rect  = RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//////            val paint = if (pin.fallen) fallenPaint else standingPaint
//////            val cls   = if (pin.fallen) "fallen" else "standing"
//////
//////            canvas.drawRect(rect, paint)
//////
//////            // class name + ID  above box
//////            canvas.drawText("$cls  ID:${pin.trackId}", rect.left + 4f, rect.top - 6f, labelPaint)
//////
//////            if (pin.fallen) {
//////                // fall order  (#1 …)
//////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 36f, fallOrderPaint)
//////                // timestamp  (@ 3.2s)
//////                val ts = pin.fallenAtSeconds
//////                if (ts != null) {
//////                    canvas.drawText("@ ${"%.1f".format(ts)}s", rect.centerX(), rect.bottom + 62f, tsPaint)
//////                }
//////            }
//////        }
//////
//////        // 4. HUD (top-left)
//////        canvas.drawRect(30f, 30f, 540f, 250f, hudBgPaint)
//////        hudPaint.color = Color.YELLOW; hudPaint.textSize = 52f
//////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 100f, hudPaint)
//////        hudPaint.color = Color.WHITE; hudPaint.textSize = 38f
//////        canvas.drawText("TIME: %.1fs".format(output.elapsedSeconds), 55f, 152f, hudPaint)
//////        hudPaint.color = Color.CYAN; hudPaint.textSize = 34f
//////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 205f, hudPaint)
//////    }
//////}
////
////package com.dsai352.cv_bonus
////
////import android.content.Context
////import android.graphics.*
////import android.util.AttributeSet
////import android.view.View
////
////class OverlayView @JvmOverloads constructor(
////    context: Context, attrs: AttributeSet? = null
////) : View(context, attrs) {
////
////    private var results: TrackerOutput? = null
////
////    private val carPaint = Paint().apply {
////        color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 7f; isAntiAlias = true
////    }
////    private val standingPaint = Paint().apply {
////        color = Color.parseColor("#00E676")
////        style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
////    }
////    private val fallenPaint = Paint().apply {
////        color = Color.parseColor("#FF1744")
////        style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
////    }
////    private val pathPaint = Paint().apply {
////        color = Color.parseColor("#FFD740")
////        style = Paint.Style.STROKE
////        strokeWidth = 5f; strokeCap = Paint.Cap.ROUND
////        strokeJoin = Paint.Join.ROUND; isAntiAlias = true
////    }
////    private val labelPaint = Paint().apply {
////        color = Color.WHITE; textSize = 28f
////        typeface = Typeface.DEFAULT_BOLD
////        setShadowLayer(5f, 0f, 0f, Color.BLACK); isAntiAlias = true
////    }
////    private val fallOrderPaint = Paint().apply {
////        color = Color.parseColor("#FF6D00"); textSize = 34f
////        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
////        setShadowLayer(5f, 0f, 0f, Color.BLACK); isAntiAlias = true
////    }
////    private val tsPaint = Paint().apply {
////        color = Color.parseColor("#FFD740"); textSize = 24f
////        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
////        setShadowLayer(3f, 0f, 0f, Color.BLACK); isAntiAlias = true
////    }
////    private val hudBgPaint = Paint().apply {
////        color = Color.parseColor("#CC0A0A1A"); isAntiAlias = true
////    }
////    private val hudTextPaint = Paint().apply {
////        typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
////        setShadowLayer(6f, 0f, 0f, Color.BLACK)
////    }
////
////    fun setResults(output: TrackerOutput) { results = output; invalidate() }
////    fun clear() { results = null; invalidate() }
////
////    override fun onDraw(canvas: Canvas) {
////        super.onDraw(canvas)
////        val output = results ?: return
////
////        val sx = width.toFloat()
////        val sy = height.toFloat()
////
////        // 1. Car Path
////        if (output.carPath.size >= 2) {
////            val path = Path()
////            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
////            for (i in 1 until output.carPath.size)
////                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
////            canvas.drawPath(path, pathPaint)
////        }
////
////        // 2. Car Bounding Boxes
////        for ((carBox, conf) in output.carBoxes) {
////            val rect = RectF(carBox.left*sx, carBox.top*sy, carBox.right*sx, carBox.bottom*sy)
////            canvas.drawRect(rect, carPaint)
////            canvas.drawText("car  ${(conf*100).toInt()}%", rect.left + 4f, rect.top - 8f, labelPaint)
////        }
////
////        // 3. Pin Boxes
////        for (pin in output.pinStates) {
////            val box   = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
////            val rect  = RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
////            val paint = if (pin.fallen) fallenPaint else standingPaint
////            val cls   = if (pin.fallen) "fallen" else "standing"
////
////            canvas.drawRect(rect, paint)
////            canvas.drawText("$cls  ID:${pin.trackId}", rect.left + 4f, rect.top - 8f, labelPaint)
////
////            if (pin.fallen) {
////                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 38f, fallOrderPaint)
////                val ts = pin.fallenAtSeconds
////                if (ts != null) {
////                    canvas.drawText("@ ${"%.1f".format(ts)}s", rect.centerX(), rect.bottom + 64f, tsPaint)
////                }
////            }
////        }
////
////        // 4. HUD
////        drawHUD(canvas, output)
////    }
////
////    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
////        val bgRect = RectF(24f, 24f, 560f, 260f)
////        canvas.drawRoundRect(bgRect, 18f, 18f, hudBgPaint)
////
////        val accentPaint = Paint().apply {
////            color = Color.parseColor("#00E5FF"); isAntiAlias = true
////        }
////        canvas.drawRoundRect(RectF(24f, 24f, 36f, 260f), 18f, 18f, accentPaint)
////
////        hudTextPaint.color = Color.parseColor("#FFDD00"); hudTextPaint.textSize = 50f
////        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 95f, hudTextPaint)
////
////        hudTextPaint.color = Color.WHITE; hudTextPaint.textSize = 36f
////        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 55f, 148f, hudTextPaint)
////
////        hudTextPaint.color = Color.parseColor("#00E5FF"); hudTextPaint.textSize = 30f
////        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 200f, hudTextPaint)
////    }
////}
//
//package com.dsai352.cv_bonus
//
//import android.content.Context
//import android.graphics.*
//import android.util.AttributeSet
//import android.view.View
//
//class OverlayView @JvmOverloads constructor(
//    context: Context, attrs: AttributeSet? = null
//) : View(context, attrs) {
//
//    private var results: TrackerOutput? = null
//
//    private val carPaint = Paint().apply {
//        color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 7f; isAntiAlias = true
//    }
//    private val standingPaint = Paint().apply {
//        color = Color.parseColor("#00E676")
//        style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
//    }
//    private val fallenPaint = Paint().apply {
//        color = Color.parseColor("#FF1744")
//        style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
//    }
//    private val pathPaint = Paint().apply {
//        color = Color.parseColor("#FFD740")
//        style = Paint.Style.STROKE
//        strokeWidth = 5f; strokeCap = Paint.Cap.ROUND
//        strokeJoin = Paint.Join.ROUND; isAntiAlias = true
//    }
//    private val labelPaint = Paint().apply {
//        color = Color.WHITE; textSize = 28f
//        typeface = Typeface.DEFAULT_BOLD
//        setShadowLayer(5f, 0f, 0f, Color.BLACK); isAntiAlias = true
//    }
//    private val fallOrderPaint = Paint().apply {
//        color = Color.parseColor("#FF6D00"); textSize = 34f
//        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
//        setShadowLayer(5f, 0f, 0f, Color.BLACK); isAntiAlias = true
//    }
//    private val tsPaint = Paint().apply {
//        color = Color.parseColor("#FFD740"); textSize = 24f
//        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
//        setShadowLayer(3f, 0f, 0f, Color.BLACK); isAntiAlias = true
//    }
//    private val hudBgPaint = Paint().apply {
//        color = Color.parseColor("#CC0A0A1A"); isAntiAlias = true
//    }
//    private val hudTextPaint = Paint().apply {
//        typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
//        setShadowLayer(6f, 0f, 0f, Color.BLACK)
//    }
//
//    fun setResults(output: TrackerOutput) { results = output; invalidate() }
//    fun clear() { results = null; invalidate() }
//
//    override fun onDraw(canvas: Canvas) {
//        super.onDraw(canvas)
//        val output = results ?: return
//
//        val sx = width.toFloat()
//        val sy = height.toFloat()
//
//        // 1. Car Path
//        if (output.carPath.size >= 2) {
//            val path = Path()
//            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
//            for (i in 1 until output.carPath.size)
//                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
//            canvas.drawPath(path, pathPaint)
//        }
//
//        // 2. Car Bounding Box
//        for ((carBox, conf) in output.carBoxes) {
//            val rect = RectF(carBox.left*sx, carBox.top*sy, carBox.right*sx, carBox.bottom*sy)
//            canvas.drawRect(rect, carPaint)
//            canvas.drawText("car  ${(conf*100).toInt()}%", rect.left + 4f, rect.top - 8f, labelPaint)
//        }
//
//        // 3. Pin Boxes
//        for (pin in output.pinStates) {
//            val box   = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
//            val rect  = RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
//            val paint = if (pin.fallen) fallenPaint else standingPaint
//            val cls   = if (pin.fallen) "fallen" else "standing"
//
//            canvas.drawRect(rect, paint)
//            canvas.drawText("$cls  ID:${pin.trackId}", rect.left + 4f, rect.top - 8f, labelPaint)
//
//            if (pin.fallen) {
//                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 38f, fallOrderPaint)
//                val ts = pin.fallenAtSeconds
//                if (ts != null)
//                    canvas.drawText("@ ${"%.1f".format(ts)}s", rect.centerX(), rect.bottom + 64f, tsPaint)
//            }
//        }
//
//        // 4. HUD
//        drawHUD(canvas, output)
//    }
//
//    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
//        val bgRect = RectF(24f, 24f, 560f, 260f)
//        canvas.drawRoundRect(bgRect, 18f, 18f, hudBgPaint)
//
//        val accentPaint = Paint().apply {
//            color = Color.parseColor("#00E5FF"); isAntiAlias = true
//        }
//        canvas.drawRoundRect(RectF(24f, 24f, 36f, 260f), 18f, 18f, accentPaint)
//
//        hudTextPaint.color = Color.parseColor("#FFDD00"); hudTextPaint.textSize = 50f
//        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 95f, hudTextPaint)
//
//        hudTextPaint.color = Color.WHITE; hudTextPaint.textSize = 36f
//        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 55f, 148f, hudTextPaint)
//
//        hudTextPaint.color = Color.parseColor("#00E5FF"); hudTextPaint.textSize = 30f
//        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 200f, hudTextPaint)
//    }
//}

package com.dsai352.cv_bonus

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class OverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var results: TrackerOutput? = null

    private val carPaint = Paint().apply {
        color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 7f; isAntiAlias = true
    }
    private val standingPaint = Paint().apply {
        color = Color.parseColor("#00E676")
        style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
    }
    private val fallenPaint = Paint().apply {
        color = Color.parseColor("#FF1744")
        style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true
    }
    private val pathPaint = Paint().apply {
        color = Color.parseColor("#FFD740")
        style = Paint.Style.STROKE
        strokeWidth = 5f; strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND; isAntiAlias = true
    }
    private val labelPaint = Paint().apply {
        color = Color.WHITE; textSize = 28f
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(5f, 0f, 0f, Color.BLACK); isAntiAlias = true
    }
    private val fallOrderPaint = Paint().apply {
        color = Color.parseColor("#FF6D00"); textSize = 34f
        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        setShadowLayer(5f, 0f, 0f, Color.BLACK); isAntiAlias = true
    }
    private val tsPaint = Paint().apply {
        color = Color.parseColor("#FFD740"); textSize = 24f
        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        setShadowLayer(3f, 0f, 0f, Color.BLACK); isAntiAlias = true
    }
    private val hudBgPaint = Paint().apply {
        color = Color.parseColor("#CC0A0A1A"); isAntiAlias = true
    }
    private val hudTextPaint = Paint().apply {
        typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        setShadowLayer(6f, 0f, 0f, Color.BLACK)
    }

    fun setResults(output: TrackerOutput) { results = output; invalidate() }
    fun clear() { results = null; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val output = results ?: return

        val sx = width.toFloat()
        val sy = height.toFloat()

        // 1. Car Path
        if (output.carPath.size >= 2) {
            val path = Path()
            path.moveTo(output.carPath[0].x * sx, output.carPath[0].y * sy)
            for (i in 1 until output.carPath.size)
                path.lineTo(output.carPath[i].x * sx, output.carPath[i].y * sy)
            canvas.drawPath(path, pathPaint)
        }

        // 2. Car Bounding Box
        for ((carBox, conf) in output.carBoxes) {
            val rect = RectF(carBox.left*sx, carBox.top*sy, carBox.right*sx, carBox.bottom*sy)
            canvas.drawRect(rect, carPaint)
            canvas.drawText("car  ${(conf*100).toInt()}%", rect.left + 4f, rect.top - 8f, labelPaint)
        }

        // 3. Pin Boxes
        for (pin in output.pinStates) {
            val box   = if (pin.fallen) (pin.fixedBox ?: pin.lastBox) else pin.lastBox
            val rect  = RectF(box.left*sx, box.top*sy, box.right*sx, box.bottom*sy)
            val paint = if (pin.fallen) fallenPaint else standingPaint
            val cls   = if (pin.fallen) "fallen" else "standing"

            canvas.drawRect(rect, paint)
            canvas.drawText("$cls  ID:${pin.trackId}", rect.left + 4f, rect.top - 8f, labelPaint)

            if (pin.fallen) {
                canvas.drawText("#${pin.fallOrder}", rect.centerX(), rect.bottom + 38f, fallOrderPaint)
                val ts = pin.fallenAtSeconds
                if (ts != null)
                    canvas.drawText("@ ${"%.1f".format(ts)}s", rect.centerX(), rect.bottom + 64f, tsPaint)
            }
        }

        // 4. HUD
        drawHUD(canvas, output)
    }

    private fun drawHUD(canvas: Canvas, output: TrackerOutput) {
        val bgRect = RectF(24f, 24f, 560f, 260f)
        canvas.drawRoundRect(bgRect, 18f, 18f, hudBgPaint)

        val accentPaint = Paint().apply {
            color = Color.parseColor("#00E5FF"); isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(24f, 24f, 36f, 260f), 18f, 18f, accentPaint)

        hudTextPaint.color = Color.parseColor("#FFDD00"); hudTextPaint.textSize = 50f
        canvas.drawText("SCORE: ${output.totalKnockedDown}/10", 55f, 95f, hudTextPaint)

        hudTextPaint.color = Color.WHITE; hudTextPaint.textSize = 36f
        canvas.drawText("TIME: ${"%.1f".format(output.elapsedSeconds)}s", 55f, 148f, hudTextPaint)

        hudTextPaint.color = Color.parseColor("#00E5FF"); hudTextPaint.textSize = 30f
        canvas.drawText("Pins Down: ${output.totalKnockedDown}", 55f, 200f, hudTextPaint)
    }
}