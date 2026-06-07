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
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "data-agent.agentscope.stream.queue", name = "type", havingValue = "rabbitmq")
public class RabbitMqAgentRuntimeStreamEventQueue extends AbstractJsonAgentRuntimeStreamEventQueue {

	private final AgentRuntimeStreamQueueProperties properties;

	private final Object publishMonitor = new Object();

	private Connection connection;

	private Channel producerChannel;

	private Channel consumerChannel;

	public RabbitMqAgentRuntimeStreamEventQueue(ObjectMapper objectMapper,
			AgentRuntimeStreamQueueProperties properties) {
		super(objectMapper);
		this.properties = properties;
	}

	@PostConstruct
	public void start() throws Exception {
		AgentRuntimeStreamQueueProperties.Rabbitmq rabbitmq = properties.getRabbitmq();
		ConnectionFactory factory = connectionFactory(rabbitmq);
		connection = factory.newConnection("data-agent-runtime-stream-events");
		producerChannel = connection.createChannel();
		consumerChannel = connection.createChannel();
		producerChannel.exchangeDeclare(rabbitmq.getExchange(), BuiltinExchangeType.FANOUT, rabbitmq.isDurable());
		consumerChannel.exchangeDeclare(rabbitmq.getExchange(), BuiltinExchangeType.FANOUT, rabbitmq.isDurable());
		consumerChannel.queueDeclare(rabbitmq.getQueueName(), rabbitmq.isDurable(), rabbitmq.isExclusive(),
				rabbitmq.isAutoDelete(), null);
		consumerChannel.queueBind(rabbitmq.getQueueName(), rabbitmq.getExchange(), "");
		consumerChannel.basicConsume(rabbitmq.getQueueName(), true,
				(consumerTag, delivery) -> enqueueJson(new String(delivery.getBody(), StandardCharsets.UTF_8)),
				consumerTag -> log.info("RabbitMQ consumer cancelled. consumerTag={}", consumerTag));
	}

	@Override
	public void publish(AgentRuntimeStreamEvent event) {
		if (event == null) {
			return;
		}
		try {
			synchronized (publishMonitor) {
				producerChannel.basicPublish(properties.getRabbitmq().getExchange(), "", null,
						toJson(event).getBytes(StandardCharsets.UTF_8));
			}
		}
		catch (Exception ex) {
			log.warn("Failed to publish agent runtime stream event to RabbitMQ. key={}", eventKey(event), ex);
		}
	}

	@PreDestroy
	public void stop() throws Exception {
		closeQuietly(consumerChannel);
		closeQuietly(producerChannel);
		if (connection != null && connection.isOpen()) {
			connection.close();
		}
	}

	private ConnectionFactory connectionFactory(AgentRuntimeStreamQueueProperties.Rabbitmq rabbitmq) throws Exception {
		ConnectionFactory factory = new ConnectionFactory();
		if (StringUtils.hasText(rabbitmq.getUri())) {
			factory.setUri(rabbitmq.getUri());
			return factory;
		}
		factory.setHost(rabbitmq.getHost());
		factory.setPort(rabbitmq.getPort());
		factory.setUsername(rabbitmq.getUsername());
		factory.setPassword(rabbitmq.getPassword());
		factory.setVirtualHost(rabbitmq.getVirtualHost());
		return factory;
	}

	private void closeQuietly(Channel channel) throws Exception {
		if (channel != null && channel.isOpen()) {
			channel.close();
		}
	}

}
