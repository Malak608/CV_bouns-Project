//////////////////////package com.dsai352.cv_bonus
//////////////////////
//////////////////////import android.content.Context
//////////////////////import android.graphics.Bitmap
//////////////////////import android.graphics.RectF
//////////////////////import android.util.Log
//////////////////////import org.tensorflow.lite.Interpreter
//////////////////////import java.io.FileInputStream
//////////////////////import java.nio.ByteBuffer
//////////////////////import java.nio.ByteOrder
//////////////////////import java.nio.MappedByteBuffer
//////////////////////import java.nio.channels.FileChannel
//////////////////////
//////////////////////data class Detection(
//////////////////////    val boundingBox: RectF,
//////////////////////    val classId: Int,
//////////////////////    val label: String,
//////////////////////    val confidence: Float
//////////////////////)
//////////////////////
//////////////////////class Detector(private val context: Context) {
//////////////////////
//////////////////////    private val modelPath = "bowling_model_final.tflite"
//////////////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//////////////////////
//////////////////////    private var inputSize = 320
//////////////////////    private lateinit var interpreter: Interpreter
//////////////////////
//////////////////////    fun setup() {
//////////////////////        try {
//////////////////////            val options = Interpreter.Options().setNumThreads(4)
//////////////////////            interpreter = Interpreter(loadModel(), options)
//////////////////////            val inputShape = interpreter.getInputTensor(0).shape()
//////////////////////            inputSize = inputShape[1]
//////////////////////            Log.d("Detector", "Full INT8 Model Loaded: ${inputSize}x${inputSize}")
//////////////////////        } catch (e: Exception) {
//////////////////////            Log.e("Detector", "Setup Error: ${e.message}")
//////////////////////        }
//////////////////////    }
//////////////////////
//////////////////////    fun detect(bitmap: Bitmap): List<Detection> {
//////////////////////        if (!::interpreter.isInitialized) return emptyList()
//////////////////////
//////////////////////        // 1. Resize & Input Buffer (INT8)
//////////////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
//////////////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 1)
//////////////////////        buffer.order(ByteOrder.nativeOrder())
//////////////////////
//////////////////////        val pixels = IntArray(inputSize * inputSize)
//////////////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//////////////////////
//////////////////////        for (pixel in pixels) {
//////////////////////            buffer.put(((pixel shr 16) and 0xFF).toByte())
//////////////////////            buffer.put(((pixel shr 8) and 0xFF).toByte())
//////////////////////            buffer.put((pixel and 0xFF).toByte())
//////////////////////        }
//////////////////////        buffer.rewind()
//////////////////////
//////////////////////        // 2. Output Buffer (INT8) - Da el-taslee7 lel-error
//////////////////////        val outTensor = interpreter.getOutputTensor(0)
//////////////////////        val outShape = outTensor.shape() // [1, 8, 2100]
//////////////////////
//////////////////////        // Ben-esta5dem ByteArray badal FloatArray Array
//////////////////////        val outputBuffer = Array(outShape[0]) { Array(outShape[1]) { ByteArray(outShape[2]) } }
//////////////////////
//////////////////////        // 3. Run Inference
//////////////////////        interpreter.run(buffer, outputBuffer)
//////////////////////
//////////////////////        // 4. Post-process (De-quantize output)
//////////////////////        val scale = outTensor.quantizationParams().scale
//////////////////////        val zeroPoint = outTensor.quantizationParams().zeroPoint
//////////////////////
//////////////////////        return postProcess(outputBuffer[0], bitmap.width, bitmap.height, scale, zeroPoint)
//////////////////////    }
//////////////////////
//////////////////////    private fun postProcess(output: Array<ByteArray>, imgWidth: Int, imgHeight: Int, scale: Float, zeroPoint: Int): List<Detection> {
//////////////////////        val detections = mutableListOf<Detection>()
//////////////////////        val numAnchors = output[0].size // 2100
//////////////////////        val numClasses = labels.size
//////////////////////
//////////////////////        for (i in 0 until numAnchors) {
//////////////////////            var maxScore = 0.0f
//////////////////////            var classId = -1
//////////////////////
//////////////////////            for (c in 0 until numClasses) {
//////////////////////                // De-quantization formula: (value - zeroPoint) * scale
//////////////////////                val rawScore = output[4 + c][i].toInt() and 0xFF
//////////////////////                val score = (rawScore - zeroPoint) * scale
//////////////////////
//////////////////////                if (score > maxScore) {
//////////////////////                    maxScore = score
//////////////////////                    classId = c
//////////////////////                }
//////////////////////            }
//////////////////////
//////////////////////            if (maxScore > 0.40f) {
//////////////////////                val cx = ((output[0][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////////                val cy = ((output[1][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////////                val w  = ((output[2][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////////                val h  = ((output[3][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////////
//////////////////////                val x1 = (cx - w/2f) * imgWidth
//////////////////////                val y1 = (cy - h/2f) * imgHeight
//////////////////////                val x2 = (cx + w/2f) * imgWidth
//////////////////////                val y2 = (cy + h/2f) * imgHeight
//////////////////////
//////////////////////                detections.add(Detection(RectF(x1, y1, x2, y2), classId, labels[classId], maxScore))
//////////////////////            }
//////////////////////        }
//////////////////////        return nms(detections)
//////////////////////    }
//////////////////////
//////////////////////    private fun nms(boxes: List<Detection>): List<Detection> {
//////////////////////        val sorted = boxes.sortedByDescending { it.confidence }.toMutableList()
//////////////////////        val selected = mutableListOf<Detection>()
//////////////////////        while (sorted.isNotEmpty()) {
//////////////////////            val first = sorted.removeAt(0)
//////////////////////            selected.add(first)
//////////////////////            sorted.removeAll { iou(first.boundingBox, it.boundingBox) > 0.45f }
//////////////////////        }
//////////////////////        return selected
//////////////////////    }
//////////////////////
//////////////////////    private fun iou(a: RectF, b: RectF): Float {
//////////////////////        val intersection = RectF()
//////////////////////        if (!intersection.setIntersect(a, b)) return 0f
//////////////////////        val interArea = intersection.width() * intersection.height()
//////////////////////        val unionArea = a.width() * a.height() + b.width() * b.height() - interArea
//////////////////////        return if (unionArea <= 0f) 0f else interArea / unionArea
//////////////////////    }
//////////////////////
//////////////////////    private fun loadModel(): MappedByteBuffer {
//////////////////////        val fd = context.assets.openFd(modelPath)
//////////////////////        val stream = FileInputStream(fd.fileDescriptor)
//////////////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//////////////////////    }
//////////////////////
//////////////////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
//////////////////////}
////////////////////
////////////////////package com.dsai352.cv_bonus
////////////////////
////////////////////import android.content.Context
////////////////////import android.graphics.Bitmap
////////////////////import android.graphics.RectF
////////////////////import android.util.Log
////////////////////import org.tensorflow.lite.Interpreter
////////////////////import java.io.FileInputStream
////////////////////import java.nio.ByteBuffer
////////////////////import java.nio.ByteOrder
////////////////////import java.nio.MappedByteBuffer
////////////////////import java.nio.channels.FileChannel
////////////////////
////////////////////data class Detection(
////////////////////    val boundingBox: RectF,
////////////////////    val classId: Int,
////////////////////    val label: String,
////////////////////    val confidence: Float
////////////////////)
////////////////////
////////////////////class Detector(private val context: Context) {
////////////////////
////////////////////    private val modelPath = "bowling_model_final.tflite"
////////////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
////////////////////    private var inputSize = 320
////////////////////    private lateinit var interpreter: Interpreter
////////////////////
////////////////////    fun setup() {
////////////////////        try {
////////////////////            val options = Interpreter.Options().setNumThreads(4)
////////////////////            interpreter = Interpreter(loadModel(), options)
////////////////////            val inputShape = interpreter.getInputTensor(0).shape()
////////////////////            inputSize = inputShape[1]
////////////////////            Log.d("Detector", "INT8 Model Ready: ${inputSize}x${inputSize}")
////////////////////        } catch (e: Exception) {
////////////////////            Log.e("Detector", "Setup Error: ${e.message}")
////////////////////        }
////////////////////    }
////////////////////
////////////////////    fun detect(bitmap: Bitmap): List<Detection> {
////////////////////        if (!::interpreter.isInitialized) return emptyList()
////////////////////
////////////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
////////////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 1)
////////////////////        buffer.order(ByteOrder.nativeOrder())
////////////////////
////////////////////        val pixels = IntArray(inputSize * inputSize)
////////////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
////////////////////
////////////////////        for (pixel in pixels) {
////////////////////            buffer.put(((pixel shr 16) and 0xFF).toByte())
////////////////////            buffer.put(((pixel shr 8) and 0xFF).toByte())
////////////////////            buffer.put((pixel and 0xFF).toByte())
////////////////////        }
////////////////////        buffer.rewind()
////////////////////
////////////////////        val outTensor = interpreter.getOutputTensor(0)
////////////////////        val outShape = outTensor.shape()
////////////////////        val outputBuffer = Array(outShape[0]) { Array(outShape[1]) { ByteArray(outShape[2]) } }
////////////////////
////////////////////        interpreter.run(buffer, outputBuffer)
////////////////////
////////////////////        val scale = outTensor.quantizationParams().scale
////////////////////        val zeroPoint = outTensor.quantizationParams().zeroPoint
////////////////////
////////////////////        return postProcess(outputBuffer[0], scale, zeroPoint)
////////////////////    }
////////////////////
////////////////////    private fun postProcess(output: Array<ByteArray>, scale: Float, zeroPoint: Int): List<Detection> {
////////////////////        val detections = mutableListOf<Detection>()
////////////////////        val numAnchors = output[0].size
////////////////////        val numClasses = labels.size
////////////////////
////////////////////        for (i in 0 until numAnchors) {
////////////////////            var maxScore = 0.0f
////////////////////            var classId = -1
////////////////////
////////////////////            for (c in 0 until numClasses) {
////////////////////                val score = ((output[4 + c][i].toInt() and 0xFF) - zeroPoint) * scale
////////////////////                if (score > maxScore) {
////////////////////                    maxScore = score
////////////////////                    classId = c
////////////////////                }
////////////////////            }
////////////////////
////////////////////            if (maxScore > 0.40f) {
////////////////////                // Return Normalized coordinates (0.0 to 1.0)
////////////////////                val cx = ((output[0][i].toInt() and 0xFF) - zeroPoint) * scale
////////////////////                val cy = ((output[1][i].toInt() and 0xFF) - zeroPoint) * scale
////////////////////                val w  = ((output[2][i].toInt() and 0xFF) - zeroPoint) * scale
////////////////////                val h  = ((output[3][i].toInt() and 0xFF) - zeroPoint) * scale
////////////////////
////////////////////                val x1 = (cx - w/2f)
////////////////////                val y1 = (cy - h/2f)
////////////////////                val x2 = (cx + w/2f)
////////////////////                val y2 = (cy + h/2f)
////////////////////
////////////////////                detections.add(Detection(RectF(x1, y1, x2, y2), classId, labels[classId], maxScore))
////////////////////            }
////////////////////        }
////////////////////        return nms(detections)
////////////////////    }
////////////////////
////////////////////    private fun nms(boxes: List<Detection>): List<Detection> {
////////////////////        val sorted = boxes.sortedByDescending { it.confidence }.toMutableList()
////////////////////        val selected = mutableListOf<Detection>()
////////////////////        while (sorted.isNotEmpty()) {
////////////////////            val first = sorted.removeAt(0)
////////////////////            selected.add(first)
////////////////////            sorted.removeAll { iou(first.boundingBox, it.boundingBox) > 0.45f }
////////////////////        }
////////////////////        return selected
////////////////////    }
////////////////////
////////////////////    private fun iou(a: RectF, b: RectF): Float {
////////////////////        val intersection = RectF()
////////////////////        if (!intersection.setIntersect(a, b)) return 0f
////////////////////        val interArea = intersection.width() * intersection.height()
////////////////////        val unionArea = a.width() * a.height() + b.width() * b.height() - interArea
////////////////////        return if (unionArea <= 0f) 0f else interArea / unionArea
////////////////////    }
////////////////////
////////////////////    private fun loadModel(): MappedByteBuffer {
////////////////////        val fd = context.assets.openFd(modelPath)
////////////////////        val stream = FileInputStream(fd.fileDescriptor)
////////////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
////////////////////    }
////////////////////
////////////////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
////////////////////}
//////////////////
//////////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.content.Context
//////////////////import android.graphics.Bitmap
//////////////////import android.graphics.RectF
//////////////////import android.util.Log
//////////////////import org.tensorflow.lite.Interpreter
//////////////////import java.io.FileInputStream
//////////////////import java.nio.ByteBuffer
//////////////////import java.nio.ByteOrder
//////////////////import java.nio.MappedByteBuffer
//////////////////import java.nio.channels.FileChannel
//////////////////
//////////////////data class Detection(
//////////////////    val boundingBox: RectF,
//////////////////    val classId: Int,
//////////////////    val label: String,
//////////////////    val confidence: Float
//////////////////)
//////////////////
//////////////////class Detector(private val context: Context) {
//////////////////
//////////////////    private val modelPath = "bowling_model_final.tflite"
//////////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//////////////////    private var inputSize = 320
//////////////////    private lateinit var interpreter: Interpreter
//////////////////
//////////////////    fun setup() {
//////////////////        try {
//////////////////            val options = Interpreter.Options().setNumThreads(4)
//////////////////            interpreter = Interpreter(loadModel(), options)
//////////////////            val inputShape = interpreter.getInputTensor(0).shape()
//////////////////            inputSize = inputShape[1]
//////////////////            Log.d("Detector", "INT8 Model Ready: ${inputSize}x${inputSize}")
//////////////////        } catch (e: Exception) {
//////////////////            Log.e("Detector", "Setup Error: ${e.message}")
//////////////////        }
//////////////////    }
//////////////////
//////////////////    fun detect(bitmap: Bitmap): List<Detection> {
//////////////////        if (!::interpreter.isInitialized) return emptyList()
//////////////////
//////////////////        // 1. Pre-process: Resize bitmap to model input size
//////////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
//////////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 1)
//////////////////        buffer.order(ByteOrder.nativeOrder())
//////////////////
//////////////////        val pixels = IntArray(inputSize * inputSize)
//////////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//////////////////
//////////////////        // Convert pixels to INT8 bytes
//////////////////        for (pixel in pixels) {
//////////////////            buffer.put(((pixel shr 16) and 0xFF).toByte())
//////////////////            buffer.put(((pixel shr 8) and 0xFF).toByte())
//////////////////            buffer.put((pixel and 0xFF).toByte())
//////////////////        }
//////////////////        buffer.rewind()
//////////////////
//////////////////        // 2. Prepare INT8 Output Buffer
//////////////////        val outTensor = interpreter.getOutputTensor(0)
//////////////////        val outShape = outTensor.shape() // Expected [1, 8, 2100] or similar
//////////////////        val outputBuffer = Array(outShape[0]) { Array(outShape[1]) { ByteArray(outShape[2]) } }
//////////////////
//////////////////        // 3. Run Inference
//////////////////        interpreter.run(buffer, outputBuffer)
//////////////////
//////////////////        // 4. Get Quantization Params
//////////////////        val scale = outTensor.quantizationParams().scale
//////////////////        val zeroPoint = outTensor.quantizationParams().zeroPoint
//////////////////
//////////////////        return postProcess(outputBuffer[0], scale, zeroPoint)
//////////////////    }
//////////////////
//////////////////    private fun postProcess(output: Array<ByteArray>, scale: Float, zeroPoint: Int): List<Detection> {
//////////////////        val detections = mutableListOf<Detection>()
//////////////////        val numAnchors = output[0].size
//////////////////        val numClasses = labels.size
//////////////////
//////////////////        for (i in 0 until numAnchors) {
//////////////////            var maxScore = 0.0f
//////////////////            var classId = -1
//////////////////
//////////////////            // De-quantize scores
//////////////////            for (c in 0 until numClasses) {
//////////////////                val score = ((output[4 + c][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////                if (score > maxScore) {
//////////////////                    maxScore = score
//////////////////                    classId = c
//////////////////                }
//////////////////            }
//////////////////
//////////////////            // Thresholding
//////////////////            if (maxScore > 0.40f) {
//////////////////                // De-quantize and Normalize coordinates (0.0 to 1.0)
//////////////////                val cx = ((output[0][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////                val cy = ((output[1][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////                val w  = ((output[2][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////                val h  = ((output[3][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////
//////////////////                val x1 = (cx - w/2f)
//////////////////                val y1 = (cy - h/2f)
//////////////////                val x2 = (cx + w/2f)
//////////////////                val y2 = (cy + h/2f)
//////////////////
//////////////////                detections.add(Detection(RectF(x1, y1, x2, y2), classId, labels[classId], maxScore))
//////////////////            }
//////////////////        }
//////////////////        return nms(detections)
//////////////////    }
//////////////////
//////////////////    private fun nms(boxes: List<Detection>): List<Detection> {
//////////////////        val sorted = boxes.sortedByDescending { it.confidence }.toMutableList()
//////////////////        val selected = mutableListOf<Detection>()
//////////////////        while (sorted.isNotEmpty()) {
//////////////////            val first = sorted.removeAt(0)
//////////////////            selected.add(first)
//////////////////            sorted.removeAll { iou(first.boundingBox, it.boundingBox) > 0.45f }
//////////////////        }
//////////////////        return selected
//////////////////    }
//////////////////
//////////////////    private fun iou(a: RectF, b: RectF): Float {
//////////////////        val intersection = RectF()
//////////////////        if (!intersection.setIntersect(a, b)) return 0f
//////////////////        val interArea = intersection.width() * intersection.height()
//////////////////        val unionArea = a.width() * a.height() + b.width() * b.height() - interArea
//////////////////        return if (unionArea <= 0f) 0f else interArea / unionArea
//////////////////    }
//////////////////
//////////////////    private fun loadModel(): MappedByteBuffer {
//////////////////        val fd = context.assets.openFd(modelPath)
//////////////////        val stream = FileInputStream(fd.fileDescriptor)
//////////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//////////////////    }
//////////////////
//////////////////    fun close() {
//////////////////        if (::interpreter.isInitialized) interpreter.close()
//////////////////    }
//////////////////}
////////////////
//////////////////package com.dsai352.cv_bonus
//////////////////
//////////////////import android.content.Context
//////////////////import android.graphics.Bitmap
//////////////////import android.graphics.RectF
//////////////////import android.util.Log
//////////////////import org.tensorflow.lite.Interpreter
//////////////////import java.io.FileInputStream
//////////////////import java.nio.ByteBuffer
//////////////////import java.nio.ByteOrder
//////////////////import java.nio.MappedByteBuffer
//////////////////import java.nio.channels.FileChannel
//////////////////
//////////////////data class Detection(
//////////////////    val boundingBox: RectF,
//////////////////    val classId: Int,
//////////////////    val label: String,
//////////////////    val confidence: Float
//////////////////)
//////////////////
//////////////////class Detector(private val context: Context) {
//////////////////
//////////////////    private val modelPath = "bowling_model_final.tflite"
//////////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//////////////////    private var inputSize = 320
//////////////////    private lateinit var interpreter: Interpreter
//////////////////
//////////////////    fun setup() {
//////////////////        try {
//////////////////            val options = Interpreter.Options().setNumThreads(4)
//////////////////            interpreter = Interpreter(loadModel(), options)
//////////////////            val inputShape = interpreter.getInputTensor(0).shape()
//////////////////            inputSize = inputShape[1]
//////////////////            Log.d("Detector", "INT8 Model Ready: ${inputSize}x${inputSize}")
//////////////////        } catch (e: Exception) {
//////////////////            Log.e("Detector", "Setup Error: ${e.message}")
//////////////////        }
//////////////////    }
//////////////////
//////////////////    fun detect(bitmap: Bitmap): List<Detection> {
//////////////////        if (!::interpreter.isInitialized) return emptyList()
//////////////////
//////////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
//////////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3)
//////////////////        buffer.order(ByteOrder.nativeOrder())
//////////////////
//////////////////        val pixels = IntArray(inputSize * inputSize)
//////////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//////////////////
//////////////////        for (pixel in pixels) {
//////////////////            buffer.put(((pixel shr 16) and 0xFF).toByte())
//////////////////            buffer.put(((pixel shr 8) and 0xFF).toByte())
//////////////////            buffer.put((pixel and 0xFF).toByte())
//////////////////        }
//////////////////        buffer.rewind()
//////////////////
//////////////////        val outTensor = interpreter.getOutputTensor(0)
//////////////////        val outShape = outTensor.shape()
//////////////////        val outputBuffer = Array(outShape[0]) { Array(outShape[1]) { ByteArray(outShape[2]) } }
//////////////////
//////////////////        interpreter.run(buffer, outputBuffer)
//////////////////
//////////////////        val scale = outTensor.quantizationParams().scale
//////////////////        val zeroPoint = outTensor.quantizationParams().zeroPoint
//////////////////
//////////////////        return postProcess(outputBuffer[0], scale, zeroPoint)
//////////////////    }
//////////////////
//////////////////    private fun postProcess(output: Array<ByteArray>, scale: Float, zeroPoint: Int): List<Detection> {
//////////////////        val detections = mutableListOf<Detection>()
//////////////////        val numAnchors = output[0].size
//////////////////        val numClasses = labels.size
//////////////////
//////////////////        for (i in 0 until numAnchors) {
//////////////////            var maxScore = 0.0f
//////////////////            var classId = -1
//////////////////
//////////////////            for (c in 0 until numClasses) {
//////////////////                val score = ((output[4 + c][i].toInt() and 0xFF) - zeroPoint) * scale
//////////////////                if (score > maxScore) {
//////////////////                    maxScore = score
//////////////////                    classId = c
//////////////////                }
//////////////////            }
//////////////////
//////////////////            // Lowered threshold slightly to catch more pins
//////////////////            if (maxScore > 0.35f) {
//////////////////                // IMPORTANT: Normalizing by inputSize (320) so coordinates are 0.0 to 1.0
//////////////////                val cx = (((output[0][i].toInt() and 0xFF) - zeroPoint) * scale) / inputSize
//////////////////                val cy = (((output[1][i].toInt() and 0xFF) - zeroPoint) * scale) / inputSize
//////////////////                val w  = (((output[2][i].toInt() and 0xFF) - zeroPoint) * scale) / inputSize
//////////////////                val h  = (((output[3][i].toInt() and 0xFF) - zeroPoint) * scale) / inputSize
//////////////////
//////////////////                val x1 = (cx - w/2f).coerceIn(0f, 1f)
//////////////////                val y1 = (cy - h/2f).coerceIn(0f, 1f)
//////////////////                val x2 = (cx + w/2f).coerceIn(0f, 1f)
//////////////////                val y2 = (cy + h/2f).coerceIn(0f, 1f)
//////////////////
//////////////////                detections.add(Detection(RectF(x1, y1, x2, y2), classId, labels[classId], maxScore))
//////////////////            }
//////////////////        }
//////////////////        return nms(detections)
//////////////////    }
//////////////////
//////////////////    private fun nms(boxes: List<Detection>): List<Detection> {
//////////////////        val sorted = boxes.sortedByDescending { it.confidence }.toMutableList()
//////////////////        val selected = mutableListOf<Detection>()
//////////////////        while (sorted.isNotEmpty()) {
//////////////////            val first = sorted.removeAt(0)
//////////////////            selected.add(first)
//////////////////            sorted.removeAll { iou(first.boundingBox, it.boundingBox) > 0.45f }
//////////////////        }
//////////////////        return selected
//////////////////    }
//////////////////
//////////////////    private fun iou(a: RectF, b: RectF): Float {
//////////////////        val intersection = RectF()
//////////////////        if (!intersection.setIntersect(a, b)) return 0f
//////////////////        val interArea = intersection.width() * intersection.height()
//////////////////        val unionArea = a.width() * a.height() + b.width() * b.height() - interArea
//////////////////        return if (unionArea <= 0f) 0f else interArea / unionArea
//////////////////    }
//////////////////
//////////////////    private fun loadModel(): MappedByteBuffer {
//////////////////        val fd = context.assets.openFd(modelPath)
//////////////////        val stream = FileInputStream(fd.fileDescriptor)
//////////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//////////////////    }
//////////////////
//////////////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
//////////////////}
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
////////////////    private val modelPath = "bowling_model_final.tflite"
////////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
////////////////    private var inputSize = 320
////////////////    private lateinit var interpreter: Interpreter
////////////////
////////////////    fun setup() {
////////////////        try {
////////////////            val options = Interpreter.Options().setNumThreads(4)
////////////////            interpreter = Interpreter(loadModel(), options)
////////////////            inputSize = interpreter.getInputTensor(0).shape()[1]
////////////////            Log.d("Detector", "NMS Model Ready: ${inputSize}x${inputSize}")
////////////////        } catch (e: Exception) {
////////////////            Log.e("Detector", "Setup Error: ${e.message}")
////////////////        }
////////////////    }
////////////////
////////////////    fun detect(bitmap: Bitmap): List<Detection> {
////////////////        if (!::interpreter.isInitialized) return emptyList()
////////////////
////////////////        // 1. Prepare Input
////////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
////////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3)
////////////////        buffer.order(ByteOrder.nativeOrder())
////////////////
////////////////        val pixels = IntArray(inputSize * inputSize)
////////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
////////////////
////////////////        for (pixel in pixels) {
////////////////            buffer.put(((pixel shr 16) and 0xFF).toByte())
////////////////            buffer.put(((pixel shr 8) and 0xFF).toByte())
////////////////            buffer.put((pixel and 0xFF).toByte())
////////////////        }
////////////////        buffer.rewind()
////////////////
////////////////        // 2. Prepare 4 Outputs for NMS Model
////////////////        val outBoxes = Array(1) { Array(100) { FloatArray(4) } }   // [1, 100, 4]
////////////////        val outClasses = Array(1) { FloatArray(100) }              // [1, 100]
////////////////        val outScores = Array(1) { FloatArray(100) }               // [1, 100]
////////////////        val outCount = FloatArray(1)                               // [1]
////////////////
////////////////        val outputMap = mapOf(
////////////////            0 to outBoxes,
////////////////            1 to outClasses,
////////////////            2 to outScores,
////////////////            3 to outCount
////////////////        )
////////////////
////////////////        // 3. Run Inference
////////////////        interpreter.runForMultipleInputsOutputs(arrayOf(buffer), outputMap)
////////////////
////////////////        // 4. Process Results (They are already Normalized 0-1)
////////////////        val detections = mutableListOf<Detection>()
////////////////        val count = outCount[0].toInt().coerceAtMost(100)
////////////////
////////////////        for (i in 0 until count) {
////////////////            val score = outScores[0][i]
////////////////            if (score > 0.40f) {
////////////////                val classIdx = outClasses[0][i].toInt()
////////////////                val label = labels.getOrElse(classIdx) { "unknown" }
////////////////                val box = outBoxes[0][i] // [yMin, xMin, yMax, xMax]
////////////////
////////////////                // Convert to RectF (left, top, right, bottom)
////////////////                detections.add(Detection(
////////////////                    RectF(box[1], box[0], box[3], box[2]),
////////////////                    classIdx, label, score
////////////////                ))
////////////////            }
////////////////        }
////////////////        return detections // NMS is already done inside the model!
////////////////    }
////////////////
////////////////    private fun loadModel(): MappedByteBuffer {
////////////////        val fd = context.assets.openFd(modelPath)
////////////////        val stream = FileInputStream(fd.fileDescriptor)
////////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
////////////////    }
////////////////
////////////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
////////////////}
//////////////
//////////////package com.dsai352.cv_bonus
//////////////
//////////////import android.content.Context
//////////////import android.graphics.Bitmap
//////////////import android.graphics.RectF
//////////////import android.util.Log
//////////////import org.tensorflow.lite.Interpreter
//////////////import java.io.FileInputStream
//////////////import java.nio.ByteBuffer
//////////////import java.nio.ByteOrder
//////////////import java.nio.MappedByteBuffer
//////////////import java.nio.channels.FileChannel
//////////////
//////////////data class Detection(
//////////////    val boundingBox: RectF,
//////////////    val classId: Int,
//////////////    val label: String,
//////////////    val confidence: Float
//////////////)
//////////////
//////////////class Detector(private val context: Context) {
//////////////
//////////////    private val modelPath = "bowling_model_final.tflite"
//////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//////////////    private var inputSize = 320
//////////////    private lateinit var interpreter: Interpreter
//////////////
//////////////    fun setup() {
//////////////        try {
//////////////            val options = Interpreter.Options().setNumThreads(4)
//////////////            interpreter = Interpreter(loadModel(), options)
//////////////            inputSize = interpreter.getInputTensor(0).shape()[1]
//////////////            Log.d("Detector", "Model Loaded: ${inputSize}x${inputSize}")
//////////////        } catch (e: Exception) {
//////////////            Log.e("Detector", "Setup Error: ${e.message}")
//////////////        }
//////////////    }
//////////////
//////////////    fun detect(bitmap: Bitmap): List<Detection> {
//////////////        if (!::interpreter.isInitialized) return emptyList()
//////////////
//////////////        // 1. Prepare Input (Float32 normalization)
//////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, false)
//////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
//////////////        buffer.order(ByteOrder.nativeOrder())
//////////////
//////////////        val pixels = IntArray(inputSize * inputSize)
//////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//////////////
//////////////        for (pixel in pixels) {
//////////////            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f)
//////////////            buffer.putFloat(((pixel shr 8) and 0xFF) / 255.0f)
//////////////            buffer.putFloat((pixel and 0xFF) / 255.0f)
//////////////        }
//////////////        buffer.rewind()
//////////////
//////////////        // 2. Prepare Output for shape [1, 300, 6]
//////////////        val outputBuffer = Array(1) { Array(300) { FloatArray(6) } }
//////////////
//////////////        // 3. Run Inference
//////////////        interpreter.run(buffer, outputBuffer)
//////////////
//////////////        // 4. Process Detections
//////////////        val detections = mutableListOf<Detection>()
//////////////        for (i in 0 until 300) {
//////////////            val row = outputBuffer[0][i]
//////////////            val confidence = row[4]
//////////////
//////////////            if (confidence > 0.40f) {
//////////////                val classIdx = row[5].toInt()
//////////////                val label = labels.getOrElse(classIdx) { "unknown" }
//////////////
//////////////                // YOLO NMS coordinates are [x1, y1, x2, y2]
//////////////                // Coordinates are normalized (0-1) in newer YOLO exports
//////////////                detections.add(Detection(
//////////////                    RectF(row[0], row[1], row[2], row[3]),
//////////////                    classIdx, label, confidence
//////////////                ))
//////////////            }
//////////////        }
//////////////        return detections
//////////////    }
//////////////
//////////////    private fun loadModel(): MappedByteBuffer {
//////////////        val fd = context.assets.openFd(modelPath)
//////////////        val stream = FileInputStream(fd.fileDescriptor)
//////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//////////////    }
//////////////
//////////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
//////////////}
////////////
////////////package com.dsai352.cv_bonus
////////////
////////////import android.content.Context
////////////import android.graphics.Bitmap
////////////import android.graphics.RectF
////////////import android.util.Log
////////////import org.tensorflow.lite.Interpreter
////////////import java.io.FileInputStream
////////////import java.nio.ByteBuffer
////////////import java.nio.ByteOrder
////////////import java.nio.MappedByteBuffer
////////////import java.nio.channels.FileChannel
////////////
////////////data class Detection(
////////////    val boundingBox: RectF,   // Normalized 0.0–1.0
////////////    val classId: Int,
////////////    val label: String,
////////////    val confidence: Float
////////////)
////////////
////////////class Detector(private val context: Context) {
////////////
////////////    private val modelPath = "bowling_model_final.tflite"
////////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
////////////
////////////    private var inputSize = 320
////////////    private lateinit var interpreter: Interpreter
////////////
////////////    fun setup() {
////////////        try {
////////////            val options = Interpreter.Options().setNumThreads(4)
////////////            interpreter = Interpreter(loadModel(), options)
////////////            inputSize = interpreter.getInputTensor(0).shape()[1]
////////////
////////////            val outShape = interpreter.getOutputTensor(0).shape()
////////////            Log.d("Detector", "Model ready: input=${inputSize}x${inputSize}, output=[${outShape.joinToString()}]")
////////////            // Output: [1, 300, 6] -> [x1, y1, x2, y2, conf, classId] in pixel coords 0..inputSize
////////////        } catch (e: Exception) {
////////////            Log.e("Detector", "Setup Error: ${e.message}")
////////////        }
////////////    }
////////////
////////////    fun detect(bitmap: Bitmap): List<Detection> {
////////////        if (!::interpreter.isInitialized) return emptyList()
////////////
////////////        // 1. Resize to model input size
////////////        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
////////////
////////////        // 2. Float32 input buffer, normalized 0.0–1.0
////////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
////////////        buffer.order(ByteOrder.nativeOrder())
////////////        val pixels = IntArray(inputSize * inputSize)
////////////        scaledBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
////////////        for (pixel in pixels) {
////////////            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f)
////////////            buffer.putFloat(((pixel shr 8)  and 0xFF) / 255.0f)
////////////            buffer.putFloat((pixel and 0xFF)           / 255.0f)
////////////        }
////////////        buffer.rewind()
////////////
////////////        // 3. Output: [1, 300, 6] float32
////////////        val outputBuffer = Array(1) { Array(300) { FloatArray(6) } }
////////////
////////////        // 4. Run inference
////////////        try {
////////////            interpreter.run(buffer, outputBuffer)
////////////        } catch (e: Exception) {
////////////            Log.e("Detector", "Inference error: ${e.message}")
////////////            return emptyList()
////////////        }
////////////
////////////        // 5. Parse results — normalize pixel coords to [0, 1]
////////////        val inputSizeF = inputSize.toFloat()
////////////        val detections = mutableListOf<Detection>()
////////////
////////////        for (i in 0 until 300) {
////////////            val row = outputBuffer[0][i]
////////////            val confidence = row[4]
////////////            if (confidence < 0.40f) continue
////////////
////////////            val classIdx = row[5].toInt()
////////////            if (classIdx < 0 || classIdx >= labels.size) continue
////////////
////////////            val x1 = (row[0] / inputSizeF).coerceIn(0f, 1f)
////////////            val y1 = (row[1] / inputSizeF).coerceIn(0f, 1f)
////////////            val x2 = (row[2] / inputSizeF).coerceIn(0f, 1f)
////////////            val y2 = (row[3] / inputSizeF).coerceIn(0f, 1f)
////////////
////////////            if (x2 <= x1 || y2 <= y1) continue
////////////
////////////            detections.add(Detection(
////////////                boundingBox = RectF(x1, y1, x2, y2),
////////////                classId     = classIdx,
////////////                label       = labels[classIdx],
////////////                confidence  = confidence
////////////            ))
////////////        }
////////////
////////////        Log.d("Detector", "Found ${detections.size} detections")
////////////        return detections  // NMS already baked into model
////////////    }
////////////
////////////    private fun loadModel(): MappedByteBuffer {
////////////        val fd = context.assets.openFd(modelPath)
////////////        val stream = FileInputStream(fd.fileDescriptor)
////////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
////////////    }
////////////
////////////    fun close() {
////////////        if (::interpreter.isInitialized) interpreter.close()
////////////    }
////////////}
//////////
//////////package com.dsai352.cv_bonus
//////////
//////////import android.content.Context
//////////import android.graphics.Bitmap
//////////import android.graphics.RectF
//////////import android.util.Log
//////////import org.tensorflow.lite.Interpreter
//////////import java.io.FileInputStream
//////////import java.nio.ByteBuffer
//////////import java.nio.ByteOrder
//////////import java.nio.MappedByteBuffer
//////////import java.nio.channels.FileChannel
//////////
//////////data class Detection(
//////////    val boundingBox: RectF,  // Already normalized 0.0–1.0
//////////    val classId: Int,
//////////    val label: String,
//////////    val confidence: Float
//////////)
//////////
//////////class Detector(private val context: Context) {
//////////
//////////    private val modelPath = "bowling_model_final.tflite"
//////////    // 0=ball, 1=car, 2=fallen-pins, 3=standing-pins
//////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//////////
//////////    private var inputSize = 320
//////////    private lateinit var interpreter: Interpreter
//////////
//////////    fun setup() {
//////////        try {
//////////            val options = Interpreter.Options().setNumThreads(4)
//////////            interpreter = Interpreter(loadModel(), options)
//////////            inputSize = interpreter.getInputTensor(0).shape()[1]
//////////            Log.d("Detector", "Model ready: ${inputSize}x${inputSize}")
//////////            // Output: [1, 300, 6] = [x1, y1, x2, y2, conf, classId]
//////////            // coords are ALREADY normalized 0.0–1.0 — NO division needed
//////////        } catch (e: Exception) {
//////////            Log.e("Detector", "Setup Error: ${e.message}")
//////////        }
//////////    }
//////////
//////////    fun detect(bitmap: Bitmap): List<Detection> {
//////////        if (!::interpreter.isInitialized) return emptyList()
//////////
//////////        // 1. Resize
//////////        val scaled = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
//////////
//////////        // 2. Float32 input, normalized 0–1
//////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
//////////        buffer.order(ByteOrder.nativeOrder())
//////////        val pixels = IntArray(inputSize * inputSize)
//////////        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//////////        for (pixel in pixels) {
//////////            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f)
//////////            buffer.putFloat(((pixel shr 8)  and 0xFF) / 255.0f)
//////////            buffer.putFloat((pixel and 0xFF)           / 255.0f)
//////////        }
//////////        buffer.rewind()
//////////
//////////        // 3. Output [1, 300, 6]
//////////        val out = Array(1) { Array(300) { FloatArray(6) } }
//////////
//////////        try {
//////////            interpreter.run(buffer, out)
//////////        } catch (e: Exception) {
//////////            Log.e("Detector", "Inference error: ${e.message}")
//////////            return emptyList()
//////////        }
//////////
//////////        // 4. Parse — coords already 0–1, NO division by inputSize
//////////        val detections = mutableListOf<Detection>()
//////////        for (i in 0 until 300) {
//////////            val row = out[0][i]
//////////            val conf = row[4]
//////////            if (conf < 0.40f) continue
//////////
//////////            val cls = row[5].toInt()
//////////            if (cls < 0 || cls >= labels.size) continue
//////////
//////////            val x1 = row[0].coerceIn(0f, 1f)
//////////            val y1 = row[1].coerceIn(0f, 1f)
//////////            val x2 = row[2].coerceIn(0f, 1f)
//////////            val y2 = row[3].coerceIn(0f, 1f)
//////////
//////////            if (x2 <= x1 || y2 <= y1) continue
//////////
//////////            detections.add(Detection(RectF(x1, y1, x2, y2), cls, labels[cls], conf))
//////////        }
//////////
//////////        Log.d("Detector", "Detections: ${detections.size}")
//////////        return detections
//////////    }
//////////
//////////    private fun loadModel(): MappedByteBuffer {
//////////        val fd = context.assets.openFd(modelPath)
//////////        val stream = FileInputStream(fd.fileDescriptor)
//////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//////////    }
//////////
//////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
//////////}
////////
////////package com.dsai352.cv_bonus
////////
////////import android.content.Context
////////import android.graphics.Bitmap
////////import android.graphics.RectF
////////import android.util.Log
////////import org.tensorflow.lite.Interpreter
////////import java.io.FileInputStream
////////import java.nio.ByteBuffer
////////import java.nio.ByteOrder
////////import java.nio.MappedByteBuffer
////////import java.nio.channels.FileChannel
////////
////////data class Detection(
////////    val boundingBox: RectF,  // normalized 0.0–1.0
////////    val classId: Int,
////////    val label: String,
////////    val confidence: Float
////////)
////////
////////class Detector(private val context: Context) {
////////
////////    private val modelPath = "bowling_model_final.tflite"
////////    // 0=ball, 1=car, 2=fallen-pins, 3=standing-pins
////////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
////////
////////    // Per-class confidence thresholds
////////    private val thresholds = mapOf(
////////        0 to 0.50f,  // ball — high threshold, many false positives
////////        1 to 0.30f,  // car
////////        2 to 0.35f,  // fallen-pins
////////        3 to 0.28f   // standing-pins — lower to catch red/dark pins
////////    )
////////
////////    private var inputSize = 320
////////    private lateinit var interpreter: Interpreter
////////
////////    fun setup() {
////////        try {
////////            val options = Interpreter.Options().setNumThreads(4)
////////            interpreter = Interpreter(loadModel(), options)
////////            inputSize = interpreter.getInputTensor(0).shape()[1]
////////            Log.d("Detector", "Model ready: ${inputSize}x${inputSize}")
////////        } catch (e: Exception) {
////////            Log.e("Detector", "Setup Error: ${e.message}")
////////        }
////////    }
////////
////////    fun detect(bitmap: Bitmap): List<Detection> {
////////        if (!::interpreter.isInitialized) return emptyList()
////////
////////        val scaled = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
////////        val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
////////        buffer.order(ByteOrder.nativeOrder())
////////        val pixels = IntArray(inputSize * inputSize)
////////        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
////////        for (pixel in pixels) {
////////            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f)
////////            buffer.putFloat(((pixel shr 8)  and 0xFF) / 255.0f)
////////            buffer.putFloat((pixel and 0xFF)           / 255.0f)
////////        }
////////        buffer.rewind()
////////
////////        val out = Array(1) { Array(300) { FloatArray(6) } }
////////        try { interpreter.run(buffer, out) }
////////        catch (e: Exception) { Log.e("Detector", "Inference: ${e.message}"); return emptyList() }
////////
////////        val raw = mutableListOf<Detection>()
////////        for (i in 0 until 300) {
////////            val row = out[0][i]
////////            val conf = row[4]
////////            val cls  = row[5].toInt()
////////            if (cls < 0 || cls >= labels.size) continue
////////            if (conf < (thresholds[cls] ?: 0.40f)) continue
////////
////////            val x1 = row[0].coerceIn(0f, 1f)
////////            val y1 = row[1].coerceIn(0f, 1f)
////////            val x2 = row[2].coerceIn(0f, 1f)
////////            val y2 = row[3].coerceIn(0f, 1f)
////////            if (x2 <= x1 || y2 <= y1) continue
////////
////////            raw.add(Detection(RectF(x1, y1, x2, y2), cls, labels[cls], conf))
////////        }
////////
////////        // --- Car heuristic ---
////////        // If no car detected, promote the largest "ball" detection as car
////////        // (toy car appears as large moving blob, bigger than actual ball)
////////        val hasCar = raw.any { it.label == "car" }
////////        if (!hasCar) {
////////            val balls = raw.filter { it.label == "ball" }
////////            val largestBall = balls.maxByOrNull {
////////                val b = it.boundingBox
////////                (b.right - b.left) * (b.bottom - b.top)
////////            }
////////            if (largestBall != null) {
////////                val b = largestBall.boundingBox
////////                val area = (b.right - b.left) * (b.bottom - b.top)
////////                // Only promote if large enough to be a car (> 1% of frame)
////////                if (area > 0.01f) {
////////                    val promoted = Detection(b, 1, "car", largestBall.confidence)
////////                    val result = raw.toMutableList()
////////                    result.remove(largestBall)
////////                    result.add(promoted)
////////                    Log.d("Detector", "Car heuristic: promoted ball→car area=$area")
////////                    return result
////////                }
////////            }
////////        }
////////
////////        Log.d("Detector", "Detections: ${raw.size} (car=${raw.count{it.label=="car"}}, pins=${raw.count{it.label=="standing-pins"}}, fallen=${raw.count{it.label=="fallen-pins"}})")
////////        return raw
////////    }
////////
////////    private fun loadModel(): MappedByteBuffer {
////////        val fd = context.assets.openFd(modelPath)
////////        val stream = FileInputStream(fd.fileDescriptor)
////////        return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
////////    }
////////
////////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
////////}
//////
//////package com.dsai352.cv_bonus
//////
//////import android.content.Context
//////import android.graphics.Bitmap
//////import android.graphics.RectF
//////import android.util.Log
//////import org.tensorflow.lite.Interpreter
//////import java.io.FileInputStream
//////import java.nio.ByteBuffer
//////import java.nio.ByteOrder
//////import java.nio.MappedByteBuffer
//////import java.nio.channels.FileChannel
//////
//////data class Detection(
//////    val boundingBox: RectF,  // normalized 0.0–1.0
//////    val classId: Int,
//////    val label: String,
//////    val confidence: Float
//////)
//////
//////class Detector(private val context: Context) {
//////
//////    private val modelPath = "bowling_model_final.tflite"
//////    // 0=ball  1=car  2=fallen-pins  3=standing-pins
//////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//////
//////    private var inputSize = 320
//////    private lateinit var interpreter: Interpreter
//////
//////    fun setup() {
//////        try {
//////            val options = Interpreter.Options().setNumThreads(4)
//////            interpreter = Interpreter(loadModel(), options)
//////            inputSize = interpreter.getInputTensor(0).shape()[1]
//////            val outShape = interpreter.getOutputTensor(0).shape()
//////            Log.d("Detector", "Model ready: ${inputSize}x${inputSize}  output=${outShape.toList()}")
//////        } catch (e: Exception) {
//////            Log.e("Detector", "Setup error: ${e.message}")
//////        }
//////    }
//////
//////    fun detect(bitmap: Bitmap): List<Detection> {
//////        if (!::interpreter.isInitialized) return emptyList()
//////
//////        // 1. Resize
//////        val scaled = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
//////
//////        // 2. Float32 input  [1, inputSize, inputSize, 3]
//////        val buf = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * 4)
//////        buf.order(ByteOrder.nativeOrder())
//////        val pixels = IntArray(inputSize * inputSize)
//////        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//////        for (px in pixels) {
//////            buf.putFloat(((px shr 16) and 0xFF) / 255f)
//////            buf.putFloat(((px shr 8)  and 0xFF) / 255f)
//////            buf.putFloat((px          and 0xFF) / 255f)
//////        }
//////        buf.rewind()
//////
//////        // 3. Output  [1, 300, 6]  →  [x1, y1, x2, y2, conf, classId]  (coords normalized 0-1)
//////        val out = Array(1) { Array(300) { FloatArray(6) } }
//////        try {
//////            interpreter.run(buf, out)
//////        } catch (e: Exception) {
//////            Log.e("Detector", "Inference error: ${e.message}")
//////            return emptyList()
//////        }
//////
//////        // 4. Parse
//////        val raw = mutableListOf<Detection>()
//////        for (i in 0 until 300) {
//////            val row  = out[0][i]
//////            val conf = row[4]
//////            val cls  = row[5].toInt()
//////            if (cls < 0 || cls >= labels.size) continue
//////            // Per-class thresholds
//////            val thresh = when (cls) {
//////                0 -> 0.45f   // ball
//////                1 -> 0.30f   // car
//////                2 -> 0.35f   // fallen-pins
//////                3 -> 0.28f   // standing-pins
//////                else -> 0.40f
//////            }
//////            if (conf < thresh) continue
//////
//////            val x1 = row[0].coerceIn(0f, 1f)
//////            val y1 = row[1].coerceIn(0f, 1f)
//////            val x2 = row[2].coerceIn(0f, 1f)
//////            val y2 = row[3].coerceIn(0f, 1f)
//////            if (x2 <= x1 || y2 <= y1) continue
//////
//////            raw.add(Detection(RectF(x1, y1, x2, y2), cls, labels[cls], conf))
//////        }
//////
//////        Log.d("Detector", "raw=${raw.size}  car=${raw.count{it.label=="car"}}  standing=${raw.count{it.label=="standing-pins"}}  fallen=${raw.count{it.label=="fallen-pins"}}")
//////        return raw
//////    }
//////
//////    private fun loadModel(): MappedByteBuffer {
//////        val fd = context.assets.openFd(modelPath)
//////        return FileInputStream(fd.fileDescriptor).channel
//////            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//////    }
//////
//////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
//////}
////
////package com.dsai352.cv_bonus
////
////import android.content.Context
////import android.graphics.Bitmap
////import android.graphics.RectF
////import android.util.Log
////import org.tensorflow.lite.Interpreter
////import java.io.FileInputStream
////import java.nio.ByteBuffer
////import java.nio.ByteOrder
////import java.nio.MappedByteBuffer
////import java.nio.channels.FileChannel
////
////data class Detection(
////    val boundingBox: RectF,  // normalized 0.0–1.0
////    val classId: Int,
////    val label: String,
////    val confidence: Float
////)
////
////class Detector(private val context: Context) {
////
////    private val modelPath = "bowling_model_final.tflite"
////    // 0=ball  1=car  2=fallen-pins  3=standing-pins
////    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
////
////    private var inputSize = 320
////    private lateinit var interpreter: Interpreter
////
////    fun setup() {
////        try {
////            val options = Interpreter.Options().setNumThreads(4)
////            interpreter = Interpreter(loadModel(), options)
////            inputSize = interpreter.getInputTensor(0).shape()[1]
////            val outShape = interpreter.getOutputTensor(0).shape()
////            Log.d("Detector", "Model ready: ${inputSize}x${inputSize}  output=${outShape.toList()}")
////        } catch (e: Exception) {
////            Log.e("Detector", "Setup error: ${e.message}")
////        }
////    }
////
////    fun detect(bitmap: Bitmap): List<Detection> {
////        if (!::interpreter.isInitialized) return emptyList()
////
////        // 1. Resize
////        val scaled = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
////
////        // 2. Float32 input  [1, inputSize, inputSize, 3]
////        val buf = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * 4)
////        buf.order(ByteOrder.nativeOrder())
////        val pixels = IntArray(inputSize * inputSize)
////        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
////        for (px in pixels) {
////            buf.putFloat(((px shr 16) and 0xFF) / 255f)
////            buf.putFloat(((px shr 8)  and 0xFF) / 255f)
////            buf.putFloat((px          and 0xFF) / 255f)
////        }
////        buf.rewind()
////
////        // 3. Output  [1, 300, 6]  →  [x1, y1, x2, y2, conf, classId]  (coords normalized 0-1)
////        val out = Array(1) { Array(300) { FloatArray(6) } }
////        try {
////            interpreter.run(buf, out)
////        } catch (e: Exception) {
////            Log.e("Detector", "Inference error: ${e.message}")
////            return emptyList()
////        }
////
////        // 4. Parse
////        val raw = mutableListOf<Detection>()
////        for (i in 0 until 300) {
////            val row  = out[0][i]
////            val conf = row[4]
////            val cls  = row[5].toInt()
////            if (cls < 0 || cls >= labels.size) continue
////            // Per-class thresholds
////            val thresh = when (cls) {
////                0 -> 0.45f   // ball
////                1 -> 0.30f   // car
////                2 -> 0.35f   // fallen-pins
////                3 -> 0.28f   // standing-pins
////                else -> 0.40f
////            }
////            if (conf < thresh) continue
////
////            val x1 = row[0].coerceIn(0f, 1f)
////            val y1 = row[1].coerceIn(0f, 1f)
////            val x2 = row[2].coerceIn(0f, 1f)
////            val y2 = row[3].coerceIn(0f, 1f)
////            if (x2 <= x1 || y2 <= y1) continue
////
////            raw.add(Detection(RectF(x1, y1, x2, y2), cls, labels[cls], conf))
////        }
////
////        Log.d("Detector", "raw=${raw.size}  car=${raw.count{it.label=="car"}}  standing=${raw.count{it.label=="standing-pins"}}  fallen=${raw.count{it.label=="fallen-pins"}}")
////        return raw
////    }
////
////    private fun loadModel(): MappedByteBuffer {
////        val fd = context.assets.openFd(modelPath)
////        return FileInputStream(fd.fileDescriptor).channel
////            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
////    }
////
////    fun close() { if (::interpreter.isInitialized) interpreter.close() }
////}
//
//package com.dsai352.cv_bonus
//
//import android.content.Context
//import android.graphics.Bitmap
//import android.graphics.RectF
//import android.util.Log
//import org.tensorflow.lite.Interpreter
//import java.io.FileInputStream
//import java.nio.ByteBuffer
//import java.nio.ByteOrder
//import java.nio.MappedByteBuffer
//import java.nio.channels.FileChannel
//
//data class Detection(
//    val boundingBox: RectF,  // normalized 0.0–1.0
//    val classId: Int,
//    val label: String,
//    val confidence: Float
//)
//
//class Detector(private val context: Context) {
//
//    private val modelPath = "bowling_model_final.tflite"
//    // 0=ball  1=car  2=fallen-pins  3=standing-pins
//    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")
//
//    private var inputSize = 320
//    private lateinit var interpreter: Interpreter
//
//    fun setup() {
//        try {
//            val options = Interpreter.Options().setNumThreads(4)
//            interpreter = Interpreter(loadModel(), options)
//            inputSize = interpreter.getInputTensor(0).shape()[1]
//            val outShape = interpreter.getOutputTensor(0).shape()
//            Log.d("Detector", "Model ready: ${inputSize}x${inputSize}  output=${outShape.toList()}")
//        } catch (e: Exception) {
//            Log.e("Detector", "Setup error: ${e.message}")
//        }
//    }
//
//    fun detect(bitmap: Bitmap): List<Detection> {
//        if (!::interpreter.isInitialized) return emptyList()
//
//        val scaled = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
//
//        val buf = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * 4)
//        buf.order(ByteOrder.nativeOrder())
//        val pixels = IntArray(inputSize * inputSize)
//        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
//        for (px in pixels) {
//            buf.putFloat(((px shr 16) and 0xFF) / 255f)
//            buf.putFloat(((px shr 8)  and 0xFF) / 255f)
//            buf.putFloat((px          and 0xFF) / 255f)
//        }
//        buf.rewind()
//
//        val out = Array(1) { Array(300) { FloatArray(6) } }
//        try {
//            interpreter.run(buf, out)
//        } catch (e: Exception) {
//            Log.e("Detector", "Inference error: ${e.message}")
//            return emptyList()
//        }
//
//        val raw = mutableListOf<Detection>()
//        for (i in 0 until 300) {
//            val row  = out[0][i]
//            val conf = row[4]
//            val cls  = row[5].toInt()
//            if (cls < 0 || cls >= labels.size) continue
//
//            val thresh = when (cls) {
//                0 -> 0.55f   // ball
//                1 -> 0.45f   // car — رفعنا عشان الـ fallen pin ميتعرفش كـ car
//                2 -> 0.40f   // fallen-pins
//                3 -> 0.30f   // standing-pins
//                else -> 0.40f
//            }
//            if (conf < thresh) continue
//
//            val x1 = row[0].coerceIn(0f, 1f)
//            val y1 = row[1].coerceIn(0f, 1f)
//            val x2 = row[2].coerceIn(0f, 1f)
//            val y2 = row[3].coerceIn(0f, 1f)
//            if (x2 <= x1 || y2 <= y1) continue
//
//            raw.add(Detection(RectF(x1, y1, x2, y2), cls, labels[cls], conf))
//        }
//
//        // FIX: لو fallen-pin وcar متداخلين → شيل الـ car
//        val fallenDets   = raw.filter { it.label == "fallen-pins" }
//        val carDets      = raw.filter { it.label == "car" }
//        val carsToRemove = mutableSetOf<Detection>()
//
//        for (fallen in fallenDets) {
//            for (car in carDets) {
//                if (iou(fallen.boundingBox, car.boundingBox) > 0.25f) {
//                    carsToRemove.add(car)
//                    Log.d("Detector", "Removed false-car overlapping fallen-pin")
//                }
//            }
//        }
//
//        val filtered = raw.filter { it !in carsToRemove }
//
//        Log.d("Detector", "raw=${raw.size} filtered=${filtered.size}  car=${filtered.count{it.label=="car"}}  standing=${filtered.count{it.label=="standing-pins"}}  fallen=${filtered.count{it.label=="fallen-pins"}}")
//        return filtered
//    }
//
//    private fun iou(a: RectF, b: RectF): Float {
//        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
//        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
//        val inter = maxOf(0f, iR - iL) * maxOf(0f, iB - iT)
//        val union = a.width() * a.height() + b.width() * b.height() - inter
//        return if (union <= 0f) 0f else inter / union
//    }
//
//    private fun loadModel(): MappedByteBuffer {
//        val fd = context.assets.openFd(modelPath)
//        return FileInputStream(fd.fileDescriptor).channel
//            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
//    }
//
//    fun close() { if (::interpreter.isInitialized) interpreter.close() }
//}

