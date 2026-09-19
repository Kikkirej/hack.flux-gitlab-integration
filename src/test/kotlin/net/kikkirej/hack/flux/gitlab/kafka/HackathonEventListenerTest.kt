package net.kikkirej.hack.flux.gitlab.kafka

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import net.kikkirej.hack.flux.gitlab.dto.UserAddedToTopicDto
import net.kikkirej.hack.flux.gitlab.dto.UserRemovedFromTopicDto
import net.kikkirej.hack.flux.gitlab.kafka.dto.HackathonEventEnvelope
import net.kikkirej.hack.flux.gitlab.kafka.dto.TopicDto
import net.kikkirej.hack.flux.gitlab.service.UserAddedToTopicService
import net.kikkirej.hack.flux.gitlab.service.UserRemovedFromTopicService
import org.junit.jupiter.api.Test

class HackathonEventListenerTest {

	private val eventMapper = mockk<HackathonEventMapper>()
	private val userAddedToTopicService = mockk<UserAddedToTopicService>()
	private val userRemovedFromTopicService = mockk<UserRemovedFromTopicService>()
	private val listener = HackathonEventListener(eventMapper, userAddedToTopicService, userRemovedFromTopicService)

	@Test
	fun `dispatches a PARTICIPANT_JOINED_TOPIC event to UserAddedToTopicService`() {
		val envelope = HackathonEventEnvelope("PARTICIPANT_JOINED_TOPIC", TopicDto("my-topic", "Pizza"))
		val dto = UserAddedToTopicDto("my-topic", "Pizza", "alice")
		every { eventMapper.parseEnvelope("raw-json") } returns envelope
		every { eventMapper.toUserAddedDto(envelope) } returns dto
		every { userAddedToTopicService.handle(dto) } returns Unit

		listener.onMessage("raw-json")

		verify(exactly = 1) { userAddedToTopicService.handle(dto) }
		verify(exactly = 0) { userRemovedFromTopicService.handle(any()) }
	}

	@Test
	fun `dispatches a PARTICIPANT_LEFT_TOPIC event to UserRemovedFromTopicService`() {
		val envelope = HackathonEventEnvelope("PARTICIPANT_LEFT_TOPIC", TopicDto("my-topic", "Pizza"))
		val dto = UserRemovedFromTopicDto("my-topic", "Pizza", "alice")
		every { eventMapper.parseEnvelope("raw-json") } returns envelope
		every { eventMapper.toUserRemovedDto(envelope) } returns dto
		every { userRemovedFromTopicService.handle(dto) } returns Unit

		listener.onMessage("raw-json")

		verify(exactly = 1) { userRemovedFromTopicService.handle(dto) }
		verify(exactly = 0) { userAddedToTopicService.handle(any()) }
	}

	@Test
	fun `skips an event type with no GitLab action without invoking any service`() {
		val envelope = HackathonEventEnvelope("GROUP_FORMED", TopicDto("my-topic", "Pizza"))
		every { eventMapper.parseEnvelope("raw-json") } returns envelope

		listener.onMessage("raw-json")

		verify(exactly = 0) { userAddedToTopicService.handle(any()) }
		verify(exactly = 0) { userRemovedFromTopicService.handle(any()) }
	}

	@Test
	fun `skips a PARTICIPANT_JOINED_TOPIC event without invoking any service when topic is missing`() {
		val envelope = HackathonEventEnvelope("PARTICIPANT_JOINED_TOPIC", topic = null)
		every { eventMapper.parseEnvelope("raw-json") } returns envelope

		listener.onMessage("raw-json")

		verify(exactly = 0) { userAddedToTopicService.handle(any()) }
		verify(exactly = 0) { userRemovedFromTopicService.handle(any()) }
	}

	@Test
	fun `skips an event with no topic such as USER_CREATED without invoking any service`() {
		val envelope = HackathonEventEnvelope("USER_CREATED", topic = null)
		every { eventMapper.parseEnvelope("raw-json") } returns envelope

		listener.onMessage("raw-json")

		verify(exactly = 0) { userAddedToTopicService.handle(any()) }
		verify(exactly = 0) { userRemovedFromTopicService.handle(any()) }
	}

	@Test
	fun `does nothing and does not throw when the payload cannot be parsed`() {
		every { eventMapper.parseEnvelope("raw-json") } returns null

		listener.onMessage("raw-json")

		verify(exactly = 0) { userAddedToTopicService.handle(any()) }
		verify(exactly = 0) { userRemovedFromTopicService.handle(any()) }
	}
}
