//////////////package com.dsai352.cv_bonus
//////////////
//////////////import android.graphics.PointF
//////////////import android.graphics.RectF
//////////////
//////////////data class PinState(
//////////////    val trackId: Int,
//////////////    var lastBox: RectF,
//////////////    var missedFrames: Int  = 0,
//////////////    var fallenVotes: Int   = 0,
//////////////    var fallOrder: Int?    = null,
//////////////    var fixedBox: RectF?   = null,
//////////////    var labelPosition: PointF? = null,
//////////////    var lastFallenBox: RectF?  = null,
//////////////    var fallen: Boolean    = false
//////////////)
//////////////
//////////////data class TrackerOutput(
//////////////    val pinStates: List<PinState>,
//////////////    val carPath: List<PointF>,
//////////////    val totalKnockedDown: Int,
//////////////    val elapsedSeconds: Float
//////////////)
//////////////
//////////////class BowlingTracker(
//////////////    private val stabilizeFrames: Int     = 30,
//////////////    private val confirmFrames: Int       = 5,
//////////////    private val missedThreshold: Int     = 70,
//////////////    private val matchIouThreshold: Float = 0.15f,
//////////////    private val fallenDistThreshold: Float = 150f
//////////////) {
//////////////    private val pins          = mutableMapOf<Int, PinState>()
//////////////    private var nextTrackId   = 0
//////////////    private var fallCounter   = 0
//////////////    private var frameCount    = 0
//////////////    private var locked        = false
//////////////
//////////////    private val carPathPoints = mutableListOf<PointF>()
//////////////    private var startTimeMs   = -1L
//////////////    private var elapsedMs     = 0L
//////////////
//////////////    private var lastOutput: TrackerOutput? = null
//////////////
//////////////    fun getLastOutput(): TrackerOutput? = lastOutput
//////////////
//////////////    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
//////////////        if (startTimeMs < 0) startTimeMs = frameTimeMs
//////////////        elapsedMs = frameTimeMs - startTimeMs
//////////////        frameCount++
//////////////
//////////////        if (frameCount >= stabilizeFrames) locked = true
//////////////
//////////////        val standingDets = detections.filter { it.label == "standing-pins" }
//////////////        val fallenDets   = detections.filter { it.label == "fallen-pins" }
//////////////        val carDets      = detections.filter { it.label == "car" }
//////////////
//////////////        updatePins(standingDets, fallenDets)
//////////////        updateCarPath(carDets)
//////////////
//////////////        val output = TrackerOutput(
//////////////            pinStates        = pins.values.toList(),
//////////////            carPath          = carPathPoints.toList(),
//////////////            totalKnockedDown = fallCounter,
//////////////            elapsedSeconds   = elapsedMs / 1000f
//////////////        )
//////////////        lastOutput = output
//////////////        return output
//////////////    }
//////////////
//////////////    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
//////////////        val usedStanding = mutableSetOf<Int>()
//////////////        val usedFallen   = mutableSetOf<Int>()
//////////////
//////////////        for ((_, state) in pins) {
//////////////            if (state.fallen) continue
//////////////
//////////////            var bestIou = 0f
//////////////            var bestIdx = -1
//////////////            for ((idx, det) in standingDets.withIndex()) {
//////////////                if (idx in usedStanding) continue
//////////////                val iouVal = iou(state.lastBox, det.boundingBox)
//////////////                if (iouVal > bestIou) { bestIou = iouVal; bestIdx = idx }
//////////////            }
//////////////
//////////////            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
//////////////                state.lastBox      = standingDets[bestIdx].boundingBox
//////////////                state.missedFrames = 0
//////////////                state.fallenVotes  = 0
//////////////                usedStanding.add(bestIdx)
//////////////            } else {
//////////////                val sc = center(state.lastBox)
//////////////                var matchedFallenIdx = -1
//////////////                var matchedFallenBox: RectF? = null
//////////////
//////////////                for ((fi, fb) in fallenDets.withIndex()) {
//////////////                    if (fi in usedFallen) continue
//////////////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
//////////////                        matchedFallenIdx = fi
//////////////                        matchedFallenBox = fb.boundingBox
//////////////                        break
//////////////                    }
//////////////                }
//////////////
//////////////                if (matchedFallenBox != null) {
//////////////                    state.fallenVotes++
//////////////                    state.lastFallenBox = matchedFallenBox
//////////////                    usedFallen.add(matchedFallenIdx)
//////////////                    if (state.fallenVotes >= confirmFrames && !state.fallen) markFallen(state)
//////////////                } else {
//////////////                    state.missedFrames++
//////////////                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
//////////////                    if (state.missedFrames >= missedThreshold && !state.fallen) markFallen(state)
//////////////                }
//////////////            }
//////////////        }
//////////////
//////////////        if (!locked) {
//////////////            for ((idx, det) in standingDets.withIndex()) {
//////////////                if (idx in usedStanding) continue
//////////////                val tooClose = pins.values.any {
//////////////                    dist(PointF(det.boundingBox.centerX(), det.boundingBox.centerY()),
//////////////                        center(it.lastBox)) < 40f
//////////////                }
//////////////                if (!tooClose && pins.size < 10) {
//////////////                    val id = nextTrackId++
//////////////                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
//////////////                }
//////////////            }
//////////////        }
//////////////    }
//////////////
//////////////    private fun markFallen(state: PinState) {
//////////////        if (state.lastFallenBox == null) return
//////////////        state.fallen    = true
//////////////        state.fixedBox  = state.lastFallenBox
//////////////        state.labelPosition = PointF(state.lastFallenBox!!.centerX(), state.lastFallenBox!!.centerY())
//////////////        if (fallCounter < 10) {
//////////////            fallCounter++
//////////////            state.fallOrder = fallCounter
//////////////        }
//////////////    }
//////////////
//////////////    private fun updateCarPath(carDets: List<Detection>) {
//////////////        val best = carDets.maxByOrNull { it.confidence } ?: return
//////////////        val c    = center(best.boundingBox)
//////////////        val last = carPathPoints.lastOrNull()
//////////////        if (last == null || dist(last, c) > 5f) carPathPoints.add(c)
//////////////    }
//////////////
//////////////    fun reset() {
//////////////        pins.clear()
//////////////        nextTrackId = 0
//////////////        fallCounter = 0
//////////////        frameCount  = 0
//////////////        locked      = false
//////////////        carPathPoints.clear()
//////////////        startTimeMs = -1L
//////////////        elapsedMs   = 0L
//////////////        lastOutput  = null
//////////////    }
//////////////
//////////////    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
//////////////
//////////////    private fun dist(a: PointF, b: PointF): Float {
//////////////        val dx = a.x - b.x; val dy = a.y - b.y
//////////////        return Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
//////////////    }
//////////////
//////////////    private fun iou(a: RectF, b: RectF): Float {
//////////////        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
//////////////        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
//////////////        val inter = maxOf(0f, iR - iL) * maxOf(0f, iB - iT)
//////////////        val union = a.width() * a.height() + b.width() * b.height() - inter
//////////////        return if (union <= 0f) 0f else inter / union
//////////////    }
//////////////}
////////////
////////////package com.dsai352.cv_bonus
////////////
////////////import android.graphics.PointF
////////////import android.graphics.RectF
////////////
////////////data class PinState(
////////////    val trackId: Int,
////////////    var lastBox: RectF,
////////////    var missedFrames: Int  = 0,
////////////    var fallenVotes: Int   = 0,
////////////    var fallOrder: Int?    = null,
////////////    var fixedBox: RectF?   = null,
////////////    var labelPosition: PointF? = null,
////////////    var lastFallenBox: RectF?  = null,
////////////    var fallen: Boolean    = false
////////////)
////////////
////////////data class TrackerOutput(
////////////    val pinStates: List<PinState>,
////////////    val carPath: List<PointF>,
////////////    val totalKnockedDown: Int,
////////////    val elapsedSeconds: Float
////////////)
////////////
////////////// All bounding box coordinates are NORMALIZED (0.0 – 1.0)
////////////class BowlingTracker(
////////////    private val stabilizeFrames: Int      = 30,
////////////    private val confirmFrames: Int        = 5,
////////////    private val missedThreshold: Int      = 70,
////////////    private val matchIouThreshold: Float  = 0.15f,
////////////    private val fallenDistThreshold: Float = 0.15f  // normalized units
////////////) {
////////////    private val pins          = mutableMapOf<Int, PinState>()
////////////    private var nextTrackId   = 0
////////////    private var fallCounter   = 0
////////////    private var frameCount    = 0
////////////    private var locked        = false
////////////
////////////    private val carPathPoints = mutableListOf<PointF>()
////////////    private var startTimeMs   = -1L
////////////    private var elapsedMs     = 0L
////////////    private var lastOutput: TrackerOutput? = null
////////////
////////////    fun getLastOutput(): TrackerOutput? = lastOutput
////////////
////////////    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
////////////        if (startTimeMs < 0) startTimeMs = frameTimeMs
////////////        elapsedMs = frameTimeMs - startTimeMs
////////////        frameCount++
////////////        if (frameCount >= stabilizeFrames) locked = true
////////////
////////////        val standingDets = detections.filter { it.label == "standing-pins" }
////////////        val fallenDets   = detections.filter { it.label == "fallen-pins" }
////////////        val carDets      = detections.filter { it.label == "car" }
////////////
////////////        updatePins(standingDets, fallenDets)
////////////        updateCarPath(carDets)
////////////
////////////        val output = TrackerOutput(
////////////            pinStates        = pins.values.toList(),
////////////            carPath          = carPathPoints.toList(),
////////////            totalKnockedDown = fallCounter,
////////////            elapsedSeconds   = elapsedMs / 1000f
////////////        )
////////////        lastOutput = output
////////////        return output
////////////    }
////////////
////////////    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
////////////        val usedStanding = mutableSetOf<Int>()
////////////        val usedFallen   = mutableSetOf<Int>()
////////////
////////////        for ((_, state) in pins) {
////////////            if (state.fallen) continue
////////////
////////////            var bestIou = 0f; var bestIdx = -1
////////////            for ((idx, det) in standingDets.withIndex()) {
////////////                if (idx in usedStanding) continue
////////////                val v = iou(state.lastBox, det.boundingBox)
////////////                if (v > bestIou) { bestIou = v; bestIdx = idx }
////////////            }
////////////
////////////            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
////////////                state.lastBox      = standingDets[bestIdx].boundingBox
////////////                state.missedFrames = 0; state.fallenVotes = 0
////////////                usedStanding.add(bestIdx)
////////////            } else {
////////////                val sc = center(state.lastBox)
////////////                var matchedIdx = -1; var matchedBox: RectF? = null
////////////                for ((fi, fb) in fallenDets.withIndex()) {
////////////                    if (fi in usedFallen) continue
////////////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
////////////                        matchedIdx = fi; matchedBox = fb.boundingBox; break
////////////                    }
////////////                }
////////////                if (matchedBox != null) {
////////////                    state.fallenVotes++; state.lastFallenBox = matchedBox
////////////                    usedFallen.add(matchedIdx)
////////////                    if (state.fallenVotes >= confirmFrames && !state.fallen) markFallen(state)
////////////                } else {
////////////                    state.missedFrames++
////////////                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
////////////                    if (state.missedFrames >= missedThreshold && !state.fallen) markFallen(state)
////////////                }
////////////            }
////////////        }
////////////
////////////        if (!locked) {
////////////            for ((idx, det) in standingDets.withIndex()) {
////////////                if (idx in usedStanding) continue
////////////                val tooClose = pins.values.any {
////////////                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
////////////                }
////////////                if (!tooClose && pins.size < 10) {
////////////                    val id = nextTrackId++
////////////                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
////////////                }
////////////            }
////////////        }
////////////    }
////////////
////////////    private fun markFallen(state: PinState) {
////////////        if (state.lastFallenBox == null) return
////////////        state.fallen = true; state.fixedBox = state.lastFallenBox
////////////        state.labelPosition = PointF(state.lastFallenBox!!.centerX(), state.lastFallenBox!!.centerY())
////////////        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
////////////    }
////////////
////////////    private fun updateCarPath(carDets: List<Detection>) {
////////////        val best = carDets.maxByOrNull { it.confidence } ?: return
////////////        val c = center(best.boundingBox)
////////////        val last = carPathPoints.lastOrNull()
////////////        if (last == null || dist(last, c) > 0.01f) carPathPoints.add(c)
////////////    }
////////////
////////////    fun reset() {
////////////        pins.clear(); nextTrackId = 0; fallCounter = 0
////////////        frameCount = 0; locked = false; carPathPoints.clear()
////////////        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
////////////    }
////////////
////////////    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
////////////    private fun dist(a: PointF, b: PointF): Float {
////////////        val dx = a.x - b.x; val dy = a.y - b.y
////////////        return Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
////////////    }
////////////    private fun iou(a: RectF, b: RectF): Float {
////////////        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
////////////        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
////////////        val inter = maxOf(0f, iR - iL) * maxOf(0f, iB - iT)
////////////        val union = a.width() * a.height() + b.width() * b.height() - inter
////////////        return if (union <= 0f) 0f else inter / union
////////////    }
////////////}
//////////
//////////
//////////package com.dsai352.cv_bonus
//////////
//////////import android.graphics.PointF
//////////import android.graphics.RectF
//////////
//////////data class PinState(
//////////    val trackId: Int,
//////////    var lastBox: RectF,
//////////    var missedFrames: Int  = 0,
//////////    var fallenVotes: Int   = 0,
//////////    var fallOrder: Int?    = null,
//////////    var fixedBox: RectF?   = null,
//////////    var labelPosition: PointF? = null,
//////////    var lastFallenBox: RectF?  = null,
//////////    var fallen: Boolean    = false
//////////)
//////////
//////////data class TrackerOutput(
//////////    val pinStates: List<PinState>,
//////////    val carPath: List<PointF>,
//////////    val totalKnockedDown: Int,
//////////    val elapsedSeconds: Float
//////////)
//////////
//////////class BowlingTracker(
//////////    private val stabilizeFrames: Int       = 25,
//////////    private val confirmFrames: Int         = 4,
//////////    private val missedThreshold: Int       = 60,
//////////    private val matchIouThreshold: Float   = 0.10f,  // lower = more tolerant matching
//////////    private val fallenDistThreshold: Float = 0.20f   // normalized
//////////) {
//////////    private val pins          = mutableMapOf<Int, PinState>()
//////////    private var nextTrackId   = 0
//////////    private var fallCounter   = 0
//////////    private var frameCount    = 0
//////////    private var locked        = false
//////////
//////////    private val carPathPoints = mutableListOf<PointF>()
//////////    private var startTimeMs   = -1L
//////////    private var elapsedMs     = 0L
//////////    private var lastOutput: TrackerOutput? = null
//////////
//////////    fun getLastOutput(): TrackerOutput? = lastOutput
//////////
//////////    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
//////////        if (startTimeMs < 0) startTimeMs = frameTimeMs
//////////        elapsedMs = frameTimeMs - startTimeMs
//////////        frameCount++
//////////        if (frameCount >= stabilizeFrames) locked = true
//////////
//////////        val standingDets = detections.filter { it.label == "standing-pins" }
//////////        val fallenDets   = detections.filter { it.label == "fallen-pins" }
//////////        val carDets      = detections.filter { it.label == "car" }
//////////
//////////        updatePins(standingDets, fallenDets)
//////////        updateCarPath(carDets)
//////////
//////////        val output = TrackerOutput(
//////////            pinStates        = pins.values.toList(),
//////////            carPath          = carPathPoints.toList(),
//////////            totalKnockedDown = fallCounter,
//////////            elapsedSeconds   = elapsedMs / 1000f
//////////        )
//////////        lastOutput = output
//////////        return output
//////////    }
//////////
//////////    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
//////////        val usedStanding = mutableSetOf<Int>()
//////////        val usedFallen   = mutableSetOf<Int>()
//////////
//////////        for ((_, state) in pins) {
//////////            if (state.fallen) continue
//////////
//////////            // Match by IoU with standing detections
//////////            var bestIou = 0f; var bestIdx = -1
//////////            for ((idx, det) in standingDets.withIndex()) {
//////////                if (idx in usedStanding) continue
//////////                val v = iou(state.lastBox, det.boundingBox)
//////////                if (v > bestIou) { bestIou = v; bestIdx = idx }
//////////            }
//////////
//////////            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
//////////                state.lastBox      = standingDets[bestIdx].boundingBox
//////////                state.missedFrames = 0
//////////                state.fallenVotes  = 0
//////////                usedStanding.add(bestIdx)
//////////            } else {
//////////                // Try to match with a fallen detection nearby
//////////                val sc = center(state.lastBox)
//////////                var matchedIdx = -1; var matchedBox: RectF? = null
//////////                for ((fi, fb) in fallenDets.withIndex()) {
//////////                    if (fi in usedFallen) continue
//////////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
//////////                        matchedIdx = fi; matchedBox = fb.boundingBox; break
//////////                    }
//////////                }
//////////                if (matchedBox != null) {
//////////                    state.fallenVotes++
//////////                    state.lastFallenBox = matchedBox
//////////                    usedFallen.add(matchedIdx)
//////////                    if (state.fallenVotes >= confirmFrames && !state.fallen) markFallen(state)
//////////                } else {
//////////                    state.missedFrames++
//////////                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
//////////                    if (state.missedFrames >= missedThreshold && !state.fallen) markFallen(state)
//////////                }
//////////            }
//////////        }
//////////
//////////        // Register new pins only during stabilization phase
//////////        if (!locked) {
//////////            for ((idx, det) in standingDets.withIndex()) {
//////////                if (idx in usedStanding) continue
//////////                val tooClose = pins.values.any {
//////////                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
//////////                }
//////////                if (!tooClose && pins.size < 10) {
//////////                    val id = nextTrackId++
//////////                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
//////////                }
//////////            }
//////////        }
//////////    }
//////////
//////////    private fun markFallen(state: PinState) {
//////////        // Use lastFallenBox if available, otherwise freeze at lastBox
//////////        val frozenBox = state.lastFallenBox ?: state.lastBox
//////////        state.fallen        = true
//////////        state.fixedBox      = frozenBox
//////////        state.lastFallenBox = frozenBox
//////////        state.labelPosition = PointF(frozenBox.centerX(), frozenBox.centerY())
//////////        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
//////////    }
//////////
//////////    private fun updateCarPath(carDets: List<Detection>) {
//////////        val best = carDets.maxByOrNull { it.confidence } ?: return
//////////        val c = center(best.boundingBox)
//////////        val last = carPathPoints.lastOrNull()
//////////        if (last == null || dist(last, c) > 0.008f) carPathPoints.add(c)
//////////        // Keep path at max 300 points to avoid memory issues
//////////        if (carPathPoints.size > 300) carPathPoints.removeAt(0)
//////////    }
//////////
//////////    fun reset() {
//////////        pins.clear(); nextTrackId = 0; fallCounter = 0
//////////        frameCount = 0; locked = false; carPathPoints.clear()
//////////        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
//////////    }
//////////
//////////    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
//////////
//////////    private fun dist(a: PointF, b: PointF): Float {
//////////        val dx = a.x - b.x; val dy = a.y - b.y
//////////        return Math.sqrt((dx*dx + dy*dy).toDouble()).toFloat()
//////////    }
//////////
//////////    private fun iou(a: RectF, b: RectF): Float {
//////////        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
//////////        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
//////////        val inter = maxOf(0f, iR-iL) * maxOf(0f, iB-iT)
//////////        val union = a.width()*a.height() + b.width()*b.height() - inter
//////////        return if (union <= 0f) 0f else inter / union
//////////    }
//////////}
////////package com.dsai352.cv_bonus
////////
////////import android.graphics.PointF
////////import android.graphics.RectF
////////
////////data class PinState(
////////    val trackId: Int,
////////    var lastBox: RectF,
////////    var missedFrames: Int = 0,
////////    var fallenVotes: Int  = 0,
////////    var fallOrder: Int?   = null,
////////    var fixedBox: RectF?  = null,
////////    var lastFallenBox: RectF? = null,
////////    var fallen: Boolean   = false
////////)
////////
////////data class TrackerOutput(
////////    val pinStates: List<PinState>,
////////    val carBoxes: List<RectF>,       // ← car bounding boxes for drawing
////////    val carPath: List<PointF>,
////////    val totalKnockedDown: Int,
////////    val elapsedSeconds: Float
////////)
////////
////////class BowlingTracker(
////////    private val stabilizeFrames: Int       = 25,
////////    private val confirmFrames: Int         = 4,
////////    private val missedThreshold: Int       = 60,
////////    private val matchIouThreshold: Float   = 0.10f,
////////    private val fallenDistThreshold: Float = 0.20f
////////) {
////////    private val pins          = mutableMapOf<Int, PinState>()
////////    private var nextTrackId   = 0
////////    private var fallCounter   = 0
////////    private var frameCount    = 0
////////    private var locked        = false
////////
////////    private val carPathPoints = mutableListOf<PointF>()
////////    private var startTimeMs   = -1L
////////    private var elapsedMs     = 0L
////////    private var lastOutput: TrackerOutput? = null
////////
////////    fun getLastOutput(): TrackerOutput? = lastOutput
////////
////////    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
////////        if (startTimeMs < 0) startTimeMs = frameTimeMs
////////        elapsedMs = frameTimeMs - startTimeMs
////////        frameCount++
////////        if (frameCount >= stabilizeFrames) locked = true
////////
////////        val standingDets = detections.filter { it.label == "standing-pins" }
////////        val fallenDets   = detections.filter { it.label == "fallen-pins" }
////////        val carDets      = detections.filter { it.label == "car" }
////////
////////        updatePins(standingDets, fallenDets)
////////        updateCarPath(carDets)
////////
////////        val output = TrackerOutput(
////////            pinStates        = pins.values.toList(),
////////            carBoxes         = carDets.map { it.boundingBox },
////////            carPath          = carPathPoints.toList(),
////////            totalKnockedDown = fallCounter,
////////            elapsedSeconds   = elapsedMs / 1000f
////////        )
////////        lastOutput = output
////////        return output
////////    }
////////
////////    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
////////        val usedStanding = mutableSetOf<Int>()
////////        val usedFallen   = mutableSetOf<Int>()
////////
////////        for ((_, state) in pins) {
////////            if (state.fallen) continue
////////
////////            var bestIou = 0f; var bestIdx = -1
////////            for ((idx, det) in standingDets.withIndex()) {
////////                if (idx in usedStanding) continue
////////                val v = iou(state.lastBox, det.boundingBox)
////////                if (v > bestIou) { bestIou = v; bestIdx = idx }
////////            }
////////
////////            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
////////                state.lastBox      = standingDets[bestIdx].boundingBox
////////                state.missedFrames = 0
////////                state.fallenVotes  = 0
////////                usedStanding.add(bestIdx)
////////            } else {
////////                val sc = center(state.lastBox)
////////                var matchedIdx = -1; var matchedBox: RectF? = null
////////                for ((fi, fb) in fallenDets.withIndex()) {
////////                    if (fi in usedFallen) continue
////////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
////////                        matchedIdx = fi; matchedBox = fb.boundingBox; break
////////                    }
////////                }
////////                if (matchedBox != null) {
////////                    state.fallenVotes++
////////                    state.lastFallenBox = matchedBox
////////                    usedFallen.add(matchedIdx)
////////                    if (state.fallenVotes >= confirmFrames && !state.fallen) markFallen(state)
////////                } else {
////////                    state.missedFrames++
////////                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
////////                    if (state.missedFrames >= missedThreshold && !state.fallen) markFallen(state)
////////                }
////////            }
////////        }
////////
////////        if (!locked) {
////////            for ((idx, det) in standingDets.withIndex()) {
////////                if (idx in usedStanding) continue
////////                val tooClose = pins.values.any {
////////                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
////////                }
////////                if (!tooClose && pins.size < 10) {
////////                    val id = nextTrackId++
////////                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
////////                }
////////            }
////////        }
////////    }
////////
////////    private fun markFallen(state: PinState) {
////////        val frozenBox = state.lastFallenBox ?: state.lastBox
////////        state.fallen        = true
////////        state.fixedBox      = frozenBox
////////        state.lastFallenBox = frozenBox
////////        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
////////    }
////////
////////    private fun updateCarPath(carDets: List<Detection>) {
////////        val best = carDets.maxByOrNull { it.confidence } ?: return
////////        val c    = center(best.boundingBox)
////////        val last = carPathPoints.lastOrNull()
////////        if (last == null || dist(last, c) > 0.008f) carPathPoints.add(c)
////////        if (carPathPoints.size > 300) carPathPoints.removeAt(0)
////////    }
////////
////////    fun reset() {
////////        pins.clear(); nextTrackId = 0; fallCounter = 0
////////        frameCount = 0; locked = false; carPathPoints.clear()
////////        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
////////    }
////////
////////    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
////////    private fun dist(a: PointF, b: PointF): Float {
////////        val dx = a.x - b.x; val dy = a.y - b.y
////////        return Math.sqrt((dx*dx + dy*dy).toDouble()).toFloat()
////////    }
////////    private fun iou(a: RectF, b: RectF): Float {
////////        val iL = maxOf(a.left, b.left); val iT = maxOf(a.top, b.top)
////////        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
////////        val inter = maxOf(0f, iR-iL) * maxOf(0f, iB-iT)
////////        val union = a.width()*a.height() + b.width()*b.height() - inter
////////        return if (union <= 0f) 0f else inter / union
////////    }
////////}
//////package com.dsai352.cv_bonus
//////
//////import android.graphics.PointF
//////import android.graphics.RectF
//////
//////data class PinState(
//////    val trackId: Int,
//////    var lastBox: RectF,
//////    var missedFrames: Int = 0,
//////    var fallenVotes: Int  = 0,
//////    var fallOrder: Int?   = null,
//////    var fixedBox: RectF?  = null,
//////    var lastFallenBox: RectF? = null,
//////    var fallen: Boolean   = false,
//////    var fallenAtSeconds: Float? = null   // ← timestamp لما وقعت
//////)
//////
//////data class TrackerOutput(
//////    val pinStates: List<PinState>,
//////    val carBoxes: List<Pair<RectF, Float>>,  // box + confidence
//////    val carPath: List<PointF>,
//////    val totalKnockedDown: Int,
//////    val elapsedSeconds: Float
//////)
//////
//////class BowlingTracker(
//////    private val stabilizeFrames: Int       = 25,
//////    private val confirmFrames: Int         = 4,
//////    private val missedThreshold: Int       = 60,
//////    private val matchIouThreshold: Float   = 0.10f,
//////    private val fallenDistThreshold: Float = 0.20f
//////) {
//////    private val pins          = mutableMapOf<Int, PinState>()
//////    private var nextTrackId   = 0
//////    private var fallCounter   = 0
//////    private var frameCount    = 0
//////    private var locked        = false
//////
//////    private val carPathPoints = mutableListOf<PointF>()
//////    private var startTimeMs   = -1L
//////    private var elapsedMs     = 0L
//////    private var lastOutput: TrackerOutput? = null
//////
//////    fun getLastOutput(): TrackerOutput? = lastOutput
//////
//////    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
//////        if (startTimeMs < 0) startTimeMs = frameTimeMs
//////        elapsedMs = frameTimeMs - startTimeMs
//////        frameCount++
//////        if (frameCount >= stabilizeFrames) locked = true
//////
//////        val standingDets = detections.filter { it.label == "standing-pins" }
//////        val fallenDets   = detections.filter { it.label == "fallen-pins" }
//////        val carDets      = detections.filter { it.label == "car" }
//////
//////        updatePins(standingDets, fallenDets)
//////        updateCarPath(carDets)
//////
//////        val output = TrackerOutput(
//////            pinStates        = pins.values.toList(),
//////            carBoxes         = carDets.map { Pair(it.boundingBox, it.confidence) },
//////            carPath          = carPathPoints.toList(),
//////            totalKnockedDown = fallCounter,
//////            elapsedSeconds   = elapsedMs / 1000f
//////        )
//////        lastOutput = output
//////        return output
//////    }
//////
//////    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
//////        val usedStanding = mutableSetOf<Int>()
//////        val usedFallen   = mutableSetOf<Int>()
//////
//////        for ((_, state) in pins) {
//////            if (state.fallen) continue
//////
//////            var bestIou = 0f; var bestIdx = -1
//////            for ((idx, det) in standingDets.withIndex()) {
//////                if (idx in usedStanding) continue
//////                val v = iou(state.lastBox, det.boundingBox)
//////                if (v > bestIou) { bestIou = v; bestIdx = idx }
//////            }
//////
//////            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
//////                state.lastBox      = standingDets[bestIdx].boundingBox
//////                state.missedFrames = 0
//////                state.fallenVotes  = 0
//////                usedStanding.add(bestIdx)
//////            } else {
//////                val sc = center(state.lastBox)
//////                var matchedIdx = -1; var matchedBox: RectF? = null
//////                for ((fi, fb) in fallenDets.withIndex()) {
//////                    if (fi in usedFallen) continue
//////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
//////                        matchedIdx = fi; matchedBox = fb.boundingBox; break
//////                    }
//////                }
//////                if (matchedBox != null) {
//////                    state.fallenVotes++
//////                    state.lastFallenBox = matchedBox
//////                    usedFallen.add(matchedIdx)
//////                    if (state.fallenVotes >= confirmFrames && !state.fallen) markFallen(state)
//////                } else {
//////                    state.missedFrames++
//////                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
//////                    if (state.missedFrames >= missedThreshold && !state.fallen) markFallen(state)
//////                }
//////            }
//////        }
//////
//////        if (!locked) {
//////            for ((idx, det) in standingDets.withIndex()) {
//////                if (idx in usedStanding) continue
//////                val tooClose = pins.values.any {
//////                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
//////                }
//////                if (!tooClose && pins.size < 10) {
//////                    val id = nextTrackId++
//////                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
//////                }
//////            }
//////        }
//////    }
//////
//////    private fun markFallen(state: PinState) {
//////        val frozenBox = state.lastFallenBox ?: state.lastBox
//////        state.fallen           = true
//////        state.fixedBox         = frozenBox
//////        state.lastFallenBox    = frozenBox
//////        state.fallenAtSeconds  = elapsedMs / 1000f   // ← save timestamp
//////        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
//////    }
//////
//////    private fun updateCarPath(carDets: List<Detection>) {
//////        val best = carDets.maxByOrNull { it.confidence } ?: return
//////        val c    = center(best.boundingBox)
//////        val last = carPathPoints.lastOrNull()
//////        if (last == null || dist(last, c) > 0.008f) carPathPoints.add(c)
//////        if (carPathPoints.size > 300) carPathPoints.removeAt(0)
//////    }
//////
//////    fun reset() {
//////        pins.clear(); nextTrackId = 0; fallCounter = 0
//////        frameCount = 0; locked = false; carPathPoints.clear()
//////        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
//////    }
//////
//////    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
//////    private fun dist(a: PointF, b: PointF): Float {
//////        val dx = a.x - b.x; val dy = a.y - b.y
//////        return Math.sqrt((dx*dx + dy*dy).toDouble()).toFloat()
//////    }
//////    private fun iou(a: RectF, b: RectF): Float {
//////        val iL = maxOf(a.left, b.left); val iT = maxOf(a.top, b.top)
//////        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
//////        val inter = maxOf(0f, iR-iL) * maxOf(0f, iB-iT)
//////        val union = a.width()*a.height() + b.width()*b.height() - inter
//////        return if (union <= 0f) 0f else inter / union
//////    }
//////}
////
////package com.dsai352.cv_bonus
////
////import android.graphics.PointF
////import android.graphics.RectF
////
////data class PinState(
////    val trackId: Int,
////    var lastBox: RectF,
////    var missedFrames: Int = 0,
////    var fallenVotes: Int  = 0,
////    var fallOrder: Int?   = null,
////    var fixedBox: RectF?  = null,
////    var lastFallenBox: RectF? = null,
////    var fallen: Boolean   = false,
////    var fallenAtSeconds: Float? = null
////)
////
////data class TrackerOutput(
////    val pinStates: List<PinState>,
////    val carBoxes: List<Pair<RectF, Float>>,
////    val carPath: List<PointF>,
////    val totalKnockedDown: Int,
////    val elapsedSeconds: Float
////)
////
////class BowlingTracker(
////    private val stabilizeFrames: Int       = 25,
////    private val confirmFrames: Int         = 4,
////    private val missedThreshold: Int       = 60,
////    private val matchIouThreshold: Float   = 0.10f,
////    private val fallenDistThreshold: Float = 0.22f
////) {
////    private val pins          = mutableMapOf<Int, PinState>()
////    private var nextTrackId   = 0
////    private var fallCounter   = 0
////    private var frameCount    = 0
////    private var locked        = false
////
////    private val carPathPoints = mutableListOf<PointF>()
////    private var startTimeMs   = -1L
////    private var elapsedMs     = 0L
////    private var lastOutput: TrackerOutput? = null
////
////    fun getLastOutput(): TrackerOutput? = lastOutput
////
////    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
////        if (startTimeMs < 0) startTimeMs = frameTimeMs
////        elapsedMs = frameTimeMs - startTimeMs
////        frameCount++
////        if (frameCount >= stabilizeFrames) locked = true
////
////        val standingDets = detections.filter { it.label == "standing-pins" }
////        val fallenDets   = detections.filter { it.label == "fallen-pins" }
////        val carDets      = detections.filter { it.label == "car" }
////
////        updatePins(standingDets, fallenDets)
////        updateCarPath(carDets)
////
////        val output = TrackerOutput(
////            pinStates        = pins.values.toList(),
////            carBoxes         = carDets.map { Pair(it.boundingBox, it.confidence) },
////            carPath          = carPathPoints.toList(),
////            totalKnockedDown = fallCounter,
////            elapsedSeconds   = elapsedMs / 1000f
////        )
////        lastOutput = output
////        return output
////    }
////
////    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
////        val usedStanding = mutableSetOf<Int>()
////        val usedFallen   = mutableSetOf<Int>()
////
////        for ((_, state) in pins) {
////            if (state.fallen) {
////                // FIX: الـ fallen pin بيتتبع — بيحدّث الـ box لو في detection قريب
////                val sc = center(state.fixedBox ?: state.lastBox)
////                for ((fi, fb) in fallenDets.withIndex()) {
////                    if (fi in usedFallen) continue
////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
////                        state.fixedBox      = fb.boundingBox
////                        state.lastFallenBox = fb.boundingBox
////                        usedFallen.add(fi)
////                        break
////                    }
////                }
////                continue
////            }
////
////            var bestIou = 0f; var bestIdx = -1
////            for ((idx, det) in standingDets.withIndex()) {
////                if (idx in usedStanding) continue
////                val v = iou(state.lastBox, det.boundingBox)
////                if (v > bestIou) { bestIou = v; bestIdx = idx }
////            }
////
////            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
////                state.lastBox      = standingDets[bestIdx].boundingBox
////                state.missedFrames = 0
////                state.fallenVotes  = 0
////                usedStanding.add(bestIdx)
////            } else {
////                val sc = center(state.lastBox)
////                var matchedIdx = -1; var matchedBox: RectF? = null
////                for ((fi, fb) in fallenDets.withIndex()) {
////                    if (fi in usedFallen) continue
////                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
////                        matchedIdx = fi; matchedBox = fb.boundingBox; break
////                    }
////                }
////                if (matchedBox != null) {
////                    state.fallenVotes++
////                    state.lastFallenBox = matchedBox
////                    usedFallen.add(matchedIdx)
////                    if (state.fallenVotes >= confirmFrames && !state.fallen) markFallen(state)
////                } else {
////                    state.missedFrames++
////                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
////                    if (state.missedFrames >= missedThreshold && !state.fallen) markFallen(state)
////                }
////            }
////        }
////
////        if (!locked) {
////            for ((idx, det) in standingDets.withIndex()) {
////                if (idx in usedStanding) continue
////                val tooClose = pins.values.any {
////                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
////                }
////                if (!tooClose && pins.size < 10) {
////                    val id = nextTrackId++
////                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
////                }
////            }
////        }
////    }
////
////    private fun markFallen(state: PinState) {
////        val frozenBox = state.lastFallenBox ?: state.lastBox
////        state.fallen           = true
////        state.fixedBox         = frozenBox
////        state.lastFallenBox    = frozenBox
////        state.fallenAtSeconds  = elapsedMs / 1000f
////        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
////    }
////
////    private fun updateCarPath(carDets: List<Detection>) {
////        val best = carDets.maxByOrNull { it.confidence } ?: return
////        val c    = center(best.boundingBox)
////        val last = carPathPoints.lastOrNull()
////        if (last == null || dist(last, c) > 0.008f) carPathPoints.add(c)
////        if (carPathPoints.size > 300) carPathPoints.removeAt(0)
////    }
////
////    fun reset() {
////        pins.clear(); nextTrackId = 0; fallCounter = 0
////        frameCount = 0; locked = false; carPathPoints.clear()
////        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
////    }
////
////    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
////    private fun dist(a: PointF, b: PointF): Float {
////        val dx = a.x - b.x; val dy = a.y - b.y
////        return Math.sqrt((dx*dx + dy*dy).toDouble()).toFloat()
////    }
////    private fun iou(a: RectF, b: RectF): Float {
////        val iL = maxOf(a.left, b.left); val iT = maxOf(a.top, b.top)
////        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
////        val inter = maxOf(0f, iR-iL) * maxOf(0f, iB-iT)
////        val union = a.width()*a.height() + b.width()*b.height() - inter
////        return if (union <= 0f) 0f else inter / union
////    }
////}
//
//package com.dsai352.cv_bonus
//
//import android.graphics.PointF
//import android.graphics.RectF
//
//data class PinState(
//    val trackId: Int,
//    var lastBox: RectF,
//    var missedFrames: Int = 0,
//    var fallenVotes: Int  = 0,
//    var fallOrder: Int?   = null,
//    var fixedBox: RectF?  = null,
//    var lastFallenBox: RectF? = null,
//    var fallen: Boolean   = false,
//    var fallenAtSeconds: Float? = null,
//    var seenAtLeastOnce: Boolean = false
//)
//
//data class TrackerOutput(
//    val pinStates: List<PinState>,
//    val carBoxes: List<Pair<RectF, Float>>,
//    val carPath: List<PointF>,
//    val totalKnockedDown: Int,
//    val elapsedSeconds: Float
//)
//
//class BowlingTracker(
//    private val stabilizeFrames: Int       = 30,
//    private val confirmFrames: Int         = 3,
//    private val missedThreshold: Int       = 40,
//    private val earlyMissedThreshold: Int  = 15,
//    private val matchIouThreshold: Float   = 0.08f,
//    private val fallenDistThreshold: Float = 0.25f,
//    private val carSmoothAlpha: Float      = 0.35f
//) {
//    private val pins          = mutableMapOf<Int, PinState>()
//    private var nextTrackId   = 0
//    private var fallCounter   = 0
//    private var frameCount    = 0
//    private var locked        = false
//
//    private var smoothedCarBox: RectF? = null
//    private val carPathPoints = mutableListOf<PointF>()
//    private var startTimeMs   = -1L
//    private var elapsedMs     = 0L
//    private var lastOutput: TrackerOutput? = null
//
//    fun getLastOutput(): TrackerOutput? = lastOutput
//
//    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
//        if (startTimeMs < 0) startTimeMs = frameTimeMs
//        elapsedMs = frameTimeMs - startTimeMs
//        frameCount++
//        if (frameCount >= stabilizeFrames) locked = true
//
//        val standingDets = detections.filter { it.label == "standing-pins" }
//        val fallenDets   = detections.filter { it.label == "fallen-pins" }
//        val carDets      = detections.filter { it.label == "car" }
//
//        updatePins(standingDets, fallenDets)
//        val smoothedCar = updateCarSmoothed(carDets)
//        updateCarPath(smoothedCar)
//
//        val carBoxesOut = if (smoothedCar != null) {
//            val bestConf = carDets.maxByOrNull { it.confidence }?.confidence ?: 0f
//            listOf(Pair(smoothedCar, bestConf))
//        } else emptyList()
//
//        val output = TrackerOutput(
//            pinStates        = pins.values.toList(),
//            carBoxes         = carBoxesOut,
//            carPath          = carPathPoints.toList(),
//            totalKnockedDown = fallCounter,
//            elapsedSeconds   = elapsedMs / 1000f
//        )
//        lastOutput = output
//        return output
//    }
//
//    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
//        val usedStanding = mutableSetOf<Int>()
//        val usedFallen   = mutableSetOf<Int>()
//
//        for ((_, state) in pins) {
//            if (state.fallen) {
//                val sc = center(state.fixedBox ?: state.lastBox)
//                for ((fi, fb) in fallenDets.withIndex()) {
//                    if (fi in usedFallen) continue
//                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
//                        state.fixedBox      = fb.boundingBox
//                        state.lastFallenBox = fb.boundingBox
//                        usedFallen.add(fi)
//                        break
//                    }
//                }
//                continue
//            }
//
//            var bestIou = 0f; var bestIdx = -1
//            for ((idx, det) in standingDets.withIndex()) {
//                if (idx in usedStanding) continue
//                val v = iou(state.lastBox, det.boundingBox)
//                if (v > bestIou) { bestIou = v; bestIdx = idx }
//            }
//
//            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
//                state.lastBox         = standingDets[bestIdx].boundingBox
//                state.missedFrames    = 0
//                state.fallenVotes     = 0
//                state.seenAtLeastOnce = true
//                usedStanding.add(bestIdx)
//            } else {
//                val sc = center(state.lastBox)
//                var matchedIdx = -1; var matchedBox: RectF? = null
//                for ((fi, fb) in fallenDets.withIndex()) {
//                    if (fi in usedFallen) continue
//                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
//                        matchedIdx = fi; matchedBox = fb.boundingBox; break
//                    }
//                }
//                if (matchedBox != null) {
//                    state.fallenVotes++
//                    state.lastFallenBox = matchedBox
//                    usedFallen.add(matchedIdx)
//                    if (state.fallenVotes >= confirmFrames && !state.fallen)
//                        markFallen(state)
//                } else {
//                    state.missedFrames++
//                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
//                    val threshold = if (state.seenAtLeastOnce) missedThreshold
//                    else earlyMissedThreshold
//                    if (state.missedFrames >= threshold && !state.fallen)
//                        markFallen(state)
//                }
//            }
//        }
//
//        if (!locked) {
//            for ((idx, det) in standingDets.withIndex()) {
//                if (idx in usedStanding) continue
//                val tooClose = pins.values.any {
//                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
//                }
//                if (!tooClose && pins.size < 10) {
//                    val id = nextTrackId++
//                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
//                }
//            }
//        }
//    }
//
//    private fun markFallen(state: PinState) {
//        val frozenBox = state.lastFallenBox ?: state.lastBox
//        state.fallen          = true
//        state.fixedBox        = frozenBox
//        state.lastFallenBox   = frozenBox
//        state.fallenAtSeconds = elapsedMs / 1000f
//        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
//    }
//
//    private fun updateCarSmoothed(carDets: List<Detection>): RectF? {
//        val best = carDets.maxByOrNull { it.confidence }
//        if (best == null) {
//            smoothedCarBox = null
//            return null
//        }
//        val raw  = best.boundingBox
//        val prev = smoothedCarBox
//        smoothedCarBox = if (prev == null) {
//            RectF(raw)
//        } else {
//            val a = carSmoothAlpha
//            RectF(
//                a * raw.left   + (1 - a) * prev.left,
//                a * raw.top    + (1 - a) * prev.top,
//                a * raw.right  + (1 - a) * prev.right,
//                a * raw.bottom + (1 - a) * prev.bottom
//            )
//        }
//        return smoothedCarBox
//    }
//
//    private fun updateCarPath(smoothedBox: RectF?) {
//        if (smoothedBox == null) return
//        val c    = center(smoothedBox)
//        val last = carPathPoints.lastOrNull()
//        if (last == null || dist(last, c) > 0.008f) carPathPoints.add(c)
//        if (carPathPoints.size > 300) carPathPoints.removeAt(0)
//    }
//
//    fun reset() {
//        pins.clear(); nextTrackId = 0; fallCounter = 0
//        frameCount = 0; locked = false; carPathPoints.clear()
//        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
//        smoothedCarBox = null
//    }
//
//    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())
//
//    private fun dist(a: PointF, b: PointF): Float {
//        val dx = a.x - b.x; val dy = a.y - b.y
//        return Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
//    }
//
//    private fun iou(a: RectF, b: RectF): Float {
//        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
//        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
//        val inter = maxOf(0f, iR - iL) * maxOf(0f, iB - iT)
//        val union = a.width() * a.height() + b.width() * b.height() - inter
//        return if (union <= 0f) 0f else inter / union
//    }
//}

