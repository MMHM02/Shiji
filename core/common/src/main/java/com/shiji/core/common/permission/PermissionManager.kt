package com.shiji.core.common.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.shiji.core.common.i18n.tr

class PermissionManager(private val context: Context) {

    enum class AppPermission(val manifestPermission: String) {
        CAMERA(Manifest.permission.CAMERA),
        RECORD_AUDIO(Manifest.permission.RECORD_AUDIO);

        val rationale: String
            get() = when (this) {
                CAMERA -> tr(
                    "需要相机权限来拍摄食物照片",
                    "需要相機權限來拍攝食物照片",
                    "Camera permission is required to capture meal photos",
                    "食事を撮影するにはカメラ権限が必要です",
                    "Se requiere permiso de cámara para fotografiar tus comidas",
                    "L'accès à la caméra est requis pour photographier vos repas"
                )
                RECORD_AUDIO -> tr(
                    "需要录音权限来进行语音记录",
                    "需要錄音權限來進行語音紀錄",
                    "Microphone permission is required for voice logging",
                    "音声入力にはマイク権限が必要です",
                    "Se requiere permiso de micrófono para el registro por voz",
                    "L'accès au micro est requis pour la dictée vocale"
                )
            }
    }

    fun isGranted(permission: AppPermission): Boolean {
        return ContextCompat.checkSelfPermission(context, permission.manifestPermission) ==
                PackageManager.PERMISSION_GRANTED
    }

    fun isAnyGranted(permissions: List<AppPermission>): Boolean = permissions.any { isGranted(it) }

    fun areAllGranted(permissions: List<AppPermission>): Boolean = permissions.all { isGranted(it) }

    fun getNotGranted(permissions: List<AppPermission>): List<AppPermission> = permissions.filter { !isGranted(it) }

    fun getCorePermissions(): List<AppPermission> = listOf(AppPermission.CAMERA, AppPermission.RECORD_AUDIO)
}
