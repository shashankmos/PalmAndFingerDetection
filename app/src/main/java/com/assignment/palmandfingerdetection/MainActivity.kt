package com.assignment.palmandfingerdetection

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.assignment.palmandfingerdetection.presentation.base.BaseActivity
import com.assignment.palmandfingerdetection.presentation.finger.FingerScanFragment
import com.assignment.palmandfingerdetection.presentation.palm.PalmScanFragment
import com.assignment.palmandfingerdetection.presentation.permission.PermissionFragment
import com.assignment.palmandfingerdetection.presentation.result.ResultFragment

class MainActivity : BaseActivity(), ScanNavigator {
    val appContainer
        get() = (application as PalmScanApplication).appContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        if (savedInstanceState == null) {
            replaceFragment(PermissionFragment())
        }
    }

    override fun openPalmScan() {
        replaceFragment(PalmScanFragment())
    }

    override fun openFingerScan() {
        replaceFragment(FingerScanFragment())
    }

    override fun openResult() {
        replaceFragment(ResultFragment())
    }

    override fun restartScan() {
        appContainer.resetScanUseCase.execute()
        replaceFragment(PermissionFragment())
    }
}

interface ScanNavigator {
    fun openPalmScan()
    fun openFingerScan()
    fun openResult()
    fun restartScan()
}
