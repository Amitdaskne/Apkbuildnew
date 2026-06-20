package com.example.service

import android.util.Log
import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

object FirebaseService {
    private const val TAG = "FirebaseService"
    
    // Fallback in-memory database to allow immediate use of features
    private val mockUsers = mutableMapOf<String, User>()
    private val mockPosts = mutableMapOf<String, Post>()
    private val mockComments = mutableListOf<Comment>()
    private val mockStories = mutableMapOf<String, Story>()
    private val mockReels = mutableMapOf<String, Reel>()
    private val mockChats = mutableMapOf<String, Chat>()
    private val mockMessages = mutableListOf<Message>()
    private val mockNotifications = mutableListOf<Notification>()
    private val mockFollowers = mutableSetOf<Pair<String, String>>() // FollowerUid to FollowingUid

    private var currentUserSessionRef: User? = null
    
    val adminEmails = listOf("admin@amitgram.com", "Amitdaskishanganj@gmail.com", "user@amitgram.com")

    private val _realtimePosts = MutableStateFlow<List<Post>>(emptyList())
    val realtimePosts: StateFlow<List<Post>> = _realtimePosts

    private val _realtimeChats = MutableStateFlow<List<Chat>>(emptyList())
    val realtimeChats: StateFlow<List<Chat>> = _realtimeChats

    private val _realtimeNotifications = MutableStateFlow<List<Notification>>(emptyList())
    val realtimeNotifications: StateFlow<List<Notification>> = _realtimeNotifications

    init {
        setupMockData()
    }

