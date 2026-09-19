package net.kikkirej.hack.flux.gitlab.kafka.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class CustomFieldDto(
	@JsonProperty("definition") val definition: CustomFieldDefinitionDto,
	@JsonProperty("freeTextValue") val freeTextValue: String? = null,
)
