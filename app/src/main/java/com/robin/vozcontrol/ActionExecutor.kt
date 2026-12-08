package com.robin.vozcontrol

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.AlarmClock
import kotlin.math.abs

/** Ejecuta acciones permitidas. Solo usa intents y APIs oficiales. */
class ActionExecutor(private val context: Context) {

    fun ejecutar(c: Command): String = when (c) {
        is Command.AbrirApp -> abrirApp(c.nombre)
        is Command.Linterna -> linterna(c.encender)
        Command.VolumenSubir -> volumen(AudioManager.ADJUST_RAISE, "🔊 Volumen subido")
        Command.VolumenBajar -> volumen(AudioManager.ADJUST_LOWER, "🔉 Volumen bajado")
        Command.Silenciar -> volumen(AudioManager.ADJUST_MUTE, "🔇 Multimedia en silencio")
        Command.QuitarSilencio -> volumen(AudioManager.ADJUST_UNMUTE, "🔊 Silencio quitado")
        is Command.Alarma -> alarma(c.hora, c.minutos)
        Command.Desconocido -> "No entendí ese comando"
    }

    // ---------- Abrir apps ----------
    private fun abrirApp(nombre: String): String {
        val consulta = Texto.normalizar(nombre)
        if (consulta.isEmpty()) return "¿Qué app quieres abrir?"

        val pm = context.packageManager
        val lanzador = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        // (paquete, etiqueta visible, etiqueta normalizada)
        val apps = pm.queryIntentActivities(lanzador, 0).map {
            val etiqueta = it.loadLabel(pm).toString()
            Triple(it.activityInfo.packageName, etiqueta, Texto.normalizar(etiqueta))
        }.filter { it.third.isNotEmpty() }

        val elegida = apps.firstOrNull { it.third == consulta }
            ?: apps.filter { it.third.contains(consulta) || consulta.contains(it.third) }
                .minByOrNull { abs(it.third.length - consulta.length) }
            ?: return "No encontré la app \"$nombre\""

        // CAPA 2 DE SEGURIDAD: nunca abrir apps financieras.
        if (!SafetyGuard.appPermitida(elegida.first, elegida.second)) {
            return "⛔ Bloqueado: \"${elegida.second}\" es una app bancaria o financiera"
        }

        val intent = pm.getLaunchIntentForPackage(elegida.first)
            ?: return "No pude abrir ${elegida.second}"
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "📱 Abriendo ${elegida.second}"
        } catch (e: Exception) {
            "No pude abrir ${elegida.second}: ${e.message}"
        }
    }

    // ---------- Linterna ----------
    private fun linterna(encender: Boolean): String {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "Este teléfono no tiene flash"
        return try {
            cm.setTorchMode(id, encender)
            if (encender) "🔦 Linterna encendida" else "🔦 Linterna apagada"
        } catch (e: Exception) {
            "No pude cambiar la linterna: ${e.message}"
        }
    }

    // ---------- Volumen (flujo multimedia, no requiere permisos especiales) ----------
    private fun volumen(accion: Int, mensaje: String): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, accion, AudioManager.FLAG_SHOW_UI)
        return mensaje
    }

    // ---------- Alarma (app Reloj del sistema) ----------
    private fun alarma(hora: Int, minutos: Int): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hora)
            putExtra(AlarmClock.EXTRA_MINUTES, minutos)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Voz Control")
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            "⏰ Alarma a las %02d:%02d".format(hora, minutos)
        } catch (e: ActivityNotFoundException) {
            "No encontré una app de reloj para crear la alarma"
        }
    }
}