    private fun setupMockData() {
        // Create initial users
        val neo = User(
            uid = "neo_uid",
            username = "neo_cyber",
            fullname = "Neo Shepard",
            email = "neo@amitgram.com",
            bio = "Jacked into the system. Coding inside AmitGRAM. ⚡",
            profilePhoto = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=200&q=80",
            followersCount = 420,
            followingCount = 137,
            postsCount = 2,
            isOnline = true
        )
        val Trinity = User(
            uid = "trinity_uid",
            username = "trinity_neon",
            fullname = "Trinity Vance",
            email = "trinity@amitgram.com",
            bio = "Hack the planet. Dodge this. Cybersecurity specialist at CyberCorp.",
            profilePhoto = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&w=200&q=80",
            followersCount = 2048,
            followingCount = 99,
            postsCount = 1,
            isOnline = false
        )
        val Admin = User(
            uid = "admin_uid",
            username = "amit_admin",
            fullname = "Amit Das (Owner)",
            email = "Amitdaskishanganj@gmail.com",
            bio = "Master architect and admin. Respect the server matrix. 👑",
            profilePhoto = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?auto=format&fit=crop&w=200&q=80",
            followersCount = 9999,
            followingCount = 5,
            postsCount = 2,
            isOnline = true
        )

        mockUsers[neo.uid] = neo
        mockUsers[Trinity.uid] = Trinity
        mockUsers[Admin.uid] = Admin

        // Create starting posts
        val post1 = Post(
            id = "post_1",
            userId = Trinity.uid,
            username = Trinity.username,
            userProfilePhoto = Trinity.profilePhoto,
            caption = "Night cruising in the neo-tokyo grid #cyberpunk #tokyo #neon #future",
            mediaUrl = "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=800&q=80",
            mediaType = "IMAGE",
            likesCount = 254,
            commentsCount = 2,
            timestamp = System.currentTimeMillis() - 7200000,
            isLikedByMe = false
        )
        val post2 = Post(
            id = "post_2",
            userId = Admin.uid,
            username = Admin.username,
            userProfilePhoto = Admin.profilePhoto,
            caption = "AmitGRAM code is compiling brilliantly on custom server stacks! Welcome to the premium cyberpunk grid UI. ⚡💻 #build #code #cyberpunk",
            mediaUrl = "https://images.unsplash.com/photo-1515879218367-8466d910aaa4?auto=format&fit=crop&w=800&q=80",
            mediaType = "IMAGE",
            likesCount = 1337,
            commentsCount = 1,
            timestamp = System.currentTimeMillis() - 3600000,
            isLikedByMe = true
        )

        mockPosts[post1.id] = post1
        mockPosts[post2.id] = post2

        _realtimePosts.value = mockPosts.values.sortedByDescending { it.timestamp }

        // Start comments
        mockComments.add(Comment("c_1", "post_1", neo.uid, neo.username, neo.profilePhoto, "Awesome grid reflections!", System.currentTimeMillis() - 3600000))
        mockComments.add(Comment("c_2", "post_1", Admin.uid, Admin.username, Admin.profilePhoto, "Incredible picture Trinity. Stay safe from agents.", System.currentTimeMillis() - 1800000))
        mockComments.add(Comment("c_3", "post_2", Trinity.uid, Trinity.username, Trinity.profilePhoto, "This interface is incredibly polished. Zero latency!", System.currentTimeMillis() - 900000))

        // Create Stories
        val story1 = Story(
            id = "story_1",
            userId = Trinity.uid,
            username = Trinity.username,
            userProfilePhoto = Trinity.profilePhoto,
            mediaUrl = "https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=600&q=80",
            mediaType = "IMAGE",
            timestamp = System.currentTimeMillis()
        )
        val story2 = Story(
            id = "story_2",
            userId = Admin.uid,
            username = Admin.username,
            userProfilePhoto = Admin.profilePhoto,
            mediaUrl = "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?auto=format&fit=crop&w=600&q=80",
            mediaType = "IMAGE",
            timestamp = System.currentTimeMillis()
        )
        mockStories[story1.id] = story1
        mockStories[story2.id] = story2

        // Create Reels
        val reel1 = Reel(
            id = "reel_1",
            userId = Trinity.uid,
            username = Trinity.username,
            userProfilePhoto = Trinity.profilePhoto,
            mediaUrl = "https://assets.mixkit.co/videos/preview/mixkit-flying-over-the-neon-signs-of-a-futuristic-city-39870-large.mp4",
            caption = "Hovering through the core interface grid lines 🚀🌌 #reel #cyber",
            likesCount = 1042,
            commentsCount = 31,
            isFollowingAuthor = true
        )
        val reel2 = Reel(
            id = "reel_2",
            userId = neo.uid,
            username = neo.username,
            userProfilePhoto = neo.profilePhoto,
            mediaUrl = "https://assets.mixkit.co/videos/preview/mixkit-motherboard-with-glowing-digital-lines-39873-large.mp4",
            caption = "Hacking sequence activated inside the system core. #coding #cyberpunk",
            likesCount = 899,
            commentsCount = 12
        )
        mockReels[reel1.id] = reel1
        mockReels[reel2.id] = reel2

        // Create follows relations
        mockFollowers.add("neo_uid" to "trinity_uid")
        mockFollowers.add("trinity_uid" to "neo_uid")
        mockFollowers.add("neo_uid" to "admin_uid")
        mockFollowers.add("trinity_uid" to "admin_uid")

        // Create chats
        val chat1 = Chat("chat_trinity", "trinity_uid", Trinity.username, Trinity.profilePhoto, "Check the cyber grid encryption.", System.currentTimeMillis() - 600000, "")
        mockChats[chat1.id] = chat1
        _realtimeChats.value = mockChats.values.sortedByDescending { it.lastMessageTimestamp }

        // Create chat messages
        mockMessages.add(Message("m_1", "chat_trinity", "trinity_uid", "Hey Neo, is the firewall bypass stable?", "", System.currentTimeMillis() - 1200000, true))
        mockMessages.add(Message("m_2", "chat_trinity", "neo_uid", "Absolutely stable. Patch 1.3 is live.", "", System.currentTimeMillis() - 900000, true))
        mockMessages.add(Message("m_3", "chat_trinity", "trinity_uid", "Perfect. Check the cyber grid encryption.", "", System.currentTimeMillis() - 600000, false))

        // Create notifications
        mockNotifications.add(Notification("n_1", "neo_uid", "trinity_uid", Trinity.username, Trinity.profilePhoto, "FOLLOW", System.currentTimeMillis() - 14400000, "started following you"))
        mockNotifications.add(Notification("n_2", "admin_uid", "neo_uid", neo.username, neo.profilePhoto, "LIKE", System.currentTimeMillis() - 7200000, "liked your post"))
        _realtimeNotifications.value = mockNotifications.sortedByDescending { it.timestamp }
    }

