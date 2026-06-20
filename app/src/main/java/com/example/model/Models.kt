package com.example.model

import java.io.Serializable

data class User(
    val uid: String = "",
    val username: String = "",
    val fullname: String = "",
    val email: String = "",
    val bio: String = "",
    val profilePhoto: String = "",
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val postsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val isBanned: Boolean = false,
    val isOnline: Boolean = false
) : Serializable

data class Post(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userProfilePhoto: String = "",
    val caption: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "IMAGE", // IMAGE or VIDEO
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val isLikedByMe: Boolean = false,
    val isSavedByMe: Boolean = false
) : Serializable

data class Story(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userProfilePhoto: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "IMAGE", // IMAGE or VIDEO
    val timestamp: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86400000 // 24 hours expiration
) : Serializable

data class Reel(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userProfilePhoto: String = "",
    val mediaUrl: String = "",
    val caption: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isMuted: Boolean = false,
    val isFollowingAuthor: Boolean = false
) : Serializable

data class Message(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isSeen: Boolean = false,
    val isDeleted: Boolean = false
) : Serializable

data class Chat(
    val id: String = "",
    val otherUserId: String = "",
    val otherUsername: String = "",
    val otherProfilePhoto: String = "",
    val lastMessageText: String = "",
    val lastMessageTimestamp: Long = System.currentTimeMillis(),
    val typingUserId: String = ""
) : Serializable

data class Notification(
    val id: String = "",
    val userId: String = "", // Target user
    val sourceUserId: String = "",
    val sourceUsername: String = "",
    val sourceProfilePhoto: String = "",
    val type: String = "LIKE", // LIKE, COMMENT, FOLLOW, MESSAGE
    val timestamp: Long = System.currentTimeMillis(),
    val detailText: String = ""
) : Serializable

data class Comment(
    val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val username: String = "",
    val userProfilePhoto: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
