package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.*
import com.example.service.FirebaseService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    // Splash navigation state
    private val _isSplashFinished = MutableStateFlow(false)
    val isSplashFinished: StateFlow<Boolean> = _isSplashFinished

    // Current session
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    // Posts & Comments
    val feedPosts: StateFlow<List<Post>> = FirebaseService.realtimePosts
    private val _postComments = MutableStateFlow<List<Comment>>(emptyList())
    val postComments: StateFlow<List<Comment>> = _postComments

    // Stories & Reels
    private val _activeStories = MutableStateFlow<List<Story>>(emptyList())
    val activeStories: StateFlow<List<Story>> = _activeStories

    private val _activeReels = MutableStateFlow<List<Reel>>(emptyList())
    val activeReels: StateFlow<List<Reel>> = _activeReels

    // Search results
    private val _searchUsersResult = MutableStateFlow<List<User>>(emptyList())
    val searchUsersResult: StateFlow<List<User>> = _searchUsersResult

    private val _searchTagsResult = MutableStateFlow<List<String>>(emptyList())
    val searchTagsResult: StateFlow<List<String>> = _searchTagsResult

    // Chat lists and active chat
    val activeChats: StateFlow<List<Chat>> = FirebaseService.realtimeChats
    private val _chatMessages = MutableStateFlow<List<Message>>(emptyList())
    val chatMessages: StateFlow<List<Message>> = _chatMessages

    // Notifications
    val notifications: StateFlow<List<Notification>> = FirebaseService.realtimeNotifications

    // Admin user panels
    private val _adminUsersList = MutableStateFlow<List<User>>(emptyList())
    val adminUsersList: StateFlow<List<User>> = _adminUsersList

    // Alert / Status flows
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    init {
        startSplashTimer()
        reloadFeed()
    }

    private fun startSplashTimer() {
        viewModelScope.launch {
            delay(1800) // Beautiful 1.8s cyberpunk animation space
            _currentUser.value = FirebaseService.getCurrentUser()
            _isSplashFinished.value = true
        }
    }

    fun reloadFeed() {
        _activeStories.value = FirebaseService.getActiveStories()
        _activeReels.value = FirebaseService.getReels()
    }

    // --- SERVICE ACTION ALERTS ---
    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // --- AUTHENTICATION ACTIONS ---
    fun login(email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            FirebaseService.login(
                email = email,
                password = "cyber_dummy_pass",
                onSuccess = { user ->
                    _currentUser.value = user
                    reloadFeed()
                    onSuccess()
                },
                onFailure = { err ->
                    _statusMessage.value = err
                }
            )
        }
    }

    fun register(email: String, username: String, fullname: String, bio: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            FirebaseService.register(
                email = email,
                username = username,
                fullname = fullname,
                bio = bio,
                onSuccess = { user ->
                    _currentUser.value = user
                    reloadFeed()
                    onSuccess()
                },
                onFailure = { err ->
                    _statusMessage.value = err
                }
            )
        }
    }

    fun forgotPassword(email: String, onSuccess: () -> Unit) {
        FirebaseService.forgotPassword(
            email = email,
            onSuccess = {
                _statusMessage.value = "Cyberlink reset matrix email dispatched!"
                onSuccess()
            },
            onFailure = { err ->
                _statusMessage.value = err
            }
        )
    }

    fun verifyEmail() {
        FirebaseService.verifyEmail(
            onSuccess = {
                _statusMessage.value = "Security key email has been dispatched."
            },
            onFailure = { err ->
                _statusMessage.value = err
            }
        )
    }

    fun logout(onComplete: () -> Unit) {
        FirebaseService.logout()
        _currentUser.value = null
        onComplete()
    }

    fun deleteAccount(onComplete: () -> Unit) {
        val self = _currentUser.value ?: return
        viewModelScope.launch {
            FirebaseService.adminDeleteUser(self.uid) {
                FirebaseService.logout()
                _currentUser.value = null
                _statusMessage.value = "Account wiped from grid mainframe."
                onComplete()
            }
        }
    }

    fun updateProfile(fullname: String, bio: String, photoUrl: String) {
        val self = _currentUser.value ?: return
        val updated = self.copy(
            fullname = fullname,
            bio = bio,
            profilePhoto = photoUrl.ifEmpty { self.profilePhoto }
        )
        FirebaseService.updateUserProfile(updated) {
            _currentUser.value = updated
            _statusMessage.value = "User Profile successfully updated."
        }
    }

    // --- HOME ACTIONS (LIKE, SAVE, COMMENT) ---
    fun togglePostLike(postId: String) {
        FirebaseService.toggleLikePost(postId) {}
    }

    fun togglePostSave(postId: String) {
        FirebaseService.toggleSavePost(postId) {}
    }

    fun toggleLikeReel(reelId: String, onComplete: () -> Unit) {
        FirebaseService.toggleLikeReel(reelId) {
            _activeReels.value = FirebaseService.getReels()
            onComplete()
        }
    }

    fun loadPostComments(postId: String) {
        _postComments.value = FirebaseService.getCommentsForPost(postId)
    }

    fun addPostComment(postId: String, text: String) {
        if (text.trim().isEmpty()) return
        FirebaseService.addCommentToPost(postId, text) {
            loadPostComments(postId)
        }
    }

    // --- UPLOAD MULTIMEDIA CORE ---
    fun makeNewPost(caption: String, uploadUri: String, postType: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            when (postType) {
                "POST" -> FirebaseService.addNewPost(caption, uploadUri, "IMAGE", onComplete)
                "STORY" -> {
                    FirebaseService.addNewStory(uploadUri, "IMAGE", onComplete)
                    _activeStories.value = FirebaseService.getActiveStories()
                }
                "REELS" -> {
                    FirebaseService.addNewReel(caption, uploadUri, onComplete)
                    _activeReels.value = FirebaseService.getReels()
                }
            }
            _statusMessage.value = "$postType published to cybergrid successfully."
        }
    }

    // --- SEARCH QUERIES ---
    fun runSearch(query: String) {
        if (query.trim().isEmpty()) {
            _searchUsersResult.value = emptyList()
            _searchTagsResult.value = emptyList()
            return
        }
        FirebaseService.searchUsersAndHashtags(query) { users, tags ->
            _searchUsersResult.value = users
            _searchTagsResult.value = tags
        }
    }

    // --- CONNECT CHATTING THREADS ---
    fun loadChatMessages(chatId: String) {
        _chatMessages.value = FirebaseService.getMessagesForChat(chatId)
    }

    fun sendChatMessage(chatId: String, otherUserId: String, text: String, imageUrl: String = "") {
        if (text.trim().isEmpty() && imageUrl.isEmpty()) return
        FirebaseService.sendChatMessage(chatId, otherUserId, text, imageUrl) {
            loadChatMessages(chatId)
        }
    }

    fun deleteMessage(messageId: String, chatId: String) {
        FirebaseService.deleteChatMessage(messageId) {
            loadChatMessages(chatId)
        }
    }

    // --- ACTION FOLLOW SYSTEM ---
    fun toggleFollowTarget(targetUid: String, onComplete: () -> Unit = {}) {
        FirebaseService.toggleFollow(targetUid) {
            _currentUser.value = FirebaseService.getCurrentUser()
            onComplete()
        }
    }

    // --- ADMIN CENTRAL FEATURES ---
    fun loadAdminUsers() {
        if (FirebaseService.isCurrentUserAdmin()) {
            _adminUsersList.value = FirebaseService.getAdminAllUsers()
        }
    }

    fun adminBanUser(uid: String) {
        FirebaseService.adminBanUser(uid) {
            loadAdminUsers()
            _statusMessage.value = "User banned from main system."
        }
    }

    fun adminDeleteUser(uid: String) {
        FirebaseService.adminDeleteUser(uid) {
            loadAdminUsers()
            _statusMessage.value = "User completely purged."
        }
    }

    fun adminPurgePost(postId: String) {
        FirebaseService.adminDeletePost(postId) {
            _statusMessage.value = "Post eliminated from main grid."
        }
    }
}
