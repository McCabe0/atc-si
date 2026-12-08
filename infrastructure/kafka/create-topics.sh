#!/usr/bin/env bash
# Creates every topic declared in topics.txt. Fails loudly on any error.
set -euo pipefail

TOPICS_FILE="/airspace/topics.txt"
KAFKA_TOPICS="/opt/kafka/bin/kafka-topics.sh"

while read -r topic partitions _; do
  [[ -z "${topic}" || "${topic}" == \#* ]] && continue
  echo "Ensuring topic ${topic} (partitions=${partitions})"
  "${KAFKA_TOPICS}" --bootstrap-server "${BOOTSTRAP_SERVERS}" \
    --create --if-not-exists \
    --topic "${topic}" \
    --partitions "${partitions}" \
    --replication-factor 1
done < "${TOPICS_FILE}"

"${KAFKA_TOPICS}" --bootstrap-server "${BOOTSTRAP_SERVERS}" --describe
