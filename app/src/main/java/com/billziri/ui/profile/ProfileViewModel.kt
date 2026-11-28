package com.billziri.ui.profile

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.data.AppDatabase
import com.billziri.data.BusinessProfileEntity
import com.billziri.data.InvoiceRepository
import com.billziri.util.Gstin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ImageKind(val fileName: String) { Logo("logo.png"), Signature("signature.png") }

class ProfileViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = InvoiceRepository(AppDatabase.get(app))

    var loaded by mutableStateOf(false)
        private set
    var name by mutableStateOf("")
    var gstin by mutableStateOf("")
    var address by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var stateCode by mutableStateOf("27")
    var bankDetails by mutableStateOf("")
    var upiId by mutableStateOf("")
    var defaultNotes by mutableStateOf("")
    var defaultTerms by mutableStateOf("")
    var logoPath by mutableStateOf<String?>(null)
        private set
    var signaturePath by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val p = repo.ensureProfile()
            name = p.name; gstin = p.gstin; address = p.address; email = p.email; phone = p.phone
            stateCode = p.stateCode; bankDetails = p.bankDetails; upiId = p.upiId
            defaultNotes = p.defaultNotes; defaultTerms = p.defaultTerms
            logoPath = p.logoPath; signaturePath = p.signaturePath
            loaded = true
        }
    }

    /** GSTIN is optional (unregistered sellers), but if present it must be fully valid. */
    val gstinError: String?
        get() = when {
            gstin.isEmpty() -> null
            gstin.length < 15 -> "GSTIN is 15 characters"
            !Gstin.isValid(gstin) -> "Not a valid GSTIN"
            else -> null
        }

    val upiError: String?
        get() = if (upiId.isEmpty() || Regex("^[\\w.\\-]{2,}@[A-Za-z]{2,}$").matches(upiId)) null else "Looks like name@bank"

    val emailError: String?
        get() = if (email.isEmpty() || android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) null else "Invalid email"

    val canSave: Boolean
        get() = loaded && !saving && name.isNotBlank() && gstinError == null && upiError == null && emailError == null

    fun onGstinChange(raw: String) {
        gstin = raw.uppercase().filter { it.isLetterOrDigit() }.take(15)
        // The first two digits of a valid GSTIN are the state; keep the two in sync.
        if (Gstin.isValid(gstin)) stateCode = gstin.take(2)
    }

    /** Only keeps the state code in step with a GSTIN that names a different state. */
    val stateMismatch: Boolean get() = Gstin.isValid(gstin) && gstin.take(2) != stateCode

    fun save(onSaved: () -> Unit) {
        if (!canSave) return
        saving = true
        viewModelScope.launch {
            try {
                repo.profile.save(
                    BusinessProfileEntity(
                        name = name.trim(), gstin = gstin, address = address.trim(), email = email.trim(),
                        phone = phone.trim(), stateCode = stateCode, bankDetails = bankDetails.trim(),
                        upiId = upiId.trim(), logoPath = logoPath, signaturePath = signaturePath,
                        defaultNotes = defaultNotes.trim(), defaultTerms = defaultTerms.trim(),
                    ),
                )
                onSaved()
            } finally {
                saving = false
            }
        }
    }

    /** Copies the picked image into app storage, downscaled so PDFs stay small. */
    fun setImage(kind: ImageKind, uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = decodeScaled(uri, 600) ?: return@runCatching null
                    val file = File(app.filesDir, kind.fileName)
                    file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    file.absolutePath
                }.getOrNull()
            }
            if (path != null) when (kind) {
                ImageKind.Logo -> logoPath = path
                ImageKind.Signature -> signaturePath = path
            }
        }
    }

    fun clearImage(kind: ImageKind) {
        File(app.filesDir, kind.fileName).delete()
        when (kind) {
            ImageKind.Logo -> logoPath = null
            ImageKind.Signature -> signaturePath = null
        }
    }

    private fun decodeScaled(uri: Uri, maxSide: Int): Bitmap? {
        val resolver = app.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        return resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
}
