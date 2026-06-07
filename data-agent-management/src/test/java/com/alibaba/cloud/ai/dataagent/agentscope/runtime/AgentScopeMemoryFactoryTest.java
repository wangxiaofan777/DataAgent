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
package com.alibaba.cloud.ai.dataagent.agentscope.runtime;

import com.alibaba.cloud.ai.dataagent.agentscope.dto.AgentRequest;
import com.alibaba.cloud.ai.dataagent.agentscope.session.AgentScopeNativeSessionService;
import com.alibaba.cloud.ai.dataagent.agentscope.session.AgentScopeNativeSessionService.CrossSessionMemory;
import com.alibaba.cloud.ai.dataagent.properties.AgentScopeRuntimeProperties;
import io.agentscope.core.session.Session;
import io.agentscope.core.state.SessionKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentScopeMemoryFactoryTest {

	@Mock
	private AgentScopeNativeSessionService nativeSessionService;

	private AgentScopeRuntimeProperties runtimeProperties;

	private AgentScopeMemoryFactory factory;

	@BeforeEach
	void setUp() {
		runtimeProperties = new AgentScopeRuntimeProperties();
		factory = new AgentScopeMemoryFactory(nativeSessionService, runtimeProperties);
	}

	@Test
	void returnsEmptyWhenMemoryDisabled() {
		runtimeProperties.getMemory().setEnabled(false);

		PreparedMemory memory = factory.create(request("agent-1", "thread-1"));

		assertThat(memory).isSameAs(PreparedMemory.empty());
		verifyNoInteractions(nativeSessionService);
	}

	@Test
	void returnsEmptyWhenNativeSessionDisabled() {
		runtimeProperties.getMemory().setNativeSessionEnabled(false);

		PreparedMemory memory = factory.create(request("agent-1", "thread-1"));

		assertThat(memory).isSameAs(PreparedMemory.empty());
		verifyNoInteractions(nativeSessionService);
	}

	@Test
	void returnsEmptyWhenThreadIdMissing() {
		PreparedMemory memory = factory.create(request("agent-1", " "));

		assertThat(memory).isSameAs(PreparedMemory.empty());
		verifyNoInteractions(nativeSessionService);
	}

	@Test
	void createsNativeSessionMemoryWithCrossSessionPrompt() {
		Session session = mock(Session.class);
		SessionKey sessionKey = mock(SessionKey.class);
		when(nativeSessionService.hasSessionState("thread-1")).thenReturn(true);
		when(nativeSessionService.session()).thenReturn(session);
		when(nativeSessionService.sessionKey("thread-1")).thenReturn(sessionKey);
		when(nativeSessionService.buildCrossSessionMemory("thread-1", "agent-1", 3, 6, 4000))
			.thenReturn(new CrossSessionMemory("cross prompt", 1, 2));

		PreparedMemory memory = factory.create(request("agent-1", "thread-1"));

		assertThat(memory.session()).isSameAs(session);
		assertThat(memory.sessionKey()).isSameAs(sessionKey);
		assertThat(memory.loadedFromNative()).isTrue();
		assertThat(memory.crossSessionMemoryCount()).isEqualTo(2);
		assertThat(memory.crossSessionMemoryPrompt()).isEqualTo("cross prompt");
	}

	@Test
	void skipsCrossSessionLookupWhenDisabled() {
		runtimeProperties.getMemory().getCrossSession().setEnabled(false);
		Session session = mock(Session.class);
		SessionKey sessionKey = mock(SessionKey.class);
		when(nativeSessionService.hasSessionState("thread-1")).thenReturn(false);
		when(nativeSessionService.session()).thenReturn(session);
		when(nativeSessionService.sessionKey("thread-1")).thenReturn(sessionKey);

		PreparedMemory memory = factory.create(request("agent-1", "thread-1"));

		assertThat(memory.loadedFromNative()).isFalse();
		assertThat(memory.crossSessionMemoryCount()).isZero();
		assertThat(memory.crossSessionMemoryPrompt()).isEmpty();
		verify(nativeSessionService, never()).buildCrossSessionMemory("thread-1", "agent-1", 3, 6, 4000);
	}

	private AgentRequest request(String agentId, String threadId) {
		return AgentRequest.builder().agentId(agentId).threadId(threadId).build();
	}

}
