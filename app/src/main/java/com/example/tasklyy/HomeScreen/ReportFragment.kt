package com.example.tasklyy.HomeScreen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.tasklyy.databinding.FragmentReportBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ReportFragment : Fragment() {

    // 1. ViewBinding Initialization
    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    // 2. ViewModel Initialization (using Hilt)
/*
    private val viewModel: ReportViewModel by viewModels()
*/

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout using ViewBinding
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 3. Setup Observers and UI Listeners
        // Example: binding.someButton.setOnClickListener { viewModel.doSomething() }
        // Example: observeViewModel()
    }

    // 4. Memory Management for ViewBinding
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
