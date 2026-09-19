# Kafka test events

Commands to publish the event payloads documented in the [README](../README.md#event-examples) to the local Kafka broker started by `docker compose up`, so the flows described there can be triggered without writing a producer.

Topic name matches `hackathon.kafka.topic` (`hackathon-events` is used below — adjust if you configured a different topic).

## Participant joined topic

Corresponds to [Participant joined topic](../README.md#participant-joined-topic-participant_joined_topic).

```
echo '{"eventType":"PARTICIPANT_JOINED_TOPIC","topic":{"id":"d0306161-e912-43e7-883f-6dbbaada8fb8","name":"Pizza"},"user":{"email":"pizza@example.com"},"customFields":[{"definition":{"label":"gitlab_user"},"freeTextValue":"user1"}]}' \
  | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server localhost:9092 --topic hackathon-events
```

## Participant left topic

Corresponds to [Participant left topic](../README.md#participant-left-topic-participant_left_topic).

```
echo '{"eventType":"PARTICIPANT_LEFT_TOPIC","topic":{"id":"d0306161-e912-43e7-883f-6dbbaada8fb8","name":"Pizza"},"user":{"email":"pizza@example.com"},"customFields":[{"definition":{"label":"gitlab_user"},"freeTextValue":"user2"},{"definition":{"label":"department"},"freeTextValue":"cat sitting"}]}' \
  | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server localhost:9092 --topic hackathon-events
```

## Custom-field-based username resolution

To test `hackathon.gitlab-username-from-email: false`, run the app with that setting and re-publish either payload above — the GitLab username will be resolved from the `gitlab_user` custom field (`user1`/`user2`) instead of the `email` local part.

## Verify messages landed on the topic

```
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic hackathon-events --from-beginning
```
