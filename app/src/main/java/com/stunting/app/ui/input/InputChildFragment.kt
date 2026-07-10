package com.stunting.app.ui.input

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.stunting.app.R
import com.stunting.app.databinding.FragmentInputChildBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class InputChildFragment : Fragment() {

    private var _binding: FragmentInputChildBinding? = null
    private val binding get() = _binding!!

    private val viewModel: InputChildViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInputChildBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupInputListeners()
        setupObservers()
        setupButtons()
    }

    private fun setupInputListeners() {
        binding.etCameraHeight.doAfterTextChanged { text ->
            val h = text?.toString()?.toFloatOrNull()
            viewModel.setCameraHeight(h)

            binding.tilCameraHeight.error = when {
                h == null -> null
                h < 50f -> "Minimal 50 cm"
                h > 200f -> "Maksimal 200 cm"
                else -> null
            }
        }

        binding.etDistance.doAfterTextChanged { text ->
            val d = text?.toString()?.toFloatOrNull()
            viewModel.setDistance(d)

            binding.tilDistance.error = when {
                d == null -> null
                d < 50f -> "Jarak minimal 50 cm"
                d > 500f -> "Jarak maksimal 500 cm"
                else -> null
            }
        }
    }

    private fun setupObservers() {
        viewModel.isFormValid.observe(viewLifecycleOwner) { valid ->
            binding.btnStartCamera.isEnabled = valid
        }
    }

    private fun setupButtons() {
        binding.btnStartCamera.setOnClickListener {
            findNavController().navigate(R.id.action_inputChildFragment_to_cameraFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}