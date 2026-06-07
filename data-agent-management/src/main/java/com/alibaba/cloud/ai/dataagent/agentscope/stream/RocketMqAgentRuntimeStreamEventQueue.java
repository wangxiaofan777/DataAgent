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
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.MessageQueueSelector;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.common.message.MessageQueue;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "data-agent.agentscope.stream.queue", name = "type", havingValue = "rocketmq")
public class RocketMqAgentRuntimeStreamEventQueue extends AbstractJsonAgentRuntimeStreamEventQueue {

	private final AgentRuntimeStreamQueueProperties properties;

	private DefaultMQProducer producer;

	private DefaultMQPushConsumer consumer;

	private final MessageQueueSelector queueSelector = this::selectQueue;

	public RocketMqAgentRuntimeStreamEventQueue(ObjectMapper objectMapper,
			AgentRuntimeStreamQueueProperties properties) {
		super(objectMapper);
		this.properties = properties;
	}

	@PostConstruct
	public void start() throws Exception {
		AgentRuntimeStreamQueueProperties.Rocketmq rocketmq = properties.getRocketmq();
		producer = new DefaultMQProducer(rocketmq.getProducerGroup());
		producer.setNamesrvAddr(rocketmq.getNameServer());
		producer.start();

		consumer = new DefaultMQPushConsumer(rocketmq.getConsumerGroup());
		consumer.setNamesrvAddr(rocketmq.getNameServer());
		consumer.setMessageModel(MessageModel.BROADCASTING);
		consumer.setConsumeThreadMin(rocketmq.getConsumeThreadMin());
		consumer.setConsumeThreadMax(rocketmq.getConsumeThreadMax());
		consumer.subscribe(rocketmq.getTopic(), rocketmq.getSelectorExpression());
		consumer.registerMessageListener(new RuntimeEventMessageListener());
		consumer.start();
	}

	@Override
	public void publish(AgentRuntimeStreamEvent event) {
		if (event == null) {
			return;
		}
		try {
			AgentRuntimeStreamQueueProperties.Rocketmq rocketmq = properties.getRocketmq();
			Message message = new Message(rocketmq.getTopic(), rocketmq.getTag(), eventKey(event),
					toJson(event).getBytes(StandardCharsets.UTF_8));
			producer.send(message, queueSelector, eventKey(event));
		}
		catch (Exception ex) {
			log.warn("Failed to publish agent runtime stream event to RocketMQ. key={}", eventKey(event), ex);
		}
	}

	@PreDestroy
	public void stop() {
		if (consumer != null) {
			consumer.shutdown();
		}
		if (producer != null) {
			producer.shutdown();
		}
	}

	private MessageQueue selectQueue(List<MessageQueue> queues, Message message, Object arg) {
		int index = Math.floorMod(arg.hashCode(), queues.size());
		return queues.get(index);
	}

	private class RuntimeEventMessageListener implements MessageListenerOrderly {

		@Override
		public ConsumeOrderlyStatus consumeMessage(List<MessageExt> messages, ConsumeOrderlyContext context) {
			for (MessageExt message : messages) {
				enqueueJson(new String(message.getBody(), StandardCharsets.UTF_8));
			}
			return ConsumeOrderlyStatus.SUCCESS;
		}

	}

}