package com.dsai352.cv_bonus

import android.graphics.PointF
import android.graphics.RectF

data class PinState(
    val trackId: Int,
    var lastBox: RectF,
    var missedFrames: Int = 0,
    var fallenVotes: Int  = 0,
    var fallOrder: Int?   = null,
    var fixedBox: RectF?  = null,
    var lastFallenBox: RectF? = null,
    var fallen: Boolean   = false,
    var fallenAtSeconds: Float? = null,
    var seenAtLeastOnce: Boolean = false
)

data class TrackerOutput(
    val pinStates: List<PinState>,
    val carBoxes: List<Pair<RectF, Float>>,
    val carPath: List<PointF>,
    val totalKnockedDown: Int,
    val elapsedSeconds: Float
)

class BowlingTracker(
    private val stabilizeFrames: Int       = 30,
    private val confirmFrames: Int         = 3,
    private val missedThreshold: Int       = 40,
    private val earlyMissedThreshold: Int  = 15,
    private val matchIouThreshold: Float   = 0.08f,
    private val fallenDistThreshold: Float = 0.25f,
    private val carSmoothAlpha: Float      = 0.35f
) {
    private val pins          = mutableMapOf<Int, PinState>()
    private var nextTrackId   = 0
    private var fallCounter   = 0
    private var frameCount    = 0
    private var locked        = false

    private var smoothedCarBox: RectF? = null
    private val carPathPoints = mutableListOf<PointF>()
    private var startTimeMs   = -1L
    private var elapsedMs     = 0L
    private var lastOutput: TrackerOutput? = null

    fun getLastOutput(): TrackerOutput? = lastOutput

    fun update(detections: List<Detection>, frameTimeMs: Long): TrackerOutput {
        if (startTimeMs < 0) startTimeMs = frameTimeMs
        elapsedMs = frameTimeMs - startTimeMs
        frameCount++
        if (frameCount >= stabilizeFrames) locked = true

        val standingDets = detections.filter { it.label == "standing-pins" }
        val fallenDets   = detections.filter { it.label == "fallen-pins" }
        val carDets      = detections.filter { it.label == "car" }

        updatePins(standingDets, fallenDets)
        val smoothedCar = updateCarSmoothed(carDets)
        updateCarPath(smoothedCar)

        val carBoxesOut = if (smoothedCar != null) {
            val bestConf = carDets.maxByOrNull { it.confidence }?.confidence ?: 0f
            listOf(Pair(smoothedCar, bestConf))
        } else emptyList()

        val output = TrackerOutput(
            pinStates        = pins.values.toList(),
            carBoxes         = carBoxesOut,
            carPath          = carPathPoints.toList(),
            totalKnockedDown = fallCounter,
            elapsedSeconds   = elapsedMs / 1000f
        )
        lastOutput = output
        return output
    }

    private fun updatePins(standingDets: List<Detection>, fallenDets: List<Detection>) {
        val usedStanding = mutableSetOf<Int>()
        val usedFallen   = mutableSetOf<Int>()

        for ((_, state) in pins) {
            if (state.fallen) {
                val sc = center(state.fixedBox ?: state.lastBox)
                for ((fi, fb) in fallenDets.withIndex()) {
                    if (fi in usedFallen) continue
                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
                        state.fixedBox      = fb.boundingBox
                        state.lastFallenBox = fb.boundingBox
                        usedFallen.add(fi)
                        break
                    }
                }
                continue
            }

            var bestIou = 0f; var bestIdx = -1
            for ((idx, det) in standingDets.withIndex()) {
                if (idx in usedStanding) continue
                val v = iou(state.lastBox, det.boundingBox)
                if (v > bestIou) { bestIou = v; bestIdx = idx }
            }

            if (bestIou >= matchIouThreshold && bestIdx >= 0) {
                state.lastBox         = standingDets[bestIdx].boundingBox
                state.missedFrames    = 0
                state.fallenVotes     = 0
                state.seenAtLeastOnce = true
                usedStanding.add(bestIdx)
            } else {
                val sc = center(state.lastBox)
                var matchedIdx = -1; var matchedBox: RectF? = null
                for ((fi, fb) in fallenDets.withIndex()) {
                    if (fi in usedFallen) continue
                    if (dist(sc, center(fb.boundingBox)) < fallenDistThreshold) {
                        matchedIdx = fi; matchedBox = fb.boundingBox; break
                    }
                }
                if (matchedBox != null) {
                    state.fallenVotes++
                    state.lastFallenBox = matchedBox
                    usedFallen.add(matchedIdx)
                    if (state.fallenVotes >= confirmFrames && !state.fallen)
                        markFallen(state)
                } else {
                    state.missedFrames++
                    state.fallenVotes = maxOf(0, state.fallenVotes - 1)
                    val threshold = if (state.seenAtLeastOnce) missedThreshold
                    else earlyMissedThreshold
                    if (state.missedFrames >= threshold && !state.fallen)
                        markFallen(state)
                }
            }
        }

        if (!locked) {
            for ((idx, det) in standingDets.withIndex()) {
                if (idx in usedStanding) continue
                val tooClose = pins.values.any {
                    dist(center(det.boundingBox), center(it.lastBox)) < 0.05f
                }
                if (!tooClose && pins.size < 10) {
                    val id = nextTrackId++
                    pins[id] = PinState(trackId = id, lastBox = det.boundingBox)
                }
            }
        }
    }

    private fun markFallen(state: PinState) {
        val frozenBox = state.lastFallenBox ?: state.lastBox
        state.fallen          = true
        state.fixedBox        = frozenBox
        state.lastFallenBox   = frozenBox
        state.fallenAtSeconds = elapsedMs / 1000f
        if (fallCounter < 10) { fallCounter++; state.fallOrder = fallCounter }
    }

    private fun updateCarSmoothed(carDets: List<Detection>): RectF? {
        val best = carDets.maxByOrNull { it.confidence }
        if (best == null) {
            smoothedCarBox = null
            return null
        }
        val raw  = best.boundingBox
        val prev = smoothedCarBox
        smoothedCarBox = if (prev == null) {
            RectF(raw)
        } else {
            val a = carSmoothAlpha
            RectF(
                a * raw.left   + (1 - a) * prev.left,
                a * raw.top    + (1 - a) * prev.top,
                a * raw.right  + (1 - a) * prev.right,
                a * raw.bottom + (1 - a) * prev.bottom
            )
        }
        return smoothedCarBox
    }

    private fun updateCarPath(smoothedBox: RectF?) {
        if (smoothedBox == null) return
        val c    = center(smoothedBox)
        val last = carPathPoints.lastOrNull()
        if (last == null || dist(last, c) > 0.008f) carPathPoints.add(c)
        if (carPathPoints.size > 300) carPathPoints.removeAt(0)
    }

    fun reset() {
        pins.clear(); nextTrackId = 0; fallCounter = 0
        frameCount = 0; locked = false; carPathPoints.clear()
        startTimeMs = -1L; elapsedMs = 0L; lastOutput = null
        smoothedCarBox = null
    }

    private fun center(r: RectF) = PointF(r.centerX(), r.centerY())

    private fun dist(a: PointF, b: PointF): Float {
        val dx = a.x - b.x; val dy = a.y - b.y
        return Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
    }

    private fun iou(a: RectF, b: RectF): Float {
        val iL = maxOf(a.left, b.left);   val iT = maxOf(a.top, b.top)
        val iR = minOf(a.right, b.right); val iB = minOf(a.bottom, b.bottom)
        val inter = maxOf(0f, iR - iL) * maxOf(0f, iB - iT)
        val union = a.width() * a.height() + b.width() * b.height() - inter
        return if (union <= 0f) 0f else inter / union
    }
}