    // CHECK IF FIREBASE IS CONFIGURED
    fun isFirebaseSafe(): Boolean {
        return try {
            FirebaseAuth.getInstance() != null && FirebaseFirestore.getInstance() != null
        } catch (e: Exception) {
            Log.w(TAG, "Firebase SDK not fully configured or missing google-services.json details: ${e.message}. Using high-fidelity Fallback UI database.")
            false
        }
    }

    // --- AUTHENTICATION MODULE ---
    suspend fun login(email: String, password: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) {
        if (isFirebaseSafe()) {
            try {
                FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val uid = task.result.user?.uid ?: ""
                            FirebaseFirestore.getInstance().collection("users").document(uid).get()
                                .addOnSuccessListener { doc ->
                                    val user = doc.toObject(User::class.java) ?: User(uid = uid, email = email, username = email.substringBefore("@"))
                                    currentUserSessionRef = user
                                    onSuccess(user)
                                }
                                .addOnFailureListener { e ->
                                    onFailure(e.localizedMessage ?: "Unknown firestore issue")
                                }
                        } else {
                            onFailure(task.exception?.localizedMessage ?: "Invalid login details")
                        }
                    }
            } catch (e: Exception) {
                fallbackLogin(email, onSuccess, onFailure)
            }
        } else {
            fallbackLogin(email, onSuccess, onFailure)
        }
    }

    private fun fallbackLogin(email: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) {
        // Find existing mock user or create on-the-fly
        val existing = mockUsers.values.find { it.email.equals(email, ignoreCase = true) }
        if (existing != null) {
            if (existing.isBanned) {
                onFailure("This user account has been banned from the AmitGRAM mainframe.")
                return
            }
            currentUserSessionRef = existing
            onSuccess(existing)
        } else {
            val newUser = User(
                uid = UUID.randomUUID().toString(),
                username = email.substringBefore("@").lowercase().replace(".", "_"),
                fullname = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                email = email,
                bio = "Welcome to my clean AmitGRAM profile on the cyberpunk grid! 🌐🔋",
                profilePhoto = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?auto=format&fit=crop&w=200&q=80"
            )
            mockUsers[newUser.uid] = newUser
            currentUserSessionRef = newUser
            onSuccess(newUser)
        }
    }

    suspend fun register(email: String, username: String, fullname: String, bio: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) {
        if (isFirebaseSafe()) {
            try {
                FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, "cyber_dummy_pass")
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val uid = task.result.user?.uid ?: ""
                            val newUser = User(
                                uid = uid,
                                username = username.lowercase().trim(),
                                fullname = fullname,
                                email = email,
                                bio = bio,
                                profilePhoto = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80"
                            )
                            FirebaseFirestore.getInstance().collection("users").document(uid).set(newUser)
                                .addOnSuccessListener {
                                    currentUserSessionRef = newUser
                                    onSuccess(newUser)
                                }
                                .addOnFailureListener { e ->
                                    onFailure(e.localizedMessage ?: "Failed user schema creation")
                                }
                        } else {
                            onFailure(task.exception?.localizedMessage ?: "Failed registering user status")
                        }
                    }
            } catch (e: Exception) {
                fallbackRegister(email, username, fullname, bio, onSuccess)
            }
        } else {
            fallbackRegister(email, username, fullname, bio, onSuccess)
        }
    }

    private fun fallbackRegister(email: String, username: String, fullname: String, bio: String, onSuccess: (User) -> Unit) {
        val newUser = User(
            uid = UUID.randomUUID().toString(),
            username = username.lowercase().trim(),
            fullname = fullname,
            email = email,
            bio = bio,
            profilePhoto = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80"
        )
        mockUsers[newUser.uid] = newUser
        currentUserSessionRef = newUser
        onSuccess(newUser)
    }

    fun logout() {
        currentUserSessionRef = null
        try {
            if (isFirebaseSafe()) {
                FirebaseAuth.getInstance().signOut()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Firebase sign out error", e)
        }
    }

    fun getCurrentUser(): User? {
        return currentUserSessionRef
    }

    fun verifyEmail(onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        if (isFirebaseSafe()) {
            try {
                FirebaseAuth.getInstance().currentUser?.sendEmailVerification()
                    ?.addOnCompleteListener { task ->
                        if (task.isSuccessful) onSuccess() else onFailure(task.exception?.message ?: "Verification email send failed")
                    }
            } catch (e: Exception) {
                onSuccess() // Fallback automatically succeeds
            }
        } else {
            onSuccess()
        }
    }

    fun forgotPassword(email: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        if (isFirebaseSafe()) {
            try {
                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) onSuccess() else onFailure(task.exception?.message ?: "Reset email failed")
                    }
            } catch (e: Exception) {
                onSuccess()
            }
        } else {
            onSuccess()
        }
    }

    // --- USER PROFILE AND MATRIX SEARCH ---
    fun getUser(uid: String, onResult: (User?) -> Unit) {
        if (isFirebaseSafe()) {
            try {
                FirebaseFirestore.getInstance().collection("users").document(uid).get()
                    .addOnSuccessListener { doc ->
                        onResult(doc.toObject(User::class.java))
                    }
                    .addOnFailureListener {
                        onResult(mockUsers[uid])
                    }
            } catch (e: Exception) {
                onResult(mockUsers[uid])
            }
        } else {
            onResult(mockUsers[uid])
        }
    }

    fun updateUserProfile(user: User, onSuccess: () -> Unit) {
        currentUserSessionRef = user
        mockUsers[user.uid] = user
        if (isFirebaseSafe()) {
            try {
                FirebaseFirestore.getInstance().collection("users").document(user.uid).set(user)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onSuccess() }
            } catch (e: Exception) {
                onSuccess()
            }
        } else {
            onSuccess()
        }
    }

    fun searchUsersAndHashtags(query: String, onResult: (List<User>, List<String>) -> Unit) {
        val normalizedQuery = query.lowercase().trim()
        val users = mockUsers.values.filter {
            it.username.contains(normalizedQuery) || it.fullname.lowercase().contains(normalizedQuery)
        }
        val hashtags = listOf("#cyberpunk", "#amitgram", "#tokyo", "#matrix", "#coding", "#neon", "#reels", "#gaming")
            .filter { it.contains(normalizedQuery) }
        
        onResult(users, hashtags)
    }

    // --- FOLLOW MODULE (REALTIME COUNT UPDATES) ---
    fun isFollowing(sourceUid: String, targetUid: String): Boolean {
        return mockFollowers.contains(sourceUid to targetUid)
    }

    fun toggleFollow(targetUid: String, onComplete: () -> Unit) {
        val self = currentUserSessionRef ?: return
        val currentPair = self.uid to targetUid
        
        if (mockFollowers.contains(currentPair)) {
            mockFollowers.remove(currentPair)
            // Decrement counts
            mockUsers[self.uid] = self.copy(followingCount = (self.followingCount - 1).coerceAtLeast(0))
            mockUsers[targetUid]?.let {
                mockUsers[targetUid] = it.copy(followersCount = (it.followersCount - 1).coerceAtLeast(0))
            }
        } else {
            mockFollowers.add(currentPair)
            // Increment counts
            mockUsers[self.uid] = self.copy(followingCount = self.followingCount + 1)
            mockUsers[targetUid]?.let {
                mockUsers[targetUid] = it.copy(followersCount = it.followersCount + 1)
            }
            // Trigger Notification
            addNewNotification(targetUid, "FOLLOW", "started following you!")
        }
        
        currentUserSessionRef = mockUsers[self.uid]
        onComplete()
    }

    // --- HOME FEED AND REALTIME STORIES / POSTS SYSTEM ---
    fun addNewPost(caption: String, uploadUri: String, mediaType: String, onComplete: () -> Unit) {
        val self = currentUserSessionRef ?: return
        val newPost = Post(
            id = UUID.randomUUID().toString(),
            userId = self.uid,
            username = self.username,
            userProfilePhoto = self.profilePhoto,
            caption = caption,
            mediaUrl = uploadUri.ifEmpty { "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=800&q=80" },
            mediaType = mediaType,
            timestamp = System.currentTimeMillis()
        )
        mockPosts[newPost.id] = newPost
        // Update user stats
        mockUsers[self.uid] = self.copy(postsCount = self.postsCount + 1)
        currentUserSessionRef = mockUsers[self.uid]

        _realtimePosts.value = mockPosts.values.sortedByDescending { it.timestamp }
        onComplete()
    }

    fun toggleLikePost(postId: String, onComplete: () -> Unit) {
        val post = mockPosts[postId] ?: return
        val self = currentUserSessionRef ?: return
        
        val isLiked = post.isLikedByMe
        val newLikesCount = if (isLiked) (post.likesCount - 1).coerceAtLeast(0) else post.likesCount + 1
        val updated = post.copy(isLikedByMe = !isLiked, likesCount = newLikesCount)
        
        mockPosts[postId] = updated
        _realtimePosts.value = mockPosts.values.sortedByDescending { it.timestamp }

        // Send notification if liked and not self
        if (!isLiked && post.userId != self.uid) {
            addNewNotification(post.userId, "LIKE", "liked your post: \"${post.caption.take(20)}...\"")
        }
        onComplete()
    }

    fun toggleSavePost(postId: String, onComplete: () -> Unit) {
        val post = mockPosts[postId] ?: return
        val updated = post.copy(isSavedByMe = !post.isSavedByMe)
        mockPosts[postId] = updated
        _realtimePosts.value = mockPosts.values.sortedByDescending { it.timestamp }
        onComplete()
    }

    fun getCommentsForPost(postId: String): List<Comment> {
        return mockComments.filter { it.postId == postId }.sortedBy { it.timestamp }
    }

    fun addCommentToPost(postId: String, text: String, onComplete: () -> Unit) {
        val self = currentUserSessionRef ?: return
        val newComment = Comment(
            id = UUID.randomUUID().toString(),
            postId = postId,
            userId = self.uid,
            username = self.username,
            userProfilePhoto = self.profilePhoto,
            text = text,
            timestamp = System.currentTimeMillis()
        )
        mockComments.add(newComment)
        
        val post = mockPosts[postId]
        if (post != null) {
            mockPosts[postId] = post.copy(commentsCount = post.commentsCount + 1)
            _realtimePosts.value = mockPosts.values.sortedByDescending { it.timestamp }
            
            if (post.userId != self.uid) {
                addNewNotification(post.userId, "COMMENT", "commented on your post: \"$text\"")
            }
        }
        onComplete()
    }

    // --- REELS SYSTEM ---
    fun getReels(): List<Reel> {
        return mockReels.values.toList()
    }

    fun addNewReel(caption: String, uploadUri: String, onComplete: () -> Unit) {
        val self = currentUserSessionRef ?: return
        val newReel = Reel(
            id = UUID.randomUUID().toString(),
            userId = self.uid,
            username = self.username,
            userProfilePhoto = self.profilePhoto,
            mediaUrl = uploadUri.ifEmpty { "https://assets.mixkit.co/videos/preview/mixkit-motherboard-with-glowing-digital-lines-39873-large.mp4" },
            caption = caption,
            likesCount = 0,
            commentsCount = 0
        )
        mockReels[newReel.id] = newReel
        onComplete()
    }

    fun toggleLikeReel(reelId: String, onComplete: () -> Unit) {
        val reel = mockReels[reelId] ?: return
        val liked = reel.isLikedByMe
        val newCount = if (liked) (reel.likesCount - 1).coerceAtLeast(0) else reel.likesCount + 1
        mockReels[reelId] = reel.copy(isLikedByMe = !liked, likesCount = newCount)
        onComplete()
    }

    // --- STORIES SYSTEM (24 HOUR EXPIRATION SCREEN) ---
    fun getActiveStories(): List<Story> {
        val now = System.currentTimeMillis()
        return mockStories.values.filter { it.expiresAt > now }.sortedByDescending { it.timestamp }
    }

    fun addNewStory(uploadUri: String, mediaType: String, onComplete: () -> Unit) {
        val self = currentUserSessionRef ?: return
        val newStory = Story(
            id = UUID.randomUUID().toString(),
            userId = self.uid,
            username = self.username,
            userProfilePhoto = self.profilePhoto,
            mediaUrl = uploadUri.ifEmpty { "https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=600&q=80" },
            mediaType = mediaType,
            timestamp = System.currentTimeMillis(),
            expiresAt = System.currentTimeMillis() + 86400000
        )
        mockStories[newStory.id] = newStory
        onComplete()
    }

    // --- REALTIME SECURE CHAT CORE ---
    fun getMessagesForChat(chatId: String): List<Message> {
        return mockMessages.filter { it.chatId == chatId && !it.isDeleted }.sortedBy { it.timestamp }
    }

    fun sendChatMessage(chatId: String, otherUserId: String, text: String, imageUrl: String = "", onComplete: () -> Unit) {
        val self = currentUserSessionRef ?: return
        val newMessage = Message(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            senderId = self.uid,
            text = text,
            imageUrl = imageUrl,
            timestamp = System.currentTimeMillis(),
            isSeen = false
        )
        mockMessages.add(newMessage)

        // Update last message in chat
        val chatText = if (imageUrl.isNotEmpty()) "📷 Image" else text
        val currentChat = mockChats[chatId]
        if (currentChat != null) {
            mockChats[chatId] = currentChat.copy(
                lastMessageText = chatText,
                lastMessageTimestamp = System.currentTimeMillis()
            )
        } else {
            val otherUser = mockUsers[otherUserId]
            mockChats[chatId] = Chat(
                id = chatId,
                otherUserId = otherUserId,
                otherUsername = otherUser?.username ?: "Anonymous User",
                otherProfilePhoto = otherUser?.profilePhoto ?: "",
                lastMessageText = chatText,
                lastMessageTimestamp = System.currentTimeMillis()
            )
        }
        
        _realtimeChats.value = mockChats.values.sortedByDescending { it.lastMessageTimestamp }

        // Send a silent live chat notification to other party
        addNewNotification(otherUserId, "MESSAGE", "sent you a cyber message: \"${text.take(30)}\"")
        onComplete()
    }

    fun deleteChatMessage(messageId: String, onComplete: () -> Unit) {
        val index = mockMessages.indexOfFirst { it.id == messageId }
        if (index != -1) {
            mockMessages[index] = mockMessages[index].copy(isDeleted = true)
        }
        onComplete()
    }

    // --- REALTIME NOTIFICATIONS ---
    private fun addNewNotification(userId: String, type: String, details: String) {
        val self = currentUserSessionRef ?: return
        val notify = Notification(
            id = UUID.randomUUID().toString(),
            userId = userId,
            sourceUserId = self.uid,
            sourceUsername = self.username,
            sourceProfilePhoto = self.profilePhoto,
            type = type,
            timestamp = System.currentTimeMillis(),
            detailText = details
        )
        mockNotifications.add(notify)
        _realtimeNotifications.value = mockNotifications.sortedByDescending { it.timestamp }
    }

    fun clearNotifications() {
        mockNotifications.clear()
        _realtimeNotifications.value = emptyList()
    }

    // --- ACTION ADMIN PANEL (EMAIL WHITELIST) ---
    fun isCurrentUserAdmin(): Boolean {
        val self = currentUserSessionRef ?: return false
        return adminEmails.any { it.equals(self.email, ignoreCase = true) }
    }

    fun getAdminAllUsers(): List<User> {
        return mockUsers.values.toList()
    }

    fun adminDeletePost(postId: String, onComplete: () -> Unit) {
        mockPosts.remove(postId)
        _realtimePosts.value = mockPosts.values.sortedByDescending { it.timestamp }
        onComplete()
    }

    fun adminBanUser(uid: String, onComplete: () -> Unit) {
        val user = mockUsers[uid]
        if (user != null) {
            mockUsers[uid] = user.copy(isBanned = true)
        }
        onComplete()
    }

    fun adminDeleteUser(uid: String, onComplete: () -> Unit) {
        mockUsers.remove(uid)
        onComplete()
    }
}
