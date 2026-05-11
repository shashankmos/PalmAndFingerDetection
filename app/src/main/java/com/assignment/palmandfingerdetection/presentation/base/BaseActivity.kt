package com.assignment.palmandfingerdetection.presentation.base

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.assignment.palmandfingerdetection.R

abstract class BaseActivity : AppCompatActivity() {

    private var permissionCallback: ((PermissionResult) -> Unit)? = null

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val denied = results.filterValues { !it }.keys
            val permanentlyDenied = denied.any { permission ->
                !shouldShowRequestPermissionRationale(permission)
            }
            permissionCallback?.invoke(
                when {
                    denied.isEmpty() -> PermissionResult.Granted
                    permanentlyDenied -> PermissionResult.PermanentlyDenied(denied.toList())
                    else -> PermissionResult.Denied(denied.toList())
                }
            )
        }

    fun replaceFragment(fragment: Fragment, addToBackStack: Boolean = false) {
        supportFragmentManager.beginTransaction().apply {
            replace(R.id.main, fragment)
            if (addToBackStack) addToBackStack(fragment::class.java.simpleName)
            commit()
        }
    }

    fun requestRuntimePermissions(
        permissions: Array<String>,
        callback: (PermissionResult) -> Unit
    ) {
        val missing = permissions.filter { permission ->
            ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            callback(PermissionResult.Granted)
            return
        }
        permissionCallback = callback
        permissionLauncher.launch(missing.toTypedArray())
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startActivity(intent)
    }
}

sealed class PermissionResult {
    data object Granted : PermissionResult()
    data class Denied(val permissions: List<String>) : PermissionResult()
    data class PermanentlyDenied(val permissions: List<String>) : PermissionResult()
}
