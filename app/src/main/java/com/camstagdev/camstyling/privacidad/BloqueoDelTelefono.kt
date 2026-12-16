package com.camstagdev.camstyling.privacidad

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

/**
 * Pide el bloqueo del teléfono (PIN, patrón, contraseña o huella). Es lo que
 * deja restablecer la contraseña de las apps ocultas sin mostrarlas a
 * cualquiera que tenga el teléfono en la mano.
 */
object BloqueoDelTelefono {

    /** Si el teléfono tiene PIN, patrón o contraseña puestos. */
    fun hay(contexto: Context): Boolean =
        contexto.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun pedir(contexto: Context, motivo: String, alPasar: () -> Unit, alFallar: (String?) -> Unit) {
        val constructor = BiometricPrompt.Builder(contexto)
            .setTitle("Confirma que eres tú")
            .setDescription(motivo)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            constructor.setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION")
            constructor.setDeviceCredentialAllowed(true)
        }
        runCatching {
            constructor.build().authenticate(
                CancellationSignal(),
                contexto.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(resultado: BiometricPrompt.AuthenticationResult?) = alPasar()
                    override fun onAuthenticationError(codigo: Int, texto: CharSequence?) {
                        // Si la persona cerró el cuadro, no hay nada que avisar.
                        if (codigo != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED && codigo != BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                            alFallar(texto?.toString())
                        }
                    }
                },
            )
        }.onFailure { alFallar(it.message) }
    }
}
