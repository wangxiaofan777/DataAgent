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
import com.alibaba.cloud.ai.dataagent.properties.AgentScopeRuntimeProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentScopeLongTermMemoryFactoryTest {

	private AgentScopeRuntimeProperties runtimeProperties;

	private AgentScopeLongTermMemoryFactory factory;

	@BeforeEach
	void setUp() {
		runtimeProperties = new AgentScopeRuntimeProperties();
		factory = new AgentScopeLongTermMemoryFactory(runtimeProperties);
	}

	@Test
	void returnsNullWhenMemoryOrLongTermMemoryDisabled() {
		assertThat(factory.create(request())).isNull();

		runtimeProperties.getMemory().setEnabled(false);
		runtimeProperties.getMemory().getLongTerm().setEnabled(true);
		runtimeProperties.getMemory().getLongTerm().setProvider(AgentScopeRuntimeProperties.Provider.MEM0);

		assertThat(factory.create(request())).isNull();
	}

	@Test
	void returnsNullWhenProviderIsNone() {
		runtimeProperties.getMemory().getLongTerm().setEnabled(true);
		runtimeProperties.getMemory().getLongTerm().setProvider(AgentScopeRuntimeProperties.Provider.NONE);

		assertThat(factory.create(request())).isNull();
	}

	@Test
	void mem0RequiresApiBaseUrl() {
		enableProvider(AgentScopeRuntimeProperties.Provider.MEM0);

		assertThatThrownBy(() -> factory.create(request()))
			.isInstanceOf(IllegalStateException.class)
			.hasMessage("AgentScope Mem0 long-term memory requires api-base-url");
	}

	@Test
	void remeRequiresApiBaseUrl() {
		enableProvider(AgentScopeRuntimeProperties.Provider.REME);

		assertThatThrownBy(() -> factory.create(request()))
			.isInstanceOf(IllegalStateException.class)
			.hasMessage("AgentScope ReMe long-term memory requires api-base-url");
	}

	@Test
	void bailianRequiresApiKey() {
		enableProvider(AgentScopeRuntimeProperties.Provider.BAILIAN);

		assertThatThrownBy(() -> factory.create(request()))
			.isInstanceOf(IllegalStateException.class)
			.hasMessage("AgentScope Bailian long-term memory requires api-key");
	}

	private void enableProvider(AgentScopeRuntimeProperties.Provider provider) {
		runtimeProperties.getMemory().getLongTerm().setEnabled(true);
		runtimeProperties.getMemory().getLongTerm().setProvider(provider);
	}

	private AgentRequest request() {
		return AgentRequest.builder().agentId("agent-1").threadId("thread-1").build();
	}

}
