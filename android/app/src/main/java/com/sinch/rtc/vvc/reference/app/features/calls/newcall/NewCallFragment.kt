package com.sinch.rtc.vvc.reference.app.features.calls.newcall

import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.sinch.rtc.vvc.reference.app.R
import com.sinch.rtc.vvc.reference.app.application.RTCVoiceVideoRefAppAndroidViewModelFactory
import com.sinch.rtc.vvc.reference.app.databinding.FragmentNewCallBinding
import com.sinch.rtc.vvc.reference.app.domain.calls.CallType
import com.sinch.rtc.vvc.reference.app.domain.calls.dialOptionsExample
import com.sinch.rtc.vvc.reference.app.domain.calls.hasDialOptions
import com.sinch.rtc.vvc.reference.app.domain.calls.isDial
import com.sinch.rtc.vvc.reference.app.domain.calls.newCallLabel
import com.sinch.rtc.vvc.reference.app.utils.base.fragment.MainActivityFragment

class NewCallFragment : MainActivityFragment<FragmentNewCallBinding>(R.layout.fragment_new_call) {

    companion object {
        const val TAG = "NewCallFragment"
    }

    private val args: NewCallFragmentArgs by navArgs()
    private val viewModel: NewCallViewModel by viewModels {
        RTCVoiceVideoRefAppAndroidViewModelFactory(
            requireActivity().application,
            args,
            binder = mainActivityViewModel.sinchClientServiceBinder
        )
    }

    private val chipIdsByType: MutableMap<CallType, Int> = mutableMapOf()

    override fun setupBinding(root: View): FragmentNewCallBinding =
        FragmentNewCallBinding.bind(root)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupCallTypeChips()
        binding.callButton.setOnClickListener {
            viewModel.onCallButtonClicked()
        }
        binding.destinationInputEditText.addTextChangedListener {
            viewModel.onNewDestination(it.toString())
        }
        binding.serviceIdInputEditText.addTextChangedListener {
            viewModel.onNewServiceId(it.toString())
        }
        binding.dialOptionsInputEditText.addTextChangedListener {
            viewModel.onNewDialOptions(it.toString())
        }

        viewModel.callItem.observe(viewLifecycleOwner) {
            syncChipSelection(it.type)
            binding.destinationInputEditText.setTextKeepState(it.destination)
            binding.serviceIdInputLayout.isVisible = it.type.isDial
            binding.serviceIdInputEditText.setTextKeepState(it.serviceId.orEmpty())
            binding.dialOptionsInputLayout.isVisible = it.type.hasDialOptions
            binding.dialOptionsInputLayout.helperText = it.type.dialOptionsExample(requireContext())
            binding.dialOptionsInputEditText.setTextKeepState(it.dialOptions.orEmpty())
            setupKeyboardType(it.type)
        }

        viewModel.dialOptionsError.observe(viewLifecycleOwner) { error ->
            binding.dialOptionsInputLayout.error =
                error?.let { getString(R.string.dial_options_invalid, it) }
        }

        viewModel.isProceedEnabled.observe(viewLifecycleOwner) {
            binding.callButton.isEnabled = it
        }

        viewModel.navigationEvents.observe(viewLifecycleOwner) {
            handleNavigationEvent(it)
        }

        viewModel.loggedInUserLiveData.observe(viewLifecycleOwner) {
            binding.loggedInUsernameText.text =
                String.format(getString(R.string.logged_in_template), it?.id.orEmpty())
        }
    }

    private fun setupCallTypeChips() {
        chipIdsByType.clear()
        addChips(binding.callTypeChipGroup, viewModel.callTypes)
        addChips(binding.dialTypeChipGroup, viewModel.dialTypes)
    }

    private fun addChips(group: ChipGroup, types: List<CallType>) {
        group.removeAllViews()
        types.forEach { type ->
            val chip = Chip(requireContext()).apply {
                text = type.newCallLabel(requireContext())
                isCheckable = true
                isClickable = true
                setEnsureMinTouchTargetSize(true)
                id = View.generateViewId()
                // Click, not checked state: syncChipSelection must not feed back to the view model.
                setOnClickListener { viewModel.onCallTypeSelected(type) }
            }
            group.addView(chip)
            chipIdsByType[type] = chip.id
        }
    }

    private fun syncChipSelection(type: CallType) {
        val chipId = chipIdsByType[type] ?: return
        val group = if (type.isDial) binding.dialTypeChipGroup else binding.callTypeChipGroup
        val otherGroup = if (type.isDial) binding.callTypeChipGroup else binding.dialTypeChipGroup
        otherGroup.clearCheck()
        group.check(chipId)
    }

    private fun setupKeyboardType(callType: CallType) {
        binding.destinationInputEditText.inputType = when (callType) {
            CallType.AppToPhone, CallType.DialToPhone -> InputType.TYPE_CLASS_PHONE
            else -> InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
    }

    private fun handleNavigationEvent(navigationEvent: NewCallNavigationEvent) {
        when (navigationEvent) {
            is OutgoingCall -> {
                findNavController().navigate(
                    NewCallFragmentDirections.actionNewCallFragmentToOutgoingCallFragment(
                        navigationEvent.call
                    )
                )
            }
        }
    }

}
