package com.assignment.palmandfingerdetection.presentation.result

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.assignment.palmandfingerdetection.MainActivity
import com.assignment.palmandfingerdetection.R
import com.assignment.palmandfingerdetection.ScanNavigator

class ResultFragment : Fragment() {

    private val viewModel: ResultViewModel by viewModels {
        val container = (requireActivity() as MainActivity).appContainer
        ResultViewModelFactory(
            container.getScanResultUseCase,
            container.imageStorageRepository
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_result, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<TextView>(R.id.summaryText).text = viewModel.summary()
        view.findViewById<TextView>(R.id.detailsText).text = viewModel.details()
        view.findViewById<Button>(R.id.startAgainButton).setOnClickListener {
            (requireActivity() as ScanNavigator).restartScan()
        }
    }
}
