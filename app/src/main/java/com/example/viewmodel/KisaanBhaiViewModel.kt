package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SampleData
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.AnswerDoc
import com.example.data.model.CommentDoc
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.KisaanRole
import com.example.data.model.PostDoc
import com.example.data.model.ProductDoc
import com.example.data.model.QuestionDoc
import com.example.data.model.UserProfile
import com.example.data.repository.NotificationRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.ProductRepository
import com.example.data.repository.QuestionRepository
import com.example.data.repository.ReportRepository
import com.example.data.repository.StorageRepository
import com.example.localization.AppLanguage
import com.example.model.*
import com.example.util.DateTimeUtils
import com.example.network.WeatherNetworkClient
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class AppTab(val title: String, val titleUrdu: String) {
    HOME("Home", "ہوم"),
    COMMUNITY("Kisaan Community", "کسان کمیونٹی"),
    MARKETPLACE("Sell & Buy", "منڈی"),
    NOTIFICATIONS("Alerts", "اطلاعات"),
    PROFILE("Profile", "پروفائل")
}

enum class HomeSubScreen {
    HOME_MAIN,
    PLANT_DOCTOR,
    MY_CROPS,
    KHATA,
    CALENDAR
}

data class NotificationPreferences(
    val cropPlanner: Boolean = true,
    val khata: Boolean = true,
    val generalTips: Boolean = true
)

data class DeletedCropUndo(val crop: FarmCrop, val index: Int)
data class DeletedNutrientUndo(val cropId: String, val nutrient: NutrientItem, val index: Int)
data class DeletedKhataUndo(val entry: KhataEntry, val index: Int)
data class DeletedNotificationUndo(val notification: NotificationItem, val index: Int)

