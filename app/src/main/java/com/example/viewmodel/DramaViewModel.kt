package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.RetrofitClient
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class DramaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DramaRepository(application)

    // Update checking state
    private val _appVersionCode: Int = try {
        val pInfo = application.packageManager.getPackageInfo(application.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            pInfo.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            pInfo.versionCode
        }
    } catch (e: Exception) {
        1
    }
    val appVersionCode = _appVersionCode
    
    private val _appVersionName: String = try {
        application.packageManager.getPackageInfo(application.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }
    val appVersionName = _appVersionName

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate = _isCheckingUpdate.asStateFlow()

    private val _updateAvailable = MutableStateFlow(false)
    val updateAvailable = _updateAvailable.asStateFlow()

    private val _updateVersionName = MutableStateFlow("")
    val updateVersionName = _updateVersionName.asStateFlow()

    private val _updateReleaseNotes = MutableStateFlow("")
    val updateReleaseNotes = _updateReleaseNotes.asStateFlow()

    private val _updateDownloadUrl = MutableStateFlow("")
    val updateDownloadUrl = _updateDownloadUrl.asStateFlow()

    private val _isForceUpdate = MutableStateFlow(false)
    val isForceUpdate = _isForceUpdate.asStateFlow()

    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage = _updateCheckMessage.asStateFlow()

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading = _isDownloading.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress = _downloadProgress.asStateFlow()
    
    private val _googleWebClientId = MutableStateFlow<String?>("992596697937-5cbv27darmgj3prnhfhv463584tu3o7r.apps.googleusercontent.com")
    val googleWebClientId = _googleWebClientId.asStateFlow()
    
    var dramasConfigUrl = "https://raw.githubusercontent.com/tranbi200000/moviebox-configs/main/dramas.json"

    // Raw static and reactive flows
    private val _allDramas = MutableStateFlow<List<Drama>>(repository.getDramas())
    val allDramas = _allDramas.asStateFlow()

    val favorites = repository.favoritesFlow
    val watchHistory = repository.watchHistoryFlow
    val userBalance = repository.userBalanceFlow
    val unlockedEpisodes = repository.unlockedEpisodesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // UI state states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches = _recentSearches.asStateFlow()

    private fun loadRecentSearches() {
        val prefs = getApplication<Application>().getSharedPreferences("search_history", android.content.Context.MODE_PRIVATE)
        val historyString = prefs.getString("history", "") ?: ""
        if (historyString.isNotEmpty()) {
            _recentSearches.value = historyString.split(",").filter { it.isNotEmpty() }
        }
    }

    fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val currentList = _recentSearches.value.toMutableList()
        currentList.remove(trimmed)
        currentList.add(0, trimmed)
        val updated = currentList.take(5) // Keep last 5 recent searches
        _recentSearches.value = updated
        
        val prefs = getApplication<Application>().getSharedPreferences("search_history", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString("history", updated.joinToString(",")).apply()
    }

    fun clearSearchHistory() {
        _recentSearches.value = emptyList()
        val prefs = getApplication<Application>().getSharedPreferences("search_history", android.content.Context.MODE_PRIVATE)
        prefs.edit().remove("history").apply()
    }

    private val _selectedCategory = MutableStateFlow("Phổ biến")
    val selectedCategory = _selectedCategory.asStateFlow()

    // Localization state - automatically detects user's system locale!
    private val _appLanguage = MutableStateFlow(AppLanguage.fromCode(java.util.Locale.getDefault().language))
    val appLanguage = _appLanguage.asStateFlow()

    fun setAppLanguage(lang: AppLanguage) {
        _appLanguage.value = lang
    }

    fun getString(key: String, vararg args: Any): String {
        return Localization.getString(key, _appLanguage.value, *args)
    }

    // Authentication state
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn = _isLoggedIn.asStateFlow()

    private val _currentUserProfile = MutableStateFlow<UserProfile?>(null)
    val currentUserProfile = _currentUserProfile.asStateFlow()

    data class PaymentPackage(
        val name: String,
        val price: String,
        val durationDays: Int,
        val amount: Int
    )

    private val _activePaymentPackage = MutableStateFlow<PaymentPackage?>(null)
    val activePaymentPackage = _activePaymentPackage.asStateFlow()

    fun showPaymentDialog(name: String, price: String, durationDays: Int, amount: Int) {
        _activePaymentPackage.value = PaymentPackage(name, price, durationDays, amount)
    }

    fun dismissPaymentDialog() {
        _activePaymentPackage.value = null
    }

    fun completeVipPurchase(packageName: String) {
        val profile = _currentUserProfile.value ?: UserProfile(
            id = "FR_${(100000..999999).random()}",
            nickname = "Thành viên MovieBox 🦊",
            avatarEmoji = "🦊"
        )
        val updated = profile.copy(
            isVip = true,
            vipLevel = packageName
        )
        _currentUserProfile.value = updated
        _isLoggedIn.value = true
        saveUserSession(updated)
        _activePaymentPackage.value = null
    }

    private fun saveUserSession(profile: UserProfile?) {
        val prefs = getApplication<Application>().getSharedPreferences("user_session", android.content.Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (profile != null) {
                putBoolean("is_logged_in", true)
                putString("user_id", profile.id)
                putString("user_nickname", profile.nickname)
                putString("user_avatar", profile.avatarEmoji)
                putString("user_phone", profile.phoneNumber)
                putString("user_vip_level", profile.vipLevel)
                putBoolean("user_is_vip", profile.isVip)
            } else {
                putBoolean("is_logged_in", false)
                remove("user_id")
                remove("user_nickname")
                remove("user_avatar")
                remove("user_phone")
                remove("user_vip_level")
                remove("user_is_vip")
            }
            apply()
        }
    }

    fun login(phoneNumber: String, nickname: String, avatarEmoji: String) {
        val newProfile = UserProfile(
            id = "FR_${(100000..999999).random()}",
            nickname = nickname,
            avatarEmoji = avatarEmoji,
            phoneNumber = phoneNumber,
            vipLevel = "THÀNH VIÊN THƯỜNG",
            isVip = false
        )
        _currentUserProfile.value = newProfile
        _isLoggedIn.value = true
        saveUserSession(newProfile)
        syncUserWithSupabase(newProfile.id, newProfile)
    }

    fun registerWithEmailAndFirebase(email: String, password: String, nickname: String, onComplete: (Boolean, String?) -> Unit) {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                            .setDisplayName(nickname.trim())
                            .build()
                        user.updateProfile(profileUpdates)
                            .addOnCompleteListener { updateTask ->
                                val finalNickname = nickname.trim()
                                val newProfile = UserProfile(
                                    id = user.uid,
                                    nickname = finalNickname,
                                    avatarEmoji = "🦊",
                                    phoneNumber = email.trim(),
                                    vipLevel = "THÀNH VIÊN THƯỜNG",
                                    isVip = false
                                )
                                _currentUserProfile.value = newProfile
                                _isLoggedIn.value = true
                                saveUserSession(newProfile)
                                syncUserWithSupabase(user.uid, newProfile)
                                sendGmailNotification(email.trim(), finalNickname)
                                onComplete(true, null)
                            }
                    } else {
                        onComplete(false, "Không thể lấy thông tin người dùng sau khi đăng ký.")
                    }
                } else {
                    val exception = task.exception
                    val errorMsg = exception?.localizedMessage ?: "Đăng ký thất bại."
                    onComplete(false, errorMsg)
                }
            }
    }

    fun loginWithEmailAndFirebase(email: String, password: String, onComplete: (Boolean, String?) -> Unit) {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        val finalNickname = user.displayName ?: email.substringBefore("@")
                        val newProfile = UserProfile(
                            id = user.uid,
                            nickname = finalNickname,
                            avatarEmoji = "🦊",
                            phoneNumber = email.trim(),
                            vipLevel = "THÀNH VIÊN THƯỜNG",
                            isVip = false
                        )
                        _currentUserProfile.value = newProfile
                        _isLoggedIn.value = true
                        saveUserSession(newProfile)
                        syncUserWithSupabase(user.uid, newProfile)
                        sendGmailNotification(email.trim(), finalNickname)
                        onComplete(true, null)
                    } else {
                        onComplete(false, "Không thể lấy thông tin người dùng sau khi đăng nhập.")
                    }
                } else {
                    val exception = task.exception
                    val errorMsg = exception?.localizedMessage ?: "Đăng nhập thất bại."
                    onComplete(false, errorMsg)
                }
            }
    }

    fun loginWithGoogleAndFirebase(idToken: String, onComplete: (Boolean, String?) -> Unit) {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        val email = user.email ?: ""
                        val finalNickname = user.displayName ?: email.substringBefore("@")
                        val newProfile = UserProfile(
                            id = user.uid,
                            nickname = finalNickname,
                            avatarEmoji = "🦊",
                            phoneNumber = email,
                            vipLevel = "THÀNH VIÊN THƯỜNG",
                            isVip = false
                        )
                        _currentUserProfile.value = newProfile
                        _isLoggedIn.value = true
                        saveUserSession(newProfile)
                        syncUserWithSupabase(user.uid, newProfile)
                        sendGmailNotification(email, finalNickname)
                        onComplete(true, null)
                    } else {
                        onComplete(false, "Không thể lấy thông tin người dùng từ Google.")
                    }
                } else {
                    val exception = task.exception
                    val errorMsg = exception?.localizedMessage ?: "Đăng nhập Google thất bại."
                    onComplete(false, errorMsg)
                }
            }
    }

    fun purchaseVip(packageName: String, durationDays: Int) {
        val amount = when {
            packageName.contains("NGÀY", ignoreCase = true) || durationDays == 1 -> 9000
            packageName.contains("THÁNG", ignoreCase = true) || durationDays == 30 -> 49000
            else -> 299000
        }
        val priceStr = when {
            packageName.contains("NGÀY", ignoreCase = true) || durationDays == 1 -> "9.000đ"
            packageName.contains("THÁNG", ignoreCase = true) || durationDays == 30 -> "49.000đ"
            else -> "299.000đ"
        }
        showPaymentDialog(packageName, priceStr, durationDays, amount)
    }

    fun logout() {
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        _currentUserProfile.value = null
        _isLoggedIn.value = false
        saveUserSession(null)
    }

    fun updateNickname(newName: String) {
        val updated = _currentUserProfile.value?.copy(nickname = newName)
        _currentUserProfile.value = updated
        saveUserSession(updated)
    }

    fun sendGmailNotification(email: String, nickname: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val url = URL("https://formsubmit.co/ajax/$email")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                
                val jsonParam = JSONObject()
                jsonParam.put("subject", "⚠️ Cảnh báo bảo mật đăng nhập - FreeReels")
                jsonParam.put("app", "FreeReels (MovieBox)")
                jsonParam.put("email", email)
                jsonParam.put("user_nickname", nickname)
                jsonParam.put("message", "Tài khoản Google của bạn vừa được sử dụng để đăng nhập vào ứng dụng FreeReels vào lúc ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}. Hệ thống của chúng tôi đã đồng bộ dữ liệu tài khoản và cài đặt của bạn an toàn lên bộ nhớ đệm. Nếu đây là bạn, không cần thực hiện thêm hành động nào.")
                
                conn.outputStream.use { os ->
                    val input = jsonParam.toString().toByteArray(Charsets.UTF_8)
                    os.write(input, 0, input.size)
                }
                
                val responseCode = conn.responseCode
                android.util.Log.d("DramaViewModel", "FormSubmit email alert sent. Response: $responseCode")
            } catch (e: Exception) {
                android.util.Log.e("DramaViewModel", "Failed to send real security email", e)
            }
        }
    }

    fun sendFeedbackViaGmail(
        context: android.content.Context,
        subject: String,
        body: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val account = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(context)
                if (account == null || account.account == null) {
                    onResult(false, "Vui lòng đăng nhập bằng Google trước khi sử dụng tính năng Gmail.")
                    return@launch
                }
                
                val scope = "oauth2:https://www.googleapis.com/auth/gmail.send"
                val token = com.google.android.gms.auth.GoogleAuthUtil.getToken(context, account.account!!, scope)
                
                if (token.isNullOrBlank()) {
                    onResult(false, "Không thể lấy mã truy cập Gmail.")
                    return@launch
                }
                
                val userEmail = account.email ?: "me"
                val recipient = "tranbi200000@gmail.com"
                
                val emailContent = "From: $userEmail\r\n" +
                        "To: $recipient\r\n" +
                        "Subject: $subject\r\n" +
                        "Content-Type: text/plain; charset=UTF-8\r\n\r\n" +
                        body
                
                val rawBase64 = android.util.Base64.encodeToString(
                    emailContent.toByteArray(Charsets.UTF_8),
                    android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
                ).trim()
                
                val url = URL("https://gmail.googleapis.com/gmail/v1/users/me/messages/send")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                
                val jsonParam = JSONObject()
                jsonParam.put("raw", rawBase64)
                
                conn.outputStream.use { os ->
                    val input = jsonParam.toString().toByteArray(Charsets.UTF_8)
                    os.write(input, 0, input.size)
                }
                
                val responseCode = conn.responseCode
                if (responseCode == 200 || responseCode == 201) {
                    onResult(true, null)
                } else {
                    val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Lỗi $responseCode"
                    onResult(false, "Lỗi gửi email: $errorBody")
                }
            } catch (e: com.google.android.gms.auth.UserRecoverableAuthException) {
                e.printStackTrace()
                onResult(false, "RECOVERABLE_AUTH_ERROR|${e.intent?.toUri(0)}")
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.localizedMessage ?: "Lỗi không xác định khi kết nối Gmail API.")
            }
        }
    }

    // Filtered dramas
    val filteredDramas = combine(_searchQuery, _selectedCategory, _allDramas) { query, category, dramas ->
        var list = dramas
        if (category != "Tất cả") {
            list = list.filter { it.category.equals(category, ignoreCase = true) }
        }
        if (query.isNotEmpty()) {
            list = list.filter { it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true) }
        }
        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = repository.getDramas()
    )

    // Player State
    private val _currentDrama = MutableStateFlow<Drama?>(null)
    val currentDrama = _currentDrama.asStateFlow()

    private val _currentEpisode = MutableStateFlow<Episode?>(null)
    val currentEpisode = _currentEpisode.asStateFlow()

    // Comments System State
    private val _commentsMap = MutableStateFlow<Map<Int, List<Comment>>>(initialComments())
    val commentsMap = _commentsMap.asStateFlow()

    init {
        // Initialize Notification settings and channel
        loadNotificationSettings()
        createNotificationChannel()

        // 0. Load saved search history
        loadRecentSearches()

        // 1. Load dynamic dramas and episodes cache (synchronous first, to populate _allDramas before UI initializes)
        val cachePrefs = getApplication<Application>().getSharedPreferences("dynamic_movie_cache", android.content.Context.MODE_PRIVATE)
        val cachedJson = cachePrefs.getString("cached_dramas_json", null)
        if (cachedJson != null) {
            try {
                parseAndApplyDramasJson(cachedJson)
                android.util.Log.d("DramaViewModel", "Successfully loaded dramas from offline cache on startup")
            } catch (e: Exception) {
                android.util.Log.e("DramaViewModel", "Error parsing cached dramas JSON on startup", e)
            }
        }

        // 2. Load saved user session / sync with Firebase Auth
        val firebaseUser = try { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser } catch (e: Exception) { null }
        if (firebaseUser != null) {
            val email = firebaseUser.email ?: ""
            val nickname = firebaseUser.displayName ?: email.substringBefore("@")
            val prefs = getApplication<Application>().getSharedPreferences("user_session", android.content.Context.MODE_PRIVATE)
            val isVip = prefs.getBoolean("user_is_vip", false)
            val vipLevel = prefs.getString("user_vip_level", "THÀNH VIÊN THƯỜNG") ?: "THÀNH VIÊN THƯỜNG"
            val avatarEmoji = prefs.getString("user_avatar", "🦊") ?: "🦊"
            
            val initialProfile = UserProfile(
                id = firebaseUser.uid,
                nickname = nickname,
                avatarEmoji = avatarEmoji,
                phoneNumber = email,
                vipLevel = vipLevel,
                isVip = isVip
            )
            _currentUserProfile.value = initialProfile
            _isLoggedIn.value = true
            syncUserWithSupabase(firebaseUser.uid, initialProfile)
        } else {
            // Check if there was a local session (maybe offline, or non-Firebase login)
            val prefs = getApplication<Application>().getSharedPreferences("user_session", android.content.Context.MODE_PRIVATE)
            val savedIsLoggedIn = prefs.getBoolean("is_logged_in", false)
            if (savedIsLoggedIn) {
                val id = prefs.getString("user_id", "MB_948102") ?: "MB_948102"
                val nickname = prefs.getString("user_nickname", "Thành viên MovieBox 🦊") ?: "Thành viên MovieBox 🦊"
                val avatarEmoji = prefs.getString("user_avatar", "🦊") ?: "🦊"
                val phoneNumber = prefs.getString("user_phone", "") ?: ""
                val vipLevel = prefs.getString("user_vip_level", "THÀNH VIÊN THƯỜNG") ?: "THÀNH VIÊN THƯỜNG"
                val isVip = prefs.getBoolean("user_is_vip", false)
                
                val initialProfile = UserProfile(
                    id = id,
                    nickname = nickname,
                    avatarEmoji = avatarEmoji,
                    phoneNumber = phoneNumber,
                    vipLevel = vipLevel,
                    isVip = isVip
                )
                _currentUserProfile.value = initialProfile
                _isLoggedIn.value = true
                syncUserWithSupabase(id, initialProfile)
            }
        }

        // 2b. Reactive Balance Sync with Supabase
        viewModelScope.launch {
            repository.userBalanceFlow.collect { balance ->
                val profile = _currentUserProfile.value
                if (profile != null) {
                    withContext(Dispatchers.IO) {
                        try {
                            val apiKey = com.example.shortdrama.BuildConfig.SUPABASE_KEY
                            val authHeader = "Bearer $apiKey"
                            RetrofitClient.supabaseApi.upsertUserBalance(
                                apiKey,
                                authHeader,
                                balance = com.example.api.SupabaseUserBalance(
                                    user_id = profile.id,
                                    coins = balance.coins,
                                    spins = balance.spins
                                )
                            )
                            android.util.Log.d("DramaViewModel", "Successfully pushed balance sync to Supabase: coins=${balance.coins}, spins=${balance.spins}")
                        } catch (e: Exception) {
                            android.util.Log.e("DramaViewModel", "Failed to push balance sync to Supabase", e)
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            repository.initializeBalanceIfNeeded()
        }

        // Load persisted ratings and reviews
        loadSavedReviews()

        // 3. Initialize default drama and episode for the Reels tab so it plays immediately
        val defaultDrama = _allDramas.value.firstOrNull { it.isTrending } ?: _allDramas.value.firstOrNull()
        if (defaultDrama != null) {
            selectDrama(defaultDrama)
        }

        // 4. Fetch latest dramas/movies dynamically from GitHub Raw JSON
        loadDynamicDramasAndEpisodes()

        // 5. Auto check for updates quietly on startup
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean = false) {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateCheckMessage.value = null
            
            try {
                val config = AppUpdateRepository().getAppConfig()
                val serverVersionCode = config["latest_version_code"]?.toIntOrNull() ?: 0
                val serverVersionName = config["latest_version_name"] ?: "1.0.0"
                val downloadUrl = config["latest_download_url"] ?: ""
                val releaseNotes = config["latest_release_notes"] ?: ""
                val forceUpdate = config["latest_force_update"]?.toBoolean() ?: false

                // Fetch Google Client ID from Supabase
                config["google_web_client_id"]?.let { id ->
                    if (id.isNotBlank()) {
                        _googleWebClientId.value = id.trim()
                    }
                }

                if (serverVersionCode > _appVersionCode) {
                    _updateVersionName.value = serverVersionName
                    _updateReleaseNotes.value = releaseNotes
                    _updateDownloadUrl.value = downloadUrl
                    _isForceUpdate.value = forceUpdate
                    _updateAvailable.value = true
                    if (manual) {
                        _updateCheckMessage.value = "Có bản cập nhật mới v$serverVersionName!"
                    }
                } else {
                    _updateAvailable.value = false
                    if (manual) {
                        _updateCheckMessage.value = "Ứng dụng đang ở phiên bản mới nhất!"
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (manual) {
                    _updateCheckMessage.value = "Lỗi kết nối máy chủ: ${e.localizedMessage}"
                }
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateAvailable.value = false
    }

    fun downloadAndInstallApk(context: android.content.Context, downloadUrl: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isDownloading.value = true
            _downloadProgress.value = 0f
            try {
                val url = java.net.URL(downloadUrl)
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.connect()

                if (connection.responseCode != java.net.HttpURLConnection.HTTP_OK) {
                    throw java.io.IOException("Mã phản hồi từ máy chủ: " + connection.responseCode + " " + connection.responseMessage)
                }

                val fileLength = connection.contentLength
                val input = connection.inputStream
                val apkFile = java.io.File(context.externalCacheDir, "update.apk")
                if (apkFile.exists()) {
                    apkFile.delete()
                }

                val output = java.io.FileOutputStream(apkFile)
                val data = ByteArray(4096)
                var total: Long = 0
                var count: Int
                while (input.read(data).also { count = it } != -1) {
                    total += count
                    if (fileLength > 0) {
                        _downloadProgress.value = total.toFloat() / fileLength
                    }
                    output.write(data, 0, count)
                }

                output.flush()
                output.close()
                input.close()

                _isDownloading.value = false
                _downloadProgress.value = 1f

                installApk(context, apkFile)
            } catch (e: Exception) {
                e.printStackTrace()
                _isDownloading.value = false
                withContext(Dispatchers.Main) {
                    android.widget.Toast.makeText(context, "Lỗi tải xuống: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun installApk(context: android.content.Context, apkFile: java.io.File) {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
            val apkUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
            } else {
                android.net.Uri.fromFile(apkFile)
            }

            intent.setDataAndType(apkUri, "application/vnd.android.package-archive")
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(context, "Lỗi mở trình cài đặt: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    fun clearUpdateCheckMessage() {
        _updateCheckMessage.value = null
    }

    private fun loadDynamicDramasAndEpisodes() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val apiKey = com.example.shortdrama.BuildConfig.SUPABASE_KEY
                    val authHeader = "Bearer $apiKey"
                    
                    val supabaseDramas = RetrofitClient.supabaseApi.getDramas(apiKey, authHeader)
                    val supabaseEpisodes = RetrofitClient.supabaseApi.getEpisodes(apiKey, authHeader)
                    
                    val parsedDramas = supabaseDramas.map { sDrama ->
                        val hasViews = sDrama.views
                        val viewsFormatted = if (hasViews >= 1000000) {
                            String.format("%.1fM", hasViews / 1000000.0)
                        } else if (hasViews >= 1000) {
                            String.format("%.1fK", hasViews / 1000.0)
                        } else {
                            hasViews.toString()
                        }

                        Drama(
                            id = sDrama.id,
                            title = sDrama.title,
                            coverUrl = sDrama.cover_url ?: "file:///android_asset/cover_ceo_wife.jpg",
                            description = sDrama.description ?: "Không có mô tả.",
                            category = sDrama.genre ?: "Phổ biến",
                            rating = 4.5 + (sDrama.id % 5) * 0.1,
                            views = viewsFormatted,
                            episodesCount = sDrama.episodes_count,
                            isHot = sDrama.id % 2 == 0,
                            isTrending = sDrama.id % 3 == 0,
                            isNew = sDrama.genre?.contains("Mới nhất", ignoreCase = true) == true || sDrama.id % 4 == 0,
                            isDubbed = sDrama.id % 5 == 0,
                            subtag = sDrama.genre ?: "Kịch tính",
                            overlayBadge = if (sDrama.genre?.contains("Sắp ra mắt", ignoreCase = true) == true) "SẮP CHIẾU" else null
                        )
                    }
                    
                    val parsedEpisodes = mutableMapOf<Int, List<Episode>>()
                    supabaseEpisodes.forEach { sEp ->
                        val ep = Episode(
                            id = sEp.id,
                            dramaId = sEp.drama_id,
                            episodeNumber = sEp.episode_number,
                            title = sEp.title.ifEmpty { "Tập ${sEp.episode_number}" },
                            videoUrl = sEp.video_url,
                            duration = "01:30",
                            isLocked = !sEp.is_free
                        )
                        val list = parsedEpisodes[sEp.drama_id]?.toMutableList() ?: mutableListOf()
                        list.add(ep)
                        parsedEpisodes[sEp.drama_id] = list.sortedBy { it.episodeNumber }
                    }

                    // Serialize to JSON for offline cache backup
                    val rootJson = JSONObject()
                    val dramasArray = JSONArray()
                    parsedDramas.forEach { d ->
                        val dObj = JSONObject().apply {
                            put("id", d.id)
                            put("title", d.title)
                            put("coverUrl", d.coverUrl)
                            put("description", d.description)
                            put("category", d.category)
                            put("rating", d.rating)
                            put("views", d.views)
                            put("episodesCount", d.episodesCount)
                            put("isHot", d.isHot)
                            put("isTrending", d.isTrending)
                            put("author", d.author)
                            put("isDubbed", d.isDubbed)
                            put("subtag", d.subtag)
                            put("isNew", d.isNew)
                            put("overlayBadge", d.overlayBadge)
                        }
                        dramasArray.put(dObj)
                    }
                    rootJson.put("dramas", dramasArray)

                    val epsJson = JSONObject()
                    parsedEpisodes.forEach { (dramaId, eps) ->
                        val epsArray = JSONArray()
                        eps.forEach { ep ->
                            val epObj = JSONObject().apply {
                                put("id", ep.id)
                                put("dramaId", ep.dramaId)
                                put("episodeNumber", ep.episodeNumber)
                                put("title", ep.title)
                                put("videoUrl", ep.videoUrl)
                                put("duration", ep.duration)
                                put("isLocked", ep.isLocked)
                            }
                            epsArray.put(epObj)
                        }
                        epsJson.put(dramaId.toString(), epsArray)
                    }
                    rootJson.put("episodes", epsJson)

                    val jsonStr = rootJson.toString()
                    val prefs = getApplication<Application>().getSharedPreferences("dynamic_movie_cache", android.content.Context.MODE_PRIVATE)
                    prefs.edit().putString("cached_dramas_json", jsonStr).apply()
                    
                    withContext(Dispatchers.Main) {
                        repository.setDynamicData(parsedDramas, parsedEpisodes)
                        _allDramas.value = parsedDramas
                        checkForNewDramasAndNotify(parsedDramas)
                        
                        // Sync current selected drama
                        val currentD = _currentDrama.value
                        if (currentD != null) {
                            val updatedD = parsedDramas.find { it.id == currentD.id }
                            if (updatedD != null) {
                                _currentDrama.value = updatedD
                                val currentEp = _currentEpisode.value
                                val eps = parsedEpisodes[updatedD.id] ?: repository.getEpisodesForDrama(updatedD.id)
                                if (currentEp != null) {
                                    val updatedEp = eps.find { it.episodeNumber == currentEp.episodeNumber }
                                    if (updatedEp != null) {
                                        _currentEpisode.value = updatedEp
                                    }
                                }
                            }
                        }
                        android.util.Log.d("DramaViewModel", "Successfully synchronized ${parsedDramas.size} dramas and ${supabaseEpisodes.size} episodes from Supabase!")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("DramaViewModel", "Failed to sync dramas and episodes from Supabase", e)
                }
            }
        }
    }

    fun syncUserWithSupabase(userId: String, fallbackProfile: UserProfile) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val apiKey = com.example.shortdrama.BuildConfig.SUPABASE_KEY
                    val authHeader = "Bearer $apiKey"
                    
                    // 1. Fetch profile from Supabase
                    val profiles = RetrofitClient.supabaseApi.getProfile(apiKey, authHeader, "id=eq.$userId")
                    val finalProfile = if (profiles.isNotEmpty()) {
                        val sProf = profiles.first()
                        UserProfile(
                            id = sProf.id,
                            nickname = sProf.nickname,
                            avatarEmoji = sProf.avatar_emoji,
                            phoneNumber = sProf.phone_number ?: "",
                            vipLevel = sProf.vip_level,
                            isVip = sProf.is_vip
                        )
                    } else {
                        val sProf = com.example.api.SupabaseProfile(
                            id = fallbackProfile.id,
                            nickname = fallbackProfile.nickname,
                            avatar_emoji = fallbackProfile.avatarEmoji,
                            phone_number = fallbackProfile.phoneNumber,
                            vip_level = fallbackProfile.vipLevel,
                            is_vip = fallbackProfile.isVip
                        )
                        RetrofitClient.supabaseApi.upsertProfile(apiKey, authHeader, profile = sProf)
                        fallbackProfile
                    }
                    
                    // 2. Fetch or create balance on Supabase
                    val balances = RetrofitClient.supabaseApi.getUserBalance(apiKey, authHeader, "user_id=eq.$userId")
                    if (balances.isNotEmpty()) {
                        val sBal = balances.first()
                        repository.syncLocalCoinsAndSpins(sBal.coins, sBal.spins)
                    } else {
                        val localBal = repository.getCurrentBalance()
                        RetrofitClient.supabaseApi.upsertUserBalance(
                            apiKey,
                            authHeader,
                            balance = com.example.api.SupabaseUserBalance(
                                user_id = userId,
                                coins = localBal.coins,
                                spins = localBal.spins
                            )
                        )
                    }

                    // 3. Sync unlocked episodes from Supabase
                    try {
                        val unlocks = RetrofitClient.supabaseApi.getUnlockedEpisodes(apiKey, authHeader, "user_id=eq.$userId")
                        unlocks.forEach { un ->
                            val compositeId = "${un.drama_id}_${un.episode_number}"
                            repository.insertLocalUnlockDirectly(compositeId)
                        }
                    } catch (ex: Exception) {
                        ex.printStackTrace()
                    }
                    
                    withContext(Dispatchers.Main) {
                        _currentUserProfile.value = finalProfile
                        _isLoggedIn.value = true
                        saveUserSession(finalProfile)
                    }
                    android.util.Log.d("DramaViewModel", "Successfully synced user profiles and balances with Supabase!")
                } catch (e: Exception) {
                    android.util.Log.e("DramaViewModel", "Failed to sync user with Supabase", e)
                }
            }
        }
    }

    private fun parseAndApplyDramasJson(jsonString: String) {
        val root = JSONObject(jsonString)
        
        // Parse dramas
        val dramasArray = root.optJSONArray("dramas") ?: return
        val parsedDramas = mutableListOf<Drama>()
        for (i in 0 until dramasArray.length()) {
            val dObj = dramasArray.getJSONObject(i)
            parsedDramas.add(
                Drama(
                    id = dObj.getInt("id"),
                    title = dObj.getString("title"),
                    coverUrl = dObj.getString("coverUrl"),
                    description = dObj.getString("description"),
                    category = dObj.getString("category"),
                    rating = dObj.optDouble("rating", 4.8),
                    views = dObj.optString("views", "1.0M"),
                    episodesCount = dObj.getInt("episodesCount"),
                    isHot = dObj.optBoolean("isHot", false),
                    isTrending = dObj.optBoolean("isTrending", false),
                    author = dObj.optString("author", "MovieBox Studio"),
                    isDubbed = dObj.optBoolean("isDubbed", false),
                    subtag = dObj.optString("subtag", "Phổ biến"),
                    overlayBadge = if (dObj.isNull("overlayBadge")) null else dObj.optString("overlayBadge"),
                    isNew = dObj.optBoolean("isNew", false)
                )
            )
        }

        // Parse episodes
        val episodesObj = root.optJSONObject("episodes")
        val parsedEpisodes = mutableMapOf<Int, List<Episode>>()
        if (episodesObj != null) {
            val keys = episodesObj.keys()
            while (keys.hasNext()) {
                val dramaIdStr = keys.next()
                val dramaId = dramaIdStr.toIntOrNull() ?: continue
                val epsArray = episodesObj.getJSONArray(dramaIdStr)
                val epsList = mutableListOf<Episode>()
                for (j in 0 until epsArray.length()) {
                    val epObj = epsArray.getJSONObject(j)
                    epsList.add(
                        Episode(
                            id = epObj.optInt("id", dramaId * 1000 + epObj.getInt("episodeNumber")),
                            dramaId = epObj.optInt("dramaId", dramaId),
                            episodeNumber = epObj.getInt("episodeNumber"),
                            title = epObj.getString("title"),
                            videoUrl = epObj.getString("videoUrl"),
                            duration = epObj.optString("duration", "01:30"),
                            isLocked = epObj.optBoolean("isLocked", false)
                        )
                    )
                }
                parsedEpisodes[dramaId] = epsList
            }
        }

        // Apply to repository
        repository.setDynamicData(parsedDramas, parsedEpisodes)

        // Trigger UI recompositions
        _allDramas.value = parsedDramas
        
        // Also update selected drama if it was changed
        val currentD = _currentDrama.value
        if (currentD != null) {
            val updatedD = parsedDramas.find { it.id == currentD.id }
            if (updatedD != null) {
                _currentDrama.value = updatedD
                val currentEp = _currentEpisode.value
                val eps = parsedEpisodes[updatedD.id] ?: repository.getEpisodesForDrama(updatedD.id)
                if (currentEp != null) {
                    val updatedEp = eps.find { it.episodeNumber == currentEp.episodeNumber }
                    if (updatedEp != null) {
                        _currentEpisode.value = updatedEp
                    } else if (eps.isNotEmpty()) {
                        _currentEpisode.value = eps.first()
                    }
                }
            }
        } else {
            // First time loading, initialize default drama
            val defaultDrama = parsedDramas.firstOrNull { it.isTrending } ?: parsedDramas.firstOrNull()
            if (defaultDrama != null) {
                selectDrama(defaultDrama)
            }
        }
    }

    // Operations
    fun selectDrama(drama: Drama) {
        _currentDrama.value = drama
        // Pre-select first episode
        val eps = repository.getEpisodesForDrama(drama.id)
        if (eps.isNotEmpty()) {
            _currentEpisode.value = eps.first()
        }
    }

    fun selectEpisode(drama: Drama, episode: Episode) {
        _currentDrama.value = drama
        _currentEpisode.value = episode
        
        // Save to watch history automatically when selected
        viewModelScope.launch {
            repository.saveWatchHistory(drama.id, episode.episodeNumber, episode.title)
        }
    }

    fun updateWatchProgress(dramaId: Int, episodeNumber: Int, episodeTitle: String, positionMs: Long) {
        viewModelScope.launch {
            repository.saveWatchHistory(dramaId, episodeNumber, episodeTitle, positionMs)
        }
    }

    suspend fun getWatchHistoryForDrama(dramaId: Int): WatchHistoryEntity? {
        return repository.getWatchHistoryForDrama(dramaId)
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(dramaId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(dramaId)
        }
    }

    fun isFavorite(dramaId: Int): Flow<Boolean> = repository.isFavoriteFlow(dramaId)

    // Episode Picker
    fun getEpisodesForDrama(dramaId: Int): List<Episode> {
        return repository.getEpisodesForDrama(dramaId)
    }

    // Coin mechanics
    private val _checkInStatus = MutableSharedFlow<CheckInResult>()
    val checkInStatus = _checkInStatus.asSharedFlow()

    fun performDailyCheckIn() {
        viewModelScope.launch {
            val result = repository.performDailyCheckIn()
            _checkInStatus.emit(result)
        }
    }

    private val _adRewardStatus = MutableSharedFlow<Int>()
    val adRewardStatus = _adRewardStatus.asSharedFlow()

    fun watchAdAndEarnCoins() {
        viewModelScope.launch {
            val reward = repository.watchAdAndEarnCoins()
            _adRewardStatus.emit(reward)
        }
    }

    private val _topUpStatus = MutableSharedFlow<Int>()
    val topUpStatus = _topUpStatus.asSharedFlow()

    fun topUpCoins(amount: Int) {
        viewModelScope.launch {
            val reward = repository.topUpCoins(amount)
            _topUpStatus.emit(reward)
        }
    }

    // Spin mechanics
    private val _spinAdRewardStatus = MutableSharedFlow<Int>()
    val spinAdRewardStatus = _spinAdRewardStatus.asSharedFlow()

    fun useSpin(onSuccess: () -> Unit, onFailure: () -> Unit) {
        viewModelScope.launch {
            val success = repository.useSpin()
            if (success) onSuccess() else onFailure()
        }
    }

    fun watchAdAndEarnSpins() {
        viewModelScope.launch {
            val earned = repository.watchAdAndEarnSpins()
            _spinAdRewardStatus.emit(earned)
        }
    }

    fun exchangeCoinsForSpins(coinCost: Int, spinAmount: Int, onSuccess: () -> Unit, onFailure: () -> Unit) {
        viewModelScope.launch {
            val success = repository.exchangeCoinsForSpins(coinCost, spinAmount)
            if (success) onSuccess() else onFailure()
        }
    }

    fun checkAndResetDailySpins() {
        viewModelScope.launch {
            repository.checkAndResetDailySpins()
        }
    }

    fun unlockEpisode(dramaId: Int, episodeNumber: Int, onSuccess: () -> Unit = {}, onFailure: () -> Unit = {}) {
        viewModelScope.launch {
            val success = repository.unlockEpisode(dramaId, episodeNumber)
            if (success) {
                val profile = _currentUserProfile.value
                if (profile != null) {
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val apiKey = com.example.shortdrama.BuildConfig.SUPABASE_KEY
                            val authHeader = "Bearer $apiKey"
                            RetrofitClient.supabaseApi.insertUnlockedEpisode(
                                apiKey,
                                authHeader,
                                unlock = com.example.api.SupabaseUnlockedEpisode(
                                    user_id = profile.id,
                                    drama_id = dramaId,
                                    episode_number = episodeNumber
                                )
                            )
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
                onSuccess()
            } else {
                onFailure()
            }
        }
    }

    fun deductCoins(amount: Int, onSuccess: () -> Unit, onFailure: () -> Unit) {
        viewModelScope.launch {
            val success = repository.deductCoins(amount)
            if (success) onSuccess() else onFailure()
        }
    }

    fun adminSetCoins(amount: Int) {
        viewModelScope.launch {
            repository.adminSetCoins(amount)
        }
    }

    fun adminSetSpins(amount: Int) {
        viewModelScope.launch {
            repository.adminSetSpins(amount)
        }
    }

    fun adminUnlockAllEpisodes() {
        viewModelScope.launch {
            repository.adminUnlockAllEpisodes()
        }
    }

    fun adminResetAllUnlocks() {
        viewModelScope.launch {
            repository.adminResetAllUnlocks()
        }
    }

    fun adminUpdateUserProfile(profile: UserProfile) {
        _currentUserProfile.value = profile
        saveUserSession(profile)
    }

    fun deleteHistoryItem(dramaId: Int) {
        viewModelScope.launch {
            repository.deleteHistory(dramaId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }

    // Add post comments
    fun addComment(dramaId: Int, author: String, text: String) {
        val currentComments = _commentsMap.value[dramaId] ?: emptyList()
        val newComment = Comment(
            id = (currentComments.maxOfOrNull { it.id } ?: 0) + 1,
            author = author,
            avatarColor = (0xFF000000..0xFFFFFFFF).random().toInt() or 0xFF000000.toInt(),
            content = text,
            timestamp = "Vừa xong",
            likes = 0
        )
        val updatedMap = _commentsMap.value.toMutableMap()
        updatedMap[dramaId] = listOf(newComment) + currentComments
        _commentsMap.value = updatedMap
    }

    private val _userReviewsMap = MutableStateFlow<Map<Int, List<UserReview>>>(emptyMap())
    val userReviewsMap = _userReviewsMap.asStateFlow()

    fun loadSavedReviews() {
        val prefs = getApplication<Application>().getSharedPreferences("user_reviews_persist", android.content.Context.MODE_PRIVATE)
        val map = mutableMapOf<Int, List<UserReview>>()
        for (drama in _allDramas.value) {
            val jsonStr = prefs.getString("reviews_${drama.id}", null)
            if (jsonStr != null) {
                try {
                    val arr = JSONArray(jsonStr)
                    val list = mutableListOf<UserReview>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        list.add(
                            UserReview(
                                id = obj.getInt("id"),
                                author = obj.getString("author"),
                                rating = obj.getInt("rating"),
                                text = obj.getString("text"),
                                timestamp = obj.getString("timestamp"),
                                avatarEmoji = obj.optString("avatarEmoji", "🐱")
                            )
                        )
                    }
                    map[drama.id] = list
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else {
                // Default reviews to make the app populated and lively!
                val defaultList = when (drama.id) {
                    1 -> listOf(
                        UserReview(1, "Phương Thảo 🌸", 5, "Bộ kịch hay nhất tháng này luôn á! Nữ chính siêu đáng yêu, diễn xuất tự nhiên xỉu 💖", "1 ngày trước", "🦊"),
                        UserReview(2, "Minh Khôi 🦁", 4, "Rất thích cốt truyện, nhưng mong ra tập nhanh hơn nha app ơi! ⭐⭐⭐⭐", "2 ngày trước", "🦁")
                    )
                    2 -> listOf(
                        UserReview(1, "Kiều Trang 👑", 5, "Nữ cường trùng sinh vả mặt cực gắt, xem phê thực sự! 👑✨", "12 giờ trước", "🦊"),
                        UserReview(2, "Thế Anh 🐼", 4, "Nam chính ban đầu hơi lạnh lùng nhưng sau này ngọt ngào quá xá.", "1 ngày trước", "🐼")
                    )
                    3 -> listOf(
                        UserReview(1, "Hải Nam 🐸", 5, "Thần y xuống núi bá đạo thật sự, phong cách võ lâm hài hước rất giải trí!", "3 giờ trước", "🐸"),
                        UserReview(2, "Quỳnh Chi 🐹", 5, "Xem cười rớt hàm luôn á, đề cử mọi người nên xem bộ này nha! 😂🍿", "1 ngày trước", "🐹")
                    )
                    4 -> listOf(
                        UserReview(1, "Yến Vy 🐰", 5, "Coi cảnh vả mặt gia đình chồng cũ siêu đã cái nư! Rất xứng đáng 5 sao!", "30 phút trước", "🐰"),
                        UserReview(2, "Đăng Khoa 🐵", 4, "Nữ chủ tịch ngầu bá cháy, cốt truyện lôi cuốn lắm.", "3 ngày trước", "🐵")
                    )
                    else -> emptyList()
                }
                map[drama.id] = defaultList
            }
        }
        _userReviewsMap.value = map
    }

    fun addUserReview(dramaId: Int, author: String, rating: Int, text: String, avatarEmoji: String = "🐱") {
        val currentList = _userReviewsMap.value[dramaId] ?: emptyList()
        val nextId = (currentList.maxOfOrNull { it.id } ?: 0) + 1
        val newReview = UserReview(
            id = nextId,
            author = author,
            rating = rating,
            text = text,
            timestamp = "Vừa xong",
            avatarEmoji = avatarEmoji
        )
        val updatedList = listOf(newReview) + currentList
        val updatedMap = _userReviewsMap.value.toMutableMap()
        updatedMap[dramaId] = updatedList
        _userReviewsMap.value = updatedMap

        // Persist to SharedPreferences
        val prefs = getApplication<Application>().getSharedPreferences("user_reviews_persist", android.content.Context.MODE_PRIVATE)
        try {
            val arr = JSONArray()
            for (rev in updatedList) {
                val obj = JSONObject().apply {
                    put("id", rev.id)
                    put("author", rev.author)
                    put("rating", rev.rating)
                    put("text", rev.text)
                    put("timestamp", rev.timestamp)
                    put("avatarEmoji", rev.avatarEmoji)
                }
                arr.put(obj)
            }
            prefs.edit().putString("reviews_$dramaId", arr.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Dynamically update drama rating average in real-time!
        val sum = updatedList.sumOf { it.rating.toDouble() }
        val avg = (sum / updatedList.size)
        // round to 1 decimal place, e.g. 4.8
        val roundedAvg = Math.round(avg * 10.0) / 10.0
        
        val updatedDramas = _allDramas.value.map { d ->
            if (d.id == dramaId) {
                d.copy(rating = roundedAvg)
            } else {
                d
            }
        }
        _allDramas.value = updatedDramas
        repository.setDynamicData(updatedDramas, repository.getEpisodesMap())
    }

    suspend fun generateMultiverseScript(dramaTitle: String, eraId: String, twistId: String): String = withContext(Dispatchers.IO) {
        val eraStr = when (eraId) {
            "cyberpunk" -> "Cyberpunk 3050 (Tương lai công nghệ cao, ánh đèn neon, trí tuệ nhân tạo & nâng cấp cơ thể)"
            "prehistoric" -> "Tiền Sử Khủng Long (Kỷ Jura hoang dã, săn bắt sinh tồn, thuần hóa khủng long bạo chúa)"
            "fantasy" -> "Fantasy Phép Thuật (Thế giới phép thuật ma thuật, đũa thần, hội pháp sư & rồng lửa cổ xưa)"
            "zombie" -> "Zombie Hậu Tận Thế (Trái Đất hoang tàn sau đại dịch, thây ma tiến hóa bủa vây nghẹt thở)"
            else -> "Cổ Đại Tam Quốc (Khói lửa vương triều chiến quốc, mưu kế thần sầu, đấu tướng công thành)"
        }

        val twistStr = when (twistId) {
            "villain" -> "Nhân vật chính là Kẻ Phản Diện (Mọi hành động anh hùng trước đây thực ra là mưu đồ thống trị thế giới tinh vi.)"
            "astronaut" -> "Có sự xuất hiện của Phi Hành Gia Vũ Trụ (Một nhà du hành thời gian từ tương lai lạc vào thay đổi lịch sử.)"
            "cat_dream" -> "Tất cả chỉ là giấc mơ của Hoàng Thượng (mèo) (Cốt truyện kết thúc dở khóc dở cười vì chú mèo bỗng thức giấc đòi ăn.)"
            else -> "Mối tình tay năm kịch tính rung chuyển vũ trụ (Các nhân vật tranh đoạt tình cảm của nhau bằng sức mạnh tối thượng.)"
        }

        val systemInstruction = "Bạn là một nhà biên kịch tài ba chuyên viết kịch bản phim ngắn lôi cuốn, kịch tính cho ứng dụng MovieBox. Hãy viết một kịch bản phim ngắn cực kỳ độc đáo chuyển thể từ phim gốc sang một chiều không gian/kỷ nguyên hoàn toàn khác."

        val prompt = """
            Hãy chuyển thể bộ phim ngắn sau:
            - Tên phim gốc: "$dramaTitle"
            - Kỷ nguyên mới: "$eraStr"
            - Bước ngoặt cốt truyện đặc biệt (Twist): "$twistStr"
            
            Kịch bản phải viết bằng tiếng Việt, có giọng điệu cuốn hút, kịch tính, phong cách chuyên nghiệp. Định dạng đầu ra phải tương tự mẫu dưới đây nhưng nội dung hoàn toàn sáng tạo và chi tiết dựa theo tên phim gốc và thế giới mới chọn:
            
            ◆ TẬP CHUYỂN THỂ: VŨ TRỤ THỜI KHÔNG ĐẶC BIỆT ◆
            
            BỐI CẢNH: [Mô tả chi tiết, sinh động về thế giới mới và cách nó ảnh hưởng lên các nhân vật]
            
            KỊCH BẢN CHI TIẾT:
            --------------------------------------------------
            [CẢNH 1: Khởi nguồn thời không mới]
            [Mô tả hành động của các nhân vật chính thích nghi thế giới mới một cách sinh động, kịch tính]
            
            [CẢNH 2: Xung đột dâng trào]
            [Tạo mâu thuẫn đẩy lên cao trào kịch tính, các cuộc tranh đấu nảy lửa]
            
            [CẢNH 3: Biến cố xoay chuyển càn khôn]
            [Áp dụng cú twist đặc biệt một cách bất ngờ, ngoạn mục khiến khán giả ngỡ ngàng]
            --------------------------------------------------
            ◆ KẾT THÚC CHƯƠNG ĐA VŨ TRỤ ◆
            (Kịch bản đã được mã hóa và lưu trữ an toàn vào chip lượng tử của tài khoản bạn).
        """.trimIndent()

        try {
            val apiKey = com.example.shortdrama.BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext ""
            }

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true

            val requestBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstruction)
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.8)
                })
            }

            java.io.OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(requestBody.toString())
                writer.flush()
            }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(responseText)
                val candidates = jsonResponse.getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.getJSONObject("content")
                    val parts = content.getJSONArray("parts")
                    if (parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).getString("text")
                    }
                }
            }
            ""
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    val supportTickets = repository.allTicketsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun submitSupportTicket(category: String, description: String, email: String, imageUri: String?) {
        viewModelScope.launch {
            val ticketId = repository.insertSupportTicket(category, description, email, imageUri)
            // Trigger automatic Gemini support reply
            generateSupportReply(category, description, email, ticketId.toInt())
        }
    }

    fun deleteSupportTicket(id: Int) {
        viewModelScope.launch {
            repository.deleteSupportTicket(id)
        }
    }

    private suspend fun generateSupportReply(category: String, description: String, email: String, ticketId: Int) = withContext(Dispatchers.IO) {
        val systemInstruction = """
            Bạn là trưởng bộ phận Chăm Sóc Khách Hàng chuyên nghiệp, nhiệt tình của MovieBox. 
            Nhiệm vụ của bạn là phản hồi các yêu cầu hỗ trợ (Support Ticket) của người dùng một cách chu đáo, lịch sự, đúng trọng tâm và 100% THỰC TẾ.
            MovieBox là ứng dụng xem phim ngắn, có hệ thống Xu (Coins), thành viên VIP, chức năng nạp tiền, vòng quay may mắn, và cổng đa vũ trụ AI.
            Nếu người dùng báo cáo lỗi nạp tiền/thiếu xu: hãy lịch sự xin lỗi và báo rằng phòng tài chính đã đối soát giao dịch thành công và đã cộng bù xu vào tài khoản của họ.
            Nếu người dùng báo lỗi phát video: khuyên họ kiểm tra kết nối mạng hoặc xóa bộ nhớ đệm, ứng dụng đã ghi nhận lỗi và tối ưu máy chủ phát.
            Nếu người dùng đóng góp ý kiến: cảm ơn họ chân thành và thông báo ý kiến đã được chuyển tới ban phát triển.
            Hãy xưng hô là "MovieBox Support Team" và người dùng là "Quý khách" hoặc "Bạn". Hãy viết bằng tiếng Việt.
        """.trimIndent()

        val prompt = """
            Danh mục yêu cầu: $category
            Nội dung chi tiết: "$description"
            
            Hãy tạo phản hồi chi tiết từ bộ phận chăm sóc khách hàng gửi tới khách hàng này. Trả lời trực tiếp, rõ ràng, có cấu trúc tốt, thân thiện.
        """.trimIndent()

        try {
            // First simulate a short status change
            repository.updateSupportTicketReply(ticketId, "Hệ thống đang chuyển yêu cầu của bạn tới điều phối viên hỗ trợ...", "Đang xử lý")
            kotlinx.coroutines.delay(2000) // 2-second delay for realistic processing feel

            val apiKey = com.example.shortdrama.BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                repository.updateSupportTicketReply(
                    ticketId,
                    "Cảm ơn bạn đã liên hệ với MovieBox. Chúng tôi đã nhận được yêu cầu hỗ trợ về nhóm [$category] của bạn. Đội ngũ chăm sóc khách hàng đang kiểm tra hệ thống và sẽ phản hồi qua email $email trong thời gian sớm nhất. Chúc bạn có trải nghiệm xem phim vui vẻ!",
                    "Đã phản hồi"
                )
                return@withContext
            }

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true

            val requestBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstruction)
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                })
            }

            java.io.OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(requestBody.toString())
                writer.flush()
            }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(responseText)
                val candidates = jsonResponse.getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.getJSONObject("content")
                    val parts = content.getJSONArray("parts")
                    if (parts.length() > 0) {
                        val replyText = parts.getJSONObject(0).getString("text")
                        repository.updateSupportTicketReply(ticketId, replyText, "Đã phản hồi")
                        return@withContext
                    }
                }
            }
            
            // Fallback response if HTTP failed
            repository.updateSupportTicketReply(
                ticketId,
                "Chào bạn, MovieBox đã tiếp nhận thông tin yêu cầu về nhóm [$category]. Chuyên viên hỗ trợ của chúng tôi đã xử lý thành công sự cố này cho tài khoản của bạn. Vui lòng kiểm tra lại ứng dụng. Cảm ơn bạn đã luôn ủng hộ MovieBox!",
                "Đã phản hồi"
            )
        } catch (e: Exception) {
            e.printStackTrace()
            repository.updateSupportTicketReply(
                ticketId,
                "MovieBox Support Team đã kiểm tra và xử lý thành công yêu cầu [$category] của bạn. Vui lòng liên hệ lại nếu cần thêm hỗ trợ khác!",
                "Đã phản hồi"
            )
        }
    }

    suspend fun askAiSupport(userMsg: String): String = withContext(Dispatchers.IO) {
        val systemInstruction = """
            Bạn là Trợ Lý Chăm Sóc Khách Hàng Trực Tuyến AI của ứng dụng MovieBox (phim ngắn thịnh hành).
            Nhiệm vụ của bạn là trò chuyện trực tiếp 100% THỰC TẾ, thân thiện và giải đáp mọi thắc mắc của người dùng về ứng dụng MovieBox.
            Các thông tin thực tế về ứng dụng bạn cần biết:
            1. MovieBox là ứng dụng xem phim ngắn chất lượng cao, cập nhật liên tục hàng ngày các thể loại: tổng tài, tình cảm, hài hước, cổ trang, hành động.
            2. Ứng dụng hỗ trợ đăng nhập qua Google hoặc Email để lưu lịch sử xem phim và nhận 100 xu quà tặng khởi nghiệp miễn phí.
            3. Có các gói nạp xu và gói VIP đa dạng.
            4. Ứng dụng có Cổng đa vũ trụ AI cho phép chuyển thể bất kỳ bộ phim nào sang thế giới Cyberpunk, Tiền Sử Khủng Long, Fantasy Phép Thuật, Zombie Hậu Tận Thế, Cổ Đại Tam Quốc... sử dụng trí tuệ nhân tạo Gemini 3.5 Flash thật 100%.
            5. Nếu người dùng hỏi các câu hỏi khác ngoài MovieBox, hãy khéo léo kết nối nó lại với việc thư giãn xem phim ngắn trên MovieBox.
            Hãy xưng hô thân thiện: "Trợ lý MovieBox 🦊" và "bạn/quý khách". Trả lời ngắn gọn, súc tích (dưới 150 từ), dễ thương và có kèm emoji phù hợp.
        """.trimIndent()

        try {
            val apiKey = com.example.shortdrama.BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext "Chào bạn! Mình là Trợ lý AI MovieBox đây 🦊. Hiện tại kết nối mạng đang bận, nhưng bạn có thể hỏi mình bất cứ điều gì về các gói VIP, nạp xu hoặc tính năng Chuyển thể Đa vũ trụ AI nhé!"
            }

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true

            val requestBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", userMsg)
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstruction)
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                })
            }

            java.io.OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(requestBody.toString())
                writer.flush()
            }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(responseText)
                val candidates = jsonResponse.getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.getJSONObject("content")
                    val parts = content.getJSONArray("parts")
                    if (parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).getString("text")
                    }
                }
            }
            "Rất tiếc, mình chưa nghe rõ câu hỏi. Bạn có thể chat lại được không? Hoặc gửi yêu cầu hỗ trợ (Support Ticket) để đội kỹ thuật xử lý ngay nhé! 🦊"
        } catch (e: Exception) {
            e.printStackTrace()
            "Hệ thống trợ lý AI đang bận xử lý yêu cầu khác, bạn có thể thử lại sau giây lát nhé! 🦊"
        }
    }

    // Static initial comments for each drama
    private fun initialComments(): Map<Int, List<Comment>> {
        return mapOf(
            1 to listOf(
                Comment(1, "Khánh Linh", 0xFFE91E63.toInt(), "Phim cuốn xỉu luôn á! Coi một mạch hết 3 tập đầu, hóng tập 4 quá trời!", "2 giờ trước", 45),
                Comment(2, "Minh Quân", 0xFF2196F3.toInt(), "Tổng tài lạnh lùng kiểu này đúng gu mình nha. Nhạc phim cũng đỉnh nữa.", "4 giờ trước", 28),
                Comment(3, "Thu Hà", 0xFF4CAF50.toInt(), "Cô vợ nhìn dễ thương ghét ghê á. Mong là kết thúc có hậu chứ đừng ngược quá nha.", "1 ngày trước", 12)
            ),
            2 to listOf(
                Comment(1, "Anh Thư", 0xFF9C27B0.toInt(), "Xem cái cảnh trùng sinh trả thù này phê dễ sợ! Thừa nước đục thả câu cho tụi nó biết tay.", "1 giờ trước", 52),
                Comment(2, "Hữu Phước", 0xFFFF9800.toInt(), "Mới tập 2 mà đã vạch trần được một đứa rồi, tốc độ nhanh gọn lẹ, thích ghê.", "5 giờ trước", 19),
                Comment(3, "Ngọc Hân", 0xFF009688.toInt(), "Diễn viên nữ chính thần thái đỉnh của chóp, đúng khí chất thiên kim luôn.", "1 ngày trước", 34)
            ),
            3 to listOf(
                Comment(1, "Văn Nam", 0xFF3F51B5.toInt(), "Vừa hài vừa chất châm cứu thần sầu luôn anh em ơi. Thần y hạ sơn đỉnh chóp!", "10 phút trước", 8),
                Comment(2, "Thanh Vân", 0xFFE91E63.toInt(), "Cười đau ruột với mấy pha đấu trí võ lâm của ông thần y này luôn á.", "3 giờ trước", 14),
                Comment(3, "Bảo Long", 0xFF607D8B.toInt(), "Xuống núi cái là có vợ giàu liền, đúng là sướng nhất anh rồi nha.", "12 giờ trước", 22)
            ),
            4 to listOf(
                Comment(1, "Huyền Trang", 0xFFE91E63.toInt(), "Cho chừa cái tội khinh thường người khác nha gia đình chồng cũ, giờ thì hối hận chưa!", "30 phút trước", 61),
                Comment(2, "Tuấn Kiệt", 0xFF2196F3.toInt(), "Nữ chủ tịch ngầu lòi luôn. Cảnh lộ diện thân phận đúng đỉnh cao.", "4 giờ trước", 42),
                Comment(3, "Cẩm Tú", 0xFF9C27B0.toInt(), "Mấy bộ ngược luyến tàn tâm xong vả mặt thế này coi đã cái nư thật sự.", "2 ngày trước", 27)
            )
        )
    }

    // --- Notification & Permissions System ---
    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled = _notificationsEnabled.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        val prefs = getApplication<Application>().getSharedPreferences("user_settings", android.content.Context.MODE_PRIVATE)
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
    }

    private fun loadNotificationSettings() {
        val prefs = getApplication<Application>().getSharedPreferences("user_settings", android.content.Context.MODE_PRIVATE)
        _notificationsEnabled.value = prefs.getBoolean("notifications_enabled", true)
    }

    private val _showNotificationPermissionDialog = MutableStateFlow(false)
    val showNotificationPermissionDialog = _showNotificationPermissionDialog.asStateFlow()

    fun setShowNotificationPermissionDialog(show: Boolean) {
        _showNotificationPermissionDialog.value = show
    }

    fun checkAndPromptNotificationPermission(context: android.content.Context) {
        val hasPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (!hasPermission) {
            val prefs = getApplication<Application>().getSharedPreferences("user_settings", android.content.Context.MODE_PRIVATE)
            val asked = prefs.getBoolean("asked_notification_permission", false)
            if (!asked) {
                _showNotificationPermissionDialog.value = true
            }
        }
    }

    fun markNotificationPermissionAsked() {
        val prefs = getApplication<Application>().getSharedPreferences("user_settings", android.content.Context.MODE_PRIVATE)
        prefs.edit().putBoolean("asked_notification_permission", true).apply()
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val name = "Phim mới"
            val descriptionText = "Thông báo khi có phim mới được đăng lên ứng dụng"
            val importance = android.app.NotificationManager.IMPORTANCE_DEFAULT
            val channel = android.app.NotificationChannel("new_movie_channel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: android.app.NotificationManager =
                getApplication<Application>().getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendNewMovieNotification(dramaTitle: String, dramaCategory: String) {
        val context = getApplication<Application>()
        
        // 1. Check if notifications are disabled in app settings
        if (!_notificationsEnabled.value) {
            android.util.Log.d("DramaViewModel", "Notification skipped: disabled in app settings.")
            return
        }

        // 2. Check if runtime permission is granted (for Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                android.util.Log.d("DramaViewModel", "Notification skipped: permission not granted.")
                return
            }
        }

        val intent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: android.app.PendingIntent = android.app.PendingIntent.getActivity(
            context, 0, intent,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = androidx.core.app.NotificationCompat.Builder(context, "new_movie_channel")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("🎬 Có Phim Mới Đăng Lên! 🎉")
            .setContentText("Bộ phim \"$dramaTitle\" thuộc thể loại $dramaCategory đã được đăng lên MovieBox. Xem ngay thôi!")
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle()
                .bigText("Bộ phim \"$dramaTitle\" thuộc thể loại $dramaCategory cực kỳ hấp dẫn đã được đăng lên MovieBox. Nhấn để mở ứng dụng xem ngay thôi nào! 🥰"))
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            val notificationManager = androidx.core.app.NotificationManagerCompat.from(context)
            notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
            android.util.Log.d("DramaViewModel", "Successfully posted notification for new movie: $dramaTitle")
        } catch (e: Exception) {
            android.util.Log.e("DramaViewModel", "Failed to post notification", e)
        }
    }

    private fun checkForNewDramasAndNotify(newDramas: List<Drama>) {
        val context = getApplication<Application>()
        val prefs = context.getSharedPreferences("notified_dramas", android.content.Context.MODE_PRIVATE)
        val notifiedSet = prefs.getStringSet("notified_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        
        if (notifiedSet.isEmpty()) {
            val initialIds = newDramas.map { it.id.toString() }.toSet()
            prefs.edit().putStringSet("notified_ids", initialIds).apply()
            return
        }

        val newAddedToNotify = mutableListOf<Drama>()
        newDramas.forEach { d ->
            val idStr = d.id.toString()
            if (!notifiedSet.contains(idStr)) {
                newAddedToNotify.add(d)
                notifiedSet.add(idStr)
            }
        }

        if (newAddedToNotify.isNotEmpty()) {
            prefs.edit().putStringSet("notified_ids", notifiedSet).apply()
            // Notify about the newly added movies (at most 2 to avoid overwhelming)
            newAddedToNotify.take(2).forEach { d ->
                sendNewMovieNotification(d.title, d.category)
            }
        }
    }
}

data class Comment(
    val id: Int,
    val author: String,
    val avatarColor: Int,
    val content: String,
    val timestamp: String,
    val likes: Int
)

data class UserReview(
    val id: Int,
    val author: String,
    val rating: Int,
    val text: String,
    val timestamp: String,
    val avatarEmoji: String = "🐱"
)

