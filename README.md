# Hackathon Organiser Integration - GitLab

[hackathon-organiser](https://github.com/Fabcelhaft/hackathon-organiser) is a tool for organizing hackathons. To integrate in existing infrastructure it enables integrating by reacting to events. This integration is meant for integrating in GitLab.

Features:

* GitLab Group Creation
* GitLab Group Update
* GitLab Group Assignment
* GitLab Group Deassignment

## Events

hackathon-organiser publishes a fixed catalog of 13 event types, documented in full at [docs/events.md](https://raw.githubusercontent.com/Fabcelhaft/hackathon-organiser/refs/heads/main/docs/events.md). Of those, this integration only acts on the two that carry both a participant and their topic:

* `PARTICIPANT_JOINED_TOPIC` covers Group Creation and Assignment
* `PARTICIPANT_LEFT_TOPIC` covers Group Deassignment (Group Update - i.e. keeping the group's display name in sync - happens opportunistically as a side effect of both, see below)

All other event types (`PARTICIPANT_REGISTERED`, `PARTICIPANT_REVOKED`, `PARTICIPANT_NOT_PARTICIPATED`, `USER_CREATED`, `TOPIC_PROPOSED`, `TOPIC_APPROVED`, `ORGANISER_ROLE_ADDED`, `ORGANISER_ROLE_REMOVED`, `GROUP_FORMED`, `GROUP_DISBANDED`, `GROUP_COMPLIANCE_CHANGED`) are received and logged, but intentionally trigger no GitLab action.

The gitlab_username is resolved from the event as follows:

* By default (`hackathon.gitlab-username-from-email: true`), it's derived from the local part of `user.email` (the part before `@`), e.g. `pizza@example.com` resolves to `pizza`.
* If `hackathon.gitlab-username-from-email` is set to `false`, it's read from the `customFields` entry whose `definition.label` matches `hackathon.gitlab-username-custom-field-label` (default `gitlab_user`), using its `freeTextValue`.

If the user does not have a gitlab_username defined (or it couldn't be resolved), this gets directly skipped, as no GitLab interaction is expected.

### Participant joined topic (`PARTICIPANT_JOINED_TOPIC`)

1. It's checked whether the resolved gitlab_username actually corresponds to an existing GitLab user. If it doesn't, this gets skipped with a warning log.
2. The group for the topic is checked, whether it exists
    * technical name for the URL is using the topic ID as a subgroup of the configured `gitlab.parent-group-path` (i.e. `<parent-group-path>/<topic-id>`). While this is less readable, this makes it easier to identify.
3. If it doesn't exist it gets created using the topic's current name.
4. If it already exists, its display name is synced to the topic's current name (`topic.name` is included on every occurrence of this event, so renames on the hackathon-organiser side propagate here without a dedicated event).
5. gitlab_username from the event is added as an Owner to the topic specific group.
    * Doesn't need to check if the user is already in it, as it won't hurt to have the add function be called again.

### Participant left topic (`PARTICIPANT_LEFT_TOPIC`)

**This doesn't delete the group, as it might delete contained source code**

The gitlab_username is resolved the same way as for `PARTICIPANT_JOINED_TOPIC` (see above). If it is not set/couldn't be resolved, this directly skips.

1. It's checked whether the resolved gitlab_username actually corresponds to an existing GitLab user. If it doesn't, this gets skipped with a warning log.
2. Identify the group from the event. If it doesn't exist, skip this event.
3. Sync the group's display name to the topic's current name (same rationale as above).
4. Remove gitlab_username's assignment from the group.
    * Doesn't need to check if the user is currently assigned first, as it won't hurt to call remove again.

## Configuration

| Setting | Description | Example | Default |
| ---- | ---- | ----| ---- |
| `spring.kafka.bootstrap-servers` | Endpoint(s) of the Kafka broker(s) to connect to | `localhost:9092` | `localhost:9092` |
| `spring.kafka.consumer.group-id` | Consumer group id used when reading from Kafka | `hackathon-gitlab-integration` | `hackathon-gitlab-integration` |
| `hackathon.kafka.topic` | Kafka topic to consume hackathon-organiser events from | `hackathon-events` | - |
| `hackathon.gitlab-username-from-email` | When `true`, the GitLab username is derived from the local part (before `@`) of `user.email` instead of a `customFields` entry. Set to `false` to use `customFields` (matched by label) instead. | `false` | `true` |
| `hackathon.gitlab-username-custom-field-label` | The `definition.label` of the `customFields` entry to read the GitLab username from, when `hackathon.gitlab-username-from-email` is `false`. | `gitlab_user` | `gitlab_user` |
| `gitlab.url` | Base URL of the GitLab instance to integrate with | `https://gitlab.com` | `https://gitlab.com` |
| `gitlab.access-token` | Access token used to authenticate against the GitLab API (needs rights to manage groups) | `glpat-xxxxxxxxxxxxxxxxxxxx` | - |
| `gitlab.parent-group-path` | Path of the parent GitLab group under which hackathon groups are created/assigned as subgroups, i.e. `<parent-group-path>/<topic-id>` | `hackathons` | - |

## Dev Start

````
./gradlew bootRun
````

## Local Testing

`docker compose up` starts only Kafka, which is enough to run `./gradlew bootRun` day-to-day.

To test against a real GitLab instance locally:

1. `docker compose --profile gitlab up` also starts a local GitLab CE at `http://localhost:8080`. First boot takes several minutes — watch `docker compose logs -f gitlab` until it's ready.
2. Once GitLab is up, follow [docs/gitlab-init.md](docs/gitlab-init.md) to get the root password, mint an access token, and create the parent group + test users. Then set the resulting `gitlab.url`, `gitlab.access-token`, and `gitlab.parent-group-path` for `bootRun`.
3. With the app running and consuming from Kafka, follow [docs/kafka-test-events.md](docs/kafka-test-events.md) to publish `PARTICIPANT_JOINED_TOPIC` / `PARTICIPANT_LEFT_TOPIC` events and watch the app react (group/user changes are visible in the local GitLab UI).

## Event Examples

### Participant joined topic

This example has a `gitlab_user` custom field set; it's only used when `hackathon.gitlab-username-from-email` is set to `false`. By default, the GitLab username is derived from `email` instead (`pizza@example.com` -> `pizza`), ignoring the custom field.

````
{
    "eventType": "PARTICIPANT_JOINED_TOPIC",
    "topic":
    {
        "id": "d0306161-e912-43e7-883f-6dbbaada8fb8",
        "name": "Pizza"
    },
    "user":
    {
        "email": "pizza@example.com"
    },
    "customFields":
    [
        {
            "definition": { "label": "gitlab_user" },
            "freeTextValue": "klause"
        }
    ]
}
````

### Participant joined topic (no `gitlab_user` custom field)

Many hackathon-organiser setups don't expose a `gitlab_user` custom field at all. With the default `hackathon.gitlab-username-from-email: true`, the GitLab username is still resolved, from the local part of `email` (here, `pizza@example.com` -> `pizza`):

````
{
    "eventType": "PARTICIPANT_JOINED_TOPIC",
    "topic":
    {
        "id": "d0306161-e912-43e7-883f-6dbbaada8fb8",
        "name": "Pizza"
    },
    "user":
    {
        "email": "pizza@example.com"
    },
    "customFields":
    [
        {
            "definition": { "label": "department" },
            "freeTextValue": "cat sitting"
        }
    ]
}
````

### Participant left topic

````
{
    "eventType": "PARTICIPANT_LEFT_TOPIC",
    "topic":
    {
        "id": "d0306161-e912-43e7-883f-6dbbaada8fb8",
        "name": "Pizza"
    },
    "user":
    {
        "email": "pizza@example.com"
    },
    "customFields":
    [
        {
            "definition": { "label": "gitlab_user" },
            "freeTextValue": "klaus"
        },
        {
            "definition": { "label": "department" },
            "freeTextValue": "cat sitting"
        }
    ]
}
````
