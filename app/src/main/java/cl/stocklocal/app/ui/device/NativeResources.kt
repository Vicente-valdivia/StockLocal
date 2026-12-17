package cl.stocklocal.app.ui.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.io.File

/**
 * RECURSO NATIVO 1: CÁMARA.
 * Devuelve una función `capturar()`. Al llamarla: pide el permiso de cámara si falta, abre la cámara
 * del dispositivo y entrega la foto ya reducida en Base64 (o `null` si el usuario cancela / niega el permiso).
 */
@Composable
fun rememberCameraCapture(onResult: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = pendingPath
        pendingPath = null
        if (success && path != null) onResult(ImageUtils.fileToBase64(File(path))) else onResult(null)
    }

    fun launchCamera() {
        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
        val file = File.createTempFile("photo_", ".jpg", dir)
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingPath = file.absolutePath
        takePicture.launch(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else onResult(null)
    }

    return {
        if (hasPermission(context, Manifest.permission.CAMERA)) launchCamera()
        else permissionLauncher.launch(Manifest.permission.CAMERA)
    }
}

/** Coordenadas obtenidas del GPS. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * RECURSO NATIVO 2: UBICACIÓN (GPS).
 * Devuelve una función `capturar()`. Pide el permiso de ubicación si falta y entrega la posición actual
 * (o `null` si se niega el permiso, el GPS está apagado o no hay Google Play Services).
 */
@SuppressLint("MissingPermission")
@Composable
fun rememberLocationCapture(onResult: (GeoPoint?) -> Unit): () -> Unit {
    val context = LocalContext.current

    fun fetch() {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { location ->
                    onResult(location?.let { GeoPoint(it.latitude, it.longitude) })
                }
                .addOnFailureListener { onResult(null) }
        } catch (e: SecurityException) {
            onResult(null)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) fetch() else onResult(null)
    }

    return {
        val hasLocation = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (hasLocation) fetch()
        else permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** Decodifica una imagen Base64 una sola vez por valor. */
@Composable
fun rememberBase64Image(base64: String?): ImageBitmap? =
    remember(base64) { ImageUtils.base64ToBitmap(base64)?.asImageBitmap() }
