package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun QrScannerView(
  modifier: Modifier = Modifier,
  torchEnabled: Boolean = false,
  isScanningActive: Boolean = true,
  frameTintColor: Color = Color(0xFF4ADE80),
  onQrDetected: (String) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  if (!hasPermission) {
    Box(
      modifier = modifier.background(Color(0xFF101815)).padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.CameraAlt,
          contentDescription = null,
          tint = Color(0xFF4ADE80),
          modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = stringResource(R.string.camera_permission_title),
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.camera_permission_rationale),
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFD1D5DB),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          modifier = Modifier.testTag("grant_camera_permission_button"),
        ) {
          Text(
            text = stringResource(R.string.grant_permission),
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
    return
  }

  val currentOnQrDetected by rememberUpdatedState(onQrDetected)
  val currentIsActive by rememberUpdatedState(isScanningActive)

  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  LaunchedEffect(torchEnabled, boundCamera) {
    boundCamera?.cameraControl?.enableTorch(torchEnabled)
  }

  val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember {
    val options =
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    BarcodeScanning.getClient(options)
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { scanner.close() }
      runCatching { cameraExecutor.shutdown() }
    }
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { ctx ->
        val previewView =
          PreviewView(ctx).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
          }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
        cameraProviderFuture.addListener(
          {
            val cameraProvider = cameraProviderFuture.get()
            val preview =
              Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }

            val imageAnalysis =
              ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
              val mediaImage = imageProxy.image
              if (mediaImage != null && currentIsActive) {
                val inputImage =
                  InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                scanner
                  .process(inputImage)
                  .addOnSuccessListener { barcodes ->
                    val firstRaw =
                      barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                    if (firstRaw != null) {
                      currentOnQrDetected(firstRaw)
                    }
                  }
                  .addOnCompleteListener {
                    imageProxy.close()
                  }
              } else {
                imageProxy.close()
              }
            }

            try {
              cameraProvider.unbindAll()
              val cam =
                cameraProvider.bindToLifecycle(
                  lifecycleOwner,
                  CameraSelector.DEFAULT_BACK_CAMERA,
                  preview,
                  imageAnalysis,
                )
              boundCamera = cam
              cam.cameraControl.enableTorch(torchEnabled)
            } catch (_: Exception) {
            }
          },
          ContextCompat.getMainExecutor(ctx),
        )
        previewView
      },
      modifier = Modifier.fillMaxSize(),
    )

    ScannerOverlayReticle(
      frameTintColor = frameTintColor,
      isScanningActive = isScanningActive,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun ScannerOverlayReticle(
  frameTintColor: Color,
  isScanningActive: Boolean,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
  val lineProgress by
    infiniteTransition.animateFloat(
      initialValue = 0.08f,
      targetValue = 0.92f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1600, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "scan_line_y",
    )

  Canvas(
    modifier =
      modifier.graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
      }
  ) {
    val boxSize = (minOf(size.width, size.height) * 0.66f).coerceIn(180f, 760f)
    val left = (size.width - boxSize) / 2f
    val top = (size.height - boxSize) / 2f
    val cornerRadius = 36f

    // Scrim outside viewfinder
    drawRect(color = Color.Black.copy(alpha = 0.48f))

    // Transparent cutout
    drawRoundRect(
      color = Color.Transparent,
      topLeft = Offset(left, top),
      size = Size(boxSize, boxSize),
      cornerRadius = CornerRadius(cornerRadius, cornerRadius),
      blendMode = BlendMode.Clear,
    )

    // Corner brackets
    val stroke = 10f
    val arm = boxSize * 0.17f
    val right = left + boxSize
    val bottom = top + boxSize

    // Top-left
    drawLine(frameTintColor, Offset(left, top + arm), Offset(left, top), stroke, StrokeCap.Round)
    drawLine(frameTintColor, Offset(left, top), Offset(left + arm, top), stroke, StrokeCap.Round)

    // Top-right
    drawLine(frameTintColor, Offset(right - arm, top), Offset(right, top), stroke, StrokeCap.Round)
    drawLine(frameTintColor, Offset(right, top), Offset(right, top + arm), stroke, StrokeCap.Round)

    // Bottom-left
    drawLine(frameTintColor, Offset(left, bottom - arm), Offset(left, bottom), stroke, StrokeCap.Round)
    drawLine(frameTintColor, Offset(left, bottom), Offset(left + arm, bottom), stroke, StrokeCap.Round)

    // Bottom-right
    drawLine(frameTintColor, Offset(right - arm, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
    drawLine(frameTintColor, Offset(right, bottom - arm), Offset(right, bottom), stroke, StrokeCap.Round)

    if (isScanningActive) {
      val lineY = top + (boxSize * lineProgress)
      drawLine(
        color = frameTintColor.copy(alpha = 0.85f),
        start = Offset(left + 20f, lineY),
        end = Offset(right - 20f, lineY),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
      )
    }
  }
}
