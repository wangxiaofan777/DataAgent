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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

@Slf4j
public abstract class AbstractJsonAgentRuntimeStreamEventQueue implements AgentRuntimeStreamEventQueue {

	private final ObjectMapper objectMapper;

	private final BlockingQueue<AgentRuntimeStreamEvent> inboundEvents = new LinkedBlockingQueue<>();

	protected AbstractJsonAgentRuntimeStreamEventQueue(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Override
	public AgentRuntimeStreamEvent take() throws InterruptedException {
		return inboundEvents.take();
	}

	protected String toJson(AgentRuntimeStreamEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Failed to serialize agent runtime stream event.", ex);
		}
	}

	protected void enqueueJson(String payload) {
		if (!StringUtils.hasText(payload)) {
			return;
		}
		try {
			inboundEvents.offer(objectMapper.readValue(payload, AgentRuntimeStreamEvent.class));
		}
		catch (Exception ex) {
			log.warn("Failed to deserialize agent runtime stream event.", ex);
		}
	}

	protected String eventKey(AgentRuntimeStreamEvent event) {
		if (event == null) {
			return "unknown";
		}
		return event.getThreadId() + ":" + event.getRuntimeRequestId();
	}

}
