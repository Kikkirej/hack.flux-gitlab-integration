package net.kikkirej.hack.flux.gitlab.kafka

import com.fasterxml.jackson.databind.ObjectMapper
import net.kikkirej.hack.flux.gitlab.config.HackathonProperties
import net.kikkirej.hack.flux.gitlab.dto.UserAddedToTopicDto
import net.kikkirej.hack.flux.gitlab.dto.UserRemovedFromTopicDto
import net.kikkirej.hack.flux.gitlab.kafka.dto.HackathonEventEnvelope
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class HackathonEventMapper(
	private val properties: HackathonProperties,
) {

	private val logger = LoggerFactory.getLogger(javaClass)
	private val objectMapper = ObjectMapper()

	fun parseEnvelope(rawJson: String): HackathonEventEnvelope? =
		try {
			objectMapper.readValue(rawJson, HackathonEventEnvelope::class.java)
		} catch (ex: Exception) {
			logger.warn("could not parse hackathon event payload: {}", rawJson, ex)
			null
		}

	fun toUserAddedDto(envelope: HackathonEventEnvelope): UserAddedToTopicDto =
		UserAddedToTopicDto(
			technicalId = envelope.topic!!.id,
			topicDisplayName = envelope.topic.name,
			gitlabUsername = resolveGitlabUsername(envelope),
		)

	fun toUserRemovedDto(envelope: HackathonEventEnvelope): UserRemovedFromTopicDto =
		UserRemovedFromTopicDto(
			technicalId = envelope.topic!!.id,
			topicDisplayName = envelope.topic.name,
			gitlabUsername = resolveGitlabUsername(envelope),
		)

	private fun resolveGitlabUsername(envelope: HackathonEventEnvelope): String? =
		if (properties.gitlabUsernameFromEmail) {
			envelope.user?.email
				?.takeIf { it.contains('@') }
				?.substringBefore('@')
				?.takeIf { it.isNotBlank() }
		} else {
			envelope.customFields
				?.firstOrNull { it.definition.label == properties.gitlabUsernameCustomFieldLabel }
				?.freeTextValue
		}
}
