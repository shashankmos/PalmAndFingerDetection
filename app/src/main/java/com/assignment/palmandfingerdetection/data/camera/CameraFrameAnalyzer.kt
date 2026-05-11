package com.assignment.palmandfingerdetection.data.camera

import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.assignment.palmandfingerdetection.domain.model.CaptureQuality
import com.assignment.palmandfingerdetection.domain.model.CaptureStage
import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis
import com.assignment.palmandfingerdetection.domain.model.HandSide
import com.assignment.palmandfingerdetection.domain.model.LightingType
import com.assignment.palmandfingerdetection.domain.model.SurfaceSide
import com.assignment.palmandfingerdetection.domain.model.ThumbPosition
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

class CameraFrameAnalyzer(
    private val stage: CaptureStage,
    private val expectedFingerProvider: () -> FingerType?,
    private val onFrameAnalyzed: (FrameAnalysis) -> Unit
) : ImageAnalysis.Analyzer {

    private val dorsalSideClassifier = DorsalSideClassifier()
    private val thumbPositionDetector = ThumbPositionDetector()

    @ExperimentalGetImage
    override fun analyze(image: ImageProxy) {
        try {
            onFrameAnalyzed(analyzeFrame(image))
        } finally {
            image.close()
        }
    }

    private fun analyzeFrame(image: ImageProxy): FrameAnalysis {
        val plane = image.planes.first()
        val buffer = plane.buffer.duplicate()
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val uPlane = image.planes.getOrNull(1)
        val vPlane = image.planes.getOrNull(2)
        val uBytes = uPlane?.buffer?.duplicate()?.let { bufferCopy ->
            ByteArray(bufferCopy.remaining()).also { bufferCopy.get(it) }
        }
        val vBytes = vPlane?.buffer?.duplicate()?.let { bufferCopy ->
            ByteArray(bufferCopy.remaining()).also { bufferCopy.get(it) }
        }

        val sampler = FrameSampler(
            yBytes = bytes,
            uBytes = uBytes,
            vBytes = vBytes,
            yRowStride = plane.rowStride,
            yPixelStride = plane.pixelStride,
            uRowStride = uPlane?.rowStride ?: 0,
            uPixelStride = uPlane?.pixelStride ?: 0,
            vRowStride = vPlane?.rowStride ?: 0,
            vPixelStride = vPlane?.pixelStride ?: 0,
            rawWidth = image.width,
            rawHeight = image.height,
            rotationDegrees = image.imageInfo.rotationDegrees
        )
        val width = sampler.width
        val height = sampler.height
        val sampleStep = max(4, minOf(width, height) / 96)

        var total = 0.0
        var totalSquared = 0.0
        var count = 0
        val histogram = DoubleArray(8)

        var leftTotal = 0.0
        var leftCount = 0
        var rightTotal = 0.0
        var rightCount = 0
        var topTotal = 0.0
        var topCount = 0
        var bottomTotal = 0.0
        var bottomCount = 0
        var centerTotal = 0.0
        var centerCount = 0
        var gradientTotal = 0.0
        var gradientCount = 0

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val value = sampler.luma(x, y).toDouble()
                total += value
                totalSquared += value * value
                histogram[(value.toInt() / 32).coerceIn(0, 7)] += 1.0
                count++

                if (x < width / 2) {
                    leftTotal += value
                    leftCount++
                } else {
                    rightTotal += value
                    rightCount++
                }

                if (y < height / 3) {
                    topTotal += value
                    topCount++
                } else if (y > height * 2 / 3) {
                    bottomTotal += value
                    bottomCount++
                }

                if (x in width / 3..width * 2 / 3 && y in height / 3..height * 2 / 3) {
                    centerTotal += value
                    centerCount++
                }

                if (x + sampleStep < width && y + sampleStep < height) {
                    val right = sampler.luma(x + sampleStep, y)
                    val down = sampler.luma(x, y + sampleStep)
                    gradientTotal += abs(value - right) + abs(value - down)
                    gradientCount += 2
                }
                x += sampleStep
            }
            y += sampleStep
        }

        val brightness = if (count == 0) 0.0 else total / count
        val variance = if (count == 0) 0.0 else (totalSquared / count) - (brightness * brightness)
        val blurScore = if (gradientCount == 0) 0.0 else gradientTotal / gradientCount
        val lightingType = when {
            brightness < LOW_LIGHT_THRESHOLD -> LightingType.LOW_LIGHT
            brightness > BRIGHT_LIGHT_THRESHOLD -> LightingType.BRIGHT_LIGHT
            else -> LightingType.NORMAL
        }

        val leftAverage = if (leftCount == 0) brightness else leftTotal / leftCount
        val rightAverage = if (rightCount == 0) brightness else rightTotal / rightCount
        val topAverage = if (topCount == 0) brightness else topTotal / topCount
        val bottomAverage = if (bottomCount == 0) brightness else bottomTotal / bottomCount
        val centerAverage = if (centerCount == 0) brightness else centerTotal / centerCount
        val centerContrast = abs(centerAverage - brightness)
        val textureScore = sqrt(max(variance, 0.0))
        val dorsalMetrics = buildDorsalMetrics(
            sampler = sampler,
            width = width,
            height = height,
            sampleStep = sampleStep,
            fullTexture = textureScore
        )

        val hasHandCandidate = brightness in 15.0..245.0 &&
            (textureScore > 1.2 || blurScore > 1.0 || centerContrast > 1.5)
        val dorsalClassification = if (hasHandCandidate) {
            dorsalSideClassifier.classify(stage, dorsalMetrics)
        } else {
            DorsalClassification(SurfaceSide.UNKNOWN, 0.0, "No hand candidate detected.")
        }
        val dorsalSideDetected = dorsalClassification.surfaceSide == SurfaceSide.DORSAL_SIDE
        val thumbEstimate = if (hasHandCandidate && stage == CaptureStage.PALM) {
            estimateThumbPosition(sampler, width, height, sampleStep)
        } else {
            ThumbEstimate(ThumbPosition.UNKNOWN, 0.0, "Thumb side is not evaluated for this frame.")
        }
        val handOrientationConfidence = handOrientationConfidence(thumbEstimate, dorsalClassification)
        val detectedHandSide = if (
            hasHandCandidate &&
            handOrientationConfidence >= FrameAnalysis.MIN_HAND_ORIENTATION_CONFIDENCE
        ) {
            estimateHandSideFromThumb(thumbEstimate.position, dorsalClassification.surfaceSide)
        } else {
            null
        }
        val handDetectionReason = handDetectionReason(thumbEstimate, dorsalClassification.surfaceSide)
        logDetection(
            dorsalClassification = dorsalClassification,
            thumbEstimate = thumbEstimate,
            detectedHandSide = detectedHandSide,
            handOrientationConfidence = handOrientationConfidence
        )

        val expectedFinger = expectedFingerProvider()
        val detectedFinger = if (stage == CaptureStage.FINGER && hasHandCandidate) {
            estimateFingerType(expectedFinger, leftAverage, rightAverage, topAverage, bottomAverage)
        } else {
            null
        }
        val fingerCount = when {
            !hasHandCandidate -> 0
            stage == CaptureStage.PALM -> estimateFingerCount(topAverage, bottomAverage, textureScore)
            else -> 1
        }

        val normalizedHistogram = histogram.map { it / max(1, count) }
        val featureVector = normalizedHistogram + listOf(
            brightness / 255.0,
            blurScore / 64.0,
            textureScore / 64.0,
            leftAverage / 255.0,
            rightAverage / 255.0,
            topAverage / 255.0,
            bottomAverage / 255.0,
            centerAverage / 255.0,
            dorsalMetrics.palmCenterEdge / 64.0,
            dorsalMetrics.fingerPadEdge / 64.0,
            dorsalMetrics.knuckleVerticalEdge / 64.0,
            dorsalClassification.confidence,
            thumbEstimate.confidence
        )

        return FrameAnalysis(
            stage = stage,
            quality = CaptureQuality(
                brightnessScore = brightness,
                lightingType = lightingType,
                blurScore = blurScore,
                focusDistance = null
            ),
            hasHandCandidate = hasHandCandidate,
            detectedHandSide = detectedHandSide,
            detectedFingerType = detectedFinger,
            fingerCount = fingerCount,
            dorsalSideDetected = dorsalSideDetected,
            featureVector = featureVector,
            surfaceSide = dorsalClassification.surfaceSide,
            dorsalConfidence = dorsalClassification.confidence,
            dorsalReason = dorsalClassification.reason,
            thumbPosition = thumbEstimate.position,
            handDetectionReason = handDetectionReason,
            handOrientationConfidence = handOrientationConfidence
        )
    }

    private fun estimateThumbPosition(
        sampler: FrameSampler,
        width: Int,
        height: Int,
        sampleStep: Int
    ): ThumbEstimate {
        val palmReference = regionStats(sampler, width, height, 0.38f, 0.42f, 0.62f, 0.72f, sampleStep).mean
        val leftFeatures = thumbSideFeatures(
            sampler = sampler,
            width = width,
            height = height,
            sampleStep = sampleStep,
            palmReference = palmReference,
            isLeft = true
        )
        val rightFeatures = thumbSideFeatures(
            sampler = sampler,
            width = width,
            height = height,
            sampleStep = sampleStep,
            palmReference = palmReference,
            isLeft = false
        )
        val detection = thumbPositionDetector.detect(leftFeatures, rightFeatures)
        return ThumbEstimate(
            position = detection.position,
            confidence = detection.confidence,
            reason = detection.reason
        )
    }

    private fun thumbSideFeatures(
        sampler: FrameSampler,
        width: Int,
        height: Int,
        sampleStep: Int,
        palmReference: Double,
        isLeft: Boolean
    ): ThumbSideFeatures {
        val lower = if (isLeft) {
            shapeRegionStats(sampler, width, height, 0.02f, 0.38f, 0.38f, 0.74f, sampleStep, palmReference)
        } else {
            shapeRegionStats(sampler, width, height, 0.62f, 0.38f, 0.98f, 0.74f, sampleStep, palmReference)
        }
        val upper = if (isLeft) {
            shapeRegionStats(sampler, width, height, 0.02f, 0.10f, 0.38f, 0.34f, sampleStep, palmReference)
        } else {
            shapeRegionStats(sampler, width, height, 0.62f, 0.10f, 0.98f, 0.34f, sampleStep, palmReference)
        }
        val gap = if (isLeft) {
            shapeRegionStats(sampler, width, height, 0.32f, 0.36f, 0.46f, 0.66f, sampleStep, palmReference)
        } else {
            shapeRegionStats(sampler, width, height, 0.54f, 0.36f, 0.68f, 0.66f, sampleStep, palmReference)
        }

        return ThumbSideFeatures(
            lowerSideSkinRatio = lower.skinLikeRatio,
            upperSideSkinRatio = upper.skinLikeRatio,
            separationGapRatio = 1.0 - gap.skinLikeRatio,
            edgeScore = lower.edgeScore,
            textureScore = lower.textureScore
        )
    }

    private fun estimateHandSideFromThumb(
        thumbPosition: ThumbPosition,
        surfaceSide: SurfaceSide
    ): HandSide? {
        return when (surfaceSide) {
            SurfaceSide.PALM_SIDE -> when (thumbPosition) {
                ThumbPosition.LEFT_SIDE -> HandSide.RIGHT
                ThumbPosition.RIGHT_SIDE -> HandSide.LEFT
                ThumbPosition.UNKNOWN -> null
            }

            SurfaceSide.DORSAL_SIDE -> when (thumbPosition) {
                ThumbPosition.LEFT_SIDE -> HandSide.LEFT
                ThumbPosition.RIGHT_SIDE -> HandSide.RIGHT
                ThumbPosition.UNKNOWN -> null
            }

            SurfaceSide.UNKNOWN -> null
        }
    }

    private fun handDetectionReason(
        thumbEstimate: ThumbEstimate,
        surfaceSide: SurfaceSide
    ): String {
        val mapping = when (surfaceSide) {
            SurfaceSide.PALM_SIDE -> "Palm side mapping: thumb left means right hand, thumb right means left hand."
            SurfaceSide.DORSAL_SIDE -> "Dorsal side mapping: thumb left means left hand, thumb right means right hand."
            SurfaceSide.UNKNOWN -> "Surface side is unknown, so hand side is not confirmed."
        }
        return "${thumbEstimate.reason} $mapping"
    }

    private fun handOrientationConfidence(
        thumbEstimate: ThumbEstimate,
        dorsalClassification: DorsalClassification
    ): Double {
        if (thumbEstimate.position == ThumbPosition.UNKNOWN ||
            dorsalClassification.surfaceSide == SurfaceSide.UNKNOWN
        ) {
            return 0.0
        }
        return minOf(thumbEstimate.confidence, dorsalClassification.confidence).coerceIn(0.0, 1.0)
    }

    private fun logDetection(
        dorsalClassification: DorsalClassification,
        thumbEstimate: ThumbEstimate,
        detectedHandSide: HandSide?,
        handOrientationConfidence: Double
    ) {
        Log.d(
            TAG,
            "surface=${dorsalClassification.surfaceSide} " +
                "surfaceConfidence=${"%.2f".format(dorsalClassification.confidence)} " +
                "dorsalDetected=${dorsalClassification.surfaceSide == SurfaceSide.DORSAL_SIDE} " +
                "thumb=${thumbEstimate.position} " +
                "thumbConfidence=${"%.2f".format(thumbEstimate.confidence)} " +
                "finalHand=${detectedHandSide ?: "UNCONFIRMED"} " +
                "handConfidence=${"%.2f".format(handOrientationConfidence)} " +
                "errorTrigger=${if (dorsalClassification.surfaceSide == SurfaceSide.DORSAL_SIDE) "DORSAL_BLOCK" else "NONE"} " +
                "surfaceReason=${dorsalClassification.reason} " +
                "thumbReason=${thumbEstimate.reason}"
        )
    }

    private fun buildDorsalMetrics(
        sampler: FrameSampler,
        width: Int,
        height: Int,
        sampleStep: Int,
        fullTexture: Double
    ): DorsalMetrics {
        val palmCenter = regionStats(sampler, width, height, 0.25f, 0.42f, 0.75f, 0.72f, sampleStep)
        val fingerPad = when (stage) {
            CaptureStage.PALM -> regionStats(sampler, width, height, 0.20f, 0.12f, 0.80f, 0.36f, sampleStep)
            CaptureStage.FINGER -> regionStats(sampler, width, height, 0.34f, 0.24f, 0.66f, 0.48f, sampleStep)
        }
        val knuckleBand = when (stage) {
            CaptureStage.PALM -> regionStats(sampler, width, height, 0.20f, 0.34f, 0.80f, 0.52f, sampleStep)
            CaptureStage.FINGER -> regionStats(sampler, width, height, 0.32f, 0.46f, 0.68f, 0.64f, sampleStep)
        }
        val shaft = regionStats(sampler, width, height, 0.34f, 0.62f, 0.66f, 0.82f, sampleStep)
        val nailRegion = when (stage) {
            CaptureStage.PALM -> colorRegionStats(
                sampler,
                width,
                height,
                0.14f,
                0.08f,
                0.86f,
                0.34f,
                sampleStep
            )

            CaptureStage.FINGER -> colorRegionStats(
                sampler,
                width,
                height,
                0.30f,
                0.18f,
                0.70f,
                0.46f,
                sampleStep
            )
        }

        return DorsalMetrics(
            palmCenterTexture = palmCenter.textureScore,
            palmCenterEdge = palmCenter.edgeScore,
            fingerPadTexture = fingerPad.textureScore,
            fingerPadEdge = fingerPad.edgeScore,
            knuckleEdge = knuckleBand.edgeScore,
            knuckleVerticalEdge = knuckleBand.verticalEdgeScore,
            shaftTexture = shaft.textureScore,
            fullTexture = fullTexture,
            nailScore = nailRegion.nailScore,
            lowSaturationFingerPadScore = nailRegion.lowSaturationRatio,
            palmLandmarkVisibilityScore = palmLandmarkVisibilityScore(palmCenter, fingerPad),
            fingerJointStructureScore = fingerJointStructureScore(knuckleBand, fingerPad),
            surfaceOrientationScore = surfaceOrientationScore(knuckleBand, palmCenter, nailRegion)
        )
    }

    private fun palmLandmarkVisibilityScore(
        palmCenter: RegionStats,
        fingerPad: RegionStats
    ): Double {
        val palmCrease = (palmCenter.edgeScore / 18.0 + palmCenter.textureScore / 18.0) / 2.0
        val fingerPadTexture = (fingerPad.edgeScore / 18.0 + fingerPad.textureScore / 18.0) / 2.0
        return ((palmCrease + fingerPadTexture) / 2.0).coerceIn(0.0, 1.0)
    }

    private fun fingerJointStructureScore(
        knuckleBand: RegionStats,
        fingerPad: RegionStats
    ): Double {
        val knuckleStrength = knuckleBand.edgeScore + knuckleBand.verticalEdgeScore * 0.85
        val padStrength = fingerPad.edgeScore + fingerPad.textureScore * 0.65
        return ((knuckleStrength / (padStrength + 0.1)) / 2.0).coerceIn(0.0, 1.0)
    }

    private fun surfaceOrientationScore(
        knuckleBand: RegionStats,
        palmCenter: RegionStats,
        nailRegion: ColorRegionStats
    ): Double {
        val knuckleDominance = (
            (knuckleBand.edgeScore + knuckleBand.verticalEdgeScore) /
                (palmCenter.edgeScore + palmCenter.textureScore + 0.1)
            ).coerceIn(0.0, 2.0) / 2.0
        return (knuckleDominance * 0.62 + nailRegion.nailScore * 0.38).coerceIn(0.0, 1.0)
    }

    private fun colorRegionStats(
        sampler: FrameSampler,
        width: Int,
        height: Int,
        startXFraction: Float,
        startYFraction: Float,
        endXFraction: Float,
        endYFraction: Float,
        sampleStep: Int
    ): ColorRegionStats {
        if (!sampler.hasChroma) {
            return ColorRegionStats(nailScore = 0.0, lowSaturationRatio = 0.0)
        }

        val startX = (width * startXFraction).toInt().coerceIn(0, width - 1)
        val endX = (width * endXFraction).toInt().coerceIn(startX + 1, width)
        val startY = (height * startYFraction).toInt().coerceIn(0, height - 1)
        val endY = (height * endYFraction).toInt().coerceIn(startY + 1, height)
        val step = max(2, sampleStep / 2)

        var count = 0
        var nailLikeCount = 0
        var lowSaturationCount = 0

        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                val lumaValue = sampler.luma(x, y)
                val uValue = sampler.u(x, y)
                val vValue = sampler.v(x, y)
                val saturation = sqrt(
                    ((uValue - 128) * (uValue - 128) + (vValue - 128) * (vValue - 128)).toDouble()
                )

                val lowSaturation = saturation < 19.0
                val brightLowSaturation = lumaValue > 112 && lowSaturation
                val veryBrightModerateSaturation = lumaValue > 142 && saturation < 28.0

                if (lowSaturation) lowSaturationCount++
                if (brightLowSaturation || veryBrightModerateSaturation) nailLikeCount++
                count++
                x += step
            }
            y += step
        }

        if (count == 0) return ColorRegionStats(nailScore = 0.0, lowSaturationRatio = 0.0)
        val nailRatio = nailLikeCount.toDouble() / count
        val lowSaturationRatio = lowSaturationCount.toDouble() / count
        return ColorRegionStats(
            nailScore = (nailRatio * 3.5).coerceIn(0.0, 1.0),
            lowSaturationRatio = lowSaturationRatio.coerceIn(0.0, 1.0)
        )
    }

    private fun regionStats(
        sampler: FrameSampler,
        width: Int,
        height: Int,
        startXFraction: Float,
        startYFraction: Float,
        endXFraction: Float,
        endYFraction: Float,
        sampleStep: Int
    ): RegionStats {
        val startX = (width * startXFraction).toInt().coerceIn(0, width - 1)
        val endX = (width * endXFraction).toInt().coerceIn(startX + 1, width)
        val startY = (height * startYFraction).toInt().coerceIn(0, height - 1)
        val endY = (height * endYFraction).toInt().coerceIn(startY + 1, height)
        val step = max(2, sampleStep / 2)

        var total = 0.0
        var totalSquared = 0.0
        var edgeTotal = 0.0
        var verticalEdgeTotal = 0.0
        var edgeCount = 0
        var count = 0

        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                val value = sampler.luma(x, y).toDouble()
                total += value
                totalSquared += value * value
                count++

                if (x + step < endX && y + step < endY) {
                    val right = sampler.luma(x + step, y)
                    val down = sampler.luma(x, y + step)
                    edgeTotal += abs(value - right) + abs(value - down)
                    verticalEdgeTotal += abs(value - down)
                    edgeCount += 2
                }
                x += step
            }
            y += step
        }

        val mean = if (count == 0) 0.0 else total / count
        val variance = if (count == 0) 0.0 else (totalSquared / count) - (mean * mean)
        return RegionStats(
            mean = mean,
            textureScore = sqrt(max(variance, 0.0)),
            edgeScore = if (edgeCount == 0) 0.0 else edgeTotal / edgeCount,
            verticalEdgeScore = if (edgeCount == 0) 0.0 else verticalEdgeTotal / (edgeCount / 2.0)
        )
    }

    private fun shapeRegionStats(
        sampler: FrameSampler,
        width: Int,
        height: Int,
        startXFraction: Float,
        startYFraction: Float,
        endXFraction: Float,
        endYFraction: Float,
        sampleStep: Int,
        palmReference: Double
    ): ShapeRegionStats {
        val startX = (width * startXFraction).toInt().coerceIn(0, width - 1)
        val endX = (width * endXFraction).toInt().coerceIn(startX + 1, width)
        val startY = (height * startYFraction).toInt().coerceIn(0, height - 1)
        val endY = (height * endYFraction).toInt().coerceIn(startY + 1, height)
        val step = max(2, sampleStep / 2)
        val low = (palmReference - 58.0).coerceAtLeast(18.0)
        val high = (palmReference + 58.0).coerceAtMost(242.0)

        var total = 0.0
        var totalSquared = 0.0
        var edgeTotal = 0.0
        var edgeCount = 0
        var skinLikeCount = 0
        var count = 0

        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                val value = sampler.luma(x, y).toDouble()
                total += value
                totalSquared += value * value
                if (value in low..high) {
                    skinLikeCount++
                }
                count++

                if (x + step < endX && y + step < endY) {
                    val right = sampler.luma(x + step, y)
                    val down = sampler.luma(x, y + step)
                    edgeTotal += abs(value - right) + abs(value - down)
                    edgeCount += 2
                }
                x += step
            }
            y += step
        }

        val mean = if (count == 0) 0.0 else total / count
        val variance = if (count == 0) 0.0 else (totalSquared / count) - (mean * mean)
        return ShapeRegionStats(
            skinLikeRatio = if (count == 0) 0.0 else skinLikeCount.toDouble() / count,
            edgeScore = if (edgeCount == 0) 0.0 else edgeTotal / edgeCount,
            textureScore = sqrt(max(variance, 0.0))
        )
    }

    private fun estimateFingerCount(topAverage: Double, bottomAverage: Double, textureScore: Double): Int {
        if (textureScore < 1.2) return 0
        val verticalDifference = abs(topAverage - bottomAverage)
        return when {
            verticalDifference > 18.0 -> 5
            verticalDifference > 12.0 -> 4
            verticalDifference > 6.0 -> 3
            else -> 5
        }
    }

    private fun estimateFingerType(
        expectedFinger: FingerType?,
        leftAverage: Double,
        rightAverage: Double,
        topAverage: Double,
        bottomAverage: Double
    ): FingerType {
        val horizontalDifference = rightAverage - leftAverage
        val verticalDifference = topAverage - bottomAverage
        return when {
            horizontalDifference > 28.0 -> FingerType.THUMB
            horizontalDifference < -28.0 -> FingerType.LITTLE
            verticalDifference > 30.0 -> FingerType.MIDDLE
            expectedFinger != null -> expectedFinger
            else -> FingerType.INDEX
        }
    }

    companion object {
        private const val TAG = "PalmDetection"
        private const val LOW_LIGHT_THRESHOLD = 45.0
        private const val BRIGHT_LIGHT_THRESHOLD = 215.0
    }
}

