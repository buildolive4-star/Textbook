package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminStudentAlert
import com.example.data.model.BlogArticle
import com.example.data.model.BlogComment
import com.example.data.model.CoachingCatalog
import com.example.data.model.OrderReceipt
import com.example.data.model.UserProfile
import com.example.data.repository.CoachingRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val COACHING_VM_TAG = "CoachingViewModel"
private const val COACHING_STOP_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class CoachingViewModel(
    private val repository: CoachingRepository,
    val currentUserId: String,
    private val isMainAdmin: Boolean = false
) : ViewModel() {

    private val _selectedBlogId = MutableStateFlow<String?>(null)
    val selectedBlogId: StateFlow<String?> = _selectedBlogId.asStateFlow()

    private val _actionNotice = MutableStateFlow<String?>(null)
    val actionNotice: StateFlow<String?> = _actionNotice.asStateFlow()

    val blogs: StateFlow<List<BlogArticle>> = repository.observePublishedBlogs(currentUserId)
        .catch { error ->
            if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
            Log.w(COACHING_VM_TAG, "Blogs fallback", error)
            emit(CoachingCatalog.starterBlogs)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(COACHING_STOP_MS),
            CoachingCatalog.starterBlogs
        )

    val selectedBlogComments: StateFlow<List<BlogComment>> = _selectedBlogId
        .flatMapLatest { blogId ->
            if (blogId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeBlogComments(currentUserId, blogId)
                    .catch { error ->
                        if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                        Log.w(COACHING_VM_TAG, "Blog comments error", error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(COACHING_STOP_MS), emptyList())

    val selectedBlogLikes: StateFlow<Pair<Int, Boolean>> = _selectedBlogId
        .flatMapLatest { blogId ->
            if (blogId.isNullOrBlank()) {
                flowOf(0 to false)
            } else {
                repository.observeBlogLikesCount(currentUserId, blogId)
                    .catch { error ->
                        if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                        Log.w(COACHING_VM_TAG, "Blog likes error", error)
                        emit(0 to false)
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(COACHING_STOP_MS), 0 to false)

    val orders: StateFlow<List<OrderReceipt>> = repository.observeOrders(currentUserId)
        .catch { error ->
            if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
            Log.w(COACHING_VM_TAG, "Orders error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(COACHING_STOP_MS), emptyList())

    val allStudents: StateFlow<List<UserProfile>> = if (isMainAdmin) {
        repository.observeAllStudents(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(COACHING_VM_TAG, "All students error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(COACHING_STOP_MS), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val adminAlerts: StateFlow<List<AdminStudentAlert>> = if (isMainAdmin) {
        repository.observeAdminAlerts(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(COACHING_VM_TAG, "Admin alerts error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(COACHING_STOP_MS), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    fun selectBlog(blogId: String?) {
        _selectedBlogId.value = blogId
    }

    fun clearNotice() {
        _actionNotice.value = null
    }

    fun toggleBlogLike(blogId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleBlogLike(blogId, currentlyLiked)
            if (result.isFailure) {
                _actionNotice.value = "Could not update like right now."
            }
        }
    }

    fun addBlogComment(blogId: String, userName: String, text: String) {
        viewModelScope.launch {
            val result = repository.addBlogComment(blogId, userName, text)
            _actionNotice.value = if (result.isSuccess) {
                "Comment posted!"
            } else {
                "Unable to post comment."
            }
        }
    }

    fun deleteBlogComment(blogId: String, commentId: String) {
        viewModelScope.launch {
            val result = repository.deleteBlogComment(blogId, commentId)
            if (result.isSuccess) {
                _actionNotice.value = "Comment removed."
            }
        }
    }

    fun publishBlogArticle(
        title: String,
        category: String,
        summary: String,
        content: String,
        author: String,
        readMinutes: Int,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.publishBlogArticle(title, category, summary, content, author, readMinutes)
            if (result.isSuccess) {
                _actionNotice.value = "Blog article published live to Finzo!"
                onComplete()
            } else {
                _actionNotice.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to publish blog article."
            }
        }
    }

    fun updateBlogArticle(
        blogId: String,
        title: String,
        category: String,
        summary: String,
        content: String,
        author: String,
        readMinutes: Int,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateBlogArticle(blogId, title, category, summary, content, author, readMinutes)
            if (result.isSuccess) {
                _actionNotice.value = "Blog article updated!"
                onComplete()
            } else {
                _actionNotice.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update blog article."
            }
        }
    }

    fun deleteBlogArticle(blogId: String) {
        viewModelScope.launch {
            val result = repository.deleteBlogArticle(blogId)
            _actionNotice.value = if (result.isSuccess) {
                "Blog article deleted."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not delete starter/blog article."
            }
        }
    }

    fun markAdminAlertRead(alertId: String) {
        viewModelScope.launch {
            repository.markAdminAlertRead(alertId)
        }
    }

    fun markAllAdminAlertsRead(alerts: List<AdminStudentAlert>) {
        viewModelScope.launch {
            alerts.filter { !it.readByAdmin }.forEach { alert ->
                repository.markAdminAlertRead(alert.id)
            }
            _actionNotice.value = "All student notifications marked as read."
        }
    }

    fun logStudentActivityEvent(
        studentName: String,
        studentEmail: String,
        eventType: String,
        summary: String
    ) {
        if (isMainAdmin) return
        viewModelScope.launch {
            repository.logStudentActivity(studentName, studentEmail, eventType, summary)
        }
    }

    fun recordOrderReceipt(
        planTier: String,
        planName: String,
        amountInr: Int,
        paymentMethod: String
    ) {
        viewModelScope.launch {
            val result = repository.recordOrderReceipt(planTier, planName, amountInr, paymentMethod)
            if (result.isSuccess) {
                _actionNotice.value = "Order receipt saved to Orders & Invoices!"
            }
        }
    }

    fun submitSupportOrFeedback(
        userName: String,
        category: String,
        rating: Int,
        subject: String,
        message: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.submitSupportOrFeedback(userName, category, rating, subject, message)
            val ok = result.isSuccess
            _actionNotice.value = if (ok) {
                if (category == "SUPPORT") "Support message sent! Our team will reach out soon."
                else "Thank you for rating Finzo!"
            } else {
                "Could not submit right now. Please try again."
            }
            onComplete(ok)
        }
    }

    fun updateProfileDetails(
        displayName: String,
        photoUrl: String?,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateProfileDetails(displayName, photoUrl)
            val ok = result.isSuccess
            _actionNotice.value = if (ok) "Profile updated!" else "Could not update profile."
            onComplete(ok)
        }
    }

    fun deleteAccountProfile(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteAccountProfile()
            onComplete(result.isSuccess)
        }
    }
}
