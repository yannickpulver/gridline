package com.yannickpulver.gridline.data.dto

import com.yannickpulver.gridline.data.prefs.PinnedPost
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PinnedPostsDto(
    @SerialName("user_id") val userId: String,
    @SerialName("posts") val posts: List<PinnedPost>,
)
