package com.assignment.palmandfingerdetection.presentation.permission

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.assignment.palmandfingerdetection.R
import com.assignment.palmandfingerdetection.ScanNavigator
import com.assignment.palmandfingerdetection.core.PermissionHelper
import com.assignment.palmandfingerdetection.presentation.base.BaseActivity
import com.assignment.palmandfingerdetection.presentation.base.PermissionResult

class PermissionFragment : Fragment() {

    private lateinit var statusText: TextView
    private lateinit var grantButton: Button
    private lateinit var settingsButton: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_permission, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        statusText = view.findViewById(R.id.permissionStatusText)
        grantButton = view.findViewById(R.id.grantButton)
        settingsButton = view.findViewById(R.id.settingsButton)

        grantButton.setOnClickListener { requestPermissions() }
        settingsButton.setOnClickListener { (requireActivity() as BaseActivity).openAppSettings() }
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (hasAllPermissions()) {
            (requireActivity() as ScanNavigator).openPalmScan()
        } else {
            refreshStatus()
        }
    }

    private fun requestPermissions() {
        (requireActivity() as BaseActivity).requestRuntimePermissions(
            PermissionHelper.requiredPermissions()
        ) { result ->
            when (result) {
                PermissionResult.Granted -> (requireActivity() as ScanNavigator).openPalmScan()
                is PermissionResult.Denied -> {
                    settingsButton.visibility = View.GONE
                    statusText.text = "Permission denied. Camera permission is required to continue."
                }
                is PermissionResult.PermanentlyDenied -> {
                    settingsButton.visibility = View.VISIBLE
                    statusText.text = "Permission permanently denied. Open app settings and grant the required permission."
                }
            }
        }
    }

    private fun refreshStatus() {
        settingsButton.visibility = View.GONE
        statusText.text = if (hasAllPermissions()) {
            "All permissions granted."
        } else {
            "Camera and required storage/media permission are not granted."
        }
    }

    private fun hasAllPermissions(): Boolean {
        return PermissionHelper.requiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(requireContext(), permission) ==
                PackageManager.PERMISSION_GRANTED
        }
    }
}
