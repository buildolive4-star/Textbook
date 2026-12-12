package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminStudentAlert
import com.example.data.model.BlogArticle
import com.example.data.model.BlogComment
import com.example.data.model.CoachingCatalog
import com.example.data.model.OrderReceipt
import com.example.data.model.SupportFeedback
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CoachingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun <T> Flow<T>.logErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- Blogs (Published articles merged with curated coaching articles) ---

    fun observePublishedBlogs(userId: String): Flow<List<BlogArticle>> = flow {
        val path = "blogs"
        emitAll(
            db.collection("blogs")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    val cloud = snap.toObjects(
                        BlogArticle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                    val cloudIds = cloud.map { it.id }.toSet()
                    cloud + CoachingCatalog.starterBlogs.filterNot { it.id in cloudIds }
                }
                .logErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun publishBlogArticle(
        title: String,
        category: String,
        summary: String,
        content: String,
        author: String,
        readMinutes: Int
    ): Result<Unit> {
        var path = "blogs"
        return try {
            val uid = requireUserId()
            val blogId = "blog_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            path = "blogs/$blogId"
            val payload = mapOf(
                "title" to title.trim().take(140),
                "category" to category.trim().ifBlank { "CIA" }.take(40),
                "summary" to summary.trim().take(400),
                "content" to content.trim().take(8000),
                "author" to author.trim().ifBlank { "Finzo Faculty" }.take(80),
                "readMinutes" to readMinutes.coerceIn(1, 60).toLong(),
                "coverAccentHex" to "#B37400",
                "published" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("blogs").document(blogId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBlogArticle(
        blogId: String,
        title: String,
        category: String,
        summary: String,
        content: String,
        author: String,
        readMinutes: Int
    ): Result<Unit> {
        val path = "blogs/$blogId"
        return try {
            requireUserId()
            val updates = mapOf(
                "title" to title.trim().take(140),
                "category" to category.trim().ifBlank { "CIA" }.take(40),
                "summary" to summary.trim().take(400),
                "content" to content.trim().take(8000),
                "author" to author.trim().ifBlank { "Gmsisuccess Faculty" }.take(80),
                "readMinutes" to readMinutes.coerceIn(1, 60).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("blogs").document(blogId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBlogArticle(blogId: String): Result<Unit> {
        val path = "blogs/$blogId"
        return try {
            requireUserId()
            db.collection("blogs").document(blogId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Admin Student Directory & Live Intimation Alerts ---

    fun observeAllStudents(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveAt?.seconds ?: it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logErrors(adminUid, OperationType.LIST, path)
        )
    }

    fun observeAdminAlerts(adminUid: String): Flow<List<AdminStudentAlert>> = flow {
        val path = "adminAlerts"
        emitAll(
            db.collection("adminAlerts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminStudentAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(adminUid, OperationType.LIST, path)
        )
    }

    suspend fun logStudentActivity(
        studentName: String,
        studentEmail: String,
        eventType: String,
        summary: String
    ): Result<Unit> {
        var path = "adminAlerts"
        return try {
            val uid = requireUserId()
            val alertId = "alt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            path = "adminAlerts/$alertId"
            val payload = mapOf(
                "userId" to uid,
                "studentName" to studentName.trim().ifBlank { "Student" }.take(80),
                "studentEmail" to studentEmail.trim().take(120),
                "eventType" to eventType,
                "summary" to summary.trim().take(240),
                "readByAdmin" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("adminAlerts").document(alertId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAdminAlertRead(alertId: String): Result<Unit> {
        val path = "adminAlerts/$alertId"
        return try {
            requireUserId()
            db.collection("adminAlerts").document(alertId).update("readByAdmin", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Blog Comments ---

    fun observeBlogComments(userId: String, blogId: String): Flow<List<BlogComment>> = flow {
        val path = "blogs/$blogId/comments"
        emitAll(
            db.collection("blogs").document(blogId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlogComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addBlogComment(blogId: String, userName: String, text: String): Result<Unit> {
        val clean = text.trim().take(1000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val commentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val path = "blogs/$blogId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "blogId" to blogId,
                "userId" to uid,
                "userName" to userName.trim().ifBlank { "Student" }.take(80),
                "text" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("blogs").document(blogId).collection("comments").document(commentId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBlogComment(blogId: String, commentId: String): Result<Unit> {
        val path = "blogs/$blogId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("blogs").document(blogId).collection("comments").document(commentId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Blog Likes ---

    fun observeBlogLikesCount(userId: String, blogId: String): Flow<Pair<Int, Boolean>> = flow {
        val path = "blogs/$blogId/likes"
        emitAll(
            db.collection("blogs").document(blogId).collection("likes")
                .snapshots()
                .map { snap ->
                    val count = snap.size()
                    val likedByMe = snap.documents.any { it.id == userId }
                    count to likedByMe
                }
                .logErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun toggleBlogLike(blogId: String, currentlyLiked: Boolean): Result<Unit> {
        var path = "blogs/$blogId/likes"
        return try {
            val uid = requireUserId()
            path = "blogs/$blogId/likes/$uid"
            val ref = db.collection("blogs").document(blogId).collection("likes").document(uid)
            if (currentlyLiked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "blogId" to blogId,
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Order Receipts & Payment History ---

    fun observeOrders(userId: String): Flow<List<OrderReceipt>> = flow {
        val path = "users/$userId/orders"
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderReceipt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun recordOrderReceipt(
        planTier: String,
        planName: String,
        amountInr: Int,
        paymentMethod: String
    ): Result<Unit> {
        var path = "users/orders"
        return try {
            val uid = requireUserId()
            val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val orderNum = "FNZ-${System.currentTimeMillis().toString().takeLast(6)}"
            path = "users/$uid/orders/$orderId"
            val payload = mapOf(
                "userId" to uid,
                "orderNumber" to orderNum,
                "planTier" to planTier.take(30),
                "planName" to planName.take(80),
                "amountInr" to amountInr.coerceIn(0, 100000).toLong(),
                "paymentMethod" to paymentMethod.take(60),
                "status" to "PAID",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("orders").document(orderId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Support Tickets & Feedback ---

    suspend fun submitSupportOrFeedback(
        userName: String,
        category: String,
        rating: Int,
        subject: String,
        message: String
    ): Result<Unit> {
        var path = "users/supportTickets"
        return try {
            val uid = requireUserId()
            val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            path = "users/$uid/supportTickets/$ticketId"
            val payload = mapOf(
                "userId" to uid,
                "userName" to userName.trim().ifBlank { "Student" }.take(80),
                "category" to category.take(20),
                "rating" to rating.coerceIn(1, 5).toLong(),
                "subject" to subject.trim().ifBlank { "App Inquiry" }.take(120),
                "message" to message.trim().take(1500),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("supportTickets").document(ticketId)
                .set(payload).await()
            try {
                val email = auth.currentUser?.email.orEmpty()
                logStudentActivity(
                    studentName = userName,
                    studentEmail = email,
                    eventType = "SUPPORT_QUERY",
                    summary = "${userName.trim().ifBlank { "Student" }} sent a $category: ${subject.trim().take(80)}"
                )
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Profile Photo & Account Deletion ---

    suspend fun updateProfileDetails(
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any?>(
                "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) {
                updates["photoUrl"] = photoUrl.take(1000)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountProfile(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
