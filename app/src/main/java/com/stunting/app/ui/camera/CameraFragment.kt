package com.stunting.app.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.stunting.app.R
import com.stunting.app.databinding.FragmentCameraBinding
import com.stunting.app.domain.model.Gender
import com.stunting.app.ui.input.InputChildViewModel
import com.stunting.app.util.PoseDetectorHelper
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.stunting.app.ui.result.MeasurementStore

@AndroidEntryPoint
class CameraFragment : Fragment(), PoseDetectorHelper.PoseDetectorListener {

    private var _binding: FragmentCameraBinding? = null
    private val binding get() = _binding!!

    private val inputViewModel: InputChildViewModel by activityViewModels()
    private val cameraViewModel: CameraViewModel by viewModels()

    private lateinit var cameraExecutor: ExecutorService
    private var poseDetectorHelper: PoseDetectorHelper? = null
    private var cameraProvider: ProcessCameraProvider? = null

    private var selectedGender: Gender = Gender.MALE
    private var selectedAgeMonths: Int = 36

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(requireContext(), "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
            findNavController().navigateUp()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCameraBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        cameraExecutor = Executors.newSingleThreadExecutor()

        setupGenderDropdown()
        setupAgeDropdown()
        setupObservers()
        setupButtons()
        checkPermission()
    }

    private fun setupGenderDropdown() {
        val options = listOf("Laki-laki", "Perempuan")

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            options
        )

        binding.autoCompleteGenderCamera.setAdapter(adapter)
        binding.autoCompleteGenderCamera.setText(options[0], false)

        binding.autoCompleteGenderCamera.setOnItemClickListener { _, _, position, _ ->
            selectedGender = if (position == 0) {
                Gender.MALE
            } else {
                Gender.FEMALE
            }
        }
    }

    private fun setupAgeDropdown() {
        val ages = (24..59).map { "$it bln" }

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            ages
        )

        binding.autoCompleteAgeCamera.setAdapter(adapter)
        binding.autoCompleteAgeCamera.setText("36 bln", false)

        binding.autoCompleteAgeCamera.setOnItemClickListener { _, _, position, _ ->
            selectedAgeMonths = 24 + position
        }
    }

    private fun setupObservers() {
        cameraViewModel.estimatedHeight.observe(viewLifecycleOwner) { heightCm ->
            binding.poseOverlayView.estimatedHeightCm = heightCm

            if (heightCm != null) {
                binding.tvHeightLive.text = "Estimasi: %.1f cm".format(heightCm)
                binding.tvHeightLive.visibility = View.VISIBLE
                binding.btnCapture.isEnabled = true
            } else {
                binding.tvHeightLive.visibility = View.INVISIBLE
                binding.btnCapture.isEnabled = false
            }
        }

        cameraViewModel.isPoseDetected.observe(viewLifecycleOwner) { detected ->
            if (detected) {
                binding.tvPoseStatus.text = "Pose terdeteksi"
                binding.tvPoseStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.success
                    )
                )
            } else {
                binding.tvPoseStatus.text = "Arahkan kamera ke seluruh tubuh anak"
                binding.tvPoseStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.warning
                    )
                )
            }
        }

        cameraViewModel.navigationEvent.observe(viewLifecycleOwner) { result ->
            result ?: return@observe

            cameraViewModel.saveResult(result)

            val addResult = MeasurementStore.addTake(result)

            if (addResult.finalizedGroup != null) {
                val group = addResult.finalizedGroup

                Toast.makeText(
                    requireContext(),
                    "Data Anak ${group.childNo} tersimpan. Rata-rata: %.1f cm".format(group.averageHeightCm),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Take ${addResult.takeNumber}/4 berhasil disimpan",
                    Toast.LENGTH_SHORT
                ).show()
            }

            cameraViewModel.clearNavigationEvent()
        }
    }

    private fun setupButtons() {
        binding.btnCapture.isEnabled = false

        binding.btnCapture.setOnClickListener {
            val ageMonths = selectedAgeMonths

            val child = inputViewModel.buildChild(
                selectedGender,
                ageMonths
            )
            cameraViewModel.captureResult(child)
        }

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnViewResults.setOnClickListener {
            if (MeasurementStore.currentTakeCount() in 1..3) {
                Toast.makeText(
                    requireContext(),
                    "Selesaikan 4x take terlebih dahulu untuk anak saat ini",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                findNavController().navigate(
                    R.id.action_cameraFragment_to_resultFragment
                )
            }
        }
    }

    private fun checkPermission() {
        if (
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        if (_binding == null) return
        poseDetectorHelper = PoseDetectorHelper(requireContext(), this)

        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val currentBinding = _binding ?: return@addListener
            val provider = cameraProviderFuture.get()
            cameraProvider = provider

            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(currentBinding.viewFinder.surfaceProvider)
                }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setTargetRotation(currentBinding.viewFinder.display.rotation)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        if (_binding == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        val bitmapBuffer = Bitmap.createBitmap(
                            imageProxy.width,
                            imageProxy.height,
                            Bitmap.Config.ARGB_8888
                        )

                        imageProxy.use { proxy ->
                            bitmapBuffer.copyPixelsFromBuffer(proxy.planes[0].buffer)
                        }

                        val rotationDegrees = imageProxy.imageInfo.rotationDegrees

                        val finalBitmap = if (rotationDegrees != 0) {
                            val matrix = android.graphics.Matrix().apply {
                                postRotate(rotationDegrees.toFloat())
                            }

                            Bitmap.createBitmap(
                                bitmapBuffer,
                                0,
                                0,
                                bitmapBuffer.width,
                                bitmapBuffer.height,
                                matrix,
                                true
                            )
                        } else {
                            bitmapBuffer
                        }

                        poseDetectorHelper?.detectLiveStream(finalBitmap)
                    }
                }

            try {
                provider.unbindAll()

                provider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                Log.e(TAG, "Gagal membuka kamera: ${e.message}")
            }

        }, ContextCompat.getMainExecutor(requireContext()))
    }

    override fun onResults(resultBundle: PoseDetectorHelper.ResultBundle) {
        activity?.runOnUiThread {
            val currentBinding = _binding ?: return@runOnUiThread
            val result = resultBundle.results.firstOrNull() ?: return@runOnUiThread
            val landmarks = result.landmarks().firstOrNull()

            if (landmarks != null) {
                currentBinding.poseOverlayView.setResults(
                    result,
                    resultBundle.inputImageHeight,
                    resultBundle.inputImageWidth
                )

                cameraViewModel.onPoseDetected(
                    landmarks = landmarks,
                    imageWidth = resultBundle.inputImageWidth,
                    imageHeight = resultBundle.inputImageHeight,
                    cameraHeightCm = inputViewModel.getCameraHeightCm(),
                    distanceCm = inputViewModel.getDistanceCm()
                )
            } else {
                currentBinding.poseOverlayView.clearResults()
                cameraViewModel.onPoseLost()
            }
        }
    }

    override fun onError(error: String) {
        activity?.runOnUiThread {
            if (_binding == null) return@runOnUiThread
            Log.e(TAG, "PoseDetector error: $error")
            Toast.makeText(requireContext(), "Error: $error", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cameraProvider?.unbindAll()
        cameraProvider = null
        poseDetectorHelper?.clearPoseLandmarker()
        poseDetectorHelper = null
        cameraExecutor.shutdown()
        _binding = null
    }

    companion object {
        private const val TAG = "CameraFragment"
    }
}
