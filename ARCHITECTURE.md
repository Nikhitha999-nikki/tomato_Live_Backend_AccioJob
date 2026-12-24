# Tomato Live Architecture

## Modules

- Authentication and role-based authorization
- Actor, order, idempotency and payment JPA repositories
- Redis GEO location store and 60-second last-seen hash
- Redis Stream ready-order publication and scheduled reconciliation
- Transactional dispatch offers and rider assignments
- SSE tracking and Haversine ETA calculation
- Signed payment webhook processing
- Grounded support tools

## Concurrency

Offer acceptance locks the offer, order and rider profile rows in the database.
The unique `rider_assignments.order_id` constraint is the final guard against
one order being assigned to two riders. Active assignment counts enforce rider
capacity under the rider-profile row lock. Offer acceptance checks expiry even
before the timeout worker updates status.

## Dispatch recovery

READY order IDs are published to `dispatch:ready`. The worker polls stream
records and reconciles every READY order in JPA. Reconciliation makes repeated
processing safe when a stream event is lost or a worker crashes.

## Location scaling

GPS writes use Redis GEO plus a last-seen hash and do not write one SQL row
per ping. Redis radius queries select nearby riders before JPA capacity checks.
