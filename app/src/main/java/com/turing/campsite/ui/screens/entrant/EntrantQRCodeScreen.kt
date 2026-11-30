/*
* AI Assistance Disclosure
*
* Company: DeepSeek
* Tool: Deepseek
* Date: 2026-11-28
* Subject: functionality qr code scanner.
*
* Scope: AI assist in developing qr code scanner,
*        function handleScannedResult: how to use qr code to navigate in the app in andriod studio
*        implement scanner: what dependency/library do I use to develop a qr code scanner
*
*/
package com.turing.campsite.ui.screens.entrant

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.turing.campsite.PrimaryColor
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val SecondaryText = Color(0xFF7A8079)

/**
 * Entrant QR code scanner screen.
 *
 * Allows the user to scan a campsite's QR code to navigate directly to its details page.
 */
@Composable
fun EntrantQRCodeScreen(
    // 1. Added callback parameter to communicate the scan result back to the NavGraph
    onCampsiteScanned: (String) -> Unit
) {
    val context = LocalContext.current

    // 2. Setup the Google ML Kit Code Scanner client
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .enableAutoZoom()
        .build()
    val scanner = GmsBarcodeScanning.getClient(context, options)

    // 3. Define the action to trigger the scanner
    val startScan = {
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val scannedText = barcode.rawValue
                if (scannedText != null) {
                    handleScannedResult(scannedText, context, onCampsiteScanned)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Scan failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // Header
        Text(
            text = "Scan QR code",
            fontSize = 24.sp,
            fontFamily = Fraunces,
            fontWeight = FontWeight.Bold,
            color = PrimaryColor
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "A little closer to your next stay.",
            fontSize = 12.sp,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Scanner preview placeholder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.7f)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF394F40),
                            Color(0xFF22392F),
                            Color(0xFF182A23)
                        )
                    )
                )
                // 4. Make the box clickable to launch the scanner
                .clickable { startScan() }
        ) {
            // Scanner label
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = Color.White
                )

                Text(
                    text = "QR scanner",
                    fontSize = 12.sp,
                    color = Color.White
                )
            }

            // Scanner frame markers
            ScannerFrame(
                modifier = Modifier.fillMaxSize()
            )

            // Scanner status
            Text(
                text = "•  Tap here to scan",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                fontSize = 12.sp,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Scanning instructions
        Text(
            text = "Align a QR code within the frame.",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            color = PrimaryColor
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Hold steady. It will scan automatically.",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            color = SecondaryText
        )
    }
}

/**
 * Handles the scanned text. Checks if it's one of our campsite links,
 * a regular web link, or just random text.
 */
private fun handleScannedResult(
    text: String,
    context: Context,
    onCampsiteScanned: (String) -> Unit
) {
    if (text.startsWith("campsite://details/")) {
        // Extract the campsite ID and navigate
        val campsiteId = text.removePrefix("campsite://details/")
        onCampsiteScanned(campsiteId)

    } else if (text.startsWith("http://") || text.startsWith("https://")) {
        // Fallback: If it's a normal web link, open in browser
        openUrlInBrowser(context, text)

    } else {
        // Fallback: Random text
        Toast.makeText(context, "Unknown QR format: $text", Toast.LENGTH_LONG).show()
    }
}

/**
 * Draws the four corner markers and centre guide line
 * of the QR scanner frame.
 */
@Composable
private fun ScannerFrame(modifier: Modifier = Modifier) {
    // Note: Scanner logic has been removed from here to prevent recomposition bugs.
    // This Composable now purely handles drawing the UI frame.
    Canvas(modifier = modifier) {
        val left = size.width * 0.14f
        val right = size.width * 0.86f
        val top = size.height * 0.23f
        val bottom = size.height * 0.72f
        val cornerLength = 20.dp.toPx()

        val framePath = Path().apply {
            // Top-left
            moveTo(left, top + cornerLength)
            lineTo(left, top)
            lineTo(left + cornerLength, top)

            // Top-right
            moveTo(right - cornerLength, top)
            lineTo(right, top)
            lineTo(right, top + cornerLength)

            // Bottom-left
            moveTo(left, bottom - cornerLength)
            lineTo(left, bottom)
            lineTo(left + cornerLength, bottom)

            // Bottom-right
            moveTo(right - cornerLength, bottom)
            lineTo(right, bottom)
            lineTo(right, bottom - cornerLength)
        }

        drawPath(
            path = framePath,
            color = Color.White,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Static horizontal scan guide
        val centreY = (top + bottom) / 2f

        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(left, centreY),
            end = Offset(right, centreY),
            strokeWidth = 1.dp.toPx()
        )
    }
}

/**
 * Helper function to open a standard web URL in the device's browser.
 */
private fun openUrlInBrowser(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Can't find browser", Toast.LENGTH_SHORT).show()
    }
}