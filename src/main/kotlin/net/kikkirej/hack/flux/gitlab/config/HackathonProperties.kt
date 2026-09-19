package net.kikkirej.hack.flux.gitlab.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "hackathon")
data class HackathonProperties(
	val gitlabUsernameFromEmail: Boolean = true,
	val gitlabUsernameCustomFieldLabel: String = "gitlab_user",
)
