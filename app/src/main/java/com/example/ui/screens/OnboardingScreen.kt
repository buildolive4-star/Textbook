package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CurriculumCatalog
import com.example.data.model.UserProfile
import com.example.ui.i18n.AppLanguages
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    googleEmail: String? = null,
    isEditingFromProfile: Boolean = false,
    isMandatoryRegistration: Boolean = false,
    courseOptions: List<String> = emptyList(),
    subjectOptions: List<String> = emptyList(),
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onOpenLanguagePicker: () -> Unit = {},
    onSkipOnboarding: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onSave: (
        displayName: String,
        board: String,
        classLevel: String,
        medium: String,
        academicSession: String,
        subjects: List<String>,
        phoneNumber: String,
        address: String,
        city: String,
        state: String,
        pincode: String,
        guardianPhone: String,
        dateOfBirth: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val resolvedEmail = existingProfile?.email?.takeIf { it.isNotBlank() } ?: googleEmail.orEmpty()
    val availableCourses = remember(courseOptions) {
        (courseOptions + CurriculumCatalog.classLevels)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
    }
    val availableSubjects = remember(subjectOptions) {
        (subjectOptions + CurriculumCatalog.allSubjects)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
    }

    var displayName by remember(existingProfile?.userId, existingProfile?.displayName) {
        val raw = existingProfile?.displayName.orEmpty().trim()
        mutableStateOf(if (raw.equals("Student", ignoreCase = true)) "" else raw)
    }
    var phoneNumber by remember(existingProfile?.userId, existingProfile?.phoneNumber) {
        mutableStateOf(existingProfile?.phoneNumber.orEmpty())
    }
    var address by remember(existingProfile?.userId, existingProfile?.address) {
        mutableStateOf(existingProfile?.address.orEmpty())
    }
    var city by remember(existingProfile?.userId, existingProfile?.city) {
        mutableStateOf(existingProfile?.city.orEmpty())
    }
    var stateName by remember(existingProfile?.userId, existingProfile?.state) {
        mutableStateOf(existingProfile?.state.orEmpty())
    }
    var pincode by remember(existingProfile?.userId, existingProfile?.pincode) {
        mutableStateOf(existingProfile?.pincode.orEmpty())
    }
    var guardianPhone by remember(existingProfile?.userId, existingProfile?.guardianPhone) {
        mutableStateOf(existingProfile?.guardianPhone.orEmpty())
    }
    var dateOfBirth by remember(existingProfile?.userId, existingProfile?.dateOfBirth) {
        mutableStateOf(existingProfile?.dateOfBirth.orEmpty())
    }

    var selectedBoard by remember(existingProfile?.userId, existingProfile?.board) {
        mutableStateOf(existingProfile?.board?.takeIf { it.isNotBlank() } ?: "CIA / Professional")
    }
    var selectedClass by remember(existingProfile?.userId, existingProfile?.classLevel, availableCourses) {
        val initial = existingProfile?.classLevel?.takeIf { it.isNotBlank() }
        mutableStateOf(initial ?: availableCourses.firstOrNull() ?: "Class 10")
    }
    var selectedMedium by remember(existingProfile?.userId, existingProfile?.medium) {
        mutableStateOf(existingProfile?.medium?.takeIf { it.isNotBlank() } ?: "English")
    }
    var academicSession by remember(existingProfile?.userId, existingProfile?.academicSession) {
        mutableStateOf(existingProfile?.academicSession?.takeIf { it.isNotBlank() } ?: "2026-27")
    }
    val selectedSubjects = remember(existingProfile?.userId, existingProfile?.subjects, availableSubjects) {
        mutableStateListOf<String>().apply {
            val existingList = existingProfile?.subjects.orEmpty().filter { it.isNotBlank() }
            if (existingList.isNotEmpty()) addAll(existingList)
            else addAll(availableSubjects.take(3))
        }
    }

    // Inline validation states
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var cityError by remember { mutableStateOf<String?>(null) }
    var pincodeError by remember { mutableStateOf<String?>(null) }
    var guardianPhoneError by remember { mutableStateOf<String?>(null) }

    val boardChoices = remember {
        listOf("CIA / Professional", "US CMA", "CS / ICSI", "CBSE", "ICSE", "State Board", "Other")
    }

    fun validateAndSubmit() {
        val cleanName = displayName.trim()
        val phoneDigits = phoneNumber.filter { it.isDigit() }
        val cleanAddress = address.trim()
        val cleanCity = city.trim()
        val pinDigits = pincode.filter { it.isDigit() }
        val guardianDigits = guardianPhone.filter { it.isDigit() }

        nameError = if (cleanName.length < 2) "Enter your full name (min 2 letters)" else null
        phoneError = if (phoneDigits.length !in 10..15) "Enter a valid 10-digit mobile number" else null
        addressError = if (cleanAddress.length < 5) "Enter your full address (house/street/area)" else null
        cityError = if (cleanCity.length < 2) "Enter your city or town" else null
        pincodeError = if (pinDigits.isNotEmpty() && pinDigits.length != 6) "Pincode must be 6 digits" else null
        guardianPhoneError = if (guardianDigits.isNotEmpty() && guardianDigits.length !in 10..15) {
            "Enter a valid alternate phone number"
        } else null

        val hasError = listOf(nameError, phoneError, addressError, cityError, pincodeError, guardianPhoneError)
            .any { it != null }
        if (hasError) {
            localValidationError = "Please complete all required (*) fields before continuing."
            return
        }

        localValidationError = null
        onSave(
            cleanName,
            selectedBoard,
            selectedClass,
            selectedMedium,
            academicSession.trim().ifBlank { "2026-27" },
            selectedSubjects.toList().ifEmpty { availableSubjects.take(1) },
            phoneDigits,
            cleanAddress,
            cleanCity,
            stateName.trim(),
            pinDigits,
            guardianDigits,
            dateOfBirth.trim()
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Bar Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditingFromProfile && onBack != null) {
                        IconButton(
                            onClick = onBack,
                            enabled = !isSaving,
                            modifier = Modifier.testTag("registration_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FinzoYellow.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, FinzoYellow)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = FinzoCharcoal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isMandatoryRegistration) "Required Step" else "Student Profile",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FinzoCharcoal
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isMandatoryRegistration && onSkipOnboarding != null) {
                            TextButton(
                                onClick = onSkipOnboarding,
                                enabled = !isSaving,
                                modifier = Modifier.testTag("onboarding_skip_button")
                            ) {
                                Text(
                                    text = "Skip →",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (isMandatoryRegistration && onSignOut != null) {
                            TextButton(
                                onClick = onSignOut,
                                enabled = !isSaving,
                                modifier = Modifier.testTag("registration_switch_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = ErrorRed
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Switch Account",
                                    color = ErrorRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Hero Welcome Banner
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(NavyDark, NavyPrimary)))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(FinzoYellow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Badge,
                                        contentDescription = null,
                                        tint = FinzoCharcoal,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEditingFromProfile) "Update Student Details" else "Student Registration",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (isMandatoryRegistration) {
                                            "Enter your name, mobile number, address & basic info to unlock the app"
                                        } else {
                                            "Keep your contact & academic details updated for Admin records"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            if (resolvedEmail.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Email,
                                            contentDescription = null,
                                            tint = FinzoYellow,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Signed in as $resolvedEmail",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Language Picker Card (Compact)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLanguagePicker)
                        .testTag("onboarding_language_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column {
                                Text(
                                    text = strings.appLanguageLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "${currentLanguage.nativeName} (${currentLanguage.englishName})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Section 1: Personal & Contact Details (Required)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = NavyPrimary)
                            Column {
                                Text(
                                    text = "1. Personal & Contact Details",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Visible only to Admin • Fields marked * are required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it.take(80)
                                if (nameError != null && it.trim().length >= 2) nameError = null
                            },
                            label = { Text("Full Name *") },
                            placeholder = { Text("Enter your complete name") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            isError = nameError != null,
                            supportingText = nameError?.let { { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { raw ->
                                phoneNumber = raw.filter { it.isDigit() || it == '+' }.take(15)
                                if (phoneError != null && phoneNumber.filter { it.isDigit() }.length in 10..15) {
                                    phoneError = null
                                }
                            },
                            label = { Text("Mobile Number *") },
                            placeholder = { Text("e.g. 9876543210") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                            isError = phoneError != null,
                            supportingText = phoneError?.let { { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_phone_input")
                        )

                        OutlinedTextField(
                            value = address,
                            onValueChange = {
                                address = it.take(300)
                                if (addressError != null && it.trim().length >= 5) addressError = null
                            },
                            label = { Text("Full Address *") },
                            placeholder = { Text("House/Flat no., Street, Area, Landmark") },
                            leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
                            isError = addressError != null,
                            supportingText = addressError?.let { { Text(it) } },
                            minLines = 2,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_address_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = {
                                    city = it.take(80)
                                    if (cityError != null && it.trim().length >= 2) cityError = null
                                },
                                label = { Text("City / Town *") },
                                leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
                                isError = cityError != null,
                                supportingText = cityError?.let { { Text(it) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("onboarding_city_input")
                            )

                            OutlinedTextField(
                                value = pincode,
                                onValueChange = { raw ->
                                    pincode = raw.filter { it.isDigit() }.take(6)
                                    if (pincodeError != null && (pincode.isEmpty() || pincode.length == 6)) {
                                        pincodeError = null
                                    }
                                },
                                label = { Text("Pincode") },
                                leadingIcon = { Icon(Icons.Filled.PinDrop, contentDescription = null) },
                                isError = pincodeError != null,
                                supportingText = pincodeError?.let { { Text(it) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_pincode_input")
                            )
                        }

                        OutlinedTextField(
                            value = stateName,
                            onValueChange = { stateName = it.take(80) },
                            label = { Text("State (Optional)") },
                            placeholder = { Text("e.g. Maharashtra, Delhi, UP, Bihar") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_state_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = guardianPhone,
                                onValueChange = { raw ->
                                    guardianPhone = raw.filter { it.isDigit() || it == '+' }.take(15)
                                    if (guardianPhoneError != null) {
                                        val digits = guardianPhone.filter { it.isDigit() }
                                        if (digits.isEmpty() || digits.length in 10..15) guardianPhoneError = null
                                    }
                                },
                                label = { Text("Alt / Guardian No.") },
                                isError = guardianPhoneError != null,
                                supportingText = guardianPhoneError?.let { { Text(it) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("onboarding_guardian_phone_input")
                            )

                            OutlinedTextField(
                                value = dateOfBirth,
                                onValueChange = { dateOfBirth = it.take(20) },
                                label = { Text("DOB (DD/MM/YY)") },
                                leadingIcon = { Icon(Icons.Filled.Cake, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_dob_input")
                            )
                        }
                    }
                }

                // Section 2: Academic / Course Details
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.School, contentDescription = null, tint = EmeraldSecondary)
                            Column {
                                Text(
                                    text = "2. Academic & Course Info",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Helps personalize your courses, tests & study plan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                        PreferenceSectionLabel("Board / Exam Track")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            boardChoices.forEach { board ->
                                val selected = selectedBoard == board
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedBoard = board },
                                    label = { Text(board) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyPrimary,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    )
                                )
                            }
                        }

                        PreferenceSectionLabel("Course / Class")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableCourses.forEach { level ->
                                val selected = selectedClass == level
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedClass = level },
                                    label = { Text(level) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FinzoYellow,
                                        selectedLabelColor = FinzoCharcoal
                                    )
                                )
                            }
                        }

                        PreferenceSectionLabel(strings.preferredMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CurriculumCatalog.mediums.forEach { med ->
                                val selected = selectedMedium == med
                                val displayLabel = AppLanguages.all.firstOrNull { it.englishName == med }
                                    ?.let { if (it.code == "en") "English" else "${it.nativeName} (${it.englishName})" }
                                    ?: med
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedMedium = med },
                                    label = { Text(displayLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldSecondary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        PreferenceSectionLabel(strings.yourSubjects)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableSubjects.forEach { subj ->
                                val selected = subj in selectedSubjects
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected && selectedSubjects.size > 1) {
                                            selectedSubjects.remove(subj)
                                        } else if (!selected) {
                                            selectedSubjects.add(subj)
                                        }
                                    },
                                    label = { Text(subj) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        OutlinedTextField(
                            value = academicSession,
                            onValueChange = { academicSession = it.take(16) },
                            label = { Text(strings.academicSession) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                val combinedError = errorMessage?.takeIf { it.isNotBlank() } ?: localValidationError
                if (!combinedError.isNullOrBlank()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = combinedError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        validateAndSubmit()
                        if (localValidationError != null) {
                            scope.launch { scrollState.animateScrollTo(0) }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinzoYellow,
                        contentColor = FinzoCharcoal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_save_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = FinzoCharcoal
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Saving your details...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Text(
                            text = if (isEditingFromProfile) "Save Updated Details" else "Submit & Start Learning",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PreferenceSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}
