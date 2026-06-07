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
import com.alibaba.cloud.ai.dataagent.agentscope.template.AgentRuntimeExtensions;
import com.alibaba.cloud.ai.dataagent.properties.AgentScopeRuntimeProperties;
import io.agentscope.core.memory.LongTermMemory;
import io.agentscope.core.memory.LongTermMemoryMode;
import io.agentscope.core.session.Session;
import io.agentscope.core.state.SessionKey;
import io.agentscope.core.tool.Toolkit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "deprecation", "removal" })
class AgentRuntimeExtensionFactoryTest {

	@Mock
	private AgentScopeToolkitFactory toolkitFactory;

	@Mock
	private AgentScopeMemoryFactory memoryFactory;

	@Mock
	private AgentScopeHookFactory hookFactory;

	@Mock
	private AgentScopeSkillBoxFactory skillBoxFactory;

	@Mock
	private AgentScopeLongTermMemoryFactory longTermMemoryFactory;

	private AgentScopeRuntimeProperties runtimeProperties;

	private AgentRuntimeExtensionFactory factory;

	@BeforeEach
	void setUp() {
		runtimeProperties = new AgentScopeRuntimeProperties();
		factory = new AgentRuntimeExtensionFactory(toolkitFactory, memoryFactory, hookFactory, skillBoxFactory,
				longTermMemoryFactory, runtimeProperties);
	}

	@Test
	void createUsesProvidedPreparedMemoryAndCarriesRuntimeAttributes() {
		AgentRequest request = AgentRequest.builder()
			.agentId("agent-1")
			.threadId("thread-1")
			.runtimeRequestId("runtime-1")
			.humanFeedback(true)
			.humanFeedbackContent("feedback")
			.build();
		Toolkit toolkit = new Toolkit();
		Session session = mock(Session.class);
		SessionKey sessionKey = mock(SessionKey.class);
		LongTermMemory longTermMemory = mock(LongTermMemory.class);
		PreparedMemory preparedMemory = new PreparedMemory(session, sessionKey, true, 5, "cross prompt");
		runtimeProperties.getMemory().getLongTerm().setMode(LongTermMemoryMode.AGENT_CONTROL);
		runtimeProperties.getMemory().getLongTerm().setAsyncRecord(false);
		when(toolkitFactory.buildToolkit(Map.of())).thenReturn(toolkit);
		when(skillBoxFactory.create("agent-1", toolkit)).thenReturn(null);
		when(hookFactory.create(request, null)).thenReturn(List.of());
		when(longTermMemoryFactory.create(request)).thenReturn(longTermMemory);

		AgentRuntimeExtensions extensions = factory.create(request, null, Map.of(), preparedMemory);

		assertThat(extensions.toolkit()).isSameAs(toolkit);
		assertThat(extensions.session()).isSameAs(session);
		assertThat(extensions.sessionKey()).isSameAs(sessionKey);
		assertThat(extensions.attributes()).containsEntry("threadId", "thread-1")
			.containsEntry("memoryLoadedFromNative", true)
			.containsEntry("crossSessionMemoryCount", 5);
		assertThat(extensions.crossSessionMemoryPrompt()).isEqualTo("cross prompt");
		assertThat(extensions.longTermMemory()).isSameAs(longTermMemory);
		assertThat(extensions.longTermMemoryMode()).isEqualTo(LongTermMemoryMode.AGENT_CONTROL);
		assertThat(extensions.longTermMemoryAsyncRecord()).isFalse();
		verify(memoryFactory, never()).create(request);
	}

	@Test
	void createResolvesPreparedMemoryWhenNoneProvided() {
		AgentRequest request = AgentRequest.builder().agentId("agent-1").threadId("thread-1").build();
		Toolkit toolkit = new Toolkit();
		PreparedMemory preparedMemory = PreparedMemory.empty();
		when(toolkitFactory.buildToolkit(Map.of())).thenReturn(toolkit);
		when(skillBoxFactory.create("agent-1", toolkit)).thenReturn(null);
		when(memoryFactory.create(request)).thenReturn(preparedMemory);
		when(hookFactory.create(request, null)).thenReturn(List.of());

		AgentRuntimeExtensions extensions = factory.create(request, null, Map.of(), null);

		assertThat(extensions.session()).isNull();
		assertThat(extensions.sessionKey()).isNull();
		assertThat(extensions.attributes()).containsEntry("memoryLoadedFromNative", false);
		verify(memoryFactory).create(request);
	}

}
