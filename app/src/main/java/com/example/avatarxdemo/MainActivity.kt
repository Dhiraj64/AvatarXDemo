package com.example.avatarxdemo

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.avatarxdemo.avatar.AvatarRepository
import com.example.avatarxdemo.camera.CameraManager
import com.example.avatarxdemo.databinding.ActivityMainBinding
import com.example.avatarxdemo.garment.GarmentRepository
import com.example.avatarxdemo.garment.GarmentSegmenter
import com.example.avatarxdemo.overlay.GarmentOverlay
import com.example.avatarxdemo.overlay.SkeletonOverlay
import com.example.avatarxdemo.pose.PoseAnalyzer
import com.example.avatarxdemo.pose.PoseResult
import com.example.avatarxdemo.ui.components.CameraPermissionGate
import com.example.avatarxdemo.ui.components.StatChip
import com.example.avatarxdemo.ui.theme.AccentSecondary
import com.example.avatarxdemo.ui.theme.AvatarXTheme

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var cameraManager: CameraManager? = null
    private var poseAnalyzer: PoseAnalyzer? = null
    private lateinit var garmentRepository: GarmentRepository
    private lateinit var avatarRepository: AvatarRepository
    
    private val currentPose = mutableStateOf<PoseResult?>(null)
    private val garmentBitmap = mutableStateOf<ImageBitmap?>(null)
    
    private var allGarments = listOf<com.example.avatarxdemo.garment.GarmentItem>()
    private var currentGarmentIndex = 0

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                setupCamera()
            } else {
                Toast.makeText(this, "Camera permission is required for pose detection", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        garmentRepository = GarmentRepository(this)
        avatarRepository = AvatarRepository(this)
        
        enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initializeGarment()
        updateAvatarThumbnail()
        setupComposeOverlay()

        if (allPermissionsGranted()) {
            setupCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        binding.btnSwitchCamera.setOnClickListener {
            poseAnalyzer?.let { analyzer ->
                cameraManager?.switchCamera(binding.viewFinder, analyzer)
            }
        }

        binding.btnShutter.setOnClickListener {
            // Visual feedback: simple flash effect
            binding.overlay.setBackgroundColor(ContextCompat.getColor(this, android.R.color.white))
            binding.overlay.animate().alpha(0f).setDuration(100).withEndAction {
                binding.overlay.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent))
                binding.overlay.alpha = 1f
            }

            cameraManager?.takePhoto(
                onPhotoCaptured = { bitmap ->
                    // 1. Save as Avatar (Full image)
                    avatarRepository.saveAvatar(bitmap)
                    
                    // 2. Process for Garment (Segmented & Cropped)
                    val segmented = GarmentSegmenter.removeBackground(bitmap)
                    val cropped = GarmentSegmenter.cropToContent(segmented)
                    
                    // Save to repository
                    garmentRepository.saveGarment(cropped)
                    
                    runOnUiThread {
                        Toast.makeText(this, "Avatar & Garment saved!", Toast.LENGTH_SHORT).show()
                        // Update UI
                        garmentBitmap.value = cropped.asImageBitmap()
                        updateAvatarThumbnail()
                    }
                },
                onError = { exc ->
                    Log.e("MainActivity", "Capture failed", exc)
                }
            )
        }

        binding.btnGallery.setOnClickListener {
            refreshGarments()
            if (allGarments.isNotEmpty()) {
                currentGarmentIndex = (currentGarmentIndex + 1) % allGarments.size
                loadCurrentGarment()
            } else {
                Toast.makeText(this, "No garments found!", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnGallery.setOnLongClickListener {
            if (allGarments.isNotEmpty()) {
                val item = allGarments[currentGarmentIndex]
                if (!item.isSample) {
                    garmentRepository.deleteGarment(item)
                    Toast.makeText(this, "Garment deleted", Toast.LENGTH_SHORT).show()
                    refreshGarments()
                    currentGarmentIndex = if (allGarments.isNotEmpty()) currentGarmentIndex % allGarments.size else 0
                    loadCurrentGarment()
                } else {
                    Toast.makeText(this, "Cannot delete sample garments", Toast.LENGTH_SHORT).show()
                }
            }
            true
        }

        binding.ivLatestAvatar.setOnLongClickListener {
            avatarRepository.latestAvatar()?.let { avatar ->
                avatarRepository.deleteAvatar(avatar)
                Toast.makeText(this, "Latest avatar deleted", Toast.LENGTH_SHORT).show()
                updateAvatarThumbnail()
            }
            true
        }
    }

    private fun updateAvatarThumbnail() {
        val latest = avatarRepository.latestAvatar()
        if (latest != null) {
            val bitmap = avatarRepository.loadBitmap(latest)
            binding.ivLatestAvatar.setImageBitmap(bitmap)
        } else {
            binding.ivLatestAvatar.setImageBitmap(null)
        }
    }

    private fun refreshGarments() {
        val samples = garmentRepository.listSampleGarments()
        val saved = garmentRepository.listSavedGarments()
        allGarments = samples + saved
    }

    private fun loadCurrentGarment() {
        if (allGarments.isEmpty()) {
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_foreground)
            garmentBitmap.value = bitmap.asImageBitmap()
            return
        }
        val item = allGarments[currentGarmentIndex]
        val bitmap = garmentRepository.loadBitmap(item)
        bitmap?.let {
            garmentBitmap.value = it.asImageBitmap()
        }
    }

    private fun initializeGarment() {
        refreshGarments()
        if (allGarments.isNotEmpty()) {
            loadCurrentGarment()
        } else {
            // Final fallback
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_foreground)
            garmentBitmap.value = bitmap.asImageBitmap()
        }
    }

    private fun setupComposeOverlay() {
        binding.composeOverlay.setContent {
            AvatarXTheme {
                CameraPermissionGate {
                    val pose = currentPose.value
                    val garment = garmentBitmap.value
                    
                    GarmentOverlay(pose = pose, garmentBitmap = garment)
                    SkeletonOverlay(pose = pose)

                    // Use StatChip to show landmark count in the corner
                    if (pose != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            StatChip(
                                label = "POINTS",
                                value = pose.landmarks.size.toString(),
                                accent = AccentSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    private fun setupCamera() {
        cameraManager = CameraManager(this, this)

        poseAnalyzer = PoseAnalyzer(
            context = this,
            isFrontCamera = { cameraManager?.lensFacing == androidx.camera.core.CameraSelector.LENS_FACING_FRONT },
            onResults = { result ->
                currentPose.value = result
                runOnUiThread {
                    binding.inferenceTime.text = "Inference: ${result.inferenceTimeMs}ms | Landmarks: ${result.landmarks.size}"
                }
            },
            onError = { error ->
                Log.e("MainActivity", "Pose Analysis Error: $error")
            }
        )

        cameraManager?.startCamera(binding.viewFinder, poseAnalyzer!!)
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        baseContext, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    override fun onDestroy() {
        super.onDestroy()
        cameraManager?.shutdown()
        poseAnalyzer?.close()
    }
}