package com.dsai352.cv_bonus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class Detection(
    val boundingBox: RectF,  // normalized 0.0–1.0
    val classId: Int,
    val label: String,
    val confidence: Float
)

class Detector(private val context: Context) {

    private val modelPath = "bowling_model_final.tflite"
    // 0=ball  1=car  2=fallen-pins  3=standing-pins
    private val labels = listOf("ball", "car", "fallen-pins", "standing-pins")

    private var inputSize = 320
    private lateinit var interpreter: Interpreter

    fun setup() {
        try {
            val options = Interpreter.Options().setNumThreads(4)
            interpreter = Interpreter(loadModel(), options)
            inputSize = interpreter.getInputTensor(0).shape()[1]
            val outShape = interpreter.getOutputTensor(0).shape()
            Log.d("Detector", "Model ready: ${inputSize}x${inputSize}  output=${outShape.toList()}")
        } catch (e: Exception) {
            Log.e("Detector", "Setup error: ${e.message}")
        }
    }

    fun detect(bitmap: Bitmap): List<Detection> {
        if (!::interpreter.isInitialized) return emptyList()

        val scaled = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)

        val buf = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * 4)
        buf.order(ByteOrder.nativeOrder())
        val pixels = IntArray(inputSize * inputSize)
        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        for (px in pixels) {
            buf.putFloat(((px shr 16) and 0xFF) / 255f)
            buf.putFloat(((px shr 8)  and 0xFF) / 255f)
            buf.putFloat((px          and 0xFF) / 255f)
        }
        buf.rewind()

        val out = Array(1) { Array(300) { FloatArray(6) } }
        try {
            interpreter.run(buf, out)
        } catch (e: Exception) {
            Log.e("Detector", "Inference error: ${e.message}")
            return emptyList()
        }

        val raw = mutableListOf<Detection>()
        for (i in 0 until 300) {
            val row  = out[0][i]
            val conf = row[4]
            val cls  = row[5].toInt()
            if (cls < 0 || cls >= labels.size) continue

            val thresh = when (cls) {
                0 -> 0.55f   // ball
                1 -> 0.45f   // car — رفعنا عشان الـ fallen pin ميتعرفش كـ car
                2 -> 0.40f   // fallen-pins
                3 -> 0.30f   // standing-pins
                else -> 0.40f
            }
            if (conf < thresh) continue

            val x1 = row[0].coerceIn(0f, 1f)
            val y1 = row[1].coerceIn(0f, 1f)
            val x2 = row[2].coerceIn(0f, 1f)
            val y2 = row[3].coerceIn(0f, 1f)
            if (x2 <= x1 || y2 <= y1) continue

            raw.add(Detection(RectF(x1, y1, x2, y2), cls, labels[cls], conf))
        }

        // FIX: لو fallen-pin وcar متداخلين → شيل الـ car
        val fallenDets   = raw.filter { it.label == "fallen-pins" }
        val carDets      = raw.filter { it.label == "car" }
        val carsToRemove = mutableSetOf<Detection>()

        for (fallen in fallenDets) {
            for (car in carDets) {
                if (iou(fallen.boundingBox, car.boundingBox) > 0.25f) {
                    carsToRemove.add(car)
                    Log.d("Detector", "Removed false-car overlapping fallen-pin")
                }
            }
        }

        val filtered = raw.filter { it !in carsToRemove }

        Log.d("Detector", "raw=${raw.size} filtered=${filtered.size}  car=${filtered.count{it.label=="car"}}  standing=${filtered.count{it.label=="standing-pins"}}  fallen=${filtered.count{it.label=="fallen-pins"}}")
        return filtered
    }

    private fun iou(a: RectF, b: RectF): Float {
        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
        val inter = maxOf(0f, iR - iL) * maxOf(0f, iB - iT)
        val union = a.width() * a.height() + b.width() * b.height() - inter
        return if (union <= 0f) 0f else inter / union
    }

    private fun loadModel(): MappedByteBuffer {
        val fd = context.assets.openFd(modelPath)
        return FileInputStream(fd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
    }

    fun close() { if (::interpreter.isInitialized) interpreter.close() }
}