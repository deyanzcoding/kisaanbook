package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.KisaanRole
import com.example.data.model.UserProfile
import com.example.localization.AppLanguage
import com.example.localization.Strings
import com.example.model.FarmCrop
import com.example.model.KhataEntry
import com.example.model.KhataType
import com.example.model.NutrientItem
import com.example.model.PostType
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AppTab
import com.example.viewmodel.HomeSubScreen
import com.example.viewmodel.KisaanBhaiViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Kisaan Book", appName)
  }

  @Test
  fun `viewmodel initial state and tab switching`() {
    val viewModel = KisaanBhaiViewModel()
    assertEquals(AppTab.HOME, viewModel.currentTab.value)
    assertTrue(viewModel.posts.value.isNotEmpty())
    assertTrue(viewModel.questions.value.isNotEmpty())
    assertTrue(viewModel.listings.value.isNotEmpty())
    assertTrue(viewModel.stories.value.isNotEmpty())
    assertTrue(viewModel.mandiPrices.value.isNotEmpty())

    viewModel.setTab(AppTab.COMMUNITY)
    assertEquals(AppTab.COMMUNITY, viewModel.currentTab.value)
  }

  @Test
  fun `stories and active story flow`() {
    val viewModel = KisaanBhaiViewModel()
    val firstStory = viewModel.stories.value.first()
    assertNull(viewModel.activeStory.value)

    viewModel.openStory(firstStory)
    assertNotNull(viewModel.activeStory.value)
    assertEquals(firstStory.id, viewModel.activeStory.value?.id)

    viewModel.closeStory()
    assertNull(viewModel.activeStory.value)
  }

  @Test
  fun `update real location flow`() {
    val viewModel = KisaanBhaiViewModel()
    assertEquals("Mardan", viewModel.selectedDistrict.value)

    viewModel.setDetectedLocation("Peshawar")
    assertEquals("Peshawar", viewModel.selectedDistrict.value)
    assertTrue(viewModel.currentUser.value.district.contains("Peshawar"))
  }

  @Test
  fun `update mandi rates flow`() {
    val viewModel = KisaanBhaiViewModel()
    val initialCount = viewModel.mandiPrices.value.size

    viewModel.updateOrAddMandiPrice(
      cropName = "Canola Oilseed",
      cropNameUrdu = "کینولا",
      mandiLocation = "Faisalabad Mandi",
      priceMin = 8500,
      priceMax = 9200,
      unit = "40 kg (Maund)"
    )

    val updatedItem = viewModel.mandiPrices.value.first { it.cropName == "Canola Oilseed" }
    assertEquals(8500, updatedItem.priceMin)
    assertEquals(9200, updatedItem.priceMax)
  }

  @Test
  fun `theme switcher updates theme mode`() {
    val viewModel = KisaanBhaiViewModel()
    assertEquals(ThemeMode.SYSTEM, viewModel.themeMode.value)

    viewModel.setThemeMode(ThemeMode.DARK)
    assertEquals(ThemeMode.DARK, viewModel.themeMode.value)

    viewModel.setThemeMode(ThemeMode.LIGHT)
    assertEquals(ThemeMode.LIGHT, viewModel.themeMode.value)
  }

  @Test
  fun `language switcher updates language and strings`() {
    val viewModel = KisaanBhaiViewModel()
    // App defaults to English, then Urdu, then Pashto per user requirement
    assertEquals(AppLanguage.ENGLISH, viewModel.appLanguage.value)
    assertEquals("Kisaan Book", Strings.appName(AppLanguage.ENGLISH))

    viewModel.setLanguage(AppLanguage.URDU)
    assertEquals(AppLanguage.URDU, viewModel.appLanguage.value)
    assertEquals("کسان بک", Strings.appName(AppLanguage.URDU))

    viewModel.setLanguage(AppLanguage.PASHTO)
    assertEquals(AppLanguage.PASHTO, viewModel.appLanguage.value)
    assertEquals("کِسان بُک", Strings.appName(AppLanguage.PASHTO))
  }

  private fun sampleSignedInProfile(
    uid: String = "firebase_uid_123",
    name: String = "Gul Khan",
    district: String = "Swat",
    village: String = "Mingora",
    province: String = "Khyber Pakhtunkhwa"
  ): UserProfile = UserProfile(
    uid = uid,
    name = name,
    email = "gulkhan@gmail.com",
    role = KisaanRole.FARMER.firestoreValue,
    province = province,
    district = district,
    village = village,
    mainCrops = listOf("Maize", "Apples"),
    experienceYears = 6,
    bio = "Orchard & maize grower in Swat.",
    profileImageUrl = "https://lh3.googleusercontent.com/a/avatar"
  )

  @Test
  fun `guest mode gates protected actions and profile sync enables authenticated session`() {
    val viewModel = KisaanBhaiViewModel()
    assertFalse(viewModel.isLoggedIn.value)
    assertFalse(viewModel.showAuthDialog.value)

    // Guest attempting protected community/marketplace actions opens Google Sign-In dialog
    val initialPost = viewModel.posts.value.first()
    viewModel.toggleLike(initialPost.id)
    assertTrue(viewModel.showAuthDialog.value)
    viewModel.closeAuth()

    viewModel.openCreateCommunityPost()
    assertTrue(viewModel.showAuthDialog.value)
    viewModel.closeAuth()

    // Syncing authenticated Firestore profile logs user in and closes dialog
    viewModel.syncAuthenticatedFarmer(sampleSignedInProfile())
    assertTrue(viewModel.isLoggedIn.value)
    assertFalse(viewModel.showAuthDialog.value)
    assertEquals("Gul Khan", viewModel.currentUser.value.name)
    assertEquals("Swat", viewModel.selectedDistrict.value)

    // Logout resets authenticated session cleanly
    viewModel.logout()
    assertFalse(viewModel.isLoggedIn.value)
  }

  @Test
  fun `user profile completeness roles and firestore map guard admin`() {
    val incomplete = UserProfile(
      uid = "uid_1",
      name = "Tariq Mehmood",
      email = "tariq@gmail.com",
      role = KisaanRole.FARMER.firestoreValue
    )
    assertFalse(incomplete.isProfileComplete)

    val complete = incomplete.copy(
      province = "Punjab",
      district = "Multan",
      village = "Shujabad"
    )
    assertTrue(complete.isProfileComplete)

    val createMap = complete.toCreateMap()
    assertEquals(13, createMap.size)
    assertTrue(createMap.containsKey("createdAt"))
    assertTrue(createMap.containsKey("updatedAt"))
    assertFalse(createMap.containsKey("password"))

    // Admin role is strictly blocked and never mapped as allowed
    assertTrue(KisaanRole.isForbiddenAdminRole("Admin"))
    assertFalse(KisaanRole.isAllowedRoleValue("Admin"))
    assertEquals(KisaanRole.FARMER, KisaanRole.fromRaw("Admin"))
    assertEquals(4, KisaanRole.entries.size)
  }

  @Test
  fun `toggle like and add comment flow`() {
    val viewModel = KisaanBhaiViewModel()
    viewModel.syncAuthenticatedFarmer(sampleSignedInProfile())
    val initialPost = viewModel.posts.value.first()
    val initialLikes = initialPost.likeCount

    viewModel.toggleLike(initialPost.id)
    val updatedPost = viewModel.posts.value.first { it.id == initialPost.id }
    assertTrue(updatedPost.isLiked)
    assertEquals(initialLikes + 1, updatedPost.likeCount)

    viewModel.addComment(initialPost.id, "Very useful advice for yellow rust!")
    val postWithComment = viewModel.posts.value.first { it.id == initialPost.id }
    assertEquals(initialPost.commentCount + 1, postWithComment.commentCount)
  }

  @Test
  fun `create new farm post flow`() {
    val viewModel = KisaanBhaiViewModel()
    viewModel.syncAuthenticatedFarmer(sampleSignedInProfile())
    val initialCount = viewModel.posts.value.size

    viewModel.createPost(
      text = "Harvesting Basmati 515 rice today in Swat command area.",
      category = "Rice",
      postType = PostType.GENERAL,
      district = "Swat",
      imageRes = null
    )

    assertEquals(initialCount + 1, viewModel.posts.value.size)
    assertEquals("Rice", viewModel.posts.value.first().category)
  }

  @Test
  fun `follow user toggles following state`() {
    val viewModel = KisaanBhaiViewModel()
    val firstAuthorId = viewModel.posts.value.first().author.id
    val initialFollowState = viewModel.posts.value.first().author.isFollowing
    viewModel.toggleFollow(firstAuthorId)
    val updatedPost = viewModel.posts.value.first { it.author.id == firstAuthorId }
    assertEquals(!initialFollowState, updatedPost.author.isFollowing)
  }

  @Test
  fun `notification click marks read and routes by category`() {
    val viewModel = KisaanBhaiViewModel()

    // Community notification routes to Community tab and marks as read
    val communityNotif = viewModel.notifications.value.first { it.category == "COMMUNITY" }
    viewModel.onNotificationClicked(communityNotif)
    assertTrue(viewModel.notifications.value.first { it.id == communityNotif.id }.isRead)
    assertEquals(AppTab.COMMUNITY, viewModel.currentTab.value)

    // Crop reminder routes to Home -> MY_CROPS
    val cropNotif = viewModel.notifications.value.first { it.category == "CROP" }
    viewModel.onNotificationClicked(cropNotif)
    assertEquals(AppTab.HOME, viewModel.currentTab.value)
    assertEquals(HomeSubScreen.MY_CROPS, viewModel.homeSubScreen.value)

    // Market notification opens active contact listing
    val marketNotif = viewModel.notifications.value.first { it.category == "MARKET" }
    viewModel.onNotificationClicked(marketNotif)
    assertNotNull(viewModel.activeContactListing.value)
    viewModel.closeContactSeller()
    assertNull(viewModel.activeContactListing.value)
  }

  @Test
  fun `profile update updates name bio crops and avatar`() {
    val viewModel = KisaanBhaiViewModel()
    viewModel.updateProfile(
      name = "Sardar Khan",
      district = "Nowshera",
      cropsStr = "Sugarcane, Tobacco, Wheat",
      bio = "Experienced progressive grower in KPK.",
      avatarUri = "file:///data/user/0/avatar.jpg"
    )
    val user = viewModel.currentUser.value
    assertEquals("Sardar Khan", user.name)
    assertEquals("Nowshera", user.district)
    assertEquals("Experienced progressive grower in KPK.", user.bio)
    assertEquals("file:///data/user/0/avatar.jpg", user.avatarUri)
    assertTrue(user.mainCrops.contains("Sugarcane"))
  }

  @Test
  fun `create hourly machinery service listing sets per hour rate and machine type`() {
    val viewModel = KisaanBhaiViewModel()
    viewModel.syncAuthenticatedFarmer(sampleSignedInProfile())
    val initialCount = viewModel.listings.value.size

    viewModel.createListing(
      title = "MF 385 Tractor + Seed Drill Service",
      category = "Machinery Service",
      price = 2800L,
      unit = "Hour",
      description = "Available for wheat and maize sowing per hour.",
      district = "Mardan",
      phone = "03001234567",
      quantity = "Available Daily",
      imageRes = null,
      isServicePerHour = true,
      serviceMachineType = "Seed Machine / Drill",
      machineryDetails = null
    )

    assertEquals(initialCount + 1, viewModel.listings.value.size)
    val created = viewModel.listings.value.first()
    assertTrue(created.isServicePerHour)
    assertEquals("Seed Machine / Drill", created.serviceMachineType)
    assertEquals(2800L, created.price)
    assertEquals("Hour", created.unit)
  }

  @Test
  fun `calendar crop data provides sowing windows and detailed guides for all 12 months`() {
    val months = com.example.data.CalendarCropData.allMonthsList
    assertEquals(12, months.size)
    months.forEach { month ->
      assertTrue("Month ${month.gregorianName} should have dateRangeLabel", month.dateRangeLabel.isNotBlank())
      assertTrue("Month ${month.gregorianName} should have at least 6 crop guides", month.cropGuides.size >= 6)
      month.cropGuides.forEach { guide ->
        assertTrue(guide.sowingDates.isNotBlank())
        assertTrue(guide.seedSowingWindowDays > 0)
        assertTrue(guide.cropDurationDays.isNotBlank())
        assertTrue(guide.varieties.isNotEmpty())
      }
    }
  }

  @Test
  fun `crop planner add delete and 5 second undo restores crop`() {
    val viewModel = KisaanBhaiViewModel()
    val initialCount = viewModel.farmCrops.value.size
    val customCrop = FarmCrop(
      id = "crop_test_canola",
      cropName = "Canola (Sarsoon)",
      cropNameUrdu = "کینولا",
      variety = "Hyola 401",
      sowingDate = "10 Oct",
      areaAcres = 4.0,
      soilType = "Loamy",
      district = "Mardan",
      province = "KP",
      currentStage = "Seedling",
      currentStageUrdu = "پود",
      durationDays = 140,
      daysElapsed = 10,
      weatherTips = listOf("Avoid waterlogging"),
      nutrientsSchedule = listOf(
        NutrientItem("Nitrogen", "نائٹروجن", "Basal", "1 bag Urea", "Leaf growth")
      ),
      medicineSchedule = emptyList()
    )

    viewModel.addFarmCrop(customCrop)
    assertEquals(initialCount + 1, viewModel.farmCrops.value.size)
    assertTrue(viewModel.notifications.value.any { it.category == "CROP" && it.targetPostId == "crop_test_canola" })

    viewModel.deleteFarmCrop("crop_test_canola")
    assertEquals(initialCount, viewModel.farmCrops.value.size)
    assertNotNull(viewModel.cropUndoState.value)

    viewModel.undoDeleteFarmCrop()
    assertEquals(initialCount + 1, viewModel.farmCrops.value.size)
    assertNull(viewModel.cropUndoState.value)
    assertTrue(viewModel.farmCrops.value.any { it.id == "crop_test_canola" })
  }

  @Test
  fun `crop nutrients completion bar updates and delete nutrient undo works`() {
    val viewModel = KisaanBhaiViewModel()
    val wheat = viewModel.farmCrops.value.first()
    val initialCompleted = wheat.completedNutrientsCount
    val initialTotal = wheat.totalNutrientsCount
    assertTrue(initialTotal > 0)
    assertEquals(initialCompleted.toFloat() / initialTotal.toFloat(), wheat.nutrientCompletionProgress, 0.001f)

    // Add a custom mineral
    val boron = NutrientItem(
      id = "nut_custom_boron",
      name = "Liquid Boron",
      nameUrdu = "بوران",
      stage = "Flowering",
      dosage = "500 ml / acre",
      purpose = "Pollination",
      isCompleted = false
    )
    viewModel.addCropNutrient(wheat.id, boron)
    val afterAdd = viewModel.farmCrops.value.first { it.id == wheat.id }
    assertEquals(initialTotal + 1, afterAdd.totalNutrientsCount)

    // Check off Boron
    viewModel.toggleCropNutrient(wheat.id, boron.id)
    val afterToggle = viewModel.farmCrops.value.first { it.id == wheat.id }
    assertEquals(initialCompleted + 1, afterToggle.completedNutrientsCount)

    // Delete Boron & Undo
    viewModel.deleteCropNutrient(wheat.id, boron.id)
    val afterDelete = viewModel.farmCrops.value.first { it.id == wheat.id }
    assertEquals(initialTotal, afterDelete.totalNutrientsCount)
    assertNotNull(viewModel.nutrientUndoState.value)

    viewModel.undoDeleteCropNutrient()
    val afterUndo = viewModel.farmCrops.value.first { it.id == wheat.id }
    assertEquals(initialTotal + 1, afterUndo.totalNutrientsCount)
    assertTrue(afterUndo.nutrientsSchedule.any { it.id == boron.id })
  }

  @Test
  fun `khata add delete and undo restores ledger entry`() {
    val viewModel = KisaanBhaiViewModel()
    val initialCount = viewModel.khataEntries.value.size
    val entry = KhataEntry(
      id = "khata_test_1",
      cropId = "crop_wheat_1",
      cropName = "Wheat",
      type = KhataType.EXPENSE,
      category = "Fertilizer",
      amount = 14500L,
      description = "DAP 1 bag",
      date = "Today"
    )

    viewModel.addKhataEntry(entry)
    assertEquals(initialCount + 1, viewModel.khataEntries.value.size)
    assertTrue(viewModel.notifications.value.any { it.category == "KHATA" && it.targetPostId == "khata_test_1" })

    viewModel.deleteKhataEntry("khata_test_1")
    assertEquals(initialCount, viewModel.khataEntries.value.size)
    assertNotNull(viewModel.khataUndoState.value)

    viewModel.undoDeleteKhataEntry()
    assertEquals(initialCount + 1, viewModel.khataEntries.value.size)
    assertNull(viewModel.khataUndoState.value)
  }

  @Test
  fun `notification preferences filter alerts and delete notification undo restores alert`() {
    val viewModel = KisaanBhaiViewModel()
    assertTrue(viewModel.notifications.value.any { it.category == "CROP" })

    viewModel.setNotifyCropPlanner(false)
    assertFalse(viewModel.notifications.value.any { it.category == "CROP" })

    viewModel.setNotifyCropPlanner(true)
    assertTrue(viewModel.notifications.value.any { it.category == "CROP" })

    val target = viewModel.notifications.value.first()
    val countBefore = viewModel.notifications.value.size
    viewModel.deleteNotification(target.id)
    assertEquals(countBefore - 1, viewModel.notifications.value.size)

    viewModel.undoDeleteNotification()
    assertEquals(countBefore, viewModel.notifications.value.size)
  }

  @Test
  fun `firestore models exclude seller phone from public product map and sanitize local uris`() {
    val product = com.example.data.model.ProductDoc(
      productId = "prod_test_1",
      sellerUid = "uid_seller",
      sellerName = "Rashid Khan",
      sellerDistrict = "Mardan",
      title = "Certified Wheat Seed",
      category = "Seeds",
      price = 6200L,
      unit = "50kg",
      description = "High germination seed",
      imageUrl = "content://media/external/images/media/42"
    )
    val publicMap = product.toCreateMap()
    assertFalse("Public product map must never contain sellerPhone", publicMap.containsKey("sellerPhone"))
    assertEquals("", publicMap["imageUrl"])

    val contact = com.example.data.model.ProductContactDoc(
      productId = "prod_test_1",
      sellerUid = "uid_seller",
      sellerPhone = "03001234567"
    )
    val contactMap = contact.toCreateMap()
    assertEquals("03001234567", contactMap["sellerPhone"])

    val profileWithLocalUri = UserProfile(
      uid = "uid_1",
      name = "Tariq",
      email = "tariq@example.com",
      profileImageUrl = "content://media/avatar.jpg"
    )
    assertEquals("", profileWithLocalUri.toCreateMap()["profileImageUrl"])

    val postWithLocalMedia = com.example.data.model.PostDoc(
      postId = "post_test_1",
      authorUid = "uid_1",
      authorName = "Tariq",
      text = "Wheat field update",
      imageUrl = "file:///tmp/photo.jpg",
      voiceUrl = "sample_voice_uri",
      voiceDurationSeconds = 12
    )
    val postMap = postWithLocalMedia.toCreateMap()
    assertEquals("", postMap["imageUrl"])
    assertEquals("", postMap["voiceUrl"])
    assertEquals("VOICE", postMap["mediaType"])
  }

  @Test
  fun `seller phone cache populates on authenticated listing creation and clears on logout`() {
    val viewModel = KisaanBhaiViewModel()
    viewModel.syncAuthenticatedFarmer(sampleSignedInProfile())
    viewModel.createListing(
      title = "Rotavator Rental",
      category = "Machinery Service",
      price = 2500L,
      unit = "Hour",
      description = "Soil prep service",
      district = "Swat",
      phone = "03119998877",
      quantity = "Available",
      imageRes = null,
      isServicePerHour = true,
      serviceMachineType = "Rotavator"
    )

    val created = viewModel.listings.value.first()
    assertEquals("03119998877", viewModel.resolvedSellerPhones.value[created.id])

    viewModel.logout()
    assertTrue(viewModel.resolvedSellerPhones.value.isEmpty())
  }
}

