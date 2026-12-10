package com.example.aistudyapp.ui.dashboard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.aistudyapp.CropImageActivity
import com.example.aistudyapp.R
import com.example.aistudyapp.data.model.QuestionAnswer
import com.example.aistudyapp.data.repository.StudyRepository
import com.example.aistudyapp.service.AIService
import com.example.aistudyapp.service.ContentSafetyFilter
import com.example.aistudyapp.service.ImageUtils
import com.example.aistudyapp.service.OCRService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AskFragment : Fragment() {

    private lateinit var repository: StudyRepository
    private lateinit var aiService: AIService
    private lateinit var ocrService: OCRService

    private lateinit var tvUserProfilePill: TextView
    private lateinit var etQuestion: EditText
    private lateinit var spinnerSubject: Spinner
    private lateinit var layoutImagePreview: LinearLayout
    private lateinit var tvImageScanBadge: TextView
    private lateinit var btnRecropImage: TextView
    private lateinit var btnRemoveImage: TextView
    private lateinit var ivQuestionImagePreview: ImageView
    private lateinit var btnCameraOcr: LinearLayout
    private lateinit var btnPhotoOcr: LinearLayout
    private lateinit var btnAskAi: RelativeLayout
    private lateinit var layoutLoading: LinearLayout
    private lateinit var tvLoadingStatus: TextView

    private lateinit var layoutAnswerContainer: LinearLayout
    private lateinit var tvAnswerSubject: TextView
    private lateinit var tvAnswerConfidence: TextView
    private lateinit var tvFinalAnswer: TextView
    private lateinit var layoutStepsList: LinearLayout

    private lateinit var btnSimplify: TextView
    private lateinit var btnAlternative: TextView
    private lateinit var btnKeyConcepts: TextView
    private lateinit var btnCommonMistakes: TextView
    private lateinit var btnFollowUp: TextView

    private lateinit var layoutExtraDetails: LinearLayout
    private lateinit var tvExtraTitle: TextView
    private lateinit var tvExtraContent: TextView

    private lateinit var btnSaveLibrary: RelativeLayout
    private lateinit var tvSaveLibrary: TextView

    private var currentAnswer: QuestionAnswer? = null
    private var originalImageUri: String? = null
    private var scannedImageUri: String? = null
    private var pendingCameraUri: Uri? = null

    private val cropImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val croppedUriStr = result.data?.getStringExtra(CropImageActivity.EXTRA_CROPPED_URI)
            if (!croppedUriStr.isNullOrBlank()) {
                scannedImageUri = croppedUriStr
                val croppedUri = Uri.parse(croppedUriStr)
                showAttachedImagePreview(croppedUri)
                performUriOCR(croppedUri)
            }
        }
    }

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { imageUri: Uri? ->
        if (imageUri != null) {
            val cachedUri = ImageUtils.copyUriToCacheFile(requireContext(), imageUri)
            val uriToUse = cachedUri ?: imageUri
            launchCropper(uriToUse)
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null) {
            launchCropper(capturedUri)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            startCameraCapture()
        } else {
            Toast.makeText(
                requireContext(),
                "Camera permission required to take photo. You can still select an image from your gallery.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_ask, container, false)
        repository = StudyRepository(requireContext())
        aiService = repository.geminiService
        ocrService = OCRService(requireContext())

        initViews(view)
        setupSubjectSpinner()
        setupListeners()
        updateUserProfileInfo()

        return view
    }

    override fun onResume() {
        super.onResume()
        updateUserProfileInfo()
        if (scannedImageUri != null) {
            updateImageBadgeStatus()
        }
    }

    private fun updateUserProfileInfo() {
        val user = repository.getUser()
        tvUserProfilePill.text = "Level: ${user.educationLevel} • ${user.explanationStyle}"
    }

    private fun initViews(view: View) {
        tvUserProfilePill = view.findViewById(R.id.tv_ask_user_profile_pill)
        etQuestion = view.findViewById(R.id.et_question)
        spinnerSubject = view.findViewById(R.id.spinner_subject)
        layoutImagePreview = view.findViewById(R.id.layout_image_preview)
        tvImageScanBadge = view.findViewById(R.id.tv_image_scan_badge)
        btnRecropImage = view.findViewById(R.id.btn_recrop_image)
        btnRemoveImage = view.findViewById(R.id.btn_remove_image)
        ivQuestionImagePreview = view.findViewById(R.id.iv_question_image_preview)
        btnCameraOcr = view.findViewById(R.id.btn_camera_ocr)
        btnPhotoOcr = view.findViewById(R.id.btn_photo_ocr)
        btnAskAi = view.findViewById(R.id.btn_ask_ai)
        layoutLoading = view.findViewById(R.id.layout_loading)
        tvLoadingStatus = view.findViewById(R.id.tv_loading_status)

        layoutAnswerContainer = view.findViewById(R.id.layout_answer_container)
        tvAnswerSubject = view.findViewById(R.id.tv_answer_subject)
        tvAnswerConfidence = view.findViewById(R.id.tv_answer_confidence)
        tvFinalAnswer = view.findViewById(R.id.tv_final_answer)
        layoutStepsList = view.findViewById(R.id.layout_steps_list)

        btnSimplify = view.findViewById(R.id.btn_simplify)
        btnAlternative = view.findViewById(R.id.btn_alternative)
        btnKeyConcepts = view.findViewById(R.id.btn_key_concepts)
        btnCommonMistakes = view.findViewById(R.id.btn_common_mistakes)
        btnFollowUp = view.findViewById(R.id.btn_follow_up)

        layoutExtraDetails = view.findViewById(R.id.layout_extra_details)
        tvExtraTitle = view.findViewById(R.id.tv_extra_title)
        tvExtraContent = view.findViewById(R.id.tv_extra_content)

        btnSaveLibrary = view.findViewById(R.id.btn_save_library)
        tvSaveLibrary = view.findViewById(R.id.tv_save_library)
    }

    private fun setupSubjectSpinner() {
        val subjects = arrayOf(
            "Auto-Detect Subject",
            "Mathematics",
            "Physics",
            "Chemistry",
            "Computer Science",
            "History",
            "Languages"
        )
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, subjects)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSubject.adapter = adapter
    }

    private fun setupListeners() {
        btnCameraOcr.setOnClickListener {
            val hasCameraPermission = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (hasCameraPermission) {
                startCameraCapture()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        btnPhotoOcr.setOnClickListener {
            photoPickerLauncher.launch("image/*")
        }

        btnRecropImage.setOnClickListener {
            val uriToCrop = originalImageUri ?: scannedImageUri
            if (!uriToCrop.isNullOrBlank()) {
                launchCropper(Uri.parse(uriToCrop), keepOriginal = true)
            }
        }

        btnRemoveImage.setOnClickListener {
            clearAttachedImage()
        }

        btnAskAi.setOnClickListener {
            val questionText = etQuestion.text.toString().trim()
            val hasImage = !scannedImageUri.isNullOrBlank()

            if (questionText.isEmpty() && !hasImage) {
                Toast.makeText(
                    requireContext(),
                    "Please type a question or attach/snap a photo before asking AI!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            processQuestion(questionText)
        }

        btnSimplify.setOnClickListener {
            currentAnswer?.let { qa ->
                showExtraDetail("💡 Simpler Explanation", aiService.getSimplifiedExplanation(qa))
            }
        }

        btnAlternative.setOnClickListener {
            currentAnswer?.let { qa ->
                showExtraDetail("🔄 Alternative Method", aiService.getAlternativeMethod(qa))
            }
        }

        btnKeyConcepts.setOnClickListener {
            currentAnswer?.let { qa ->
                showExtraDetail("🔑 Key Concepts", aiService.getKeyConcepts(qa))
            }
        }

        btnCommonMistakes.setOnClickListener {
            currentAnswer?.let { qa ->
                showExtraDetail("⚠️ Common Mistakes", aiService.getCommonMistakes(qa))
            }
        }

        btnFollowUp.setOnClickListener {
            currentAnswer?.let { qa ->
                showExtraDetail("🎯 Follow-up Practice", aiService.getFollowUpPractice(qa))
            }
        }

        btnSaveLibrary.setOnClickListener {
            currentAnswer?.let { qa ->
                val newStatus = repository.toggleBookmark(qa.id)
                qa.isBookmarked = newStatus
                updateBookmarkButtonState(newStatus)
                val msg = if (newStatus) "Added to Bookmarks! ⭐" else "Removed from Bookmarks"
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startCameraCapture() {
        try {
            val (uri, _) = ImageUtils.createTempCameraCaptureUri(requireContext())
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Unable to open camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchCropper(sourceUri: Uri, keepOriginal: Boolean = false) {
        if (!keepOriginal) {
            originalImageUri = sourceUri.toString()
        }
        val intent = Intent(requireContext(), CropImageActivity::class.java).apply {
            putExtra(CropImageActivity.EXTRA_SOURCE_URI, sourceUri.toString())
            scannedImageUri?.let { putExtra(CropImageActivity.EXTRA_FALLBACK_URI, it) }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        cropImageLauncher.launch(intent)
    }

    private fun showAttachedImagePreview(uri: Uri) {
        layoutImagePreview.visibility = View.VISIBLE
        updateImageBadgeStatus()
        val expectedUri = uri.toString()
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageUtils.loadOrientedBitmap(requireContext(), uri, maxDimension = 900)
            }
            if (!isAdded || scannedImageUri != expectedUri) return@launch
            if (bitmap != null) {
                ivQuestionImagePreview.setImageBitmap(bitmap)
            } else {
                ivQuestionImagePreview.setImageURI(null)
                ivQuestionImagePreview.setImageURI(uri)
            }
        }
    }

    private fun updateImageBadgeStatus() {
        val hasKey = repository.geminiService.hasValidApiKey()
        tvImageScanBadge.text = if (hasKey) {
            " Cropped Image • Gemini Vision AI Ready"
        } else {
            " Cropped Image • Offline OCR Scan"
        }
    }

    private fun clearAttachedImage() {
        originalImageUri = null
        scannedImageUri = null
        pendingCameraUri = null
        ivQuestionImagePreview.setImageDrawable(null)
        layoutImagePreview.visibility = View.GONE
    }

    private fun updateBookmarkButtonState(isBookmarked: Boolean) {
        val cloudStatus = if (repository.cloudSync.isOnline()) "• Firebase Synced ☁️" else "• SQLite Saved Offline 💾"
        if (isBookmarked) {
            tvSaveLibrary.text = " Bookmarked $cloudStatus"
        } else {
            tvSaveLibrary.text = " Auto-saved $cloudStatus • Tap to Bookmark"
        }
    }

    private fun performUriOCR(uri: Uri) {
        layoutLoading.visibility = View.VISIBLE
        tvLoadingStatus.text = "Scanning text and formulas from cropped image..."
        lifecycleScope.launch {
            try {
                val extractedText = withContext(Dispatchers.IO) {
                    ocrService.extractTextFromUri(uri)
                }
                layoutLoading.visibility = View.GONE
                if (extractedText.isNotBlank()) {
                    etQuestion.setText(extractedText)
                    Toast.makeText(
                        requireContext(),
                        "Successfully cropped & extracted text! Review before asking AI.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val hint = if (repository.geminiService.hasValidApiKey()) {
                        "No clear text found, but you can tap 'Solve with AI Tutor' for Gemini Vision to read the image directly!"
                    } else {
                        "Could not read text in crop region. Re-crop more clearly, type problem, or add Gemini API Key in Profile."
                    }
                    Toast.makeText(requireContext(), hint, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                layoutLoading.visibility = View.GONE
                Toast.makeText(requireContext(), "Image recognition error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun processQuestion(questionText: String) {
        val user = repository.getUser()
        val selectedSubject = spinnerSubject.selectedItem.toString()

        val effectiveQuestionText = if (questionText.isBlank() && !scannedImageUri.isNullOrBlank()) {
            "Question from attached image"
        } else {
            questionText
        }

        btnAskAi.isEnabled = false
        layoutLoading.visibility = View.VISIBLE
        tvLoadingStatus.text = if (!scannedImageUri.isNullOrBlank() && repository.geminiService.hasValidApiKey()) {
            "Gemini Vision AI is analyzing image & building solution..."
        } else {
            "AI is analyzing question & building solution..."
        }
        layoutAnswerContainer.visibility = View.GONE
        layoutExtraDetails.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val result = repository.geminiService.generateSolutionWithStatus(
                    userId = user.id,
                    questionText = effectiveQuestionText,
                    selectedSubject = selectedSubject,
                    userLevel = user.educationLevel,
                    imageUri = scannedImageUri,
                    explanationStyle = user.explanationStyle
                )
                val solution = result.answer

                if (questionText.isBlank() && solution.questionText.isNotBlank()) {
                    etQuestion.setText(solution.questionText)
                }

                // AUTO-SAVE to library & question history (FR-LIB-01, BR-04)
                repository.saveQuestionAnswer(solution)

                currentAnswer = solution
                displayAnswer(solution, result.usedCloudGemini)

                if (!result.usedCloudGemini && !result.fallbackReason.isNullOrBlank()) {
                    Toast.makeText(requireContext(), result.fallbackReason, Toast.LENGTH_LONG).show()
                }
            } catch (e: ContentSafetyFilter.SafetyViolationException) {
                layoutLoading.visibility = View.GONE
                Toast.makeText(requireContext(), e.message, Toast.LENGTH_LONG).show()
            } catch (e: ContentSafetyFilter.RateLimitException) {
                layoutLoading.visibility = View.GONE
                Toast.makeText(requireContext(), e.message, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                layoutLoading.visibility = View.GONE
                Toast.makeText(requireContext(), "AI processing error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                btnAskAi.isEnabled = true
            }
        }
    }

    private fun displayAnswer(qa: QuestionAnswer, usedCloudGemini: Boolean) {
        layoutLoading.visibility = View.GONE
        layoutAnswerContainer.visibility = View.VISIBLE

        val engineLabel = if (usedCloudGemini) "Gemini Vision" else "Offline Engine"
        tvAnswerSubject.text = qa.subject
        tvAnswerConfidence.text = "${qa.confidenceScore}% Confidence • ${qa.difficulty} • $engineLabel"
        tvFinalAnswer.text = qa.finalAnswer

        // Render Step-by-Step method list
        layoutStepsList.removeAllViews()
        val steps = qa.getStepsList()
        for (stepText in steps) {
            val stepView = LayoutInflater.from(requireContext()).inflate(R.layout.item_step_card, layoutStepsList, false)
            val tvStepText = stepView.findViewById<TextView>(R.id.tv_step_text)
            tvStepText.text = stepText
            layoutStepsList.addView(stepView)
        }

        updateBookmarkButtonState(qa.isBookmarked)
    }

    private fun showExtraDetail(title: String, content: String) {
        layoutExtraDetails.visibility = View.VISIBLE
        tvExtraTitle.text = title
        tvExtraContent.text = content
    }
}
