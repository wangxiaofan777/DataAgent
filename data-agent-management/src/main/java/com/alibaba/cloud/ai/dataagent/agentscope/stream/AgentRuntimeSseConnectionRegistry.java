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

import com.alibaba.cloud.ai.dataagent.agentscope.vo.AgentResponse;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Sinks;

@Slf4j
@Component
public class AgentRuntimeSseConnectionRegistry {

	private final ConcurrentHashMap<String, Sinks.Many<ServerSentEvent<AgentResponse>>> connections =
			new ConcurrentHashMap<>();

	public void register(String threadId, String runtimeRequestId,
			Sinks.Many<ServerSentEvent<AgentResponse>> sink) {
		connections.put(key(threadId, runtimeRequestId), sink);
	}

	public void emit(AgentRuntimeStreamEvent event) {
		Sinks.Many<ServerSentEvent<AgentResponse>> sink = find(event);
		if (sink == null) {
			log.debug("No SSE connection found for runtime event. threadId={}, runtimeRequestId={}, sequence={}",
					event.getThreadId(), event.getRuntimeRequestId(), event.getSequence());
			return;
		}
		ServerSentEvent<AgentResponse> sse = ServerSentEvent.<AgentResponse>builder(event.getResponse())
			.event(event.getSseEvent())
			.id(event.getEventId())
			.build();
		Sinks.EmitResult result = sink.tryEmitNext(sse);
		if (result.isFailure()) {
			log.warn("Failed to emit SSE runtime event. threadId={}, runtimeRequestId={}, sequence={}, result={}",
					event.getThreadId(), event.getRuntimeRequestId(), event.getSequence(), result);
		}
	}

	public void complete(String threadId, String runtimeRequestId) {
		Sinks.Many<ServerSentEvent<AgentResponse>> sink = connections.remove(key(threadId, runtimeRequestId));
		if (sink != null) {
			Sinks.EmitResult result = sink.tryEmitComplete();
			if (result.isFailure()) {
				log.debug("Failed to complete SSE connection. threadId={}, runtimeRequestId={}, result={}", threadId,
						runtimeRequestId, result);
			}
		}
	}

	public void unregister(String threadId, String runtimeRequestId) {
		connections.remove(key(threadId, runtimeRequestId));
	}

	private Sinks.Many<ServerSentEvent<AgentResponse>> find(AgentRuntimeStreamEvent event) {
		if (event == null) {
			return null;
		}
		return connections.get(key(event.getThreadId(), event.getRuntimeRequestId()));
	}

	private String key(String threadId, String runtimeRequestId) {
		return threadId + ":" + runtimeRequestId;
	}

}