private class FrameSampler(
    private val yBytes: ByteArray,
    private val uBytes: ByteArray?,
    private val vBytes: ByteArray?,
    private val yRowStride: Int,
    private val yPixelStride: Int,
    private val uRowStride: Int,
    private val uPixelStride: Int,
    private val vRowStride: Int,
    private val vPixelStride: Int,
    private val rawWidth: Int,
    private val rawHeight: Int,
    rotationDegrees: Int
) {
    private val rotation = ((rotationDegrees % 360) + 360) % 360
    val width: Int = if (rotation == 90 || rotation == 270) rawHeight else rawWidth
    val height: Int = if (rotation == 90 || rotation == 270) rawWidth else rawHeight
    val hasChroma: Boolean = uBytes != null &&
        vBytes != null &&
        uRowStride > 0 &&
        vRowStride > 0 &&
        uPixelStride > 0 &&
        vPixelStride > 0

    fun luma(x: Int, y: Int): Int {
        val (rawX, rawY) = toRawCoordinates(x, y)
        val index = rawY * yRowStride + rawX * yPixelStride
        return yBytes.getOrNull(index)?.toInt()?.and(0xFF) ?: 0
    }

    fun u(x: Int, y: Int): Int {
        val bytes = uBytes ?: return 128
        val (rawX, rawY) = toRawCoordinates(x, y)
        val index = (rawY / 2) * uRowStride + (rawX / 2) * uPixelStride
        return bytes.getOrNull(index)?.toInt()?.and(0xFF) ?: 128
    }

    fun v(x: Int, y: Int): Int {
        val bytes = vBytes ?: return 128
        val (rawX, rawY) = toRawCoordinates(x, y)
        val index = (rawY / 2) * vRowStride + (rawX / 2) * vPixelStride
        return bytes.getOrNull(index)?.toInt()?.and(0xFF) ?: 128
    }

    private fun toRawCoordinates(x: Int, y: Int): Pair<Int, Int> {
        val safeX = x.coerceIn(0, width - 1)
        val safeY = y.coerceIn(0, height - 1)
        return when (rotation) {
            90 -> safeY.coerceIn(0, rawWidth - 1) to (rawHeight - 1 - safeX).coerceIn(0, rawHeight - 1)
            180 -> (rawWidth - 1 - safeX).coerceIn(0, rawWidth - 1) to
                (rawHeight - 1 - safeY).coerceIn(0, rawHeight - 1)
            270 -> (rawWidth - 1 - safeY).coerceIn(0, rawWidth - 1) to safeX.coerceIn(0, rawHeight - 1)
            else -> safeX.coerceIn(0, rawWidth - 1) to safeY.coerceIn(0, rawHeight - 1)
        }
    }
}

private data class RegionStats(
    val mean: Double,
    val textureScore: Double,
    val edgeScore: Double,
    val verticalEdgeScore: Double
)

private data class ShapeRegionStats(
    val skinLikeRatio: Double,
    val edgeScore: Double,
    val textureScore: Double
)

private data class ColorRegionStats(
    val nailScore: Double,
    val lowSaturationRatio: Double
)

private data class ThumbEstimate(
    val position: ThumbPosition,
    val confidence: Double,
    val reason: String
)
