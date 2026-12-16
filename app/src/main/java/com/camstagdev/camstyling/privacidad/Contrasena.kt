package com.camstagdev.camstyling.privacidad

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * La contraseña de las apps ocultas. Nunca se guarda tal cual: solo una
 * huella (PBKDF2 con sal al azar) en SharedPreferences "privacidad", que no
 * va al respaldo.
 */
object Contrasena {

    const val MINIMO = 4
    private const val VUELTAS = 120_000

    private fun prefs(contexto: Context) = contexto.applicationContext.getSharedPreferences("privacidad", Context.MODE_PRIVATE)

    fun existe(contexto: Context): Boolean = prefs(contexto).contains("huella")

    fun crear(contexto: Context, texto: String) {
        require(texto.length >= MINIMO) { "Usa al menos $MINIMO caracteres" }
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(contexto).edit {
            putString("sal", Base64.encodeToString(sal, Base64.NO_WRAP))
            putString("huella", Base64.encodeToString(huella(texto, sal, VUELTAS), Base64.NO_WRAP))
            putInt("vueltas", VUELTAS)
        }
    }

    fun comprobar(contexto: Context, texto: String): Boolean {
        val p = prefs(contexto)
        val sal = p.getString("sal", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val guardada = p.getString("huella", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        return MessageDigest.isEqual(guardada, huella(texto, sal, p.getInt("vueltas", VUELTAS)))
    }

    fun borrar(contexto: Context) = prefs(contexto).edit { clear() }

    private fun huella(texto: String, sal: ByteArray, vueltas: Int): ByteArray {
        val spec = PBEKeySpec(texto.toCharArray(), sal, vueltas, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
