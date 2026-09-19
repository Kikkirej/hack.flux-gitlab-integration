package net.kikkirej.hack.flux.gitlab.kafka

import net.kikkirej.hack.flux.gitlab.config.HackathonProperties
import net.kikkirej.hack.flux.gitlab.kafka.dto.CustomFieldDefinitionDto
import net.kikkirej.hack.flux.gitlab.kafka.dto.CustomFieldDto
import net.kikkirej.hack.flux.gitlab.kafka.dto.HackathonEventEnvelope
import net.kikkirej.hack.flux.gitlab.kafka.dto.TopicDto
import net.kikkirej.hack.flux.gitlab.kafka.dto.UserDto
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HackathonEventMapperTest {

	private val mapper = HackathonEventMapper(HackathonProperties())
	private val mapperUsingCustomField = HackathonEventMapper(HackathonProperties(gitlabUsernameFromEmail = false))

	private val participantJoinedJson = """
		{"eventType":"PARTICIPANT_JOINED_TOPIC","topic":{"id":"d0306161-e912-43e7-883f-6dbbaada8fb8","name":"Pizza"},"user":{"email":"pizza@example.com"},"customFields":[{"definition":{"label":"gitlab_user"},"freeTextValue":"user1"}]}
	""".trimIndent()

	private val participantLeftJson = """
		{"eventType":"PARTICIPANT_LEFT_TOPIC","topic":{"id":"d0306161-e912-43e7-883f-6dbbaada8fb8","name":"Pizza"},"user":{"email":"pizza@example.com"},"customFields":[{"definition":{"label":"gitlab_user"},"freeTextValue":"user2"},{"definition":{"label":"department"},"freeTextValue":"cat sitting"}]}
	""".trimIndent()

	@Test
	fun `parses the PARTICIPANT_JOINED_TOPIC example payload`() {
		val envelope = mapper.parseEnvelope(participantJoinedJson)

		assertEquals(
			HackathonEventEnvelope(
				eventType = "PARTICIPANT_JOINED_TOPIC",
				topic = TopicDto("d0306161-e912-43e7-883f-6dbbaada8fb8", "Pizza"),
				user = UserDto(email = "pizza@example.com"),
				customFields = listOf(CustomFieldDto(CustomFieldDefinitionDto("gitlab_user"), "user1")),
			),
			envelope,
		)
	}

	@Test
	fun `parses the PARTICIPANT_LEFT_TOPIC example payload including unmapped custom fields`() {
		val envelope = mapper.parseEnvelope(participantLeftJson)

		assertEquals(
			HackathonEventEnvelope(
				eventType = "PARTICIPANT_LEFT_TOPIC",
				topic = TopicDto("d0306161-e912-43e7-883f-6dbbaada8fb8", "Pizza"),
				user = UserDto(email = "pizza@example.com"),
				customFields = listOf(
					CustomFieldDto(CustomFieldDefinitionDto("gitlab_user"), "user2"),
					CustomFieldDto(CustomFieldDefinitionDto("department"), "cat sitting"),
				),
			),
			envelope,
		)
	}

	@Test
	fun `returns null for malformed json`() {
		assertNull(mapper.parseEnvelope("{not valid json"))
	}

	@Test
	fun `returns null when eventType is missing`() {
		val json = """{"topic":{"id":"my-topic","name":"Pizza"}}"""

		assertNull(mapper.parseEnvelope(json))
	}

	@Test
	fun `parses successfully when topic is absent`() {
		val json = """{"eventType":"USER_CREATED"}"""

		val envelope = mapper.parseEnvelope(json)

		assertEquals("USER_CREATED", envelope?.eventType)
		assertNull(envelope?.topic)
	}

	@Test
	fun `parses successfully when user is absent`() {
		val json = """{"eventType":"PARTICIPANT_JOINED_TOPIC","topic":{"id":"my-topic","name":"Pizza"}}"""

		val envelope = mapper.parseEnvelope(json)

		assertEquals("PARTICIPANT_JOINED_TOPIC", envelope?.eventType)
		assertNull(envelope?.user)
	}

	@Test
	fun `parses successfully with an event type not acted on`() {
		val json = """{"eventType":"GROUP_DISBANDED","topic":{"id":"my-topic","name":"Pizza"}}"""

		val envelope = mapper.parseEnvelope(json)

		assertEquals("GROUP_DISBANDED", envelope?.eventType)
	}

	@Test
	fun `maps to UserAddedToTopicDto with username derived from email local-part by default`() {
		val envelope = mapper.parseEnvelope(participantJoinedJson)!!

		val dto = mapper.toUserAddedDto(envelope)

		assertEquals("d0306161-e912-43e7-883f-6dbbaada8fb8", dto.technicalId)
		assertEquals("Pizza", dto.topicDisplayName)
		assertEquals("pizza", dto.gitlabUsername)
	}

	@Test
	fun `maps to UserAddedToTopicDto with null gitlab username when email is absent by default`() {
		val envelope = HackathonEventEnvelope(
			eventType = "PARTICIPANT_JOINED_TOPIC",
			topic = TopicDto("my-topic", "Pizza"),
			user = UserDto(email = null),
		)

		assertNull(mapper.toUserAddedDto(envelope).gitlabUsername)
	}

	@Test
	fun `maps to UserAddedToTopicDto with null gitlab username when email has no at-sign by default`() {
		val envelope = HackathonEventEnvelope(
			eventType = "PARTICIPANT_JOINED_TOPIC",
			topic = TopicDto("my-topic", "Pizza"),
			user = UserDto(email = "not-an-email"),
		)

		assertNull(mapper.toUserAddedDto(envelope).gitlabUsername)
	}

	@Test
	fun `maps to UserAddedToTopicDto ignoring customFields when deriving from email by default`() {
		val envelope = HackathonEventEnvelope(
			eventType = "PARTICIPANT_JOINED_TOPIC",
			topic = TopicDto("my-topic", "Pizza"),
			user = UserDto(email = "someone@else.com"),
			customFields = listOf(CustomFieldDto(CustomFieldDefinitionDto("gitlab_user"), "user1")),
		)

		assertEquals("someone", mapper.toUserAddedDto(envelope).gitlabUsername)
	}

	@Test
	fun `maps to UserAddedToTopicDto with null gitlab username when user is absent`() {
		val envelope = HackathonEventEnvelope(
			eventType = "PARTICIPANT_JOINED_TOPIC",
			topic = TopicDto("my-topic", "Pizza"),
			user = null,
		)

		assertNull(mapper.toUserAddedDto(envelope).gitlabUsername)
	}

	@Test
	fun `maps to UserAddedToTopicDto with the gitlab username from custom fields when flag is disabled`() {
		val envelope = mapperUsingCustomField.parseEnvelope(participantJoinedJson)!!

		val dto = mapperUsingCustomField.toUserAddedDto(envelope)

		assertEquals("d0306161-e912-43e7-883f-6dbbaada8fb8", dto.technicalId)
		assertEquals("Pizza", dto.topicDisplayName)
		assertEquals("user1", dto.gitlabUsername)
	}

	@Test
	fun `maps to UserAddedToTopicDto with null gitlab username when custom fields has no match and flag is disabled`() {
		val envelope = HackathonEventEnvelope(
			eventType = "PARTICIPANT_JOINED_TOPIC",
			topic = TopicDto("my-topic", "Pizza"),
			user = UserDto(email = "someone@else.com"),
			customFields = listOf(CustomFieldDto(CustomFieldDefinitionDto("department"), "cat sitting")),
		)

		assertNull(mapperUsingCustomField.toUserAddedDto(envelope).gitlabUsername)
	}

	@Test
	fun `maps to UserRemovedFromTopicDto with username derived from email local-part by default`() {
		val envelope = mapper.parseEnvelope(participantLeftJson)!!

		val dto = mapper.toUserRemovedDto(envelope)

		assertEquals("d0306161-e912-43e7-883f-6dbbaada8fb8", dto.technicalId)
		assertEquals("Pizza", dto.topicDisplayName)
		assertEquals("pizza", dto.gitlabUsername)
	}

	@Test
	fun `maps to UserRemovedFromTopicDto with null gitlab username when user is absent`() {
		val envelope = HackathonEventEnvelope(
			eventType = "PARTICIPANT_LEFT_TOPIC",
			topic = TopicDto("my-topic", "Pizza"),
			user = null,
		)

		assertNull(mapper.toUserRemovedDto(envelope).gitlabUsername)
	}

	@Test
	fun `maps to UserRemovedFromTopicDto with the gitlab username from custom fields when flag is disabled`() {
		val envelope = mapperUsingCustomField.parseEnvelope(participantLeftJson)!!

		val dto = mapperUsingCustomField.toUserRemovedDto(envelope)

		assertEquals("d0306161-e912-43e7-883f-6dbbaada8fb8", dto.technicalId)
		assertEquals("user2", dto.gitlabUsername)
	}
}
