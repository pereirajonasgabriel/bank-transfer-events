# bank-transfer-events

A small study project to learn event-driven architecture in practice, with Java 21, Spring Boot 4.2.x, Kafka and Kubernetes.

The goal is not to build a complete banking system. It is to understand, with as little code as possible, how services communicate through events and how they run on Kubernetes.

## Flow

An API receives transfer requests and publishes an event to Kafka. Another service consumes the event, applies simple rules and publishes the result to a second topic.

```
client --POST /transfers--> transfer-api          answers 202 after Kafka confirms the event
                                 |
                                 |  key = source account
                                 v
                       [transfers.requested]      3 partitions
                                 |
                                 v
                        transfer-processor        consumer group, 2 replicas on Kubernetes
                                 |
                                 |  APPROVED or REJECTED
                                 v
                       [transfers.processed]      3 partitions
```

A transfer is rejected if the source and destination accounts are the same, or if the amount is greater than R$ 10,000. Everything else is approved.

## Structure

- `transfer-api/`: receives transfer requests over HTTP and publishes them as events.
- `transfer-processor/`: consumes the events, applies the rules and publishes the result.
- `k8s/`: Kubernetes manifests.
- `docker-compose.yml`: local Kafka.

The two services are independent Maven modules, with no parent project.

## Prerequisites

- Java 21
- Maven
- Docker, running
- [kind](https://kind.sigs.k8s.io/) and kubectl (only for Kubernetes)

Ports 8080 and 9092 must be free. Run all commands from the repository root:

```
git clone https://github.com/pereirajonasgabriel/bank-transfer-events.git
cd bank-transfer-events
```

## Run locally with Docker Compose and Maven

Start Kafka:

```
docker compose up -d
```

Start each service in its own terminal:

```
mvn -f transfer-api/pom.xml spring-boot:run
```

```
mvn -f transfer-processor/pom.xml spring-boot:run
```

When both have started, [send a transfer](#send-a-transfer). The `transfer-processor` log shows `Received event` and `Published result` with the same `id` returned by the API.

To see the results in the topic (Ctrl+C to exit):

```
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic transfers.processed --from-beginning
```

To finish, stop the services with Ctrl+C and remove Kafka and its data:

```
docker compose down
```

## Run on Kubernetes

Create a local cluster, build the images and load them into it:

```
kind create cluster
docker build -t transfer-api transfer-api
docker build -t transfer-processor transfer-processor
kind load docker-image transfer-api transfer-processor
```

Start Kafka first, then the services:

```
kubectl apply -f k8s/kafka.yaml
kubectl rollout status deployment/kafka
kubectl apply -f k8s/
```

Wait until this shows `partitions assigned` for both `transfer-processor` pods. Each pod has its own partitions:

```
kubectl logs -l app=transfer-processor --prefix --tail=-1
```

In another terminal, leave this running:

```
kubectl port-forward service/transfer-api 8080:8080
```

[Send transfers](#send-a-transfer) from several source accounts and run the `kubectl logs` command again: the two pods share the work.

To finish, delete the cluster:

```
kind delete cluster
```

## Send a transfer

PowerShell:

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/transfers -ContentType "application/json" -Body '{ "fromAccount": "123", "toAccount": "456", "amount": 250.00 }'
```

Linux, macOS or Git Bash:

```bash
curl -X POST http://localhost:8080/transfers -H "Content-Type: application/json" -d '{ "fromAccount": "123", "toAccount": "456", "amount": 250.00 }'
```

The API answers `202` with the `id` of the transfer, `400` if the request is invalid, or `503` if Kafka does not confirm the event.

## Run the tests

Kafka is not needed:

```
mvn -f transfer-api/pom.xml test
mvn -f transfer-processor/pom.xml test
```

## Concepts practiced

- **Producer and consumer:** the services do not know each other, only the topics.
- **Topic, partition and key:** order is guaranteed only inside a partition. The key is the source account, so transfers from the same account stay in order.
- **Consumer group:** each partition is read by a single replica, so the replicas split the work.
- **At-least-once delivery and idempotency:** the same event can arrive twice, so ids already processed are ignored.
- **Retry:** a failed event is tried again 3 times, 1 second apart.
- **Deployment, Service and ConfigMap:** keep the pods running, give them a fixed name (`kafka:9092`) and keep the configuration outside the images.

## Known limitations

Lost events:

- After 3 failed retries, an event is skipped: no result is published and the client is not told.
- A malformed message is logged and skipped, without retries.
- Kafka has no volume: `docker compose down` or a new Kafka pod erases all events and offsets.
- There is a single broker, so there is no replication.

Repeated transfers or results:

- Processed ids are kept in memory: they are lost on restart, not shared between replicas and never removed.
- Checking and marking an id are separate steps, so two threads could process the same id at the same time.
- If the confirmation of a result is lost, the retry publishes the result again.
- A `503` does not guarantee that the event was not stored, and sending the request again creates a new `id`.

Operation:

- If Kafka or its topics are recreated, restart both services: they ensure the 3 partitions only at startup.
- Without Kafka, the services exit after about 43 seconds. Kubernetes restarts them, but locally you must start them again.
- If a processor is killed abruptly, its partitions can wait up to about 45 seconds for a new owner.
- While an event is retried, the next events of the same consumer wait.
- There is no readiness probe, so a `Running` pod may not be ready yet.
- The log line of a skipped event has its partition and offset, but not its `id` or key.

Images:

- The containers run as root.
- The image build skips the tests and downloads the dependencies again on every code change.
- New code requires a new build, `kind load` and `kubectl rollout restart`.

Not tested: Kafka stopping while the processor runs, a lost confirmation, a pod killed abruptly, more than 3 replicas and concurrent access to the processed ids.

## Next steps

- Dead letter topic for the events that fail all retries.
- Database for the processed ids, shared by the replicas.
- More brokers, with replication.
- Observability: metrics and tracing.
