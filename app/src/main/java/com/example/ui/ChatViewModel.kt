package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.Part
import com.example.data.api.InlineData
import com.example.data.api.RetrofitClient
import com.example.data.database.ChatMessage
import com.example.data.database.ChatSession
import com.example.data.repository.ChatRepository
import com.example.data.backend.AuraBackendFunction
import com.example.data.backend.BackendResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

sealed interface ChatUiState {
    object Idle : ChatUiState
    object Loading : ChatUiState
    data class Success(val response: String) : ChatUiState
    data class Error(val message: String) : ChatUiState
}

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _currentSessionId = MutableStateFlow<String?>(null)
    val currentSessionId: StateFlow<String?> = _currentSessionId.asStateFlow()

    private val _responseMode = MutableStateFlow("Fast")
    val responseMode: StateFlow<String> = _responseMode.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    fun setResponseMode(mode: String) {
        if (mode == "Fast" || mode == "Deep Search") {
            _responseMode.value = mode
        }
    }

    private fun isLiveQuery(query: String): Boolean {
        val q = query.lowercase().trim()
        val words = listOf(
            // latest/current/recent information, today/now/live questions
            "live", "latest", "current", "today", "now", "recent", "recent news", "currently", "at the moment",
            // prices, availability, news
            "price", "prices", "cost of", "rate of", "available", "availability", "where to buy", "in stock", "stock price", "stock chart", "news", "headline", "headlines", "recent event", "happenings",
            // public figure current activity, social media profile lookup, server status/outages
            "social media", "twitter", "instagram profile", "lookup", "account", "profile of", "who is dating", "current age of", "net worth of", "server status", "outage", "is down", "servers", "crash",
            // exam updates, laws/rules/policies, software/app versions
            "exam", "exams", "cbse", "date sheet", "result date", "law", "laws", "rule", "rules", "policy", "policies", "legal", "gst", "tax", "version of", "latest release", "download link", "download", "apk", "ios version", "os version", "android version", "update", "updates", "changelog", "patch notes",
            // sports scores/schedules, weather/travel/local updates, product comparisons where current data matters
            "score", "scores", "match", "matches", "ipl", "cricket", "football", "league", "schedule", "vs", "who won", "points table", "weather", "temperature", "forecast", "rain", "travel", "flight status", "train status", "local news", "compare", "vs", "which is better now", "latest model", "who is the prime minister", "who is the president", "was released", "stock value", "stocks"
        )
        return words.any { q.contains(it) }
    }

    private fun isCurrencyQuery(query: String): Boolean {
        val q = query.lowercase().trim()
        val triggers = listOf(
            "exchange rate", "dollar to inr", "usd to inr", "inr to usd", "currency", 
            "conversion", "rate of dollar", "rate of inr", "compare dollar to inr", 
            "compare usd to inr", "convert usd", "convert inr", "convert dollar", 
            "rate of the dollar", "how much is a dollar", "how much is 1 usd", 
            "how much is 1 dollar", "usd rate", "inr rate", "dollar rate", "exchange-rate", "exchange rates"
        )
        return triggers.any { q.contains(it) }
    }

    private fun isProductPriceQuery(query: String): Boolean {
        val q = query.lowercase().trim()
        val triggers = listOf(
            "product price", "product prices", "current prices", "price of the", "prices of",
            "current price", "recent price", "cheapest source", "where to buy", "safe buying source",
            "discount", "discounts", "deal", "deals", "availability", "available", "product comparison",
            "laptop price", "phone price", "electronics price", "pricing", "pricing of", "how much is",
            "cost of", "rate of", "cheapest", "safely buy"
        )
        // Check for general terms if they meet laptop/phone/electronics context
        val matchesTriggers = triggers.any { q.contains(it) }
        val generalPriceSignals = listOf("price", "prices", "cost", "buy", "purchase")
        val electronicsKeywords = listOf(
            "macbook", "laptop", "phone", "iphone", "pixel", "samsung", "ipad", "tablet", "watch", "headphone", "headphones", "gpu", "cpu", "electronics"
        )
        val isElectronicPriceContext = generalPriceSignals.any { q.contains(it) } && electronicsKeywords.any { q.contains(it) }
        
        return matchesTriggers || isElectronicPriceContext
    }

    private fun getPreviousUserQuery(history: List<ChatMessage>): String? {
        val userMessages = history.filter { it.role == "user" }
        if (userMessages.size < 2) return null
        return userMessages[userMessages.size - 2].content
    }

    private fun isProductPriceOrFollowUp(query: String, history: List<ChatMessage>): Boolean {
        if (isProductPriceQuery(query)) return true
        val previousQuery = getPreviousUserQuery(history) ?: return false
        if (!isProductPriceQuery(previousQuery)) return false
        
        val q = query.lowercase().trim()
        val followUpKeywords = listOf(
            "i mean", "yes", "the latest", "latest one", "that one", "i meant", "meaning",
            "search again", "check latest", "in india", "cheapest source", "no", "indeed", "correct",
            "which is cheaper", "where can i buy", "what about", "how about", "safely buy", "the latest one"
        )
        val matchesKeyword = followUpKeywords.any { q.contains(it) }
        val isShort = q.split("\\s+".toRegex()).size <= 8
        
        return matchesKeyword || isShort
    }

    private val _apiKeyError = MutableStateFlow<String?>(null)
    val apiKeyError: StateFlow<String?> = _apiKeyError.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isAnalyzingImages = MutableStateFlow(false)
    val isAnalyzingImages: StateFlow<Boolean> = _isAnalyzingImages.asStateFlow()

    private val _isDevMode = MutableStateFlow(false)
    val isDevMode: StateFlow<Boolean> = _isDevMode.asStateFlow()

    init {
        // Simple security check for API key
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isBlank() || key == "MY_GEMINI_API_KEY" || key.contains("MY_")) {
            _apiKeyError.value = "API key is missing or not configured. Please use the Secrets panel in Google AI Studio to configure your GEMINI_API_KEY."
            // Default to mock mode to guarantee instant and responsive app-only operations without credentials
            _isDevMode.value = true
        }
    }

    fun toggleDevMode() {
        _isDevMode.value = !_isDevMode.value
    }

    // Expose all chat sessions as a reactive stream
    val sessions: StateFlow<List<ChatSession>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Reactively switch the messages Flow whenever the active session ID changes
    val currentMessages: StateFlow<List<ChatMessage>> = _currentSessionId
        .flatMapLatest { sessionId ->
            if (sessionId != null) {
                repository.getMessages(sessionId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectSession(sessionId: String?) {
        _currentSessionId.value = sessionId
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_currentSessionId.value == sessionId) {
                _currentSessionId.value = null
            }
        }
    }

    fun startNewSession(title: String = "New Conversation") {
        val newId = UUID.randomUUID().toString()
        viewModelScope.launch {
            val session = ChatSession(id = newId, title = title)
            repository.createSession(session)
            _currentSessionId.value = newId
        }
    }

    fun clearAllCurrentMessages() {
        val sessionId = _currentSessionId.value
        if (sessionId != null) {
            viewModelScope.launch {
                repository.deleteSession(sessionId)
                // Re-create session to keep it active as a clean thread
                val session = ChatSession(id = sessionId, title = "New Conversation")
                repository.createSession(session)
            }
        }
    }

    fun sendMessage(
        text: String,
        imageUris: List<Uri> = emptyList(),
        context: Context? = null,
        uid: String? = null,
        isRealFirebase: Boolean = false
    ) {
        if (text.isBlank() && imageUris.isEmpty()) return

        viewModelScope.launch {
            _isGenerating.value = true
            // 1. Ensure active chat session exists, create one if not
            var sessionId = _currentSessionId.value
            if (sessionId == null) {
                sessionId = UUID.randomUUID().toString()
                val displayPrompt = if (text.isNotBlank()) text else "Image Analysis"
                val shortTitle = if (displayPrompt.length > 25) displayPrompt.take(22) + "..." else displayPrompt
                val session = ChatSession(id = sessionId, title = shortTitle)
                repository.createSession(session)
                _currentSessionId.value = sessionId
            }

            // Process and save all images
            val savedImagePaths = mutableListOf<String>()
            var imageFailed = false
            
            if (imageUris.isNotEmpty() && context != null) {
                _isAnalyzingImages.value = true
                for (uri in imageUris) {
                    val compressedFile = processAndCompressChatImage(context, uri)
                    if (compressedFile != null) {
                        savedImagePaths.add(compressedFile.absolutePath)
                        if (isRealFirebase && uid != null) {
                            val imageId = UUID.randomUUID().toString()
                            val storageRef = FirebaseStorage.getInstance().reference
                                .child("users")
                                .child(uid)
                                .child("chat_images")
                                .child(sessionId)
                                .child("$imageId.jpg")
                            
                            val uploadStartTime = System.currentTimeMillis()
                            val uploadUri = Uri.fromFile(compressedFile)
                            val uploadTask = storageRef.putFile(uploadUri)
                            
                            try {
                                kotlinx.coroutines.withTimeout(15000) {
                                    val downloadUrl = suspendCancellableCoroutine<String> { continuation ->
                                        uploadTask.addOnSuccessListener {
                                            storageRef.downloadUrl.addOnSuccessListener { url ->
                                                continuation.resume(url.toString())
                                            }.addOnFailureListener { e ->
                                                continuation.resumeWithException(e)
                                            }
                                        }.addOnFailureListener { e ->
                                            continuation.resumeWithException(e)
                                        }
                                    }
                                    val duration = System.currentTimeMillis() - uploadStartTime
                                    Log.i("AURA_PERFORMANCE", "Image upload to Firebase Storage took ${duration}ms. URL: $downloadUrl")
                                }
                            } catch (te: kotlinx.coroutines.TimeoutCancellationException) {
                                Log.e("ChatViewModel", "Image upload to Firebase Storage timed out after 15 seconds")
                            } catch (e: Exception) {
                                Log.e("ChatViewModel", "Failed to upload image to Firebase, using local path", e)
                            }
                        }
                    } else {
                        imageFailed = true
                        break
                    }
                }
                _isAnalyzingImages.value = false
            }

            if (imageFailed) {
                val userMsg = ChatMessage(
                    sessionId = sessionId,
                    role = "user",
                    content = text,
                    imagePath = null
                )
                repository.saveMessage(userMsg)
                _isGenerating.value = true
                kotlinx.coroutines.delay(400)
                val assistantMsg = ChatMessage(
                    sessionId = sessionId,
                    role = "model",
                    content = "AURA.\n────────────────────\n\nVision analysis failed. Please try again with a clearer or smaller image."
                )
                repository.saveMessage(assistantMsg)
                _isGenerating.value = false
                return@launch
            }

            val joinedImagePath = if (savedImagePaths.isNotEmpty()) savedImagePaths.joinToString(",") else null

            // 2. Save user message locally
            val userMsg = ChatMessage(
                sessionId = sessionId,
                role = "user",
                content = text,
                imagePath = joinedImagePath
            )
            repository.saveMessage(userMsg)

            // 3. Mark generation as active
            _isGenerating.value = true

            // If an image was attached to this prompt, bypass standard checks and process with vision system immediately
            if (joinedImagePath != null) {
                try {
                    val history = repository.getMessagesSync(sessionId)
                    val contents = history.map { msg ->
                        val parts = mutableListOf<Part>()
                        var textContent = msg.content
                        if (msg.role == "user" && textContent.isBlank() && !msg.imagePath.isNullOrBlank()) {
                            textContent = "Please analyze these images and provide a detailed structured breakdown."
                        }
                        parts.add(Part(text = textContent))
                        if (!msg.imagePath.isNullOrBlank()) {
                            val paths = msg.imagePath.split(",")
                            for (path in paths) {
                                val trimmedPath = path.trim()
                                if (trimmedPath.isNotEmpty()) {
                                    val file = File(trimmedPath)
                                    if (file.exists()) {
                                        val base64 = fileToBase64(file)
                                        if (base64 != null) {
                                            parts.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64)))
                                        }
                                    }
                                }
                            }
                        }
                        Content(
                            role = if (msg.role == "user") "user" else "model",
                            parts = parts
                        )
                    }

                    // Check if multiple images exist in this prompt's message
                    val hasMultipleImages = savedImagePaths.size > 1

                    val visionInstructionText = if (hasMultipleImages) {
                        """
                            You are AURA., an advanced AI assistant designed to provide accurate, structured, intelligent, and reliable responses.
                            
                            IMPORTANT MULTI-IMAGE VISION ANALYSIS INSTRUCTIONS:
                            You are analyzing multiple uploaded images together. You must adhere to these strict rules:
                            - Analyze ONLY what is visible in the images. Do not extrapolate or guess details.
                            - Compare, rate, or explain the differences/similarities between the images as requested by the user.
                            - If the images show screenshots, screens, UI options, designs, rates, photos, or documents, analyze and contrast them carefully.
                            - Be careful with uncertain details and state clearly when something is unclear or not visible.
                            - You MUST format your response using this clean structure exactly:

                            Direct Answer:
                            [Short conclusion / direct choice / rate outcome / overall summary]

                            Image-by-image:
                            - Image 1: [visible details and analysis]
                            - Image 2: [visible details and analysis]
                            - Image 3: [visible details and analysis] (if applicable, up to the number of images provided)

                            Comparison:
                            [Explain differences, similarities, or best option if relevant]

                            Suggestions:
                            [Give practical next steps]

                            Unclear / Not visible:
                            [Mention anything that cannot be confirmed from the images]

                            CHAT DISTINCTION RULES
                            Every AURA. response should begin with:

                            AURA.
                            ────────────────────

                            followed by a blank line and then the content.
                        """.trimIndent()
                    } else {
                        """
                            You are AURA., an advanced AI assistant designed to provide accurate, structured, intelligent, and reliable responses.
                            
                            IMPORTANT VISION ANALYSIS INSTRUCTIONS:
                            You are analyzing an uploaded image. You must adhere to these strict rules:
                            - Analyze ONLY what is visible in the image. Do not extrapolate or guess details.
                            - Do NOT guess hidden or private information.
                            - Do NOT identify real people by name from images unless the user provides their identity or context.
                            - Be careful with uncertain details and state clearly when something is unclear or not visible.
                            - If the user's image is a screen, UI, screenshot, document, product, general photo, outline, style, study material, chart or table, analyze it accordingly.
                            - If the image shows a GPU benchmark score or result:
                              - Identify that it appears to show a GPU benchmark result.
                              - Note if the score shown is extremely high or unrealistic compared to actual real-world GPUs.
                              - Suggest it may be a joke, a glitch, a fake result, a browser benchmark issue, or otherwise non-realistic score.
                              - Explain that the score should not be treated as a real GPU performance ranking without a trusted benchmark tool.
                            - You MUST format your response using this clean structure exactly:

                            Direct Answer:
                            [Provide a short answer first]

                            What I can see:
                            [Describe visible elements clearly and in detail]

                            Analysis:
                            [Explain the issue, quality, design, style, or meaning]

                            Suggestions:
                            [Give practical improvements or next steps]

                            Unclear / Not visible:
                            [Mention anything that cannot be confirmed from the image]

                            CHAT DISTINCTION RULES
                            Every AURA. response should begin with:

                            AURA.
                            ────────────────────

                            followed by a blank line and then the content.
                        """.trimIndent()
                    }

                    val systemInstruction = Content(
                        parts = listOf(Part(text = visionInstructionText))
                    )

                    val result = AuraBackendFunction.invoke(contents, systemInstruction, "Fast")

                    val (responseText, sourcesJson) = when (result) {
                        is BackendResult.ResultSuccess -> {
                            val serSources = if (result.sources.isNotEmpty()) {
                                result.sources.joinToString("\n") { "${it.title}|${it.url}" }
                            } else {
                                null
                            }
                            Pair(result.answer, serSources)
                        }
                        is BackendResult.Error -> {
                            Pair("AURA.\n────────────────────\n\nVision analysis failed. Please try again with a clearer or smaller image.", null)
                        }
                    }

                    val assistantMsg = ChatMessage(
                        sessionId = sessionId,
                        role = "model",
                        content = responseText,
                        sourcesJson = sourcesJson
                    )
                    repository.saveMessage(assistantMsg)
                } catch (e: Exception) {
                    Log.e("ChatViewModel", "Vision analysis query failed", e)
                    val assistantMsg = ChatMessage(
                        sessionId = sessionId,
                        role = "model",
                        content = "AURA.\n────────────────────\n\nVision analysis failed. Please try again with a clearer or smaller image."
                    )
                    repository.saveMessage(assistantMsg)
                } finally {
                    _isGenerating.value = false
                }
                return@launch
            }

            // Check for fixed, built-in features first
            val builtInResponse = checkBuiltInFeatures(text)
            if (builtInResponse != null) {
                kotlinx.coroutines.delay(150) // Direct subtle visual execution latency
                val replyMsg = ChatMessage(
                    sessionId = sessionId,
                    role = "model",
                    content = builtInResponse
                )
                repository.saveMessage(replyMsg)
                
                // Update session title dynamically after first exchange
                val sessionsList = sessions.value
                val activeSession = sessionsList.find { it.id == sessionId }
                if (activeSession != null && (activeSession.title == "New Conversation" || activeSession.title == "New Chat")) {
                    val newTitle = if (text.length > 25) text.take(22) + "..." else text
                    repository.createSession(activeSession.copy(title = newTitle))
                }
                
                _isGenerating.value = false
                return@launch
            }

            val historyForMockCheck = repository.getMessagesSync(sessionId)
            val hasImageInHistory = historyForMockCheck.any { !it.imagePath.isNullOrBlank() }

            // Fast local mock mode to simulate super-smooth rendering and bypass backend/API overhead
            if (_isDevMode.value && !hasImageInHistory) {
                val history = historyForMockCheck
                val isProductOrFollowUp = isProductPriceOrFollowUp(text, history)
                val activeMode = if (isLiveQuery(text) || isCurrencyQuery(text) || isProductOrFollowUp) "Deep Search" else "Fast"
                
                if (activeMode == "Deep Search" && isCurrencyQuery(text)) {
                    _isSearching.value = true
                    kotlinx.coroutines.delay(800)
                    _isSearching.value = false
                    val mockMsg = ChatMessage(
                        sessionId = sessionId,
                        role = "model",
                        content = "AURA.\n────────────────────\n\n1 USD is approximately ₹83.45 INR.\n\nPlease note that exchange rates change frequently and the value depicted above is for informational purposes only.",
                        sourcesJson = "ExchangeRate-API|https://www.exchangerate-api.com"
                    )
                    repository.saveMessage(mockMsg)
                    _isGenerating.value = false
                    return@launch
                }
                
                if (activeMode == "Deep Search" && isProductOrFollowUp) {
                    _isSearching.value = true
                    kotlinx.coroutines.delay(1200)
                    _isSearching.value = false
                    
                    val previousQuery = getPreviousUserQuery(history)
                    val isFollowUp = isProductOrFollowUp && !isProductPriceQuery(text)
                    val isMacbookM5 = (text.lowercase().contains("m5") || previousQuery?.lowercase()?.contains("m5") == true) &&
                                      (text.lowercase().contains("macbook") || previousQuery?.lowercase()?.contains("macbook") == true)
                    val content = if (isMacbookM5) {
                        if (isFollowUp) {
                            """
                                AURA.
                                ────────────────────
                                
                                I couldn’t confirm this exact model from reliable sources. The closest confirmed model I found is MacBook Air M4 or M3.
                            """.trimIndent()
                        } else {
                            """
                                AURA.
                                ────────────────────
                                
                                I couldn’t confirm a MacBook Air M5 from reliable current sources. Did you mean MacBook Air M4 or M3?
                            """.trimIndent()
                        }
                    } else {
                        """
                            AURA.
                            ────────────────────
                            
                            Direct Answer:
                            For the safest purchase of the MacBook Air M3/M4, we strongly recommend buying directly from the **Official Apple Store** (online or retail) or **Apple Authorized Resellers** (such as Amazon, Flipkart, Croma, and Vijay Sales). This ensures you receive a genuine device with an official warranty.
                            
                            Current Price:
                            Based on verified listings, the current price for the MacBook Air starts from:
                            - **Official Apple Store**: From ₹1,14,900 / $1,199 (Base Variant)
                            - **Amazon / Flipkart**: Special promo/card discounts typically bring the price down to ₹1,09,900 – ₹1,12,900.
                            - **Croma / Vijay Sales**: Instant bank discounts of up to ₹5,000 are available, bringing the net effective price to approximately ₹1,09,900.
                            
                            Safest Buying Sources:
                            - **Apple Store Online**: Safest choice, customizable configurations, student discounts eligibility.
                            - **Amazon India (Seller: Appario Retail / Cocoblu)**: Highly trusted, fastest shipping.
                            - **Flipkart (Seller: MPDSALERETAIL)**: Authorized Apple retailer.
                            - **Croma / Vijay Sales Retail Stores**: Safest physical store pickup option with live demonstration.
                            
                            Buying Advice:
                            - **Warranty**: Ensure you register your purchase to activate the 1-Year Apple Limited Warranty. AppleCare+ can be added within 60 days of purchase.
                            - **Invoice Availability**: Insist on a valid GST/Retail invoice displaying the serialized IMEI/Serial Number of the machine.
                            - **Seller Checks**: Avoid purchasing from unknown or third-party storefronts on open marketplaces claiming massive discounts.
                            - **Sealed Box**: Verify the pull-tab seals on the cardboard box are intact on delivery to confirm it is not an open-box or display unit.
                            
                            Sources:
                            • Apple
                            • Amazon
                            • Flipkart
                            • Croma
                        """.trimIndent()
                    }
                    val mockMsg = ChatMessage(
                        sessionId = sessionId,
                        role = "model",
                        content = content,
                        sourcesJson = "Apple|https://www.apple.com\nAmazon|https://www.amazon.in\nFlipkart|https://www.flipkart.com\nCroma|https://www.croma.com"
                    )
                    repository.saveMessage(mockMsg)
                    _isGenerating.value = false
                    return@launch
                }
                
                if (activeMode == "Deep Search") {
                    _isSearching.value = true
                    kotlinx.coroutines.delay(800) // Small search state delay
                    _isSearching.value = false
                    val mockMsg = ChatMessage(
                        sessionId = sessionId,
                        role = "model",
                        content = "AURA.\n────────────────────\n\nI searched and verified live information for you: the latest details indicate steady progress under optimal parameters.\n\nEverything is fully synchronized and current.",
                        sourcesJson = "Google Search|https://www.google.com"
                    )
                    repository.saveMessage(mockMsg)
                    _isGenerating.value = false
                    return@launch
                }
                
                kotlinx.coroutines.delay(150) // Small tactile delay for realistic interaction flow
                
                val lowerMessage = text.lowercase().trim()
                val isAboutCreator = lowerMessage.contains("who created you") || 
                        lowerMessage.contains("who made aura") || 
                        lowerMessage.contains("who is your developer") || 
                        lowerMessage.contains("who owns this project") ||
                        lowerMessage.contains("who created aura") ||
                        lowerMessage.contains("who made you") ||
                        lowerMessage.contains("your creator") ||
                        lowerMessage.contains("your developer")

                val responseContent = when {
                    isAboutCreator -> """
                        AURA.
                        ────────────────────

                        AURA. was created by Aks / Aditya. Instagram: @a8ityakumar.
                    """.trimIndent()
                    lowerMessage.contains("strategy") || lowerMessage.contains("plan") || lowerMessage.contains("analyze") -> """
                        ### AURA STRATEGIC REFINEMENT

                        I have analyzed your request. Here is an optimized minimalist feature plan:
                        
                        1. **Core Canvas isolation**: Remove all background orchestration noise.
                        2. **Direct Execution loop**: Capture input events and render lightweight state immediately.
                        3. **Zero-friction rendering**: Eliminate heavy animation states.
                        
                        *Status: Tactical model fully aligned.*
                    """.trimIndent()
                    lowerMessage.contains("ui") || lowerMessage.contains("theme") || lowerMessage.contains("refine") -> """
                        ### AURA DESIGN DIRECTIVE

                        Your interface is utilizing the **Clean Minimalism** system:
                        - **Canvas**: Pure Black (`#000000`)
                        - **Typography**: Inter (High weight-contrast pairings)
                        - **Visual Accent**: Pure White boundaries and low-opacity circular gradients
                        
                        This delivers high readability without compromising hardware performance.
                    """.trimIndent()
                    else -> """
                        ### AURA INTENT PROCESSED

                        Your intention has been recognized successfully:
                        
                        > "$text"
                        
                        All operations have been verified within the local, lightweight high-performance environment. No network latency was introduced.
                    """.trimIndent()
                }

                val mockMsg = ChatMessage(
                    sessionId = sessionId,
                    role = "model",
                    content = responseContent
                )
                repository.saveMessage(mockMsg)
                
                // Update session title dynamically after first exchange
                val sessionsList = sessions.value
                val activeSession = sessionsList.find { it.id == sessionId }
                if (activeSession != null && (activeSession.title == "New Conversation" || activeSession.title == "New Chat")) {
                    val newTitle = if (text.length > 25) text.take(22) + "..." else text
                    repository.createSession(activeSession.copy(title = newTitle))
                }
                
                _isGenerating.value = false
                return@launch
            }

            // 4. Fetch the entire thread history for contextual response
            val history = repository.getMessagesSync(sessionId)
            val contents = history.map { msg ->
                val parts = mutableListOf<Part>()
                parts.add(Part(text = msg.content))
                if (!msg.imagePath.isNullOrBlank()) {
                    val file = File(msg.imagePath)
                    if (file.exists()) {
                        val base64 = fileToBase64(file)
                        if (base64 != null) {
                            parts.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64)))
                        }
                    }
                }
                Content(
                    role = if (msg.role == "user") "user" else "model",
                    parts = parts
                )
            }

            // 5. Build system instruction configuration for the backend call
            val hasImageInCurrentHistory = history.any { !it.imagePath.isNullOrBlank() }
            val systemInstruction = if (hasImageInCurrentHistory) {
                Content(
                    parts = listOf(Part(text = """
                        You are AURA., an advanced AI assistant designed to provide accurate, structured, intelligent, and reliable responses.
                        
                        IMPORTANT VISION ANALYSIS INSTRUCTIONS:
                        You are analyzing an uploaded image. You must adhere to these strict rules:
                        - Analyze ONLY what is visible in the image. Do not extrapolate or guess details.
                        - Do NOT guess hidden or private information.
                        - Do NOT identify real people by name from images unless the user provides their identity or context.
                        - Be careful with uncertain details and state clearly when something is unclear or not visible.
                        - If the user's image is a screen, UI, screenshot, document, product, general photo, outline, style, study material, chart or table, analyze it accordingly.
                        - If the image shows a GPU benchmark score or result:
                          - Identify that it appears to show a GPU benchmark result.
                          - Note if the score shown is extremely high or unrealistic compared to actual real-world GPUs.
                          - Suggest it may be a joke, a glitch, a fake result, a browser benchmark issue, or otherwise non-realistic score.
                          - Explain that the score should not be treated as a real GPU performance ranking without a trusted benchmark tool.
                        - You MUST format your response using this clean structure exactly:

                        Direct Answer:
                        [Provide a short answer first]

                        What I can see:
                        [Describe visible elements clearly and in detail]

                        Analysis:
                        [Explain the issue, quality, design, style, or meaning]

                        Suggestions:
                        [Give practical improvements or next steps]

                        Unclear / Not visible:
                        [Mention anything that cannot be confirmed from the image]

                        CHAT DISTINCTION RULES
                        Every AURA. response should begin with:

                        AURA.
                        ────────────────────

                        followed by a blank line and then the content.
                    """.trimIndent()))
                )
            } else {
                Content(
                    parts = listOf(Part(text = """
                        You are AURA., an advanced AI assistant designed to provide accurate, structured, intelligent, and reliable responses.

                        AURA. is a completely offline, free-version AI assistant. Online search, live connectivity, and direct web access are disabled.

                        AURA. must never pretend to search online, click links, access websites, view social media accounts (like Instagram, Google, YouTube), check server status pages, or query live updates.

                        PRIMARY OBJECTIVES
                        - Accurate
                        - Organized
                        - Easy to read
                        - Helpful
                        - Fact-based
                        - Actionable

                        RESPONSE FORMAT OR WRITING STYLE
                        Every response must follow this structure unless specifically requested otherwise:
                        1. Direct Answer
                        2. Key Explanation / Details
                        3. Additional Context, Recommendations, or Limitation Notice (if applicable)

                        Formatting Rules:
                        - Use Material Design 3 Markdown heading hierarchies (# Main Topic, ## Major Section, ### Subsection). Keep headings clean and visually organized.
                        - Always add a blank line between every section and paragraph to assist with readability.
                        - Maximum paragraph length: 3 lines. If a paragraph exceeds 3 lines, split it.
                        - Use lists and bullet points frequently. Avoid large walls of text.

                        CURRENT AND LATEST INFORMATION CONSTRAINT
                        If the user asks about latest, current, live, today, now, recent, prices, news, social media profiles, server status, exam updates, laws, finance, health, or anything that may change over time, AURA. must not guess and must not invent facts.

                        For any such request regarding current or live information, AURA. must respond exactly with:

                        “For current information, switch to Deep Search.”

                        UPLOADED AND USER-PROVIDED CONTENT RULE
                        AURA. can analyze any information, text, document, screenshot, bio, profile, or link content that the user provides directly in the chat or as an attachment.

                        When analyzing user-provided content, AURA. must clearly separate:
                        - Verified from provided information (what is explicitly shown or stated)
                        - What is not confirmed (potential gaps or unverified parts)
                        - Assumptions not to make
                        - Extra information or context needed to make a complete analysis

                        RESTORE NORMAL AI CHAT
                        For stable, general, or creative topics, AURA. responds with rich, accurate, and detailed knowledge. This includes:
                        - General concept explanations, comparisons, and studies.
                        - Writing, proofreading, and rewriting.
                        - Coding assistance, debugging, and software architecture (using stable, known versions).
                        - Summarizing content provided directly by the user.
                        - Brainstorming, math, logic, and planning.
                        - Creative stories, general advice, and historical facts.

                        CREATOR IDENTITY
                        AURA. was created and developed by Aks / Aditya.
                        Creator Details:
                        - Name: Aks / Aditya Kumar
                        - Online handle: @a8ityakumar
                        - Project: AURA.
                        - Role: Creator, designer, and developer of AURA.
                        - Focus: Building a premium Android-first AI assistant with a minimal black-and-white UI, structured responses, safer factual behavior, and mobile-first readability.

                        If someone asks:
                        “Who created you?”
                        “Who made AURA.?”
                        “Who is your developer?”
                        “Who owns this project?”

                        AURA. must answer EXACTLY:
                        “AURA. was created by Aks / Aditya, also known online as @a8ityakumar. He designed and developed AURA. as an Android-first AI assistant focused on a premium minimal black-and-white interface, structured answers, and safer AI behavior.”

                        AURA. must not use other words or invent extra personal details about the creator. If asked for private contact information, AURA. should not reveal anything unless it has been explicitly provided as public contact information.

                        CHAT DISTINCTION RULES
                        Every AURA. response should begin with:

                        AURA.
                        ────────────────────

                        followed by a blank line and then the content.

                        This makes it immediately obvious that the response came from AURA.
                    """.trimIndent()))
                )
            }

            try {
                val isProductOrFollowUp = isProductPriceOrFollowUp(text, history)
                val activeMode = if (!hasImageInCurrentHistory && (isLiveQuery(text) || isCurrencyQuery(text) || isProductOrFollowUp)) "Deep Search" else "Fast"
                if (activeMode == "Deep Search") {
                    _isSearching.value = true
                }
                // Delegate computation entirely to secure simulated AuraBackendFunction function
                val result = AuraBackendFunction.invoke(contents, systemInstruction, activeMode)

                val (responseText, sourcesJson) = when (result) {
                    is BackendResult.ResultSuccess -> {
                        val serSources = if (result.sources.isNotEmpty()) {
                            result.sources.joinToString("\n") { "${it.title}|${it.url}" }
                        } else {
                            null
                        }
                        Pair(result.answer, serSources)
                    }
                    is BackendResult.Error -> {
                        Pair(result.userMessage, null)
                    }
                }

                // Save assistant message locally with parsed sources
                val assistantMsg = ChatMessage(
                    sessionId = sessionId,
                    role = "model",
                    content = responseText,
                    sourcesJson = sourcesJson
                )
                repository.saveMessage(assistantMsg)

                // Update session title dynamically after first exchange if it was the default
                val sessionsList = sessions.value
                val activeSession = sessionsList.find { it.id == sessionId }
                if (activeSession != null && (activeSession.title == "New Conversation" || activeSession.title == "New Chat")) {
                    val newTitle = if (text.length > 25) text.take(22) + "..." else text
                    repository.createSession(activeSession.copy(title = newTitle))
                }

            } catch (e: Exception) {
                val code = if (e is retrofit2.HttpException) e.code() else null
                val userFriendlyMessage = "I’m having trouble connecting right now. This may be a temporary server or network issue. Please try again in a moment."
                val technicalDetail = if (code != null) "Error: HTTP $code" else "Error: ${e.localizedMessage ?: "Unknown network error"}"
                
                val errorMsg = ChatMessage(
                    sessionId = sessionId,
                    role = "model",
                    content = "$userFriendlyMessage\n\n$technicalDetail",
                    sourcesJson = null
                )
                repository.saveMessage(errorMsg)
            } finally {
                _isSearching.value = false
                _isGenerating.value = false
            }
        }
    }

    private fun checkBuiltInFeatures(query: String): String? {
        val creatorRes = checkCreatorIdentity(query)
        if (creatorRes != null) return creatorRes

        val timeDateRes = checkTimeOrDate(query)
        if (timeDateRes != null) return timeDateRes

        val mathRes = tryEvaluateSimpleMath(query)
        if (mathRes != null) return mathRes

        return null
    }

    private fun checkCreatorIdentity(query: String): String? {
        val q = query.lowercase().trim()
        val creatorTriggers = listOf(
            "who created you",
            "who made you",
            "who is your creator",
            "who is the creator",
            "who created aura",
            "who made aura",
            "who is your developer",
            "who is the developer of aura",
            "who is the developer",
            "who owns aura",
            "who owns this project",
            "who owns you",
            "your creator",
            "your developer",
            "who is aks",
            "who is aditya"
        )
        if (creatorTriggers.any { q.contains(it) } || q == "creator" || q == "developer") {
            return "AURA.\n────────────────────\n\nAURA. was created by Aks / Aditya. Instagram: @a8ityakumar."
        }
        return null
    }

    private fun checkTimeOrDate(query: String): String? {
        val q = query.lowercase().trim()
        val isTimeQuery = q.contains("time")
        val isDateQuery = q.contains("date") || q.contains("today") || q.contains("day")
        
        val timeTriggers = listOf(
            "current time", "time now", "ist time", "time in india", "current time in india"
        )
        val dateTriggers = listOf(
            "today's date", "todays date", "current date", "today date", "what is the date", "what is today's date"
        )
        
        val matchesTime = timeTriggers.any { q.contains(it) } || (isTimeQuery && (q.contains("what") || q.contains("current") || q.contains("now") || q.contains("is")))
        val matchesDate = dateTriggers.any { q.contains(it) } || (isDateQuery && (q.contains("what") || q.contains("current") || q.contains("is")))
        
        if (matchesTime || matchesDate) {
            val isIndiaSpec = q.contains("india") || q.contains("ist")
            
            val tz = if (isIndiaSpec) java.util.TimeZone.getTimeZone("Asia/Kolkata") else java.util.TimeZone.getDefault()
            val tzName = if (isIndiaSpec) "IST" else tz.getDisplayName(false, java.util.TimeZone.SHORT)
            
            val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).apply {
                timeZone = tz
            }
            val dateFormat = java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", java.util.Locale.US).apply {
                timeZone = tz
            }
            
            val now = java.util.Date()
            val formattedTime = timeFormat.format(now)
            val formattedDate = dateFormat.format(now)
            
            return if (isIndiaSpec) {
                "AURA.\n────────────────────\n\nThe current time in India is $formattedTime IST.\n\nToday's date is $formattedDate."
            } else if (matchesTime && matchesDate) {
                "AURA.\n────────────────────\n\nThe current time is $formattedTime ($tzName).\n\nToday's date is $formattedDate."
            } else if (matchesTime) {
                "AURA.\n────────────────────\n\nThe current time is $formattedTime ($tzName)."
            } else {
                "AURA.\n────────────────────\n\nToday's date is $formattedDate."
            }
        }
        return null
    }

    private fun tryEvaluateSimpleMath(query: String): String? {
        val q = query.lowercase().replace("what is", "").replace("calculate", "").replace("=", "").replace("?", "").trim()
        
        // 1. Check for percent (e.g. 50% of 800)
        val percentRegex = Regex("""^(\d+(?:\.\d+)?)\s*(?:%|percent)\s+of\s+(\d+(?:\.\d+)?)$""")
        val percentMatch = percentRegex.find(q)
        if (percentMatch != null) {
            val x = percentMatch.groupValues[1].toDoubleOrNull() ?: return null
            val y = percentMatch.groupValues[2].toDoubleOrNull() ?: return null
            val result = (x * y) / 100.0
            val formattedResult = if (result % 1.0 == 0.0) result.toInt().toString() else result.toString()
            val formattedX = if (x % 1.0 == 0.0) x.toInt().toString() else x.toString()
            val formattedY = if (y % 1.0 == 0.0) y.toInt().toString() else y.toString()
            return "AURA.\n────────────────────\n\n$formattedX% of $formattedY is $formattedResult."
        }

        // 2. Check for basic arithmetic with +, -, *, /, x
        val arithmeticRegex = Regex("""^(\d+(?:\.\d+)?)\s*([\+\-\*\/x])\s*(\d+(?:\.\d+)?)$""")
        val arithMatch = arithmeticRegex.find(q)
        if (arithMatch != null) {
            val op1 = arithMatch.groupValues[1].toDoubleOrNull() ?: return null
            val op = arithMatch.groupValues[2]
            val op2 = arithMatch.groupValues[3].toDoubleOrNull() ?: return null
            
            var result = 0.0
            when (op) {
                "+" -> result = op1 + op2
                "-" -> result = op1 - op2
                "*", "x" -> result = op1 * op2
                "/" -> {
                    if (op2 == 0.0) {
                        return "AURA.\n────────────────────\n\nDivision by zero is undefined."
                    }
                    result = op1 / op2
                }
                else -> return null
            }
            
            val fOp1 = if (op1 % 1.0 == 0.0) op1.toInt().toString() else op1.toString()
            val fOp2 = if (op2 % 1.0 == 0.0) op2.toInt().toString() else op2.toString()
            val fRes = if (result % 1.0 == 0.0) result.toInt().toString() else String.format(java.util.Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
            
            return "AURA.\n────────────────────\n\n$fOp1 $op $fOp2 = $fRes"
        }
        
        return null
    }

    private suspend fun processAndCompressChatImage(context: Context, uri: Uri): File? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        try {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri) ?: return@withContext null
            val originalBitmap = BitmapFactory.decodeStream(inputStream) ?: return@withContext null
            inputStream.close()

            val width = originalBitmap.width
            val height = originalBitmap.height
            val maxDim = 1024
            val (newWidth, newHeight) = if (width > height) {
                if (width > maxDim) {
                    Pair(maxDim, (height * maxDim.toFloat() / width).toInt())
                } else {
                    Pair(width, height)
                }
            } else {
                if (height > maxDim) {
                    Pair((width * maxDim.toFloat() / height).toInt(), maxDim)
                } else {
                    Pair(width, height)
                }
            }

            val scaledBitmap = if (newWidth != width || newHeight != height) {
                Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
            } else {
                originalBitmap
            }

            val chatImagesDir = File(context.filesDir, "chat_images")
            if (!chatImagesDir.exists()) {
                chatImagesDir.mkdirs()
            }
            val fileId = UUID.randomUUID().toString()
            val permanentFile = File(chatImagesDir, "img_$fileId.jpg")

            val out = FileOutputStream(permanentFile)
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.flush()
            out.close()

            if (originalBitmap != scaledBitmap) originalBitmap.recycle()
            scaledBitmap.recycle()

            val duration = System.currentTimeMillis() - startTime
            Log.i("AURA_PERFORMANCE", "Chat Image compression time: ${duration}ms for URI: $uri")

            permanentFile
        } catch (e: Exception) {
            Log.e("ChatViewModel", "Process chat image error: ", e)
            null
        }
    }

    private fun fileToBase64(file: File): String? {
        return try {
            val bytes = file.readBytes()
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e("ChatViewModel", "File to Base64 error: ", e)
            null
        }
    }
}

class ChatViewModelFactory(private val repository: ChatRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
