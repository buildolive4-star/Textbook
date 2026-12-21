package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.CoAdminSecurity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ModalBottomSheet
import com.example.data.model.CatalogHierarchy
import com.example.data.model.Chapter
import com.example.data.model.CoachingCatalog
import com.example.data.model.CoachingCourse
import com.example.data.model.CurriculumCatalog
import com.example.data.model.ReadingProgress
import com.example.data.model.Textbook
import com.example.ui.components.InAppPdfViewerDialog
import com.example.ui.components.TextbookCoverCard
import com.example.ui.components.YouTubeEmbedPlayerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.subjectColor
import com.example.util.ContentShareHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    textbooks: List<Textbook>,
    readingProgressList: List<ReadingProgress>,
    activeCategories: List<String> = CurriculumCatalog.categories.filterNot { it == "All" },
    activeSubjects: List<String> = CurriculumCatalog.allSubjects,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    savedCourseIds: Set<String> = emptySet(),
    onToggleSaveCourse: (CoachingCourse) -> Unit = {},
    onOpenPractice: () -> Unit = {},
    onOpenNotesAndVideos: (initialTab: Int) -> Unit = {},
    onOpenBook: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedSubject by remember { mutableStateOf("All") }
    var selectedBoard by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf("Featured") }
    var selectedCourse by remember { mutableStateOf<CoachingCourse?>(null) }
    var activeCourseYouTube by remember { mutableStateOf<CoachingCourse?>(null) }

    val progressByBook = remember(readingProgressList) {
        readingProgressList.associateBy { it.bookId }
    }
    val orderedCourses = remember(courseSubjects, activeCategories) {
        val map = linkedMapOf<String, List<String>>()
        (courseSubjects.keys + activeCategories)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .forEach { course ->
                val subs = courseSubjects.entries
                    .firstOrNull { it.key.trim().equals(course, ignoreCase = true) }
                    ?.value
                    .orEmpty()
                map[course] = subs
            }
        map
    }
    val visibleHierarchyCourses = remember(orderedCourses, searchQuery) {
        orderedCourses.entries.filter { (course, subs) ->
            searchQuery.isBlank() ||
                course.contains(searchQuery, ignoreCase = true) ||
                subs.any { it.contains(searchQuery, ignoreCase = true) }
        }
    }
    val categoryOptions = remember(orderedCourses) { listOf("All") + orderedCourses.keys }
    val subjectOptions = remember(courseSubjects, selectedCategory, activeSubjects) {
        val subs = if (selectedCategory == "All") {
            activeSubjects
        } else {
            CatalogHierarchy.subjectsForCourse(courseSubjects, selectedCategory, activeSubjects)
        }
        listOf("All") + subs.distinct()
    }

    val filteredCourses = remember(searchQuery, sortMode) {
        val base = CoachingCatalog.coachingCourses.filter { c ->
            searchQuery.isBlank() ||
                c.title.contains(searchQuery, ignoreCase = true) ||
                c.tagline.contains(searchQuery, ignoreCase = true) ||
                c.shortCode.contains(searchQuery, ignoreCase = true) ||
                c.category.contains(searchQuery, ignoreCase = true)
        }
        when (sortMode) {
            "Title A-Z" -> base.sortedBy { it.title }
            "Most Lectures" -> base.sortedByDescending { it.lecturesCount }
            else -> base
        }
    }

    val filteredBooks = remember(textbooks, searchQuery, selectedCategory, selectedSubject, selectedBoard, sortMode) {
        val base = textbooks.filter { book ->
            val matchesQuery = searchQuery.isBlank() ||
                book.title.contains(searchQuery, ignoreCase = true) ||
                book.subject.contains(searchQuery, ignoreCase = true) ||
                book.classLevel.contains(searchQuery, ignoreCase = true) ||
                book.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == "All" ||
                book.category.equals(selectedCategory, ignoreCase = true) ||
                book.classLevel.equals(selectedCategory, ignoreCase = true)
            val matchesSubj = selectedSubject == "All" || book.subject.equals(selectedSubject, ignoreCase = true)
            val matchesBoard = selectedBoard == "All" || book.board.equals(selectedBoard, ignoreCase = true)
            matchesQuery && matchesCat && matchesSubj && matchesBoard
        }
        when (sortMode) {
            "Title A-Z" -> base.sortedBy { it.title }
            "Free First" -> base.sortedBy { it.premiumOnly }
            else -> base
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_library_banner),
                        contentDescription = "Digital Textbook Library Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEE1A1054),
                                        Color(0xB83B28CC),
                                        Color(0x5506B6D4)
                                    )
                                )
                            )
                            .padding(20.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "${filteredBooks.size} Digital Textbooks",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = strings.digitalLibrary,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Class 1–12 • CBSE, ICSE & State Boards",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }
        }

        // Search Bar + Sort Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search CIA Part 1, Part 2, CMA, CS or Books...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Featured", "Title A-Z", "Free First")) { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text("Sort: $mode") }
                        )
                    }
                }
            }
        }

        // Course -> Subjects Hierarchy Section (Admin-configured Courses with Subjects directly underneath)
        val hierarchyToShow = visibleHierarchyCourses.filter { it.value.isNotEmpty() }
        if (hierarchyToShow.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Courses & Subjects",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedCategory != "All" || selectedSubject != "All") {
                            OutlinedButton(
                                onClick = {
                                    selectedCategory = "All"
                                    selectedSubject = "All"
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Show All", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    hierarchyToShow.forEach { (courseName, courseSubs) ->
                        val isCourseSelected = selectedCategory.equals(courseName, ignoreCase = true)
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCourseSelected) FinzoYellow.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = if (isCourseSelected) 1.5.dp else 1.dp,
                                color = if (isCourseSelected) FinzoYellow else MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_course_card_$courseName")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isCourseSelected) {
                                                selectedCategory = "All"
                                                selectedSubject = "All"
                                            } else {
                                                selectedCategory = courseName
                                                if (courseSubs.none { it.equals(selectedSubject, ignoreCase = true) }) {
                                                    selectedSubject = "All"
                                                }
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(FinzoYellow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.School,
                                            contentDescription = null,
                                            tint = FinzoCharcoal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = courseName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${courseSubs.size} Subjects • Tap a subject below to study",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isCourseSelected) FinzoCharcoal else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (isCourseSelected) "Selected" else "Explore",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCourseSelected) FinzoYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // Nested Subjects directly underneath the Course
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = AmberAccent,
                                        modifier = Modifier
                                            .padding(top = 10.dp)
                                            .size(18.dp)
                                    )
                                    FlowRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        courseSubs.forEach { subj ->
                                            val isSubjSelected = isCourseSelected &&
                                                selectedSubject.equals(subj, ignoreCase = true)
                                            FilterChip(
                                                selected = isSubjSelected,
                                                onClick = {
                                                    if (isSubjSelected) {
                                                        selectedSubject = "All"
                                                    } else {
                                                        selectedCategory = courseName
                                                        selectedSubject = subj
                                                    }
                                                },
                                                label = {
                                                    Text(
                                                        text = subj,
                                                        fontWeight = if (isSubjSelected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                if (isCourseSelected) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onOpenNotesAndVideos(2) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Notes & Videos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = onOpenPractice,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Mock Tests", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Coaching Courses Section (CIA Part 1, Part 2, CMA, CS)
        if (filteredCourses.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Coaching Courses (CIA • CMA • CS)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    filteredCourses.forEach { course ->
                        val isWishlisted = course.id in savedCourseIds
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, FinzoYellow.copy(alpha = 0.5f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCourse = course }
                                .testTag("course_card_${course.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = CircleShape, color = FinzoYellow) {
                                        Text(
                                            text = "${course.shortCode} • ${course.durationLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FinzoCharcoal,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(onClick = { onToggleSaveCourse(course) }) {
                                        Icon(
                                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Save to Wishlist",
                                            tint = if (isWishlisted) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(course.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${course.tagline} • ${course.lecturesCount} Lectures • ${course.mockTestsCount} Mock Tests",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = course.feeLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = { selectedCourse = course },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow)
                                    ) {
                                        Text("View Syllabus", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Digital Textbooks Library",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Class / Course Category Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categoryOptions) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                            if (category != "All") {
                                val mappedSubs = CatalogHierarchy.subjectsForCourse(courseSubjects, category, emptyList())
                                if (mappedSubs.isNotEmpty() && mappedSubs.none { it.equals(selectedSubject, ignoreCase = true) }) {
                                    selectedSubject = "All"
                                }
                            }
                        },
                        label = { Text(category) }
                    )
                }
            }
        }

        // Subject & Board Quick Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjectOptions) { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                items(listOf("All", "CBSE", "ICSE", "State Board")) { board ->
                    if (board != "All") {
                        FilterChip(
                            selected = selectedBoard == board,
                            onClick = {
                                selectedBoard = if (selectedBoard == board) "All" else board
                            },
                            label = { Text(board) }
                        )
                    }
                }
            }
        }

        // Book Grid (2 columns per row)
        if (filteredBooks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No textbooks match your filters",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Try switching the class category or clearing the search bar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val rows = filteredBooks.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { book ->
                        val pct = (progressByBook[book.id]?.progressPercent ?: 0L).toInt()
                        TextbookCoverCard(
                            book = book,
                            progressPercent = pct,
                            onClick = { onOpenBook(book.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    selectedCourse?.let { course ->
        ModalBottomSheet(onDismissRequest = { selectedCourse = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = CircleShape, color = FinzoYellow) {
                    Text(
                        text = "${course.shortCode} • ${course.durationLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinzoCharcoal,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(course.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(course.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Course Highlights", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                course.highlights.forEach { hl ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(16.dp))
                        Text(hl, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            activeCourseYouTube = course
                            selectedCourse = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Watch Demo", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            selectedCourse = null
                            onOpenPractice()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mock Test", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    activeCourseYouTube?.let { course ->
        YouTubeEmbedPlayerDialog(
            title = "${course.title} — Demo Lecture",
            subtitle = course.shortCode,
            youtubeUrl = course.sampleYoutubeUrl,
            onDismiss = { activeCourseYouTube = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextbookDetailScreen(
    book: Textbook,
    chapters: List<Chapter>,
    progress: ReadingProgress?,
    isSaved: Boolean,
    onBack: () -> Unit,
    onToggleSaveBook: () -> Unit,
    onOpenChapter: (chapterId: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val accent = subjectColor(book.subject)
    val completedSet = progress?.completedChapters.orEmpty().toSet()
    val bookmarkedChapters = progress?.bookmarkedPages.orEmpty()
        .map { it.substringBefore(":") }
        .toSet()
    val pct = (progress?.progressPercent ?: 0L).toInt()
    val hasBookLink = CoAdminSecurity.isValidHttpsUrl(book.bookPdfUrl)
    var showFullBookViewer by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = book.subject,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            ContentShareHelper.shareTextbook(
                                context = context,
                                bookId = book.id,
                                title = book.title,
                                subject = book.subject,
                                classLevel = book.classLevel
                            )
                        },
                        modifier = Modifier.testTag("share_book_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Book Link",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onToggleSaveBook,
                        modifier = Modifier.testTag("bookmark_book_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Save Book",
                            tint = if (isSaved) AmberAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Book Cover Hero Card
            item {
                val hasCustomCover = CoAdminSecurity.isValidHttpsUrl(book.coverImageUrl)
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(accent, accent.copy(alpha = 0.78f))
                                )
                            )
                    ) {
                        if (hasCustomCover) {
                            AsyncImage(
                                model = book.coverImageUrl,
                                contentDescription = book.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.45f),
                                                Color.Black.copy(alpha = 0.78f)
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetadataBadge(book.board)
                                MetadataBadge(book.classLevel)
                                MetadataBadge(book.medium)
                                if (book.premiumOnly) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = AmberAccent) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.WorkspacePremium,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                "PREMIUM",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = book.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${chapters.size} Chapters • Session ${book.academicYear}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "$pct% Read",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = AmberAccent,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                strokeCap = StrokeCap.Round
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (hasBookLink && chapters.size <= 1) {
                                            showFullBookViewer = true
                                        } else {
                                            val targetChapter = progress?.lastChapterId
                                                ?.takeIf { id -> chapters.any { it.id == id } }
                                                ?: chapters.firstOrNull()?.id
                                            if (targetChapter != null) {
                                                onOpenChapter(targetChapter)
                                            } else if (hasBookLink) {
                                                showFullBookViewer = true
                                            }
                                        }
                                    },
                                    enabled = chapters.isNotEmpty() || hasBookLink,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = accent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("start_reading_button")
                                ) {
                                    Icon(
                                        imageVector = if (hasBookLink && chapters.size <= 1) Icons.Filled.PictureAsPdf else Icons.Filled.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            hasBookLink && chapters.size <= 1 -> "Read Full Book"
                                            progress != null -> strings.continueReading
                                            else -> strings.startReading
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = onToggleSaveBook,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.DownloadDone else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Offline Save"
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isSaved) "Saved" else "Save")
                                }
                            }

                            if (hasBookLink) {
                                Button(
                                    onClick = { showFullBookViewer = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberAccent,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("read_full_book_pdf_button")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (book.allowDownload) "Open Full Book PDF / Link" else "Read Full Book (View-Only)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Chapters Header
            item {
                Text(
                    text = "${strings.chapters} (${chapters.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Ordered Chapter Cards
            items(chapters, key = { it.id }) { chapter ->
                val isCompleted = chapter.id in completedSet
                val hasBookmark = chapter.id in bookmarkedChapters
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chapter_card_${chapter.id}")
                        .clickable { onOpenChapter(chapter.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCompleted) EmeraldSecondary.copy(alpha = 0.16f)
                                    else accent.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = EmeraldSecondary
                                )
                            } else {
                                Text(
                                    text = "${chapter.chapterNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = chapter.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = chapter.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${chapter.paragraphs.size} pages • ${chapter.estimatedMinutes} min read" +
                                    if (isCompleted) " • Completed" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCompleted) EmeraldSecondary else MaterialTheme.colorScheme.primary
                            )
                        }

                        if (hasBookmark) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = "Bookmarked",
                                tint = AmberAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullBookViewer && hasBookLink) {
        InAppPdfViewerDialog(
            title = book.title,
            pdfUrl = book.bookPdfUrl,
            allowDownload = book.allowDownload,
            onShareLink = {
                ContentShareHelper.shareTextbook(
                    context = context,
                    bookId = book.id,
                    title = book.title,
                    subject = book.subject,
                    classLevel = book.classLevel
                )
            },
            onDismiss = { showFullBookViewer = false }
        )
    }
}

@Composable
private fun MetadataBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.2f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