class KisaanBhaiViewModel @JvmOverloads constructor(
    private val postRepository: PostRepository = PostRepository(),
    private val productRepository: ProductRepository = ProductRepository(),
    private val questionRepository: QuestionRepository = QuestionRepository(),
    private val notificationRepository: NotificationRepository = NotificationRepository(),
    private val storageRepository: StorageRepository = StorageRepository(),
    private val reportRepository: ReportRepository = ReportRepository()
) : ViewModel() {

    private var activeUserProfile: UserProfile? = null

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _homeSubScreen = MutableStateFlow(HomeSubScreen.HOME_MAIN)
    val homeSubScreen: StateFlow<HomeSubScreen> = _homeSubScreen.asStateFlow()

    private val _currentUser = MutableStateFlow(SampleData.currentUser)
    val currentUser: StateFlow<Farmer> = _currentUser.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    // Default language is English, then Urdu, then Pashto per requirement
    private val _appLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    // Live Weather Forecast State (Open-Meteo API)
    private val _weatherState = MutableStateFlow(WeatherUiState())
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    // Authenticated-only seller contact phones & feedback state
    private val _resolvedSellerPhones = MutableStateFlow<Map<String, String>>(emptyMap())
    val resolvedSellerPhones: StateFlow<Map<String, String>> = _resolvedSellerPhones.asStateFlow()

    private val _loadingContactListingId = MutableStateFlow<String?>(null)
    val loadingContactListingId: StateFlow<String?> = _loadingContactListingId.asStateFlow()

    private val _actionFeedbackMessage = MutableStateFlow<String?>(null)
    val actionFeedbackMessage: StateFlow<String?> = _actionFeedbackMessage.asStateFlow()

    // Cached Firestore & local fallback datasets
    private var remotePostDocs: List<PostDoc> = emptyList()
    private var localFallbackCommunityPosts: List<CommunityPost> = SampleData.initialCommunityPosts
    private var remoteCommentsByPostId: Map<String, List<Comment>> = emptyMap()
    private var likedPostIds: Set<String> = emptySet()
    private var savedPostIds: Set<String> = emptySet()

    private var remoteProductDocs: List<ProductDoc> = emptyList()
    private var localFallbackListings: List<MarketplaceListing> = SampleData.initialListings

    private var remoteQuestionDocs: List<QuestionDoc> = emptyList()
    private var remoteAnswersByQuestionId: Map<String, List<Answer>> = emptyMap()
    private var localFallbackQuestions: List<Question> = SampleData.initialQuestions

    private var remoteNotificationItems: List<NotificationItem> = emptyList()
    private var localNotifications: List<NotificationItem> = SampleData.initialNotifications

    private var savedPostIdsJob: Job? = null
    private var notificationsJob: Job? = null
    private var likedPostIdsJob: Job? = null

    // Farm Crops & Management
    private val _farmCrops = MutableStateFlow(SampleData.initialFarmCrops)
    val farmCrops: StateFlow<List<FarmCrop>> = _farmCrops.asStateFlow()

    // Zameen-dari Khata Ledger
    private val _khataEntries = MutableStateFlow(SampleData.initialKhataEntries)
    val khataEntries: StateFlow<List<KhataEntry>> = _khataEntries.asStateFlow()

    // Community Posts (Text, Voice, Picture)
    private val _communityPosts = MutableStateFlow(SampleData.initialCommunityPosts)
    val communityPosts: StateFlow<List<CommunityPost>> = _communityPosts.asStateFlow()

    private val _communityFilter = MutableStateFlow("All")
    val communityFilter: StateFlow<String> = _communityFilter.asStateFlow()

    private val _showAddKhataDialog = MutableStateFlow(false)
    val showAddKhataDialog: StateFlow<Boolean> = _showAddKhataDialog.asStateFlow()

    private val _showCreateCropDialog = MutableStateFlow(false)
    val showCreateCropDialog: StateFlow<Boolean> = _showCreateCropDialog.asStateFlow()

    private val _showCreateCommunityPostDialog = MutableStateFlow(false)
    val showCreateCommunityPostDialog: StateFlow<Boolean> = _showCreateCommunityPostDialog.asStateFlow()

    private val _posts = MutableStateFlow(SampleData.initialPosts)
    val posts: StateFlow<List<Post>> = _posts.asStateFlow()

    private val _stories = MutableStateFlow(SampleData.initialStories)
    val stories: StateFlow<List<FarmerStory>> = _stories.asStateFlow()

    private val _activeStory = MutableStateFlow<FarmerStory?>(null)
    val activeStory: StateFlow<FarmerStory?> = _activeStory.asStateFlow()

    private val _activeStoryIndex = MutableStateFlow(0)
    val activeStoryIndex: StateFlow<Int> = _activeStoryIndex.asStateFlow()

    private val _activeFullscreenPost = MutableStateFlow<Post?>(null)
    val activeFullscreenPost: StateFlow<Post?> = _activeFullscreenPost.asStateFlow()

    private val _questions = MutableStateFlow(SampleData.initialQuestions)
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private val _listings = MutableStateFlow(SampleData.initialListings)
    val listings: StateFlow<List<MarketplaceListing>> = _listings.asStateFlow()

    private val _mandiPrices = MutableStateFlow(SampleData.mandiPrices)
    val mandiPrices: StateFlow<List<MandiPrice>> = _mandiPrices.asStateFlow()

    private val _notificationPrefs = MutableStateFlow(NotificationPreferences())
    val notificationPrefs: StateFlow<NotificationPreferences> = _notificationPrefs.asStateFlow()

    private val _allNotifications = MutableStateFlow(SampleData.initialNotifications)
    private val _notifications = MutableStateFlow(
        filterNotifications(SampleData.initialNotifications, NotificationPreferences())
    )
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    init {
        fetchWeatherForDistrict("Mardan")
        startPublicFirestoreObservers()
    }

    private fun startPublicFirestoreObservers() {
        if (!FirebaseProvider.isAvailable) return
        viewModelScope.launch {
            postRepository.observePosts()
                .catch { error ->
                    Log.w(TAG, "Public posts stream unavailable, keeping fallback feed: ${error.message}")
                }
                .collectLatest { docs ->
                    remotePostDocs = docs
                    val existingLocalComments = _communityPosts.value.associate { it.id to it.comments }
                    val updatedComments = remoteCommentsByPostId.toMutableMap()
                    docs.forEach { doc ->
                        if (!updatedComments.containsKey(doc.postId)) {
                            existingLocalComments[doc.postId]?.takeIf { it.isNotEmpty() }?.let {
                                updatedComments[doc.postId] = it
                            }
                        }
                    }
                    remoteCommentsByPostId = updatedComments
                    rebuildCommunityPosts()

                    val uid = activeUserProfile?.uid?.takeIf { it.isNotBlank() }
                    if (uid != null && docs.isNotEmpty()) {
                        refreshLikedPostIds(uid, docs.map { it.postId })
                    }
                    hydrateCommentsForRecentPosts(docs.take(12).map { it.postId })
                }
        }

        viewModelScope.launch {
            productRepository.observeActiveProducts()
                .catch { error ->
                    Log.w(TAG, "Public products stream unavailable, keeping fallback catalog: ${error.message}")
                }
                .collectLatest { docs ->
                    remoteProductDocs = docs
                    rebuildListings()
                }
        }

        viewModelScope.launch {
            questionRepository.observeQuestions()
                .catch { error ->
                    Log.w(TAG, "Public questions stream unavailable, keeping fallback Q&A: ${error.message}")
                }
                .collectLatest { docs ->
                    remoteQuestionDocs = docs
                    rebuildQuestions()
                    hydrateAnswersForRecentQuestions(docs.take(12).map { it.questionId })
                }
        }
    }

    private fun refreshLikedPostIds(uid: String, postIds: List<String>) {
        likedPostIdsJob?.cancel()
        likedPostIdsJob = viewModelScope.launch {
            val fetched = postRepository.fetchLikedPostIds(uid, postIds)
            if (activeUserProfile?.uid == uid) {
                likedPostIds = fetched
                rebuildCommunityPosts()
            }
        }
    }

    private fun hydrateCommentsForRecentPosts(postIds: List<String>) {
        if (postIds.isEmpty()) return
        viewModelScope.launch {
            val map = remoteCommentsByPostId.toMutableMap()
            var changed = false
            for (postId in postIds) {
                postRepository.fetchComments(postId).onSuccess { docs ->
                    map[postId] = CommentDoc.toNestedComments(docs)
                    changed = true
                }
            }
            if (changed) {
                remoteCommentsByPostId = map
                rebuildCommunityPosts()
            }
        }
    }

    private fun hydrateAnswersForRecentQuestions(questionIds: List<String>) {
        if (questionIds.isEmpty()) return
        viewModelScope.launch {
            val map = remoteAnswersByQuestionId.toMutableMap()
            var changed = false
            for (qId in questionIds) {
                val acceptedId = remoteQuestionDocs.firstOrNull { it.questionId == qId }?.acceptedAnswerId
                questionRepository.fetchAnswers(qId).onSuccess { docs ->
                    map[qId] = docs.map { it.toAnswer(acceptedId) }
                    changed = true
                }
            }
            if (changed) {
                remoteAnswersByQuestionId = map
                rebuildQuestions()
            }
        }
    }

    private fun rebuildCommunityPosts() {
        val remoteMapped = remotePostDocs.map { doc ->
            doc.toCommunityPost(
                isLiked = doc.postId in likedPostIds,
                isSaved = doc.postId in savedPostIds,
                comments = remoteCommentsByPostId[doc.postId].orEmpty()
            )
        }
        val remoteIds = remoteMapped.map { it.id }.toSet()
        val fallbackUpdated = localFallbackCommunityPosts
            .filterNot { it.id in remoteIds }
            .map { post ->
                post.copy(
                    isSaved = if (_isLoggedIn.value) (post.id in savedPostIds || post.isSaved) else false
                )
            }
        _communityPosts.value = remoteMapped + fallbackUpdated
    }

    private fun rebuildListings() {
        val phones = _resolvedSellerPhones.value
        val signedIn = _isLoggedIn.value
        val remoteMapped = remoteProductDocs.map { doc ->
            doc.toMarketplaceListing(
                resolvedPhone = if (signedIn) phones[doc.productId].orEmpty() else ""
            )
        }
        val remoteIds = remoteMapped.map { it.id }.toSet()
        _listings.value = remoteMapped + localFallbackListings.filterNot { it.id in remoteIds }
    }

    private fun rebuildQuestions() {
        val remoteMapped = remoteQuestionDocs.map { doc ->
            doc.toQuestion(answers = remoteAnswersByQuestionId[doc.questionId].orEmpty())
        }
        val remoteIds = remoteMapped.map { it.id }.toSet()
        _questions.value = remoteMapped + localFallbackQuestions.filterNot { it.id in remoteIds }
    }

    private fun rebuildNotifications() {
        val remoteIds = remoteNotificationItems.map { it.id }.toSet()
        val combined = remoteNotificationItems + localNotifications.filterNot { it.id in remoteIds }
        _allNotifications.value = combined
        syncFilteredNotifications()
    }

    private fun filterNotifications(
        list: List<NotificationItem>,
        prefs: NotificationPreferences
    ): List<NotificationItem> = list.filter { item ->
        when (item.category.uppercase()) {
            "CROP" -> prefs.cropPlanner
            "KHATA" -> prefs.khata
            "SYSTEM" -> prefs.generalTips
            else -> true
        }
    }

    private fun syncFilteredNotifications() {
        _notifications.value = filterNotifications(_allNotifications.value, _notificationPrefs.value)
    }

    fun clearActionFeedback() {
        _actionFeedbackMessage.value = null
    }

    // 5-second Undo States
    private val _cropUndoState = MutableStateFlow<DeletedCropUndo?>(null)
    val cropUndoState: StateFlow<DeletedCropUndo?> = _cropUndoState.asStateFlow()
    private var cropUndoJob: Job? = null

    private val _nutrientUndoState = MutableStateFlow<DeletedNutrientUndo?>(null)
    val nutrientUndoState: StateFlow<DeletedNutrientUndo?> = _nutrientUndoState.asStateFlow()
    private var nutrientUndoJob: Job? = null

    private val _khataUndoState = MutableStateFlow<DeletedKhataUndo?>(null)
    val khataUndoState: StateFlow<DeletedKhataUndo?> = _khataUndoState.asStateFlow()
    private var khataUndoJob: Job? = null

    private val _notificationUndoState = MutableStateFlow<DeletedNotificationUndo?>(null)
    val notificationUndoState: StateFlow<DeletedNotificationUndo?> = _notificationUndoState.asStateFlow()
    private var notificationUndoJob: Job? = null

    private val _selectedCategoryFilter = MutableStateFlow("All Crops")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _selectedDistrict = MutableStateFlow("Mardan")
    val selectedDistrict: StateFlow<String> = _selectedDistrict.asStateFlow()

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    // Dialog & Sheet Controls
    private val _showCreatePostSheet = MutableStateFlow(false)
    val showCreatePostSheet: StateFlow<Boolean> = _showCreatePostSheet.asStateFlow()

    private val _showCreateQuestionSheet = MutableStateFlow(false)
    val showCreateQuestionSheet: StateFlow<Boolean> = _showCreateQuestionSheet.asStateFlow()

    private val _showCreateListingSheet = MutableStateFlow(false)
    val showCreateListingSheet: StateFlow<Boolean> = _showCreateListingSheet.asStateFlow()

    private val _showCreateStoryDialog = MutableStateFlow(false)
    val showCreateStoryDialog: StateFlow<Boolean> = _showCreateStoryDialog.asStateFlow()

    private val _activeCommentsPost = MutableStateFlow<Post?>(null)
    val activeCommentsPost: StateFlow<Post?> = _activeCommentsPost.asStateFlow()

    private val _activeContactListing = MutableStateFlow<MarketplaceListing?>(null)
    val activeContactListing: StateFlow<MarketplaceListing?> = _activeContactListing.asStateFlow()

    private val _showWeatherMandiDialog = MutableStateFlow(false)
    val showWeatherMandiDialog: StateFlow<Boolean> = _showWeatherMandiDialog.asStateFlow()

    private val _showUpdateMandiDialog = MutableStateFlow(false)
    val showUpdateMandiDialog: StateFlow<Boolean> = _showUpdateMandiDialog.asStateFlow()

    private val _showAgriGuidesDialog = MutableStateFlow(false)
    val showAgriGuidesDialog: StateFlow<Boolean> = _showAgriGuidesDialog.asStateFlow()

    private val _showEditProfileDialog = MutableStateFlow(false)
    val showEditProfileDialog: StateFlow<Boolean> = _showEditProfileDialog.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _showAuthDialog = MutableStateFlow(false)
    val showAuthDialog: StateFlow<Boolean> = _showAuthDialog.asStateFlow()

    fun setTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun setCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
    }

    fun setSelectedDistrict(district: String) {
        _selectedDistrict.value = district
        fetchWeatherForDistrict(district)
    }

    fun setDetectedLocation(locality: String, lat: Double? = null, lon: Double? = null) {
        val cleanLocality = locality.ifBlank { "Mardan" }
        _selectedDistrict.value = cleanLocality
        _currentUser.update { it.copy(district = "$cleanLocality, Pakistan") }
        _isDetectingLocation.value = false
        if (lat != null && lon != null) {
            fetchWeatherForCoordinates(lat, lon, cleanLocality)
        } else {
            fetchWeatherForDistrict(cleanLocality)
        }
    }

    fun fetchWeatherForDistrict(district: String = _selectedDistrict.value) {
        val targetDistrict = district.ifBlank { "Mardan" }
        _weatherState.update { it.copy(isLoading = true, district = targetDistrict, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val (lat, lon) = WeatherNetworkClient.resolveCoordinates(targetDistrict)
                loadForecastFromApi(lat, lon, targetDistrict)
            } catch (e: Exception) {
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        district = targetDistrict,
                        errorMessage = e.localizedMessage ?: "Unable to fetch forecast"
                    )
                }
            }
        }
    }

    fun fetchWeatherForCoordinates(lat: Double, lon: Double, resolvedLocality: String? = null) {
        val targetDistrict = resolvedLocality?.takeIf { it.isNotBlank() } ?: _selectedDistrict.value
        _weatherState.update { it.copy(isLoading = true, district = targetDistrict, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loadForecastFromApi(lat, lon, targetDistrict)
            } catch (e: Exception) {
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        district = targetDistrict,
                        errorMessage = e.localizedMessage ?: "Unable to fetch forecast"
                    )
                }
            }
        }
    }

    private suspend fun loadForecastFromApi(lat: Double, lon: Double, districtLabel: String) {
        val response = WeatherNetworkClient.forecastApi.getForecast(
            latitude = lat,
            longitude = lon
        )
        val current = response.current
        val daily = response.daily
        val inputFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDateFmt = SimpleDateFormat("MMM d", Locale.US)

        val forecastList = mutableListOf<DailyForecastUi>()
        if (daily != null) {
            val count = minOf(
                daily.time.size,
                daily.weatherCode.size,
                daily.temperature2mMax.size,
                daily.temperature2mMin.size
            )
            for (i in 0 until count) {
                val iso = daily.time[i]
                val parsedDate = runCatching { inputFmt.parse(iso) }.getOrNull()
                val cal = Calendar.getInstance()
                if (parsedDate != null) cal.time = parsedDate
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val dateSuffix = parsedDate?.let { shortDateFmt.format(it) } ?: ""

                val (enDay, urDay, psDay) = when (dow) {
                    Calendar.SUNDAY -> Triple("Sun", "اتوار", "اتوار")
                    Calendar.MONDAY -> Triple("Mon", "پیر", "ګل")
                    Calendar.TUESDAY -> Triple("Tue", "منگل", "نهه")
                    Calendar.WEDNESDAY -> Triple("Wed", "بدھ", "شورو")
                    Calendar.THURSDAY -> Triple("Thu", "جمعرات", "زیارت")
                    Calendar.FRIDAY -> Triple("Fri", "جمعہ", "جمعه")
                    Calendar.SATURDAY -> Triple("Sat", "ہفتہ", "خالي")
                    else -> Triple("Day", "دن", "ورځ")
                }

                val isToday = i == 0
                forecastList.add(
                    DailyForecastUi(
                        dateIso = iso,
                        dayLabelEn = if (isToday) "Today ($dateSuffix)" else "$enDay, $dateSuffix",
                        dayLabelUr = if (isToday) "آج ($dateSuffix)" else "$urDay، $dateSuffix",
                        dayLabelPs = if (isToday) "نن ($dateSuffix)" else "$psDay، $dateSuffix",
                        weatherCode = daily.weatherCode[i],
                        tempMaxC = daily.temperature2mMax[i].roundToInt(),
                        tempMinC = daily.temperature2mMin[i].roundToInt(),
                        precipitationProb = daily.precipitationProbabilityMax.getOrElse(i) { 0 },
                        isToday = isToday
                    )
                )
            }
        }

        _weatherState.value = WeatherUiState(
            isLoading = false,
            district = districtLabel,
            currentTempC = current?.temperature2m?.roundToInt(),
            weatherCode = current?.weatherCode ?: forecastList.firstOrNull()?.weatherCode ?: 0,
            isDay = (current?.isDay ?: 1) == 1,
            windSpeedKmh = current?.windSpeed10m?.roundToInt() ?: 0,
            dailyForecast = forecastList,
            errorMessage = null
        )
    }

    fun setDetectingLocation(detecting: Boolean) {
        _isDetectingLocation.value = detecting
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    fun setLanguage(language: AppLanguage) {
        _appLanguage.value = language
    }

    fun cycleLanguage() {
        _appLanguage.value = when (_appLanguage.value) {
            AppLanguage.ENGLISH -> AppLanguage.URDU
            AppLanguage.URDU -> AppLanguage.PASHTO
            AppLanguage.PASHTO -> AppLanguage.ENGLISH
        }
    }

    // Story Actions
    fun openStory(story: FarmerStory) {
        val index = _stories.value.indexOfFirst { it.id == story.id }
        _activeStoryIndex.value = if (index >= 0) index else 0
        _activeStory.value = story
    }

    fun nextStory() {
        val currentIndex = _activeStoryIndex.value
        if (currentIndex < _stories.value.lastIndex) {
            val nextIndex = currentIndex + 1
            _activeStoryIndex.value = nextIndex
            _activeStory.value = _stories.value[nextIndex]
        } else {
            closeStory()
        }
    }

    fun previousStory() {
        val currentIndex = _activeStoryIndex.value
        if (currentIndex > 0) {
            val prevIndex = currentIndex - 1
            _activeStoryIndex.value = prevIndex
            _activeStory.value = _stories.value[prevIndex]
        } else {
            closeStory()
        }
    }

    fun closeStory() {
        _activeStory.value = null
    }

    // Fullscreen Post Viewer
    fun openFullscreenPost(post: Post) {
        _activeFullscreenPost.value = post
    }

    fun closeFullscreenPost() {
        _activeFullscreenPost.value = null
    }

    // Follow / Unfollow Author
    fun toggleFollow(farmerId: String) {
        _posts.update { list ->
            list.map { post ->
                if (post.author.id == farmerId) {
                    val willFollow = !post.author.isFollowing
                    val delta = if (willFollow) 1 else -1
                    post.copy(
                        author = post.author.copy(
                            isFollowing = willFollow,
                            followersCount = maxOf(0, post.author.followersCount + delta)
                        )
                    )
                } else post
            }
        }
    }

    fun openCreateStory() { _showCreateStoryDialog.value = true }
    fun closeCreateStory() { _showCreateStoryDialog.value = false }

    fun addStory(
        storyType: String = "PHOTO",
        caption: String,
        imageRes: Int = 0,
        imageUri: String? = null,
        bgColor: Long? = null
    ) {
        val newStory = FarmerStory(
            id = "story_${System.currentTimeMillis()}",
            authorName = _currentUser.value.name,
            authorDistrict = _currentUser.value.district.split(",").firstOrNull()?.trim() ?: "Mardan",
            avatarInitials = _currentUser.value.avatarInitials,
            imageRes = imageRes,
            imageUri = imageUri,
            caption = caption.ifBlank { "Live farm update from ${_currentUser.value.name}" },
            timeAgo = "Just now",
            storyType = storyType,
            backgroundColor = bgColor,
            viewers = listOf("Ahmad Ali", "Hussain Shah"),
            likesCount = 0,
            isLiked = false,
            comments = emptyList()
        )
        _stories.update { listOf(newStory) + it }
        _showCreateStoryDialog.value = false
    }

    fun likeStory(storyId: String) {
        _stories.update { list ->
            list.map { s ->
                if (s.id == storyId) {
                    val newLiked = !s.isLiked
                    val newCount = if (newLiked) s.likesCount + 1 else maxOf(0, s.likesCount - 1)
                    s.copy(isLiked = newLiked, likesCount = newCount)
                } else s
            }
        }
        _activeStory.value?.let { active ->
            if (active.id == storyId) {
                _activeStory.value = _stories.value.find { it.id == storyId }
            }
        }
    }

    fun addStoryComment(storyId: String, text: String) {
        if (text.isBlank()) return
        _stories.update { list ->
            list.map { s ->
                if (s.id == storyId) {
                    s.copy(comments = s.comments + "${_currentUser.value.name}: $text")
                } else s
            }
        }
        _activeStory.value?.let { active ->
            if (active.id == storyId) {
                _activeStory.value = _stories.value.find { it.id == storyId }
            }
        }
    }

    // Firebase Profile Sync & Authentication Actions
    fun syncAuthenticatedFarmer(profile: UserProfile?) {
        val previousUid = activeUserProfile?.uid
        activeUserProfile = profile
        if (profile == null) {
            savedPostIdsJob?.cancel()
            notificationsJob?.cancel()
            likedPostIdsJob?.cancel()
            savedPostIds = emptySet()
            likedPostIds = emptySet()
            remoteNotificationItems = emptyList()
            _resolvedSellerPhones.value = emptyMap()
            _loadingContactListingId.value = null
            _currentUser.value = SampleData.currentUser
            _isLoggedIn.value = false
            rebuildCommunityPosts()
            rebuildListings()
            rebuildNotifications()
            return
        }

        val mappedFarmer = profile.toFarmer()
        _currentUser.value = mappedFarmer
        _isLoggedIn.value = true
        _showAuthDialog.value = false

        val cleanDistrict = profile.district.trim()
        if (cleanDistrict.isNotEmpty() && !cleanDistrict.equals(_selectedDistrict.value, ignoreCase = true)) {
            _selectedDistrict.value = cleanDistrict
            fetchWeatherForDistrict(cleanDistrict)
        }

        if (previousUid != profile.uid) {
            startAuthenticatedObservers(profile.uid)
        }
        rebuildListings()
    }

    private fun startAuthenticatedObservers(uid: String) {
        savedPostIdsJob?.cancel()
        notificationsJob?.cancel()
        if (!FirebaseProvider.isAvailable) return

        savedPostIdsJob = viewModelScope.launch {
            postRepository.observeSavedPostIds(uid)
                .catch { error ->
                    Log.w(TAG, "observeSavedPostIds unavailable: ${error.message}")
                }
                .collectLatest { ids ->
                    savedPostIds = ids
                    rebuildCommunityPosts()
                }
        }

        notificationsJob = viewModelScope.launch {
            notificationRepository.observeUserNotifications(uid)
                .catch { error ->
                    Log.w(TAG, "observeUserNotifications unavailable: ${error.message}")
                }
                .collectLatest { docs ->
                    remoteNotificationItems = docs.map { it.toNotificationItem() }
                    rebuildNotifications()
                }
        }

        if (remotePostDocs.isNotEmpty()) {
            refreshLikedPostIds(uid, remotePostDocs.map { it.postId })
        }
    }

    fun logout() {
        savedPostIdsJob?.cancel()
        notificationsJob?.cancel()
        likedPostIdsJob?.cancel()
        activeUserProfile = null
        savedPostIds = emptySet()
        likedPostIds = emptySet()
        remoteNotificationItems = emptyList()
        _resolvedSellerPhones.value = emptyMap()
        _loadingContactListingId.value = null
        _isLoggedIn.value = false
        _currentUser.value = SampleData.currentUser
        rebuildCommunityPosts()
        rebuildListings()
        rebuildNotifications()
    }

    // Post Actions
    fun toggleLike(postId: String) {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        _posts.update { list ->
            list.map { post ->
                if (post.id == postId) {
                    val newLiked = !post.isLiked
                    val newCount = if (newLiked) post.likeCount + 1 else post.likeCount - 1
                    post.copy(isLiked = newLiked, likeCount = maxOf(0, newCount))
                } else post
            }
        }
        _activeCommentsPost.value?.let { active ->
            if (active.id == postId) {
                _activeCommentsPost.value = _posts.value.find { it.id == postId }
            }
        }
    }

    fun toggleSave(postId: String) {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        _posts.update { list ->
            list.map { post ->
                if (post.id == postId) post.copy(isSaved = !post.isSaved) else post
            }
        }
    }

    fun addComment(postId: String, text: String) {
        if (text.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val newComment = Comment(
            id = "comment_${System.currentTimeMillis()}",
            authorName = _currentUser.value.name,
            authorDistrict = _currentUser.value.district.split(",").firstOrNull()?.trim() ?: "Mardan",
            text = text.trim(),
            timestamp = "Just now",
            isExpert = false,
            authorType = _currentUser.value.userType
        )

        _posts.update { list ->
            list.map { post ->
                if (post.id == postId) {
                    post.copy(
                        comments = listOf(newComment) + post.comments,
                        commentCount = post.commentCount + 1
                    )
                } else post
            }
        }

        _activeCommentsPost.value = _posts.value.find { it.id == postId }
    }

    fun replyToComment(postId: String, commentId: String, text: String) {
        if (text.isBlank()) return
        val newReply = ReplyComment(
            id = "reply_${System.currentTimeMillis()}",
            authorName = _currentUser.value.name,
            authorType = _currentUser.value.userType,
            authorDistrict = _currentUser.value.district.split(",").firstOrNull()?.trim() ?: "Mardan",
            text = text.trim(),
            timestamp = "Just now",
            isLiked = false,
            likeCount = 0
        )
        _posts.update { list ->
            list.map { post ->
                if (post.id == postId) {
                    val updated = post.comments.map { comment ->
                        if (comment.id == commentId) {
                            comment.copy(replies = comment.replies + newReply)
                        } else comment
                    }
                    post.copy(comments = updated, commentCount = post.commentCount + 1)
                } else post
            }
        }
        _activeCommentsPost.value = _posts.value.find { it.id == postId }
    }

    fun likeComment(postId: String, commentId: String) {
        _posts.update { list ->
            list.map { post ->
                if (post.id == postId) {
                    val updated = post.comments.map { comment ->
                        if (comment.id == commentId) {
                            val newLiked = !comment.isLiked
                            val newCount = if (newLiked) comment.likeCount + 1 else maxOf(0, comment.likeCount - 1)
                            comment.copy(isLiked = newLiked, likeCount = newCount)
                        } else comment
                    }
                    post.copy(comments = updated)
                } else post
            }
        }
        _activeCommentsPost.value = _posts.value.find { it.id == postId }
    }

    fun likeReply(postId: String, commentId: String, replyId: String) {
        _posts.update { list ->
            list.map { post ->
                if (post.id == postId) {
                    val updated = post.comments.map { comment ->
                        if (comment.id == commentId) {
                            val updatedReplies = comment.replies.map { reply ->
                                if (reply.id == replyId) {
                                    val newLiked = !reply.isLiked
                                    val newCount = if (newLiked) reply.likeCount + 1 else maxOf(0, reply.likeCount - 1)
                                    reply.copy(isLiked = newLiked, likeCount = newCount)
                                } else reply
                            }
                            comment.copy(replies = updatedReplies)
                        } else comment
                    }
                    post.copy(comments = updated)
                } else post
            }
        }
        _activeCommentsPost.value = _posts.value.find { it.id == postId }
    }

    fun createPost(
        text: String,
        category: String,
        postType: PostType,
        district: String,
        imageRes: Int?,
        imageUri: String? = null,
        customPostType: String? = null
    ) {
        if (text.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val newPost = Post(
            id = "post_${System.currentTimeMillis()}",
            author = _currentUser.value,
            text = text.trim(),
            imageRes = imageRes,
            imageUri = imageUri,
            category = category,
            postType = postType,
            customPostType = customPostType,
            district = district,
            timestamp = "Just now",
            likeCount = 0,
            commentCount = 0,
            isLiked = false,
            isSaved = false,
            comments = emptyList()
        )

        _posts.update { listOf(newPost) + it }
        _currentUser.update { it.copy(postsCount = it.postsCount + 1) }
        _showCreatePostSheet.value = false
    }

    fun deletePost(postId: String) {
        _posts.update { list -> list.filterNot { it.id == postId } }
        _currentUser.update { it.copy(postsCount = maxOf(0, it.postsCount - 1)) }
    }

    // Community Question Actions
    fun addQuestion(title: String, description: String, cropCategory: String, district: String) {
        if (title.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val questionId = FirestoreSanitizers.sanitizeId("q_${System.currentTimeMillis()}", "q")
        val newQuestion = Question(
            id = questionId,
            author = _currentUser.value,
            title = title.trim(),
            description = description.trim(),
            cropCategory = cropCategory,
            district = district,
            timestamp = "Just now",
            acceptedAnswerId = null,
            answers = emptyList()
        )
        localFallbackQuestions = listOf(newQuestion) + localFallbackQuestions
        rebuildQuestions()
        _showCreateQuestionSheet.value = false

        val role = activeUserProfile?.resolvedRole ?: KisaanRole.fromUserType(_currentUser.value.userType)
        if (FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                questionRepository.createQuestion(
                    questionId = questionId,
                    authorName = _currentUser.value.name,
                    authorRole = role,
                    authorDistrict = _currentUser.value.district,
                    title = title,
                    description = description,
                    cropCategory = cropCategory,
                    district = district
                ).onFailure { error ->
                    Log.w(TAG, "createQuestion failed: ${error.message}")
                }
            }
        }
    }

    fun addAnswer(questionId: String, text: String) {
        if (text.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val role = activeUserProfile?.resolvedRole ?: KisaanRole.fromUserType(_currentUser.value.userType)
        val newAnswer = Answer(
            id = "ans_${System.currentTimeMillis()}",
            authorName = _currentUser.value.name,
            authorRole = role.labelEn,
            district = _currentUser.value.district.split(",").firstOrNull()?.trim() ?: "Mardan",
            text = text.trim(),
            timestamp = "Just now",
            upvotes = 0,
            isAccepted = false,
            isExpert = role == KisaanRole.EXPERT,
            authorType = role.mappedUserType
        )

        if (remoteQuestionDocs.any { it.questionId == questionId }) {
            val currentAnswers = remoteAnswersByQuestionId[questionId].orEmpty()
            remoteAnswersByQuestionId = remoteAnswersByQuestionId + (questionId to (currentAnswers + newAnswer))
            rebuildQuestions()
            viewModelScope.launch {
                questionRepository.addAnswer(
                    questionId = questionId,
                    authorName = _currentUser.value.name,
                    authorRole = role,
                    district = _currentUser.value.district,
                    text = text
                ).onSuccess {
                    questionRepository.fetchAnswers(questionId).onSuccess { docs ->
                        val acceptedId = remoteQuestionDocs.firstOrNull { it.questionId == questionId }?.acceptedAnswerId
                        remoteAnswersByQuestionId = remoteAnswersByQuestionId + (questionId to docs.map { it.toAnswer(acceptedId) })
                        rebuildQuestions()
                    }
                }
            }
        } else {
            localFallbackQuestions = localFallbackQuestions.map { q ->
                if (q.id == questionId) q.copy(answers = q.answers + newAnswer) else q
            }
            rebuildQuestions()
        }
    }

    fun markAcceptedAnswer(questionId: String, answerId: String) {
        if (remoteQuestionDocs.any { it.questionId == questionId }) {
            val updatedAnswers = remoteAnswersByQuestionId[questionId].orEmpty().map { ans ->
                ans.copy(isAccepted = (ans.id == answerId))
            }
            remoteAnswersByQuestionId = remoteAnswersByQuestionId + (questionId to updatedAnswers)
            rebuildQuestions()
            viewModelScope.launch {
                questionRepository.acceptAnswer(questionId, answerId)
            }
        } else {
            localFallbackQuestions = localFallbackQuestions.map { q ->
                if (q.id == questionId) {
                    val updatedAnswers = q.answers.map { ans ->
                        ans.copy(isAccepted = (ans.id == answerId))
                    }
                    q.copy(acceptedAnswerId = answerId, answers = updatedAnswers)
                } else q
            }
            rebuildQuestions()
        }
    }

    fun upvoteAnswer(questionId: String, answerId: String) {
        if (remoteQuestionDocs.any { it.questionId == questionId }) {
            val updatedAnswers = remoteAnswersByQuestionId[questionId].orEmpty().map { ans ->
                if (ans.id == answerId) ans.copy(upvotes = ans.upvotes + 1) else ans
            }
            remoteAnswersByQuestionId = remoteAnswersByQuestionId + (questionId to updatedAnswers)
            rebuildQuestions()
            viewModelScope.launch {
                questionRepository.upvoteAnswer(questionId, answerId)
            }
        } else {
            localFallbackQuestions = localFallbackQuestions.map { q ->
                if (q.id == questionId) {
                    val updatedAnswers = q.answers.map { ans ->
                        if (ans.id == answerId) ans.copy(upvotes = ans.upvotes + 1) else ans
                    }
                    q.copy(answers = updatedAnswers)
                } else q
            }
            rebuildQuestions()
        }
    }

    // Marketplace Actions
    fun createListing(
        title: String,
        category: String,
        price: Long,
        unit: String,
        description: String,
        district: String,
        phone: String,
        quantity: String?,
        imageRes: Int?,
        isServicePerHour: Boolean = false,
        serviceMachineType: String? = null,
        machineryDetails: MachineryDetails? = null
    ) {
        if (title.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val productId = FirestoreSanitizers.sanitizeId("list_${System.currentTimeMillis()}", "prod")
        val cleanPhone = phone.trim()
        val newListing = MarketplaceListing(
            id = productId,
            title = title.trim(),
            category = category,
            price = price,
            unit = unit.trim(),
            sellerName = _currentUser.value.name,
            sellerDistrict = district,
            sellerPhone = cleanPhone,
            description = description.trim(),
            imageRes = imageRes,
            timestamp = "Just now",
            isVerifiedSeller = activeUserProfile?.isProfileComplete == true,
            availableQuantity = quantity,
            sellerBio = _currentUser.value.bio,
            machineryDetails = machineryDetails,
            isServicePerHour = isServicePerHour,
            serviceMachineType = serviceMachineType
        )
        localFallbackListings = listOf(newListing) + localFallbackListings
        if (cleanPhone.isNotBlank()) {
            _resolvedSellerPhones.update { it + (productId to cleanPhone) }
        }
        rebuildListings()
        _showCreateListingSheet.value = false

        if (FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                productRepository.createProduct(
                    productId = productId,
                    sellerName = _currentUser.value.name,
                    sellerDistrict = district,
                    sellerBio = _currentUser.value.bio,
                    sellerPhone = cleanPhone,
                    title = title,
                    category = category,
                    price = price,
                    unit = unit,
                    description = description,
                    imageUrl = "",
                    availableQuantity = quantity,
                    isServicePerHour = isServicePerHour,
                    serviceMachineType = serviceMachineType,
                    machineryDetails = machineryDetails
                ).onFailure { error ->
                    _actionFeedbackMessage.value = error.localizedMessage ?: "Listing saved locally; cloud sync failed."
                }
            }
        }

        pushNotification(
            NotificationItem(
                id = "notif_mkt_${System.currentTimeMillis()}",
                type = NotificationType.MARKET_INQUIRY,
                title = "مارکیٹ اشتہار شائع ہو گیا",
                titleEn = "Listing Published",
                titlePs = "ستاسو اعلان خپور شو",
                message = "${newListing.title} منڈی میں شامل کر دیا گیا ہے۔",
                messageEn = "${newListing.title} is now live in Kisaan Marketplace.",
                messagePs = "${newListing.title} اوس د کسان منډۍ ته زیات شو.",
                timestamp = "Just now",
                isRead = false,
                actorName = _currentUser.value.name,
                targetPostId = productId,
                category = "MARKET"
            )
        )
    }

    // Mandi Price Actions
    fun updateOrAddMandiPrice(
        cropName: String,
        cropNameUrdu: String,
        mandiLocation: String,
        priceMin: Int,
        priceMax: Int,
        unit: String
    ) {
        val existingIndex = _mandiPrices.value.indexOfFirst {
            it.cropName.equals(cropName, ignoreCase = true) || it.cropNameUrdu.equals(cropNameUrdu, ignoreCase = true)
        }

        val updatedItem = MandiPrice(
            cropName = cropName.trim(),
            cropNameUrdu = cropNameUrdu.trim(),
            mandiLocation = mandiLocation.trim(),
            priceMin = priceMin,
            priceMax = priceMax,
            unit = unit.trim(),
            dateUpdated = DateTimeUtils.getUpdatedTodayText()
        )

        _mandiPrices.update { current ->
            if (existingIndex >= 0) {
                current.toMutableList().apply { set(existingIndex, updatedItem) }
            } else {
                listOf(updatedItem) + current
            }
        }
        _showUpdateMandiDialog.value = false
    }

    // Notifications & Preferences Actions
    fun setNotifyCropPlanner(enabled: Boolean) {
        _notificationPrefs.update { it.copy(cropPlanner = enabled) }
        syncFilteredNotifications()
    }

    fun setNotifyKhata(enabled: Boolean) {
        _notificationPrefs.update { it.copy(khata = enabled) }
        syncFilteredNotifications()
    }

    fun setNotifyGeneralTips(enabled: Boolean) {
        _notificationPrefs.update { it.copy(generalTips = enabled) }
        syncFilteredNotifications()
    }

    private fun pushNotification(item: NotificationItem) {
        val prefs = _notificationPrefs.value
        val allowed = when (item.category.uppercase()) {
            "CROP" -> prefs.cropPlanner
            "KHATA" -> prefs.khata
            "SYSTEM" -> prefs.generalTips
            else -> true
        }
        if (allowed) {
            localNotifications = listOf(item) + localNotifications
            rebuildNotifications()
            if (_isLoggedIn.value && FirebaseProvider.isAvailable) {
                viewModelScope.launch {
                    notificationRepository.createNotification(item)
                }
            }
        }
    }

    fun markNotificationRead(id: String) {
        localNotifications = localNotifications.map { if (it.id == id) it.copy(isRead = true) else it }
        remoteNotificationItems = remoteNotificationItems.map { if (it.id == id) it.copy(isRead = true) else it }
        rebuildNotifications()
        if (_isLoggedIn.value && FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                notificationRepository.markAsRead(id)
            }
        }
    }

    fun markAllNotificationsRead() {
        val remoteIds = remoteNotificationItems.filterNot { it.isRead }.map { it.id }
        localNotifications = localNotifications.map { it.copy(isRead = true) }
        remoteNotificationItems = remoteNotificationItems.map { it.copy(isRead = true) }
        rebuildNotifications()
        if (_isLoggedIn.value && remoteIds.isNotEmpty() && FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                notificationRepository.markAllAsRead(remoteIds)
            }
        }
    }

    fun deleteNotification(id: String) {
        val currentList = _allNotifications.value
        val index = currentList.indexOfFirst { it.id == id }
        if (index < 0) return
        val removed = currentList[index]
        localNotifications = localNotifications.filterNot { it.id == id }
        remoteNotificationItems = remoteNotificationItems.filterNot { it.id == id }
        rebuildNotifications()
        if (_isLoggedIn.value && FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                notificationRepository.deleteNotification(id)
            }
        }
        notificationUndoJob?.cancel()
        _notificationUndoState.value = DeletedNotificationUndo(removed, index)
        notificationUndoJob = viewModelScope.launch {
            delay(5000L)
            _notificationUndoState.value = null
        }
    }

    fun undoDeleteNotification() {
        val undo = _notificationUndoState.value ?: return
        notificationUndoJob?.cancel()
        _notificationUndoState.value = null
        if (localNotifications.none { it.id == undo.notification.id }) {
            localNotifications = localNotifications.toMutableList().apply {
                add(undo.index.coerceIn(0, size), undo.notification)
            }
            rebuildNotifications()
        }
        if (_isLoggedIn.value && FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                notificationRepository.createNotification(undo.notification)
            }
        }
    }

    fun dismissNotificationUndo() {
        notificationUndoJob?.cancel()
        _notificationUndoState.value = null
    }

    fun onNotificationClicked(item: NotificationItem) {
        markNotificationRead(item.id)
        val targetId = item.targetPostId
        when (item.category.uppercase()) {
            "MARKET" -> {
                val listing = targetId?.let { id -> _listings.value.find { it.id == id } }
                if (listing != null) {
                    openContactSeller(listing)
                } else {
                    _currentTab.value = AppTab.MARKETPLACE
                }
            }
            "CROP" -> {
                _currentTab.value = AppTab.HOME
                _homeSubScreen.value = HomeSubScreen.MY_CROPS
            }
            "KHATA" -> {
                _currentTab.value = AppTab.HOME
                _homeSubScreen.value = HomeSubScreen.KHATA
            }
            "SYSTEM" -> {
                _currentTab.value = AppTab.HOME
                _homeSubScreen.value = HomeSubScreen.HOME_MAIN
            }
            else -> {
                val homePost = targetId?.let { id -> _posts.value.find { it.id == id } }
                if (homePost != null) {
                    _activeFullscreenPost.value = homePost
                } else {
                    _currentTab.value = AppTab.COMMUNITY
                }
            }
        }
    }

    // Profile Actions
    fun updateProfile(
        name: String,
        district: String,
        cropsStr: String,
        bio: String,
        avatarUri: String? = null,
        userType: UserType = UserType.FARMER
    ) {
        val crops = cropsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _currentUser.update {
            it.copy(
                name = name.trim(),
                district = district.trim(),
                mainCrops = crops.ifEmpty { listOf("Wheat", "Maize") },
                bio = bio.trim(),
                avatarUri = avatarUri ?: it.avatarUri,
                userType = userType,
                isExpert = (userType == UserType.EXPERT)
            )
        }
        _showEditProfileDialog.value = false
    }

    // UI Dialog triggers
    fun openCreatePostSheet() {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
        } else {
            _showCreatePostSheet.value = true
        }
    }
    fun closeCreatePostSheet() { _showCreatePostSheet.value = false }

    fun openCreateQuestionSheet() {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
        } else {
            _showCreateQuestionSheet.value = true
        }
    }
    fun closeCreateQuestionSheet() { _showCreateQuestionSheet.value = false }

    fun openCreateListingSheet() {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
        } else {
            _showCreateListingSheet.value = true
        }
    }
    fun closeCreateListingSheet() { _showCreateListingSheet.value = false }

    fun openComments(post: Post) { _activeCommentsPost.value = post }
    fun closeComments() { _activeCommentsPost.value = null }

    fun openContactSeller(listing: MarketplaceListing) {
        _activeContactListing.value = listing
        if (_isLoggedIn.value) {
            val cached = _resolvedSellerPhones.value[listing.id]
            if (cached.isNullOrBlank()) {
                loadListingContactPhone(listing.id)
            }
        }
    }

    fun loadListingContactPhone(listingId: String) {
        if (!_isLoggedIn.value || !FirebaseProvider.isAvailable) return
        if (listingId.isBlank()) return
        _loadingContactListingId.value = listingId
        viewModelScope.launch {
            productRepository.getProductContactPhone(listingId)
                .onSuccess { phone ->
                    if (!phone.isNullOrBlank()) {
                        _resolvedSellerPhones.update { it + (listingId to phone) }
                        rebuildListings()
                        _activeContactListing.value?.let { active ->
                            if (active.id == listingId) {
                                _activeContactListing.value = active.copy(sellerPhone = phone)
                            }
                        }
                    }
                }
                .onFailure { error ->
                    Log.w(TAG, "Unable to load contact phone for $listingId: ${error.message}")
                }
            if (_loadingContactListingId.value == listingId) {
                _loadingContactListingId.value = null
            }
        }
    }

    fun closeContactSeller() {
        _activeContactListing.value = null
        _loadingContactListingId.value = null
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String = ""
    ) {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        if (!FirebaseProvider.isAvailable) return
        viewModelScope.launch {
            reportRepository.submitReport(targetType, targetId, reason, details)
                .onSuccess {
                    _actionFeedbackMessage.value = "Report submitted for moderator review."
                }
                .onFailure { error ->
                    _actionFeedbackMessage.value = error.localizedMessage ?: "Failed to submit report."
                }
        }
    }

    fun openWeatherMandi() { _showWeatherMandiDialog.value = true }
    fun closeWeatherMandi() { _showWeatherMandiDialog.value = false }

    fun openUpdateMandiDialog() { _showUpdateMandiDialog.value = true }
    fun closeUpdateMandiDialog() { _showUpdateMandiDialog.value = false }

    fun openAgriGuides() { _showAgriGuidesDialog.value = true }
    fun closeAgriGuides() { _showAgriGuidesDialog.value = false }

    fun openEditProfile() { _showEditProfileDialog.value = true }
    fun closeEditProfile() { _showEditProfileDialog.value = false }

    fun openSettings() { _showSettingsDialog.value = true }
    fun closeSettings() { _showSettingsDialog.value = false }

    fun openAuth() {
        _showAuthDialog.value = true
    }
    fun closeAuth() { _showAuthDialog.value = false }

    // ==========================================
    // FARM UTILITY & HOME SUB-SCREEN ACTIONS
    // ==========================================
    fun setHomeSubScreen(subScreen: HomeSubScreen) {
        _homeSubScreen.value = subScreen
    }

    fun openCreateCropDialog() { _showCreateCropDialog.value = true }
    fun closeCreateCropDialog() { _showCreateCropDialog.value = false }

    fun addFarmCrop(crop: FarmCrop) {
        _farmCrops.update { listOf(crop) + it }
        _showCreateCropDialog.value = false
        pushNotification(
            NotificationItem(
                id = "notif_crop_${System.currentTimeMillis()}",
                type = NotificationType.CROP_REMINDER,
                title = "نئی فصل پلانر میں شامل ہوگئی",
                titleEn = "Crop Added: ${crop.cropName}",
                titlePs = "نوی فصل زیات شو: ${crop.cropName}",
                message = "${crop.cropNameUrdu} (${crop.areaAcres} ایکڑ) کے لیے کھاد اور سپرے کا شیڈول تیار ہے۔",
                messageEn = "Schedule ready for ${crop.cropName} (${crop.areaAcres} acres) in ${crop.district}.",
                messagePs = "د ${crop.cropName} (${crop.areaAcres} جریبه) لپاره د سرې او سپرې مهالوېش چمتو دی.",
                timestamp = "Just now",
                isRead = false,
                actorName = "Crop Planner",
                targetPostId = crop.id,
                category = "CROP"
            )
        )
    }

    fun deleteFarmCrop(cropId: String) {
        val currentList = _farmCrops.value
        val index = currentList.indexOfFirst { it.id == cropId }
        if (index < 0) return
        val removed = currentList[index]
        _farmCrops.update { it.filterNot { c -> c.id == cropId } }
        cropUndoJob?.cancel()
        _cropUndoState.value = DeletedCropUndo(removed, index)
        cropUndoJob = viewModelScope.launch {
            delay(5000L)
            _cropUndoState.value = null
        }
    }

    fun undoDeleteFarmCrop() {
        val undo = _cropUndoState.value ?: return
        cropUndoJob?.cancel()
        _cropUndoState.value = null
        _farmCrops.update { current ->
            if (current.any { it.id == undo.crop.id }) current
            else current.toMutableList().apply {
                add(undo.index.coerceIn(0, size), undo.crop)
            }
        }
    }

    fun dismissCropUndo() {
        cropUndoJob?.cancel()
        _cropUndoState.value = null
    }

    fun toggleCropNutrient(cropId: String, nutrientId: String) {
        var completedCropName: String? = null
        _farmCrops.update { list ->
            list.map { crop ->
                if (crop.id == cropId) {
                    val updatedSchedule = crop.nutrientsSchedule.map { item ->
                        if (item.id == nutrientId) item.copy(isCompleted = !item.isCompleted) else item
                    }
                    val updatedCrop = crop.copy(nutrientsSchedule = updatedSchedule)
                    if (updatedSchedule.isNotEmpty() && updatedSchedule.all { it.isCompleted } && !crop.nutrientsSchedule.all { it.isCompleted }) {
                        completedCropName = updatedCrop.cropName
                    }
                    updatedCrop
                } else crop
            }
        }
        completedCropName?.let { name ->
            pushNotification(
                NotificationItem(
                    id = "notif_nut_done_${System.currentTimeMillis()}",
                    type = NotificationType.CROP_REMINDER,
                    title = "$name کی تمام کھادیں مکمل",
                    titleEn = "Nutrients Completed: $name",
                    titlePs = "د $name ټول منرالونه بشپړ شول",
                    message = "$name کے لیے کھاد اور منرلز کا 100% ہدف مکمل ہو گیا۔",
                    messageEn = "100% of planned nutrients and minerals for $name are marked applied.",
                    messagePs = "د $name لپاره ټول پلان شوي منرالونه 100% پوره شول.",
                    timestamp = "Just now",
                    isRead = false,
                    actorName = "Crop Planner",
                    targetPostId = cropId,
                    category = "CROP"
                )
            )
        }
    }

    fun addCropNutrient(cropId: String, nutrient: NutrientItem) {
        _farmCrops.update { list ->
            list.map { crop ->
                if (crop.id == cropId) {
                    crop.copy(nutrientsSchedule = crop.nutrientsSchedule + nutrient)
                } else crop
            }
        }
    }

    fun deleteCropNutrient(cropId: String, nutrientId: String) {
        val crop = _farmCrops.value.find { it.id == cropId } ?: return
        val index = crop.nutrientsSchedule.indexOfFirst { it.id == nutrientId }
        if (index < 0) return
        val removed = crop.nutrientsSchedule[index]
        _farmCrops.update { list ->
            list.map { c ->
                if (c.id == cropId) {
                    c.copy(nutrientsSchedule = c.nutrientsSchedule.filterNot { it.id == nutrientId })
                } else c
            }
        }
        nutrientUndoJob?.cancel()
        _nutrientUndoState.value = DeletedNutrientUndo(cropId, removed, index)
        nutrientUndoJob = viewModelScope.launch {
            delay(5000L)
            _nutrientUndoState.value = null
        }
    }

    fun undoDeleteCropNutrient() {
        val undo = _nutrientUndoState.value ?: return
        nutrientUndoJob?.cancel()
        _nutrientUndoState.value = null
        _farmCrops.update { list ->
            list.map { crop ->
                if (crop.id == undo.cropId) {
                    if (crop.nutrientsSchedule.any { it.id == undo.nutrient.id }) crop
                    else {
                        val mutable = crop.nutrientsSchedule.toMutableList()
                        mutable.add(undo.index.coerceIn(0, mutable.size), undo.nutrient)
                        crop.copy(nutrientsSchedule = mutable)
                    }
                } else crop
            }
        }
    }

    fun dismissNutrientUndo() {
        nutrientUndoJob?.cancel()
        _nutrientUndoState.value = null
    }

    fun openAddKhataDialog() { _showAddKhataDialog.value = true }
    fun closeAddKhataDialog() { _showAddKhataDialog.value = false }

    fun addKhataEntry(entry: KhataEntry) {
        _khataEntries.update { listOf(entry) + it }
        _showAddKhataDialog.value = false
        val isIncome = entry.type == KhataType.INCOME
        pushNotification(
            NotificationItem(
                id = "notif_khata_${System.currentTimeMillis()}",
                type = NotificationType.KHATA_ALERT,
                title = if (isIncome) "نئی آمدن درج ہوئی" else "نیا خرچہ درج ہوا",
                titleEn = if (isIncome) "Ledger Income Added" else "Ledger Expense Added",
                titlePs = if (isIncome) "نوی عاید ثبت شو" else "نوی لګښت ثبت شو",
                message = "${entry.cropName}: PKR ${entry.amount} (${entry.category})",
                messageEn = "${entry.cropName}: PKR ${entry.amount} for ${entry.category}.",
                messagePs = "${entry.cropName}: PKR ${entry.amount} (${entry.category}).",
                timestamp = "Just now",
                isRead = false,
                actorName = "Farm Ledger",
                targetPostId = entry.id,
                category = "KHATA"
            )
        )
    }

    fun deleteKhataEntry(entryId: String) {
        val currentList = _khataEntries.value
        val index = currentList.indexOfFirst { it.id == entryId }
        if (index < 0) return
        val removed = currentList[index]
        _khataEntries.update { it.filterNot { e -> e.id == entryId } }
        khataUndoJob?.cancel()
        _khataUndoState.value = DeletedKhataUndo(removed, index)
        khataUndoJob = viewModelScope.launch {
            delay(5000L)
            _khataUndoState.value = null
        }
    }

    fun undoDeleteKhataEntry() {
        val undo = _khataUndoState.value ?: return
        khataUndoJob?.cancel()
        _khataUndoState.value = null
        _khataEntries.update { current ->
            if (current.any { it.id == undo.entry.id }) current
            else current.toMutableList().apply {
                add(undo.index.coerceIn(0, size), undo.entry)
            }
        }
    }

    fun dismissKhataUndo() {
        khataUndoJob?.cancel()
        _khataUndoState.value = null
    }

    // ==========================================
    // COMMUNITY POSTS ACTIONS (Text, Voice, Picture)
    // ==========================================
    fun setCommunityFilter(filter: String) {
        _communityFilter.value = filter
    }

    fun openCreateCommunityPost() {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
        } else {
            _showCreateCommunityPostDialog.value = true
        }
    }
    fun closeCreateCommunityPost() { _showCreateCommunityPostDialog.value = false }

    fun addCommunityPost(post: CommunityPost, appContext: Context? = null) {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val safePostId = FirestoreSanitizers.sanitizeId(post.id, "post")
        val normalizedPost = post.copy(id = safePostId)
        localFallbackCommunityPosts = listOf(normalizedPost) + localFallbackCommunityPosts
        rebuildCommunityPosts()
        _showCreateCommunityPostDialog.value = false

        val role = activeUserProfile?.resolvedRole ?: KisaanRole.fromUserType(_currentUser.value.userType)
        if (FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                val uploadedImageUrl = if (appContext != null && !normalizedPost.imageUri.isNullOrBlank()) {
                    storageRepository.uploadPostImage(appContext.applicationContext, safePostId, normalizedPost.imageUri)
                        .getOrNull()
                        .orEmpty()
                } else {
                    FirestoreSanitizers.sanitizeHttpsUrl(normalizedPost.imageUri)
                }
                val uploadedVoiceUrl = if (appContext != null && !normalizedPost.voiceUri.isNullOrBlank()) {
                    storageRepository.uploadPostVoice(appContext.applicationContext, safePostId, normalizedPost.voiceUri)
                        .getOrNull()
                        .orEmpty()
                } else {
                    FirestoreSanitizers.sanitizeHttpsUrl(normalizedPost.voiceUri)
                }

                postRepository.createPost(
                    postId = safePostId,
                    authorName = _currentUser.value.name,
                    authorRole = role,
                    authorDistrict = _currentUser.value.district,
                    authorAvatarUrl = activeUserProfile?.profileImageUrl.orEmpty(),
                    text = normalizedPost.text,
                    category = normalizedPost.category,
                    district = normalizedPost.district,
                    imageUrl = uploadedImageUrl,
                    voiceUrl = uploadedVoiceUrl,
                    voiceDurationSeconds = normalizedPost.voiceDurationSeconds
                ).onFailure { error ->
                    _actionFeedbackMessage.value = error.localizedMessage ?: "Post saved locally; cloud sync failed."
                }
            }
        }
    }

    fun toggleCommunityPostLike(postId: String) {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val isRemote = remotePostDocs.any { it.postId == postId }
        if (isRemote) {
            val currentlyLiked = postId in likedPostIds
            likedPostIds = if (currentlyLiked) likedPostIds - postId else likedPostIds + postId
            remotePostDocs = remotePostDocs.map { doc ->
                if (doc.postId == postId) {
                    val nextCount = if (!currentlyLiked) doc.likeCount + 1L else (doc.likeCount - 1L).coerceAtLeast(0L)
                    doc.copy(likeCount = nextCount)
                } else doc
            }
            rebuildCommunityPosts()
            viewModelScope.launch {
                postRepository.toggleLike(postId, currentlyLiked).onFailure { error ->
                    Log.w(TAG, "toggleLike failed for $postId: ${error.message}")
                }
            }
        } else {
            localFallbackCommunityPosts = localFallbackCommunityPosts.map { post ->
                if (post.id == postId) {
                    val newIsLiked = !post.isLiked
                    val newCount = if (newIsLiked) post.likeCount + 1 else maxOf(0, post.likeCount - 1)
                    post.copy(isLiked = newIsLiked, likeCount = newCount)
                } else post
            }
            rebuildCommunityPosts()
        }
    }

    fun toggleCommunityPostSave(postId: String) {
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val currentPost = _communityPosts.value.firstOrNull { it.id == postId } ?: return
        val currentlySaved = currentPost.isSaved || (postId in savedPostIds)
        savedPostIds = if (currentlySaved) savedPostIds - postId else savedPostIds + postId
        localFallbackCommunityPosts = localFallbackCommunityPosts.map { post ->
            if (post.id == postId) post.copy(isSaved = !currentlySaved) else post
        }
        rebuildCommunityPosts()

        if (FirestoreSanitizers.isValidId(postId) && FirebaseProvider.isAvailable) {
            viewModelScope.launch {
                postRepository.toggleSavePost(postId, currentlySaved).onFailure { error ->
                    Log.w(TAG, "toggleSavePost failed for $postId: ${error.message}")
                }
            }
        }
    }

    fun addCommunityComment(postId: String, text: String) {
        if (text.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val role = activeUserProfile?.resolvedRole ?: KisaanRole.fromUserType(_currentUser.value.userType)
        val newComment = Comment(
            id = "c_${System.currentTimeMillis()}",
            authorName = _currentUser.value.name,
            authorDistrict = _currentUser.value.district,
            text = text.trim(),
            timestamp = "Just now",
            isExpert = role == KisaanRole.EXPERT,
            authorType = role.mappedUserType
        )

        if (remotePostDocs.any { it.postId == postId }) {
            val current = remoteCommentsByPostId[postId].orEmpty()
            remoteCommentsByPostId = remoteCommentsByPostId + (postId to (current + newComment))
            rebuildCommunityPosts()
            viewModelScope.launch {
                postRepository.addComment(
                    postId = postId,
                    parentCommentId = null,
                    authorName = _currentUser.value.name,
                    authorRole = role,
                    authorDistrict = _currentUser.value.district,
                    text = text
                ).onSuccess {
                    postRepository.fetchComments(postId).onSuccess { docs ->
                        remoteCommentsByPostId = remoteCommentsByPostId + (postId to CommentDoc.toNestedComments(docs))
                        rebuildCommunityPosts()
                    }
                }
            }
        } else {
            localFallbackCommunityPosts = localFallbackCommunityPosts.map { post ->
                if (post.id == postId) post.copy(comments = post.comments + newComment) else post
            }
            rebuildCommunityPosts()
        }
    }

    fun addCommunityReply(postId: String, commentId: String, text: String) {
        if (text.isBlank()) return
        if (!_isLoggedIn.value) {
            _showAuthDialog.value = true
            return
        }
        val role = activeUserProfile?.resolvedRole ?: KisaanRole.fromUserType(_currentUser.value.userType)
        val newReply = ReplyComment(
            id = "r_${System.currentTimeMillis()}",
            authorName = _currentUser.value.name,
            authorType = role.mappedUserType,
            authorDistrict = _currentUser.value.district,
            text = text.trim(),
            timestamp = "Just now"
        )

        if (remotePostDocs.any { it.postId == postId }) {
            val updatedComments = remoteCommentsByPostId[postId].orEmpty().map { comment ->
                if (comment.id == commentId) comment.copy(replies = comment.replies + newReply) else comment
            }
            remoteCommentsByPostId = remoteCommentsByPostId + (postId to updatedComments)
            rebuildCommunityPosts()
            viewModelScope.launch {
                postRepository.addComment(
                    postId = postId,
                    parentCommentId = commentId,
                    authorName = _currentUser.value.name,
                    authorRole = role,
                    authorDistrict = _currentUser.value.district,
                    text = text
                ).onSuccess {
                    postRepository.fetchComments(postId).onSuccess { docs ->
                        remoteCommentsByPostId = remoteCommentsByPostId + (postId to CommentDoc.toNestedComments(docs))
                        rebuildCommunityPosts()
                    }
                }
            }
        } else {
            localFallbackCommunityPosts = localFallbackCommunityPosts.map { post ->
                if (post.id == postId) {
                    val updatedComments = post.comments.map { comment ->
                        if (comment.id == commentId) comment.copy(replies = comment.replies + newReply) else comment
                    }
                    post.copy(comments = updatedComments)
                } else post
            }
            rebuildCommunityPosts()
        }
    }

    fun toggleCommunityCommentLike(postId: String, commentId: String) {
        var newLiked = false
        if (remotePostDocs.any { it.postId == postId }) {
            val updatedComments = remoteCommentsByPostId[postId].orEmpty().map { comment ->
                if (comment.id == commentId) {
                    newLiked = !comment.isLiked
                    val newCount = if (newLiked) comment.likeCount + 1 else maxOf(0, comment.likeCount - 1)
                    comment.copy(isLiked = newLiked, likeCount = newCount)
                } else comment
            }
            remoteCommentsByPostId = remoteCommentsByPostId + (postId to updatedComments)
            rebuildCommunityPosts()
            if (_isLoggedIn.value) {
                viewModelScope.launch {
                    postRepository.toggleCommentLike(postId, commentId, newLiked)
                }
            }
        } else {
            localFallbackCommunityPosts = localFallbackCommunityPosts.map { post ->
                if (post.id == postId) {
                    val updatedComments = post.comments.map { comment ->
                        if (comment.id == commentId) {
                            val liked = !comment.isLiked
                            val newCount = if (liked) comment.likeCount + 1 else maxOf(0, comment.likeCount - 1)
                            comment.copy(isLiked = liked, likeCount = newCount)
                        } else comment
                    }
                    post.copy(comments = updatedComments)
                } else post
            }
            rebuildCommunityPosts()
        }
    }

    fun toggleCommunityReplyLike(postId: String, commentId: String, replyId: String) {
        var newLiked = false
        if (remotePostDocs.any { it.postId == postId }) {
            val updatedComments = remoteCommentsByPostId[postId].orEmpty().map { comment ->
                if (comment.id == commentId) {
                    val updatedReplies = comment.replies.map { reply ->
                        if (reply.id == replyId) {
                            newLiked = !reply.isLiked
                            val newCount = if (newLiked) reply.likeCount + 1 else maxOf(0, reply.likeCount - 1)
                            reply.copy(isLiked = newLiked, likeCount = newCount)
                        } else reply
                    }
                    comment.copy(replies = updatedReplies)
                } else comment
            }
            remoteCommentsByPostId = remoteCommentsByPostId + (postId to updatedComments)
            rebuildCommunityPosts()
            if (_isLoggedIn.value) {
                viewModelScope.launch {
                    postRepository.toggleCommentLike(postId, replyId, newLiked)
                }
            }
        } else {
            localFallbackCommunityPosts = localFallbackCommunityPosts.map { post ->
                if (post.id == postId) {
                    val updatedComments = post.comments.map { comment ->
                        if (comment.id == commentId) {
                            val updatedReplies = comment.replies.map { reply ->
                                if (reply.id == replyId) {
                                    val liked = !reply.isLiked
                                    val newCount = if (liked) reply.likeCount + 1 else maxOf(0, reply.likeCount - 1)
                                    reply.copy(isLiked = liked, likeCount = newCount)
                                } else reply
                            }
                            comment.copy(replies = updatedReplies)
                        } else comment
                    }
                    post.copy(comments = updatedComments)
                } else post
            }
            rebuildCommunityPosts()
        }
    }

    private companion object {
        const val TAG = "KisaanBhaiViewModel"
    }
}
