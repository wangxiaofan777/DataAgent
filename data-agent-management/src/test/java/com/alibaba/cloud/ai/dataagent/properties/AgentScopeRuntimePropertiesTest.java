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

import io.agentscope.core.memory.LongTermMemoryMode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings({ "deprecation", "removal" })
class AgentScopeRuntimePropertiesTest {

	@Test
	void defaultsEnableNativeSessionCrossSessionAndHarnessSafely() {
		AgentScopeRuntimeProperties properties = new AgentScopeRuntimeProperties();

		assertThat(properties.getMemory().isEnabled()).isTrue();
		assertThat(properties.getMemory().isNativeSessionEnabled()).isTrue();
		assertThat(properties.getMemory().getCrossSession().isEnabled()).isTrue();
		assertThat(properties.getMemory().getCrossSession().getMaxSessions()).isEqualTo(3);
		assertThat(properties.getMemory().getCrossSession().getMaxMessagesPerSession()).isEqualTo(6);
		assertThat(properties.getMemory().getCrossSession().getMaxCharacters()).isEqualTo(4000);

		assertThat(properties.getMemory().getLongTerm().isEnabled()).isFalse();
		assertThat(properties.getMemory().getLongTerm().getProvider())
			.isEqualTo(AgentScopeRuntimeProperties.Provider.NONE);
		assertThat(properties.getMemory().getLongTerm().getMode()).isEqualTo(LongTermMemoryMode.BOTH);
		assertThat(properties.getMemory().getLongTerm().isAsyncRecord()).isTrue();

		assertThat(properties.getHarness().isEnabled()).isTrue();
		assertThat(properties.getHarness().isPlanModeEnabled()).isTrue();
		assertThat(properties.getHarness().isTaskListEnabled()).isTrue();
		assertThat(properties.getHarness().isFilesystemToolsEnabled()).isFalse();
		assertThat(properties.getHarness().isShellToolEnabled()).isFalse();
		assertThat(properties.getHarness().getCompaction().isEnabled()).isTrue();
		assertThat(properties.getHarness().getCompaction().getTriggerMessages()).isEqualTo(40);
		assertThat(properties.getHarness().getCompaction().getKeepMessages()).isEqualTo(12);
	}

}
