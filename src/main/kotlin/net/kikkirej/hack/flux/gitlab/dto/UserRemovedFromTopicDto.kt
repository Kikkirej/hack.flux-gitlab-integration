package net.kikkirej.hack.flux.gitlab.dto

data class UserRemovedFromTopicDto(
	val technicalId: String,
	val topicDisplayName: String,
	val gitlabUsername: String?,
)
