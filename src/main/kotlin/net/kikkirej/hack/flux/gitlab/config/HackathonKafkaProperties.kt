package net.kikkirej.hack.flux.gitlab.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "hackathon.kafka")
data class HackathonKafkaProperties(
	val topic: String? = null,
)
