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

import com.alibaba.cloud.ai.dataagent.agentscope.dto.AgentRequest;
import com.alibaba.cloud.ai.dataagent.agentscope.vo.AgentResponse;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.alibaba.cloud.ai.dataagent.constant.Constant.STREAM_EVENT_COMPLETE;
import static com.alibaba.cloud.ai.dataagent.constant.Constant.STREAM_EVENT_ERROR;

@Component
@RequiredArgsConstructor
public class DefaultAgentRuntimeStreamEventBus implements AgentRuntimeStreamEventBus {

	private static final String STREAM_EVENT_MESSAGE = "message";

	private final AgentRuntimeStreamEventQueue eventQueue;

	private final ConcurrentHashMap<String, AtomicLong> sequences = new ConcurrentHashMap<>();

	@Override
	public void publishMessage(AgentRequest request, AgentResponse response) {
		publish(request, AgentRuntimeStreamEventType.MESSAGE, STREAM_EVENT_MESSAGE, response);
	}

	@Override
	public void publishComplete(AgentRequest request) {
		publish(request, AgentRuntimeStreamEventType.COMPLETE, STREAM_EVENT_COMPLETE,
				AgentResponse.complete(request.getAgentId(), request.getThreadId()));
		cleanupSequence(request.getThreadId(), request.getRuntimeRequestId());
	}

	@Override
	public void publishError(AgentRequest request, String message) {
		publish(request, AgentRuntimeStreamEventType.ERROR, STREAM_EVENT_ERROR,
				AgentResponse.error(request.getAgentId(), request.getThreadId(), message));
		cleanupSequence(request.getThreadId(), request.getRuntimeRequestId());
	}

	@Override
	public void publishCancelled(String threadId, String runtimeRequestId) {
		if (threadId == null || runtimeRequestId == null) {
			return;
		}
		eventQueue.publish(AgentRuntimeStreamEvent.builder()
			.eventId(UUID.randomUUID().toString())
			.threadId(threadId)
			.runtimeRequestId(runtimeRequestId)
			.sequence(nextSequence(threadId, runtimeRequestId))
			.type(AgentRuntimeStreamEventType.CANCELLED)
			.timestamp(System.currentTimeMillis())
			.build());
		cleanupSequence(threadId, runtimeRequestId);
	}

	private void publish(AgentRequest request, AgentRuntimeStreamEventType type, String sseEvent,
			AgentResponse response) {
		if (request == null || response == null) {
			return;
		}
		eventQueue.publish(AgentRuntimeStreamEvent.builder()
			.eventId(UUID.randomUUID().toString())
			.agentId(request.getAgentId())
			.threadId(request.getThreadId())
			.runtimeRequestId(request.getRuntimeRequestId())
			.sequence(nextSequence(request.getThreadId(), request.getRuntimeRequestId()))
			.type(type)
			.sseEvent(sseEvent)
			.response(response)
			.timestamp(System.currentTimeMillis())
			.build());
	}

	private long nextSequence(String threadId, String runtimeRequestId) {
		return sequences.computeIfAbsent(key(threadId, runtimeRequestId), ignored -> new AtomicLong())
			.incrementAndGet();
	}

	private void cleanupSequence(String threadId, String runtimeRequestId) {
		sequences.remove(key(threadId, runtimeRequestId));
	}

	private String key(String threadId, String runtimeRequestId) {
		return threadId + ":" + runtimeRequestId;
	}

}
