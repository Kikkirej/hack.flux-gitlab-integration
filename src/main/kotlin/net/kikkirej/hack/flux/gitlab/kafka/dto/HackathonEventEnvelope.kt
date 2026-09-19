package net.kikkirej.hack.flux.gitlab.kafka.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class HackathonEventEnvelope(
	@JsonProperty("eventType") val eventType: String,
	@JsonProperty("topic") val topic: TopicDto? = null,
	@JsonProperty("user") val user: UserDto? = null,
	@JsonProperty("customFields") val customFields: List<CustomFieldDto>? = null,
)
