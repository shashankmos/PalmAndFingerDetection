package com.assignment.palmandfingerdetection.presentation.finger

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.assignment.palmandfingerdetection.MainActivity
import com.assignment.palmandfingerdetection.R
import com.assignment.palmandfingerdetection.ScanNavigator
import com.assignment.palmandfingerdetection.data.camera.CameraFrameAnalyzer
import com.assignment.palmandfingerdetection.domain.model.CaptureStage
import com.assignment.palmandfingerdetection.domain.model.FingerValidationResult
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class FingerScanFragment : Fragment() {

    private val viewModel: FingerScanViewModel by viewModels {
        val container = (requireActivity() as MainActivity).appContainer
        FingerScanViewModelFactory(
            container.imageStorageRepository,
            container.sessionRepository,
            container.validateFingerUseCase,
            container.addCapturedFingerUseCase
        )
    }

    private lateinit var previewView: PreviewView
    private lateinit var countText: TextView
    private lateinit var expectedFingerText: TextView
    private lateinit var qualityText: TextView
    private lateinit var errorText: TextView
    private lateinit var captureButton: Button

    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var cameraExecutor: ExecutorService? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_finger_scan, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        previewView = view.findViewById(R.id.previewView)
        countText = view.findViewById(R.id.countText)
        expectedFingerText = view.findViewById(R.id.expectedFingerText)
        qualityText = view.findViewById(R.id.qualityText)
        errorText = view.findViewById(R.id.errorText)
        captureButton = view.findViewById(R.id.captureFingerButton)
        cameraExecutor = Executors.newSingleThreadExecutor()

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            countText.text = state.countText
            expectedFingerText.text = state.expectedFingerText
            qualityText.text = state.qualityText
            errorText.text = state.errorText
        }

        captureButton.setOnClickListener { captureFinger() }
        startCamera()
    }

    override fun onDestroyView() {
        cameraExecutor?.shutdown()
        cameraExecutor = null
        super.onDestroyView()
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(requireContext())
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analyzer ->
                    analyzer.setAnalyzer(
                        cameraExecutor ?: Executors.newSingleThreadExecutor(),
                        CameraFrameAnalyzer(
                            CaptureStage.FINGER,
                            { viewModel.currentExpectedFinger }
                        ) { frame ->
                            viewModel.onFrameAnalysis(frame)
                        }
                    )
                }

            runCatching {
                provider.unbindAll()
                camera = provider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                    analysis
                )
            }.onFailure {
                errorText.text = "Camera is unavailable. Please check camera access."
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun captureFinger() {
        val validation = viewModel.validateBeforeCapture()
        if (validation !is FingerValidationResult.Accepted) {
            errorText.text = viewModel.messageFor(validation)
            Toast.makeText(requireContext(), errorText.text, Toast.LENGTH_SHORT).show()
            return
        }

        val file = viewModel.prepareFingerFile() ?: run {
            errorText.text = "Palm session missing. Scan palm again."
            return
        }
        focusAndCapture(file)
    }

    private fun focusAndCapture(file: File) {
        val point = previewView.meteringPointFactory.createPoint(
            previewView.width / 2f,
            previewView.height / 2f
        )
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
            .setAutoCancelDuration(2, TimeUnit.SECONDS)
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)

        val output = ImageCapture.OutputFileOptions.Builder(file).build()
        imageCapture?.takePicture(
            output,
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val finished = viewModel.onFingerImageSaved(file.absolutePath)
                    Toast.makeText(requireContext(), "Finger captured", Toast.LENGTH_SHORT).show()
                    if (finished) {
                        (requireActivity() as ScanNavigator).openResult()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    errorText.text = "Finger capture failed. Please try again."
                }
            }
        )
    }
}
