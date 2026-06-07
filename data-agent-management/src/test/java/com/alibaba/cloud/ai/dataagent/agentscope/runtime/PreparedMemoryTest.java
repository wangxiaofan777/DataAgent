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

import io.agentscope.core.session.Session;
import io.agentscope.core.state.SessionKey;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class PreparedMemoryTest {

	@Test
	void emptyReturnsStableEmptyMemory() {
		PreparedMemory first = PreparedMemory.empty();
		PreparedMemory second = PreparedMemory.empty();

		assertThat(first).isSameAs(second);
		assertThat(first.session()).isNull();
		assertThat(first.sessionKey()).isNull();
		assertThat(first.loadedFromNative()).isFalse();
		assertThat(first.crossSessionMemoryCount()).isZero();
		assertThat(first.crossSessionMemoryPrompt()).isEmpty();
	}

	@Test
	void constructorNormalizesNegativeCountAndBlankPrompt() {
		Session session = mock(Session.class);
		SessionKey sessionKey = mock(SessionKey.class);

		PreparedMemory memory = new PreparedMemory(session, sessionKey, true, -10, "  ");

		assertThat(memory.session()).isSameAs(session);
		assertThat(memory.sessionKey()).isSameAs(sessionKey);
		assertThat(memory.loadedFromNative()).isTrue();
		assertThat(memory.crossSessionMemoryCount()).isZero();
		assertThat(memory.crossSessionMemoryPrompt()).isEmpty();
	}

}
