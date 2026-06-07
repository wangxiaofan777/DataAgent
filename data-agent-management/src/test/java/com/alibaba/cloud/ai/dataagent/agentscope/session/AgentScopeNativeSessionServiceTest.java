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
package com.alibaba.cloud.ai.dataagent.agentscope.session;

import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.state.AgentState;
import io.agentscope.core.state.SessionKey;
import io.agentscope.core.state.SimpleSessionKey;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentScopeNativeSessionServiceTest {

	@Mock
	private AgentScopeMysqlSession session;

	private AgentScopeNativeSessionService service;

	@BeforeEach
	void setUp() {
		service = new AgentScopeNativeSessionService(session);
	}

	@Test
	void hasSessionStateNormalizesSessionIdAndSuppressesRuntimeFailures() {
		when(session.exists(any(SessionKey.class))).thenReturn(true).thenThrow(new IllegalStateException("db down"));

		assertThat(service.hasSessionState(" thread_1 ")).isTrue();
		assertThat(service.hasSessionState("thread-2")).isFalse();

		verify(session).exists(org.mockito.ArgumentMatchers.argThat(key -> "thread_1".equals(key.toIdentifier())));
	}

	@Test
	void hasSessionStateReturnsFalseForBlankOrInvalidSessionId() {
		assertThat(service.hasSessionState(" ")).isFalse();
		assertThat(service.hasSessionState("thread/1")).isFalse();
	}

	@Test
	void appendMessagesAddsOnlyNonNullMessagesToAgentState() {
		Msg existing = user("existing question");
		Msg appended = assistant("clarify please");
		when(session.get(any(SessionKey.class), eq("agent_state"), eq(AgentState.class)))
			.thenReturn(Optional.of(AgentState.builder().sessionId("agent-1").context(List.of(existing)).build()));

		service.appendMessages("thread-1", "agent-1", List.of(appended));

		ArgumentCaptor<AgentState> stateCaptor = ArgumentCaptor.forClass(AgentState.class);
		verify(session).save(org.mockito.ArgumentMatchers.argThat(key -> "thread-1".equals(key.toIdentifier())),
				eq("agent_state"), stateCaptor.capture());
		assertThat(stateCaptor.getValue().getSessionId()).isEqualTo("agent-1");
		assertThat(stateCaptor.getValue().getContext()).containsExactly(existing, appended);
	}

	@Test
	void appendMessagesSkipsBlankSessionAndEmptyMessages() {
		service.appendMessages(" ", "agent-1", List.of(user("ignored")));
		service.appendMessages("thread-1", "agent-1", List.of());

		verify(session, never()).save(any(SessionKey.class), eq("agent_state"), any(AgentState.class));
	}

	@Test
	void buildCrossSessionMemoryUsesSameAgentOtherSessionsAndTailsConversationMessages() {
		when(session.listSessionKeys()).thenReturn(new LinkedHashSet<>(List.of(SimpleSessionKey.of("current"),
				SimpleSessionKey.of("same-agent"), SimpleSessionKey.of("other-agent"))));
		when(session.get(any(SessionKey.class), eq("agent_state"), eq(AgentState.class))).thenAnswer(invocation -> {
			SessionKey key = invocation.getArgument(0);
			if ("same-agent".equals(key.toIdentifier())) {
				return Optional.of(AgentState.builder()
					.sessionId("agent-1")
					.context(List.of(user("old user 1"), assistant("old assistant 1"), user("old user 2"),
							assistant("old assistant 2")))
					.build());
			}
			if ("other-agent".equals(key.toIdentifier())) {
				return Optional.of(AgentState.builder()
					.sessionId("agent-2")
					.context(List.of(user("other user"), assistant("other assistant")))
					.build());
			}
			return Optional.empty();
		});

		AgentScopeNativeSessionService.CrossSessionMemory memory = service.buildCrossSessionMemory("current", "agent-1",
				3, 2, 1000);

		assertThat(memory.sessionCount()).isEqualTo(1);
		assertThat(memory.messageCount()).isEqualTo(2);
		assertThat(memory.prompt()).contains("[session: same-agent]");
		assertThat(memory.prompt()).contains("user: old user 2");
		assertThat(memory.prompt()).contains("assistant: old assistant 2");
		assertThat(memory.prompt()).doesNotContain("old user 1");
		assertThat(memory.prompt()).doesNotContain("other user");
		assertThat(memory.prompt()).doesNotContain("[session: current]");
	}

	@Test
	void buildCrossSessionMemoryReturnsEmptyWhenInputInvalidOrSessionLookupFails() {
		assertThat(service.buildCrossSessionMemory("thread/1", "agent-1", 3, 2, 1000).messageCount()).isZero();
		doThrow(new IllegalStateException("db down")).when(session).listSessionKeys();

		AgentScopeNativeSessionService.CrossSessionMemory memory = service.buildCrossSessionMemory("thread-1",
				"agent-1", 3, 2, 1000);

		assertThat(memory.messageCount()).isZero();
		assertThat(memory.prompt()).isEmpty();
	}

	private Msg user(String text) {
		return Msg.builder().name("user").role(MsgRole.USER).textContent(text).build();
	}

	private Msg assistant(String text) {
		return Msg.builder().name("assistant").role(MsgRole.ASSISTANT).textContent(text).build();
	}

}
