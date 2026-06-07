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
import com.alibaba.cloud.ai.dataagent.enums.TextType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultAgentRuntimeStreamEventBusTest {

	private final CapturingEventQueue eventQueue = new CapturingEventQueue();

	private final DefaultAgentRuntimeStreamEventBus eventBus = new DefaultAgentRuntimeStreamEventBus(eventQueue);

	@Test
	void publishMessageShouldWrapResponseAsMessageEvent() {
		AgentRequest request = request();
		AgentResponse response = AgentResponse.builder()
			.agentId("agent-1")
			.threadId("thread-1")
			.textType(TextType.TEXT)
			.text("hello")
			.build();

		eventBus.publishMessage(request, response);

		AgentRuntimeStreamEvent event = eventQueue.singleEvent();
		assertEquals(AgentRuntimeStreamEventType.MESSAGE, event.getType());
		assertEquals("message", event.getSseEvent());
		assertEquals("agent-1", event.getAgentId());
		assertEquals("thread-1", event.getThreadId());
		assertEquals("runtime-1", event.getRuntimeRequestId());
		assertEquals(1L, event.getSequence());
		assertEquals(response, event.getResponse());
		assertNotNull(event.getEventId());
		assertFalse(event.isTerminal());
	}

	@Test
	void publishCompleteShouldCreateTerminalCompleteEvent() {
		AgentRequest request = request();
		eventBus.publishComplete(request);

		AgentRuntimeStreamEvent event = eventQueue.singleEvent();
		assertEquals(AgentRuntimeStreamEventType.COMPLETE, event.getType());
		assertEquals("complete", event.getSseEvent());
		assertTrue(event.getResponse().isComplete());
		assertTrue(event.isTerminal());
	}

	@Test
	void publishErrorShouldCreateTerminalErrorEvent() {
		AgentRequest request = request();
		eventBus.publishError(request, "failed");

		AgentRuntimeStreamEvent event = eventQueue.singleEvent();
		assertEquals(AgentRuntimeStreamEventType.ERROR, event.getType());
		assertEquals("error", event.getSseEvent());
		assertEquals("failed", event.getResponse().getText());
		assertTrue(event.getResponse().isError());
		assertTrue(event.isTerminal());
	}

	@Test
	void publishCancelledShouldCreateTerminalCancelEventWithoutResponse() {
		eventBus.publishCancelled("thread-1", "runtime-1");

		AgentRuntimeStreamEvent event = eventQueue.singleEvent();
		assertEquals(AgentRuntimeStreamEventType.CANCELLED, event.getType());
		assertEquals("thread-1", event.getThreadId());
		assertEquals("runtime-1", event.getRuntimeRequestId());
		assertTrue(event.isTerminal());
	}

	private AgentRequest request() {
		return AgentRequest.builder().agentId("agent-1").threadId("thread-1").runtimeRequestId("runtime-1").build();
	}

	private static final class CapturingEventQueue implements AgentRuntimeStreamEventQueue {

		private final List<AgentRuntimeStreamEvent> events = new ArrayList<>();

		@Override
		public void publish(AgentRuntimeStreamEvent event) {
			events.add(event);
		}

		@Override
		public AgentRuntimeStreamEvent take() {
			throw new UnsupportedOperationException();
		}

		private AgentRuntimeStreamEvent singleEvent() {
			assertEquals(1, events.size());
			return events.get(0);
		}

	}

}
