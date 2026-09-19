package net.kikkirej.hack.flux.gitlab.kafka

import net.kikkirej.hack.flux.gitlab.service.UserAddedToTopicService
import net.kikkirej.hack.flux.gitlab.service.UserRemovedFromTopicService
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(prefix = "hackathon.kafka", name = ["topic"])
class HackathonEventListener(
	private val eventMapper: HackathonEventMapper,
	private val userAddedToTopicService: UserAddedToTopicService,
	private val userRemovedFromTopicService: UserRemovedFromTopicService,
) {

	private val logger = LoggerFactory.getLogger(javaClass)

	@KafkaListener(topics = ["\${hackathon.kafka.topic}"])
	fun onMessage(rawJson: String) {
		val envelope = eventMapper.parseEnvelope(rawJson) ?: return

		when (envelope.eventType) {
			"PARTICIPANT_JOINED_TOPIC" -> envelope.topic
				?.let { userAddedToTopicService.handle(eventMapper.toUserAddedDto(envelope)) }
				?: logger.warn("skipping PARTICIPANT_JOINED_TOPIC event: missing topic")
			"PARTICIPANT_LEFT_TOPIC" -> envelope.topic
				?.let { userRemovedFromTopicService.handle(eventMapper.toUserRemovedDto(envelope)) }
				?: logger.warn("skipping PARTICIPANT_LEFT_TOPIC event: missing topic")
			else -> logger.info("skipping hackathon event type with no GitLab action: {}", envelope.eventType)
		}
	}
}
