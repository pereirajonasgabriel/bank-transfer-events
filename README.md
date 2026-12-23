# bank-transfer-events

A small study project to learn event-driven architecture in practice, with Java 21, Spring Boot 4.2.x, Kafka and Kubernetes.

The goal is not to build a complete banking system. It is to understand, with as little code as possible, how services communicate through events and how they run on Kubernetes.

> Work in progress: `transfer-api` publishes events to Kafka. `transfer-processor` has the business rules, but does not consume events yet.

## Planned flow

An API receives transfer requests and publishes an event to Kafka. Another service consumes the event, applies simple rules and publishes the result to a second topic.

```
client --POST--> transfer-api --event--> [transfers.requested] --> transfer-processor
                                                                          |
                                                                          v
                                                                [transfers.processed]
```

## Structure

- `transfer-api/`: receives transfer requests over HTTP and publishes them as events.
- `transfer-processor/`: consumes the events, applies the rules and publishes the result.
- `k8s/`: Kubernetes manifests.

The two services are independent Maven modules, with no parent project.
