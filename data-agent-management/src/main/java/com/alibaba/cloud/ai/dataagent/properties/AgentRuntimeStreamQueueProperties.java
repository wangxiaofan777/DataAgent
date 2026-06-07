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
package com.alibaba.cloud.ai.dataagent.properties;

import java.time.Duration;
import java.util.UUID;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "data-agent.agentscope.stream.queue")
public class AgentRuntimeStreamQueueProperties {

	private Type type = Type.MEMORY;

	private Kafka kafka = new Kafka();

	private Rabbitmq rabbitmq = new Rabbitmq();

	private Rocketmq rocketmq = new Rocketmq();

	public enum Type {

		MEMORY,

		KAFKA,

		RABBITMQ,

		ROCKETMQ

	}

	@Data
	public static class Kafka {

		private String bootstrapServers = "localhost:9092";

		private String topic = "agent-runtime-stream-events";

		private String groupId = uniqueGroup("data-agent-runtime-sse");

		private Duration pollTimeout = Duration.ofSeconds(1);

		private int maxPollRecords = 100;

	}

	@Data
	public static class Rabbitmq {

		private String uri;

		private String host = "localhost";

		private int port = 5672;

		private String username = "guest";

		private String password = "guest";

		private String virtualHost = "/";

		private String exchange = "agent.runtime.stream.events";

		private String queueName = "agent.runtime.stream.events." + UUID.randomUUID();

		private boolean durable = false;

		private boolean exclusive = true;

		private boolean autoDelete = true;

	}

	@Data
	public static class Rocketmq {

		private String nameServer = "127.0.0.1:9876";

		private String topic = "agent-runtime-stream-events";

		private String tag = "runtime";

		private String selectorExpression = "*";

		private String producerGroup = uniqueGroup("data-agent-runtime-producer");

		private String consumerGroup = uniqueGroup("data-agent-runtime-sse");

		private int consumeThreadMin = 1;

		private int consumeThreadMax = 4;

	}

	private static String uniqueGroup(String prefix) {
		return prefix + "-" + UUID.randomUUID();
	}

}
