/*
 * Copyright 2024-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.alibaba.cloud.ai.dataagent.agentscope.stream;

import com.alibaba.cloud.ai.dataagent.properties.AgentRuntimeStreamQueueProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "data-agent.agentscope.stream.queue", name = "type", havingValue = "kafka")
public class KafkaAgentRuntimeStreamEventQueue extends AbstractJsonAgentRuntimeStreamEventQueue {

	private final AgentRuntimeStreamQueueProperties properties;

	private KafkaProducer<String, String> producer;

	private KafkaConsumer<String, String> consumer;

	private ExecutorService executor;

	private volatile boolean running;

	public KafkaAgentRuntimeStreamEventQueue(ObjectMapper objectMapper,
			AgentRuntimeStreamQueueProperties properties) {
		super(objectMapper);
		this.properties = properties;
	}

	@PostConstruct
	public void start() {
		AgentRuntimeStreamQueueProperties.Kafka kafka = properties.getKafka();
		producer = new KafkaProducer<>(producerProperties(kafka));
		consumer = new KafkaConsumer<>(consumerProperties(kafka));
		consumer.subscribe(Collections.singletonList(kafka.getTopic()));
		running = true;
		executor = Executors.newSingleThreadExecutor(runnable -> {
			Thread thread = new Thread(runnable, "agent-runtime-kafka-consumer");
			thread.setDaemon(true);
			return thread;
		});
		executor.submit(() -> consumeLoop(kafka.getPollTimeout()));
	}

	@Override
	public void publish(AgentRuntimeStreamEvent event) {
		if (event == null) {
			return;
		}
		producer.send(new ProducerRecord<>(properties.getKafka().getTopic(), eventKey(event), toJson(event)),
				(metadata, exception) -> {
					if (exception != null) {
						log.warn("Failed to publish agent runtime stream event to Kafka. key={}", eventKey(event),
								exception);
					}
				});
	}

	@PreDestroy
	public void stop() {
		running = false;
		if (consumer != null) {
			consumer.wakeup();
		}
		if (executor != null) {
			executor.shutdownNow();
		}
		if (producer != null) {
			producer.close();
		}
	}

	private void consumeLoop(Duration pollTimeout) {
		try {
			while (running) {
				ConsumerRecords<String, String> records = consumer.poll(pollTimeout);
				for (ConsumerRecord<String, String> record : records) {
					enqueueJson(record.value());
				}
			}
		}
		catch (WakeupException ex) {
			if (running) {
				throw ex;
			}
		}
		finally {
			consumer.close();
		}
	}

	private Properties producerProperties(AgentRuntimeStreamQueueProperties.Kafka kafka) {
		Properties props = new Properties();
		props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
		props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
		props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
		props.put(ProducerConfig.ACKS_CONFIG, "all");
		props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
		return props;
	}

	private Properties consumerProperties(AgentRuntimeStreamQueueProperties.Kafka kafka) {
		Properties props = new Properties();
		props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
		props.put(ConsumerConfig.GROUP_ID_CONFIG, kafka.getGroupId());
		props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
		props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
		props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true);
		props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, kafka.getMaxPollRecords());
		return props;
	}

}
