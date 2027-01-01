package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.SampleData
import com.example.localization.AppLanguage
import com.example.localization.Strings
import com.example.ui.auth.AuthState
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.GoogleSignInScreen
import com.example.ui.components.*
import com.example.ui.profile.ProfileSaveState
import com.example.ui.profile.ProfileSetupScreen
import com.example.ui.profile.UserViewModel
import com.example.ui.screens.*
import com.example.ui.theme.KisaanBookTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.HomeSubScreen
import com.example.viewmodel.KisaanBhaiViewModel

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun KisaanBhaiApp(
    viewModel: KisaanBhaiViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    userViewModel: UserViewModel = viewModel()
) {
    val context = LocalContext.current
    val activityContext = remember(context) { context.findActivity() ?: context }

    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val isGuestBrowsing by authViewModel.isGuestBrowsing.collectAsStateWithLifecycle()
    val isSigningIn by authViewModel.isSigningIn.collectAsStateWithLifecycle()
    val authErrorMessage by authViewModel.authErrorMessage.collectAsStateWithLifecycle()
    val authSuccessMessage by authViewModel.authSuccessMessage.collectAsStateWithLifecycle()
    val profileSaveState by userViewModel.saveState.collectAsStateWithLifecycle()

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val homeSubScreen by viewModel.homeSubScreen.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val resolvedSellerPhones by viewModel.resolvedSellerPhones.collectAsStateWithLifecycle()
    val loadingContactListingId by viewModel.loadingContactListingId.collectAsStateWithLifecycle()
    val actionFeedbackMessage by viewModel.actionFeedbackMessage.collectAsStateWithLifecycle()

    val farmCrops by viewModel.farmCrops.collectAsStateWithLifecycle()
    val khataEntries by viewModel.khataEntries.collectAsStateWithLifecycle()
    val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val communityFilter by viewModel.communityFilter.collectAsStateWithLifecycle()

    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val activeStory by viewModel.activeStory.collectAsStateWithLifecycle()
    val activeFullscreenPost by viewModel.activeFullscreenPost.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val listings by viewModel.listings.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val cropUndoState by viewModel.cropUndoState.collectAsStateWithLifecycle()
    val nutrientUndoState by viewModel.nutrientUndoState.collectAsStateWithLifecycle()
    val khataUndoState by viewModel.khataUndoState.collectAsStateWithLifecycle()
    val notificationUndoState by viewModel.notificationUndoState.collectAsStateWithLifecycle()

    val selectedDistrict by viewModel.selectedDistrict.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()

    val showAddKhataDialog by viewModel.showAddKhataDialog.collectAsStateWithLifecycle()
    val showCreateCropDialog by viewModel.showCreateCropDialog.collectAsStateWithLifecycle()
    val showCreateCommunityPostDialog by viewModel.showCreateCommunityPostDialog.collectAsStateWithLifecycle()

    val showCreatePostSheet by viewModel.showCreatePostSheet.collectAsStateWithLifecycle()
    val showCreateQuestionSheet by viewModel.showCreateQuestionSheet.collectAsStateWithLifecycle()
    val showCreateListingSheet by viewModel.showCreateListingSheet.collectAsStateWithLifecycle()
    val showCreateStoryDialog by viewModel.showCreateStoryDialog.collectAsStateWithLifecycle()
    val activeCommentsPost by viewModel.activeCommentsPost.collectAsStateWithLifecycle()
    val activeContactListing by viewModel.activeContactListing.collectAsStateWithLifecycle()

    val showAgriGuidesDialog by viewModel.showAgriGuidesDialog.collectAsStateWithLifecycle()
    val showEditProfileDialog by viewModel.showEditProfileDialog.collectAsStateWithLifecycle()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsStateWithLifecycle()
    val showAuthDialog by viewModel.showAuthDialog.collectAsStateWithLifecycle()

    var showDistrictPickerDialog by remember { mutableStateOf(false) }

    val activeProfile = when (val state = authState) {
        is AuthState.Authenticated -> state.profile
        is AuthState.ProfileIncomplete -> state.profile
        else -> null
    }

    LaunchedEffect(activeProfile) {
        viewModel.syncAuthenticatedFarmer(activeProfile)
    }

    LaunchedEffect(actionFeedbackMessage) {
        val msg = actionFeedbackMessage
        if (!msg.isNullOrBlank()) {
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearActionFeedback()
        }
    }

    val unreadNotifCount = remember(notifications) {
        notifications.count { !it.isRead }
    }

    val isUrduOrPashto = appLanguage == AppLanguage.URDU || appLanguage == AppLanguage.PASHTO
    val layoutDirection = if (isUrduOrPashto) LayoutDirection.Rtl else LayoutDirection.Ltr

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer
    )

    KisaanBookTheme(
        themeMode = themeMode,
        isUrduOrPashto = isUrduOrPashto
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            when (val currentAuth = authState) {
                is AuthState.Loading -> {
                    if (!isGuestBrowsing) {
                        AuthLoadingScreen(appLanguage = appLanguage)
                    } else {
                        MainAppShell(
                            viewModel = viewModel,
                            authViewModel = authViewModel,
                            userViewModel = userViewModel,
                            activityContext = activityContext,
                            activeProfile = activeProfile,
                            profileSaveState = profileSaveState,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            authSuccessMessage = authSuccessMessage,
                            themeMode = themeMode,
                            appLanguage = appLanguage,
                            currentTab = currentTab,
                            homeSubScreen = homeSubScreen,
                            currentUser = currentUser,
                            isLoggedIn = isLoggedIn,
                            resolvedSellerPhones = resolvedSellerPhones,
                            loadingContactListingId = loadingContactListingId,
                            farmCrops = farmCrops,
                            khataEntries = khataEntries,
                            communityPosts = communityPosts,
                            communityFilter = communityFilter,
                            posts = posts,
                            stories = stories,
                            activeStory = activeStory,
                            activeFullscreenPost = activeFullscreenPost,
                            questions = questions,
                            listings = listings,
                            notifications = notifications,
                            notificationPrefs = notificationPrefs,
                            cropUndoState = cropUndoState,
                            nutrientUndoState = nutrientUndoState,
                            khataUndoState = khataUndoState,
                            notificationUndoState = notificationUndoState,
                            selectedDistrict = selectedDistrict,
                            weatherState = weatherState,
                            unreadNotifCount = unreadNotifCount,
                            showAddKhataDialog = showAddKhataDialog,
                            showCreateCropDialog = showCreateCropDialog,
                            showCreateCommunityPostDialog = showCreateCommunityPostDialog,
                            showCreatePostSheet = showCreatePostSheet,
                            showCreateQuestionSheet = showCreateQuestionSheet,
                            showCreateListingSheet = showCreateListingSheet,
                            showCreateStoryDialog = showCreateStoryDialog,
                            activeCommentsPost = activeCommentsPost,
                            activeContactListing = activeContactListing,
                            showAgriGuidesDialog = showAgriGuidesDialog,
                            showEditProfileDialog = showEditProfileDialog,
                            showSettingsDialog = showSettingsDialog,
                            showAuthDialog = showAuthDialog,
                            showDistrictPickerDialog = showDistrictPickerDialog,
                            onDismissDistrictPicker = { showDistrictPickerDialog = false },
                            navItemColors = navItemColors
                        )
                    }
                }

                is AuthState.ProfileError -> {
                    ProfileSyncErrorScreen(
                        appLanguage = appLanguage,
                        message = currentAuth.message,
                        onRetry = { authViewModel.retryProfileSync() },
                        onLogout = { authViewModel.signOut(activityContext) }
                    )
                }

                is AuthState.ProfileIncomplete -> {
                    ProfileSetupScreen(
                        initialProfile = currentAuth.profile,
                        appLanguage = appLanguage,
                        saveState = profileSaveState,
                        onSubmit = { update ->
                            userViewModel.saveProfile(
                                uid = currentAuth.profile.uid,
                                update = update,
                                context = activityContext,
                                fallbackAvatarUrl = currentAuth.profile.profileImageUrl
                            ) { saved ->
                                userViewModel.resetSaveState()
                                authViewModel.onProfileUpdated(saved)
                            }
                        },
                        onSignOutClick = {
                            userViewModel.resetSaveState()
                            authViewModel.signOut(activityContext)
                        }
                    )
                }

                is AuthState.Unauthenticated -> {
                    if (!isGuestBrowsing) {
                        GoogleSignInScreen(
                            appLanguage = appLanguage,
                            isSigningIn = isSigningIn,
                            errorMessage = authErrorMessage,
                            successMessage = authSuccessMessage,
                            onLanguageSelected = { viewModel.setLanguage(it) },
                            onContinueWithGoogle = { authViewModel.signInWithGoogle(activityContext) },
                            onEmailSignIn = { email, password -> authViewModel.signInWithEmail(email, password) },
                            onEmailRegister = { name, email, password -> authViewModel.registerWithEmail(name, email, password) },
                            onForgotPassword = { email -> authViewModel.sendPasswordReset(email) },
                            onContinueAsGuest = { authViewModel.continueAsGuest() },
                            onDismissError = { authViewModel.clearAuthError() }
                        )
                    } else {
                        MainAppShell(
                            viewModel = viewModel,
                            authViewModel = authViewModel,
                            userViewModel = userViewModel,
                            activityContext = activityContext,
                            activeProfile = null,
                            profileSaveState = profileSaveState,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            authSuccessMessage = authSuccessMessage,
                            themeMode = themeMode,
                            appLanguage = appLanguage,
                            currentTab = currentTab,
                            homeSubScreen = homeSubScreen,
                            currentUser = currentUser,
                            isLoggedIn = isLoggedIn,
                            resolvedSellerPhones = resolvedSellerPhones,
                            loadingContactListingId = loadingContactListingId,
                            farmCrops = farmCrops,
                            khataEntries = khataEntries,
                            communityPosts = communityPosts,
                            communityFilter = communityFilter,
                            posts = posts,
                            stories = stories,
                            activeStory = activeStory,
                            activeFullscreenPost = activeFullscreenPost,
                            questions = questions,
                            listings = listings,
                            notifications = notifications,
                            notificationPrefs = notificationPrefs,
                            cropUndoState = cropUndoState,
                            nutrientUndoState = nutrientUndoState,
                            khataUndoState = khataUndoState,
                            notificationUndoState = notificationUndoState,
                            selectedDistrict = selectedDistrict,
                            weatherState = weatherState,
                            unreadNotifCount = unreadNotifCount,
                            showAddKhataDialog = showAddKhataDialog,
                            showCreateCropDialog = showCreateCropDialog,
                            showCreateCommunityPostDialog = showCreateCommunityPostDialog,
                            showCreatePostSheet = showCreatePostSheet,
                            showCreateQuestionSheet = showCreateQuestionSheet,
                            showCreateListingSheet = showCreateListingSheet,
                            showCreateStoryDialog = showCreateStoryDialog,
                            activeCommentsPost = activeCommentsPost,
                            activeContactListing = activeContactListing,
                            showAgriGuidesDialog = showAgriGuidesDialog,
                            showEditProfileDialog = showEditProfileDialog,
                            showSettingsDialog = showSettingsDialog,
                            showAuthDialog = showAuthDialog,
                            showDistrictPickerDialog = showDistrictPickerDialog,
                            onDismissDistrictPicker = { showDistrictPickerDialog = false },
                            navItemColors = navItemColors
                        )
                    }
                }

                is AuthState.Authenticated -> {
                    val sessionUid = currentAuth.profile.uid
                    key(sessionUid) {
                        MainAppShell(
                            viewModel = viewModel,
                            authViewModel = authViewModel,
                            userViewModel = userViewModel,
                            activityContext = activityContext,
                            activeProfile = currentAuth.profile,
                            profileSaveState = profileSaveState,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            authSuccessMessage = authSuccessMessage,
                            themeMode = themeMode,
                            appLanguage = appLanguage,
                            currentTab = currentTab,
                            homeSubScreen = homeSubScreen,
                            currentUser = currentUser,
                            isLoggedIn = isLoggedIn,
                            resolvedSellerPhones = resolvedSellerPhones,
                            loadingContactListingId = loadingContactListingId,
                            farmCrops = farmCrops,
                            khataEntries = khataEntries,
                            communityPosts = communityPosts,
                            communityFilter = communityFilter,
                            posts = posts,
                            stories = stories,
                            activeStory = activeStory,
                            activeFullscreenPost = activeFullscreenPost,
                            questions = questions,
                            listings = listings,
                            notifications = notifications,
                            notificationPrefs = notificationPrefs,
                            cropUndoState = cropUndoState,
                            nutrientUndoState = nutrientUndoState,
                            khataUndoState = khataUndoState,
                            notificationUndoState = notificationUndoState,
                            selectedDistrict = selectedDistrict,
                            weatherState = weatherState,
                            unreadNotifCount = unreadNotifCount,
                            showAddKhataDialog = showAddKhataDialog,
                            showCreateCropDialog = showCreateCropDialog,
                            showCreateCommunityPostDialog = showCreateCommunityPostDialog,
                            showCreatePostSheet = showCreatePostSheet,
                            showCreateQuestionSheet = showCreateQuestionSheet,
                            showCreateListingSheet = showCreateListingSheet,
                            showCreateStoryDialog = showCreateStoryDialog,
                            activeCommentsPost = activeCommentsPost,
                            activeContactListing = activeContactListing,
                            showAgriGuidesDialog = showAgriGuidesDialog,
                            showEditProfileDialog = showEditProfileDialog,
                            showSettingsDialog = showSettingsDialog,
                            showAuthDialog = showAuthDialog,
                            showDistrictPickerDialog = showDistrictPickerDialog,
                            onDismissDistrictPicker = { showDistrictPickerDialog = false },
                            navItemColors = navItemColors
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: KisaanBhaiViewModel,
    authViewModel: AuthViewModel,
    userViewModel: UserViewModel,
    activityContext: Context,
    activeProfile: com.example.data.model.UserProfile?,
    profileSaveState: ProfileSaveState,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    authSuccessMessage: String?,
    themeMode: com.example.ui.theme.ThemeMode,
    appLanguage: AppLanguage,
    currentTab: AppTab,
    homeSubScreen: HomeSubScreen,
    currentUser: com.example.model.Farmer,
    isLoggedIn: Boolean,
    resolvedSellerPhones: Map<String, String>,
    loadingContactListingId: String?,
    farmCrops: List<com.example.model.FarmCrop>,
    khataEntries: List<com.example.model.KhataEntry>,
    communityPosts: List<com.example.model.CommunityPost>,
    communityFilter: String,
    posts: List<com.example.model.Post>,
    stories: List<com.example.model.FarmerStory>,
    activeStory: com.example.model.FarmerStory?,
    activeFullscreenPost: com.example.model.Post?,
    questions: List<com.example.model.Question>,
    listings: List<com.example.model.MarketplaceListing>,
    notifications: List<com.example.model.NotificationItem>,
    notificationPrefs: com.example.viewmodel.NotificationPreferences,
    cropUndoState: com.example.viewmodel.DeletedCropUndo?,
    nutrientUndoState: com.example.viewmodel.DeletedNutrientUndo?,
    khataUndoState: com.example.viewmodel.DeletedKhataUndo?,
    notificationUndoState: com.example.viewmodel.DeletedNotificationUndo?,
    selectedDistrict: String,
    weatherState: com.example.model.WeatherUiState,
    unreadNotifCount: Int,
    showAddKhataDialog: Boolean,
    showCreateCropDialog: Boolean,
    showCreateCommunityPostDialog: Boolean,
    showCreatePostSheet: Boolean,
    showCreateQuestionSheet: Boolean,
    showCreateListingSheet: Boolean,
    showCreateStoryDialog: Boolean,
    activeCommentsPost: com.example.model.Post?,
    activeContactListing: com.example.model.MarketplaceListing?,
    showAgriGuidesDialog: Boolean,
    showEditProfileDialog: Boolean,
    showSettingsDialog: Boolean,
    showAuthDialog: Boolean,
    showDistrictPickerDialog: Boolean,
    onDismissDistrictPicker: () -> Unit,
    navItemColors: NavigationBarItemColors
) {
    // Predictive back navigation
    BackHandler(enabled = currentTab != AppTab.HOME || homeSubScreen != HomeSubScreen.HOME_MAIN) {
        if (currentTab == AppTab.HOME && homeSubScreen != HomeSubScreen.HOME_MAIN) {
            viewModel.setHomeSubScreen(HomeSubScreen.HOME_MAIN)
        } else {
            viewModel.setTab(AppTab.HOME)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == AppTab.HOME,
                    onClick = {
                        viewModel.setTab(AppTab.HOME)
                        viewModel.setHomeSubScreen(HomeSubScreen.HOME_MAIN)
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.HOME) Icons.Default.Home else Icons.Outlined.Home,
                            contentDescription = Strings.tabHome(appLanguage)
                        )
                    },
                    label = {
                        Text(
                            text = Strings.tabHome(appLanguage),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_home")
                )

                NavigationBarItem(
                    selected = currentTab == AppTab.COMMUNITY,
                    onClick = { viewModel.setTab(AppTab.COMMUNITY) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.COMMUNITY) Icons.Default.Forum else Icons.Outlined.Forum,
                            contentDescription = Strings.tabCommunity(appLanguage)
                        )
                    },
                    label = {
                        Text(
                            text = Strings.tabCommunity(appLanguage),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_community")
                )

                NavigationBarItem(
                    selected = currentTab == AppTab.MARKETPLACE,
                    onClick = { viewModel.setTab(AppTab.MARKETPLACE) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.MARKETPLACE) Icons.Default.Storefront else Icons.Outlined.Storefront,
                            contentDescription = Strings.tabMarket(appLanguage)
                        )
                    },
                    label = {
                        Text(
                            text = Strings.tabMarket(appLanguage),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_marketplace")
                )

                NavigationBarItem(
                    selected = currentTab == AppTab.PROFILE,
                    onClick = { viewModel.setTab(AppTab.PROFILE) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.PROFILE) Icons.Default.Person else Icons.Outlined.Person,
                            contentDescription = Strings.tabProfile(appLanguage)
                        )
                    },
                    label = {
                        Text(
                            text = Strings.tabProfile(appLanguage),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_profile")
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Crossfade(targetState = currentTab, label = "tab_transition") { tab ->
                when (tab) {
                    AppTab.HOME -> {
                        when (homeSubScreen) {
                            HomeSubScreen.HOME_MAIN -> {
                                HomeScreen(
                                    currentUser = currentUser,
                                    farmCrops = farmCrops,
                                    khataEntries = khataEntries,
                                    selectedDistrict = selectedDistrict,
                                    weatherState = weatherState,
                                    unreadNotifCount = unreadNotifCount,
                                    appLanguage = appLanguage,
                                    onDistrictChange = { viewModel.setDetectedLocation(it) },
                                    onLocationResolved = { loc, lat, lon -> viewModel.setDetectedLocation(loc, lat, lon) },
                                    onRetryWeather = { viewModel.fetchWeatherForDistrict() },
                                    onNotificationClick = { viewModel.setTab(AppTab.NOTIFICATIONS) },
                                    onOpenPlantDoctor = { viewModel.setHomeSubScreen(HomeSubScreen.PLANT_DOCTOR) },
                                    onOpenMyCrops = { viewModel.setHomeSubScreen(HomeSubScreen.MY_CROPS) },
                                    onOpenCreateCrop = { viewModel.openCreateCropDialog() },
                                    onOpenKhata = { viewModel.setHomeSubScreen(HomeSubScreen.KHATA) },
                                    onOpenAddKhataEntry = { viewModel.openAddKhataDialog() },
                                    onOpenCalendar = { viewModel.setHomeSubScreen(HomeSubScreen.CALENDAR) }
                                )
                            }
                            HomeSubScreen.PLANT_DOCTOR -> {
                                PlantDoctorScreen(
                                    listings = listings,
                                    appLanguage = appLanguage,
                                    isLoggedIn = isLoggedIn,
                                    resolvedPhones = resolvedSellerPhones,
                                    onRequireAuth = { viewModel.openAuth() },
                                    onOpenListingContact = { viewModel.openContactSeller(it) },
                                    onBackClick = { viewModel.setHomeSubScreen(HomeSubScreen.HOME_MAIN) }
                                )
                            }
                            HomeSubScreen.MY_CROPS -> {
                                val dealers = remember {
                                    SampleData.allFarmersList.filter { it.userType == com.example.model.UserType.DEALER }
                                }
                                MyCropsScreen(
                                    crops = farmCrops,
                                    dealers = dealers,
                                    appLanguage = appLanguage,
                                    cropUndoState = cropUndoState,
                                    nutrientUndoState = nutrientUndoState,
                                    onAddCropClick = { viewModel.openCreateCropDialog() },
                                    onDeleteCrop = { viewModel.deleteFarmCrop(it) },
                                    onUndoDeleteCrop = { viewModel.undoDeleteFarmCrop() },
                                    onDismissCropUndo = { viewModel.dismissCropUndo() },
                                    onToggleNutrientCompleted = { cropId, nutrientId ->
                                        viewModel.toggleCropNutrient(cropId, nutrientId)
                                    },
                                    onAddNutrient = { cropId, nutrient ->
                                        viewModel.addCropNutrient(cropId, nutrient)
                                    },
                                    onDeleteNutrient = { cropId, nutrientId ->
                                        viewModel.deleteCropNutrient(cropId, nutrientId)
                                    },
                                    onUndoDeleteNutrient = { viewModel.undoDeleteCropNutrient() },
                                    onDismissNutrientUndo = { viewModel.dismissNutrientUndo() },
                                    onBackClick = { viewModel.setHomeSubScreen(HomeSubScreen.HOME_MAIN) },
                                    onContactDealer = { dealer ->
                                        val matchingListing = listings.firstOrNull {
                                            it.sellerName.equals(dealer.name, ignoreCase = true)
                                        }
                                        if (matchingListing != null) {
                                            viewModel.openContactSeller(matchingListing)
                                        } else {
                                            viewModel.setTab(AppTab.MARKETPLACE)
                                        }
                                    }
                                )
                            }
                            HomeSubScreen.KHATA -> {
                                KhataScreen(
                                    entries = khataEntries,
                                    crops = farmCrops,
                                    appLanguage = appLanguage,
                                    undoState = khataUndoState,
                                    onAddEntryClick = { viewModel.openAddKhataDialog() },
                                    onDeleteEntry = { viewModel.deleteKhataEntry(it) },
                                    onUndoDeleteEntry = { viewModel.undoDeleteKhataEntry() },
                                    onDismissUndo = { viewModel.dismissKhataUndo() },
                                    onBackClick = { viewModel.setHomeSubScreen(HomeSubScreen.HOME_MAIN) },
                                    onCreateCropClick = { viewModel.openCreateCropDialog() }
                                )
                            }
                            HomeSubScreen.CALENDAR -> {
                                CalendarScreen(
                                    appLanguage = appLanguage,
                                    onBackClick = { viewModel.setHomeSubScreen(HomeSubScreen.HOME_MAIN) }
                                )
                            }
                        }
                    }
                    AppTab.COMMUNITY -> {
                        CommunityScreen(
                            communityPosts = communityPosts,
                            selectedMediaFilter = communityFilter,
                            appLanguage = appLanguage,
                            onMediaFilterSelect = { viewModel.setCommunityFilter(it) },
                            onCreatePostClick = { viewModel.openCreateCommunityPost() },
                            onToggleLike = { viewModel.toggleCommunityPostLike(it) },
                            onToggleSave = { viewModel.toggleCommunityPostSave(it) },
                            onAddComment = { pId, text -> viewModel.addCommunityComment(pId, text) },
                            onAddReply = { pId, cId, text -> viewModel.addCommunityReply(pId, cId, text) },
                            onToggleCommentLike = { pId, cId -> viewModel.toggleCommunityCommentLike(pId, cId) },
                            onToggleReplyLike = { pId, cId, rId -> viewModel.toggleCommunityReplyLike(pId, cId, rId) }
                        )
                    }
                    AppTab.MARKETPLACE -> {
                        MarketplaceScreen(
                            listings = listings,
                            appLanguage = appLanguage,
                            isLoggedIn = isLoggedIn,
                            resolvedPhones = resolvedSellerPhones,
                            onRequireAuth = { viewModel.openAuth() },
                            onCreateListingClick = { viewModel.openCreateListingSheet() },
                            onContactSellerClick = { viewModel.openContactSeller(it) }
                        )
                    }
                    AppTab.NOTIFICATIONS -> {
                        NotificationsScreen(
                            notifications = notifications,
                            appLanguage = appLanguage,
                            undoState = notificationUndoState,
                            onBackClick = { viewModel.setTab(AppTab.HOME) },
                            onNotificationClick = { viewModel.onNotificationClicked(it) },
                            onMarkAllRead = { viewModel.markAllNotificationsRead() },
                            onDeleteNotification = { viewModel.deleteNotification(it) },
                            onUndoDelete = { viewModel.undoDeleteNotification() },
                            onDismissUndo = { viewModel.dismissNotificationUndo() }
                        )
                    }
                    AppTab.PROFILE -> {
                        ProfileScreen(
                            farmer = currentUser,
                            userProfile = activeProfile,
                            isLoggedIn = isLoggedIn,
                            appLanguage = appLanguage,
                            posts = posts,
                            questions = questions,
                            savedPosts = posts.filter { it.isSaved },
                            savedCommunityPosts = communityPosts.filter { it.isSaved },
                            onEditProfileClick = {
                                userViewModel.resetSaveState()
                                viewModel.openEditProfile()
                            },
                            onSettingsClick = { viewModel.openSettings() },
                            onAuthClick = { viewModel.openAuth() },
                            onLogoutClick = {
                                viewModel.logout()
                                authViewModel.signOut(activityContext)
                            },
                            onLikeClick = { viewModel.toggleLike(it) },
                            onCommentClick = { viewModel.openComments(it) },
                            onSaveClick = { viewModel.toggleSave(it) },
                            onDeletePost = { viewModel.deletePost(it) },
                            onFollowClick = { viewModel.toggleFollow(it) },
                            onImageClick = { viewModel.openFullscreenPost(it) },
                            onCommunityLikeClick = { viewModel.toggleCommunityPostLike(it) },
                            onCommunitySaveClick = { viewModel.toggleCommunityPostSave(it) },
                            onCommunityAddComment = { pId, text -> viewModel.addCommunityComment(pId, text) },
                            onCommunityAddReply = { pId, cId, text -> viewModel.addCommunityReply(pId, cId, text) },
                            onCommunityCommentLike = { pId, cId -> viewModel.toggleCommunityCommentLike(pId, cId) },
                            onCommunityReplyLike = { pId, cId, rId -> viewModel.toggleCommunityReplyLike(pId, cId, rId) }
                        )
                    }
                }
            }
        }
    }

    // Add Khata Entry Dialog
    if (showAddKhataDialog) {
        AddKhataEntryDialog(
            crops = farmCrops,
            language = appLanguage,
            onDismiss = { viewModel.closeAddKhataDialog() },
            onSave = { entry -> viewModel.addKhataEntry(entry) }
        )
    }

    // Create Farm Crop Dialog
    if (showCreateCropDialog) {
        CreateCropDialog(
            userDistrict = selectedDistrict,
            appLanguage = appLanguage,
            onDismiss = { viewModel.closeCreateCropDialog() },
            onCropCreated = { newCrop -> viewModel.addFarmCrop(newCrop) }
        )
    }

    // Create Community Post Dialog (Text, Voice, Picture)
    if (showCreateCommunityPostDialog) {
        CreateCommunityPostDialog(
            currentUser = currentUser,
            onDismiss = { viewModel.closeCreateCommunityPost() },
            onSubmitPost = { newPost -> viewModel.addCommunityPost(newPost, activityContext) }
        )
    }

    // Story Viewer Modal
    activeStory?.let { story ->
        StoryViewerDialog(
            stories = stories,
            initialStory = story,
            onDismiss = { viewModel.closeStory() },
            onLikeStory = { viewModel.likeStory(it) },
            onCommentStory = { id, text -> viewModel.addStoryComment(id, text) }
        )
    }

    // Create Story Dialog
    if (showCreateStoryDialog) {
        CreateStoryDialog(
            currentUser = currentUser,
            onDismiss = { viewModel.closeCreateStory() },
            onPostStory = { type, caption, res, uri, bg ->
                viewModel.addStory(type, caption, res, uri, bg)
            }
        )
    }

    // Fullscreen Post Viewer Modal
    activeFullscreenPost?.let { post ->
        FullscreenPostViewer(
            post = post,
            onDismiss = { viewModel.closeFullscreenPost() },
            onLikeClick = { viewModel.toggleLike(post.id) },
            onCommentClick = { viewModel.openComments(post) },
            onFollowClick = { viewModel.toggleFollow(it) }
        )
    }

    if (showCreatePostSheet) {
        CreatePostDialog(
            userDistrict = currentUser.district,
            onDismiss = { viewModel.closeCreatePostSheet() },
            onPublish = { text, category, postType, district, imageRes, imageUri, customType ->
                viewModel.createPost(text, category, postType, district, imageRes, imageUri, customType)
            }
        )
    }

    if (showCreateQuestionSheet) {
        AskQuestionDialog(
            userDistrict = currentUser.district,
            onDismiss = { viewModel.closeCreateQuestionSheet() },
            onSubmit = { title, desc, cat, dist ->
                viewModel.addQuestion(title, desc, cat, dist)
            }
        )
    }

    if (showCreateListingSheet) {
        CreateListingDialog(
            userDistrict = currentUser.district,
            appLanguage = appLanguage,
            onDismiss = { viewModel.closeCreateListingSheet() },
            onPublish = { title, cat, price, unit, desc, dist, phone, qty, imgRes, isServicePerHour, serviceMachineType, machineryDetails ->
                viewModel.createListing(
                    title = title,
                    category = cat,
                    price = price,
                    unit = unit,
                    description = desc,
                    district = dist,
                    phone = phone,
                    quantity = qty,
                    imageRes = imgRes,
                    isServicePerHour = isServicePerHour,
                    serviceMachineType = serviceMachineType,
                    machineryDetails = machineryDetails
                )
            }
        )
    }

    activeCommentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            onDismiss = { viewModel.closeComments() },
            onAddComment = { text -> viewModel.addComment(post.id, text) },
            onReplyToComment = { commentId, replyText -> viewModel.replyToComment(post.id, commentId, replyText) },
            onLikeComment = { commentId -> viewModel.likeComment(post.id, commentId) },
            onLikeReply = { commentId, replyId -> viewModel.likeReply(post.id, commentId, replyId) }
        )
    }

    activeContactListing?.let { listing ->
        ContactSellerSheet(
            listing = listing,
            appLanguage = appLanguage,
            isLoggedIn = isLoggedIn,
            resolvedPhone = resolvedSellerPhones[listing.id],
            isLoadingPhone = loadingContactListingId == listing.id,
            onRequireAuth = {
                viewModel.closeContactSeller()
                viewModel.openAuth()
            },
            onDismiss = { viewModel.closeContactSeller() }
        )
    }

    if (showAgriGuidesDialog) {
        AgriGuidesDialog(
            onDismiss = { viewModel.closeAgriGuides() }
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            farmer = currentUser,
            userProfile = activeProfile,
            appLanguage = appLanguage,
            isSaving = profileSaveState is ProfileSaveState.Saving,
            saveError = (profileSaveState as? ProfileSaveState.Error)?.message,
            onDismiss = {
                userViewModel.resetSaveState()
                viewModel.closeEditProfile()
            },
            onSave = { update ->
                val uid = activeProfile?.uid
                if (uid != null) {
                    userViewModel.saveProfile(
                        uid = uid,
                        update = update,
                        context = activityContext,
                        fallbackAvatarUrl = activeProfile.profileImageUrl
                    ) { saved ->
                        userViewModel.resetSaveState()
                        authViewModel.onProfileUpdated(saved)
                        viewModel.syncAuthenticatedFarmer(saved)
                        viewModel.closeEditProfile()
                    }
                } else {
                    viewModel.updateProfile(
                        name = update.name,
                        district = update.district,
                        cropsStr = update.mainCrops.joinToString(", "),
                        bio = update.bio,
                        avatarUri = update.profileImageUrl.takeIf { it.isNotBlank() },
                        userType = update.role.mappedUserType
                    )
                }
            }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentTheme = themeMode,
            currentLanguage = appLanguage,
            currentUser = currentUser,
            isLoggedIn = isLoggedIn,
            notificationPrefs = notificationPrefs,
            onThemeChange = { viewModel.setThemeMode(it) },
            onLanguageChange = { viewModel.setLanguage(it) },
            onNotifyCropPlannerChange = { viewModel.setNotifyCropPlanner(it) },
            onNotifyKhataChange = { viewModel.setNotifyKhata(it) },
            onNotifyGeneralTipsChange = { viewModel.setNotifyGeneralTips(it) },
            onOpenAuth = {
                viewModel.closeSettings()
                viewModel.openAuth()
            },
            onLogout = {
                viewModel.closeSettings()
                viewModel.logout()
                authViewModel.signOut(activityContext)
            },
            onDismiss = { viewModel.closeSettings() }
        )
    }

    if (showAuthDialog) {
        AuthDialog(
            currentLanguage = appLanguage,
            isSigningIn = isSigningIn,
            errorMessage = authErrorMessage,
            successMessage = authSuccessMessage,
            onContinueWithGoogle = { authViewModel.signInWithGoogle(activityContext) },
            onEmailSignIn = { email, password -> authViewModel.signInWithEmail(email, password) },
            onEmailRegister = { name, email, password -> authViewModel.registerWithEmail(name, email, password) },
            onForgotPassword = { email -> authViewModel.sendPasswordReset(email) },
            onDismissError = { authViewModel.clearAuthError() },
            onDismiss = { viewModel.closeAuth() }
        )
    }

    if (showDistrictPickerDialog) {
        Dialog(onDismissRequest = onDismissDistrictPicker) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.7f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = Strings.selectDistrict(appLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(SampleData.pakistaniDistricts) { district ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.setSelectedDistrict(district)
                                        onDismissDistrictPicker()
                                    },
                                color = if (district == selectedDistrict) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                            ) {
                                Text(
                                    text = district,
                                    fontSize = 14.sp,
                                    fontWeight = if (district == selectedDistrict) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    color = if (district == selectedDistrict) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = onDismissDistrictPicker,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.URDU -> "منسوخ"
                                AppLanguage.PASHTO -> "لغوه کول"
                                AppLanguage.ENGLISH -> "Cancel"
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthLoadingScreen(appLanguage: AppLanguage) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kisaan_book_logo),
                        contentDescription = Strings.appName(appLanguage),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                    )
                }
            }
            Text(
                text = Strings.appName(appLanguage),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
private fun ProfileSyncErrorScreen(
    appLanguage: AppLanguage,
    message: String,
    onRetry: () -> Unit,
    onLogout: () -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = if (isUrdu) "پروفائل لوڈ نہیں ہو سکا"
                    else if (isPashto) "پروفایل لوډ نه شو"
                    else "Unable to Load Profile",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_sync_retry_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isUrdu) "دوبارہ کوشش کریں" else if (isPashto) "بیا هڅه وکړئ" else "Retry",
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = Strings.logout(appLanguage),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
