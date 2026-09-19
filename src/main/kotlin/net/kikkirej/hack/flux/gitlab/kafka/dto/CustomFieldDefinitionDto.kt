package net.kikkirej.hack.flux.gitlab.kafka.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class CustomFieldDefinitionDto(
	@JsonProperty("label") val label: String,
)
