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

import io.agentscope.core.session.Session;
import io.agentscope.core.state.AgentState;
import io.agentscope.core.state.SimpleSessionKey;
import io.agentscope.core.state.SessionKey;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
public class AgentScopeNativeSessionService {

	private static final Pattern SESSION_ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]+");

	private final Session session;

	public AgentScopeNativeSessionService(AgentScopeMysqlSession session) {
		this.session = session;
	}

	public Session session() {
		return session;
	}

	public boolean hasSessionState(String sessionId) {
		if (!StringUtils.hasText(sessionId)) {
			return false;
		}
		try {
			return session.exists(sessionKey(sessionId));
		}
		catch (RuntimeException ex) {
			log.warn("Failed to check AgentScope native session state. sessionId={}", sessionId, ex);
			return false;
		}
	}

	public void appendMessages(String sessionId, String agentId, List<Msg> messages) {
		if (!StringUtils.hasText(sessionId) || messages == null || messages.isEmpty()) {
			return;
		}
		try {
			AgentState state = loadAgentState(sessionId, agentId);
			state.contextMutable().addAll(messages.stream().filter(Objects::nonNull).toList());
			session.save(sessionKey(sessionId), "agent_state", state);
		}
		catch (RuntimeException ex) {
			log.warn("Failed to append AgentScope agent_state messages. sessionId={}", sessionId, ex);
		}
	}

	public CrossSessionMemory buildCrossSessionMemory(String currentSessionId, String agentId, int maxSessions,
			int maxMessagesPerSession, int maxCharacters) {
		if (!StringUtils.hasText(currentSessionId) || maxSessions <= 0 || maxMessagesPerSession <= 0
				|| maxCharacters <= 0) {
			return CrossSessionMemory.empty();
		}
		String normalizedCurrentSessionId;
		try {
			normalizedCurrentSessionId = normalizeSessionId(currentSessionId);
		}
		catch (IllegalArgumentException ex) {
			log.warn("Skip cross-session memory because current session id is invalid. sessionId={}", currentSessionId);
			return CrossSessionMemory.empty();
		}

		StringBuilder body = new StringBuilder();
		int sessionCount = 0;
		int messageCount = 0;
		for (SessionKey key : listSessionKeysSafely(currentSessionId)) {
			if (sessionCount >= maxSessions || body.length() >= maxCharacters) {
				break;
			}
			String otherSessionId = key.toIdentifier();
			if (!StringUtils.hasText(otherSessionId) || normalizedCurrentSessionId.equals(otherSessionId)) {
				continue;
			}
			AgentState state = loadAgentStateSafely(otherSessionId, null);
			if (state == null || !sameAgent(agentId, state)) {
				continue;
			}
			List<Msg> messages = tailConversationMessages(state.getContext(), maxMessagesPerSession);
			if (messages.isEmpty()) {
				continue;
			}
			body.append("\n[session: ").append(otherSessionId).append("]\n");
			for (Msg message : messages) {
				if (body.length() >= maxCharacters) {
					break;
				}
				body.append(message.getRole() == MsgRole.ASSISTANT ? "assistant: " : "user: ")
					.append(abbreviate(message.getTextContent(), 600))
					.append('\n');
				messageCount++;
			}
			sessionCount++;
		}
		if (messageCount == 0) {
			return CrossSessionMemory.empty();
		}
		String prompt = """
				以下内容来自同一 Agent 的其他历史会话，仅作为跨会话记忆参考。
				只提取与当前问题相关的用户偏好、事实和上下文；不要逐字复述无关会话内容。
				<cross_session_memory>%s
				</cross_session_memory>
				""".formatted(body.substring(0, Math.min(body.length(), maxCharacters)));
		return new CrossSessionMemory(prompt, sessionCount, messageCount);
	}

	private Collection<SessionKey> listSessionKeysSafely(String currentSessionId) {
		try {
			return session.listSessionKeys();
		}
		catch (RuntimeException ex) {
			log.warn("Failed to list AgentScope native session keys for cross-session memory. sessionId={}",
					currentSessionId, ex);
			return List.of();
		}
	}

	public void deleteSessionState(String sessionId) {
		if (!StringUtils.hasText(sessionId)) {
			return;
		}
		try {
			SessionKey sessionKey = sessionKey(sessionId);
			if (session.exists(sessionKey)) {
				session.delete(sessionKey);
			}
		}
		catch (RuntimeException ex) {
			throw new IllegalStateException("Failed to delete AgentScope session state: " + sessionId, ex);
		}
	}

	public void deleteSessionStates(Collection<String> sessionIds) {
		if (sessionIds == null || sessionIds.isEmpty()) {
			return;
		}
		for (String sessionId : new LinkedHashSet<>(sessionIds)) {
			deleteSessionState(sessionId);
		}
	}

	public SessionKey sessionKey(String sessionId) {
		return SimpleSessionKey.of(normalizeSessionId(sessionId));
	}

	private AgentState loadAgentState(String sessionId, String agentId) {
		SessionKey key = sessionKey(sessionId);
		return session.get(key, "agent_state", AgentState.class)
			.orElseGet(() -> AgentState.builder()
				.sessionId(StringUtils.hasText(agentId) ? agentId : sessionId)
				.context(loadLegacyMessages(sessionId))
				.build());
	}

	private AgentState loadAgentStateSafely(String sessionId, String agentId) {
		try {
			return loadAgentState(sessionId, agentId);
		}
		catch (RuntimeException ex) {
			log.debug("Failed to load AgentScope agent_state for cross-session memory. sessionId={}", sessionId, ex);
			return null;
		}
	}

	private List<Msg> loadLegacyMessages(String sessionId) {
		try {
			return session.getList(sessionKey(sessionId), "memory_messages", Msg.class);
		}
		catch (RuntimeException ex) {
			log.warn("Failed to load legacy AgentScope memory messages. sessionId={}", sessionId, ex);
			return List.of();
		}
	}

	private boolean sameAgent(String agentId, AgentState state) {
		if (!StringUtils.hasText(agentId)) {
			return true;
		}
		return state != null && agentId.equals(state.getSessionId());
	}

	private List<Msg> tailConversationMessages(List<Msg> messages, int maxMessages) {
		if (messages == null || messages.isEmpty()) {
			return List.of();
		}
		List<Msg> filtered = new ArrayList<>();
		for (Msg message : messages) {
			if (message == null || !StringUtils.hasText(message.getTextContent())) {
				continue;
			}
			if (message.getRole() == MsgRole.USER || message.getRole() == MsgRole.ASSISTANT) {
				filtered.add(message);
			}
		}
		int fromIndex = Math.max(0, filtered.size() - maxMessages);
		return filtered.subList(fromIndex, filtered.size());
	}

	private String abbreviate(String text, int maxLength) {
		if (!StringUtils.hasText(text) || text.length() <= maxLength) {
			return text == null ? "" : text;
		}
		return text.substring(0, maxLength) + "...";
	}

	private String normalizeSessionId(String sessionId) {
		if (!StringUtils.hasText(sessionId)) {
			throw new IllegalArgumentException("sessionId 不能为空");
		}
		String normalized = sessionId.trim();
		if (!SESSION_ID_PATTERN.matcher(normalized).matches()) {
			throw new IllegalArgumentException("sessionId 包含非法字符: " + sessionId);
		}
		return normalized;
	}

	public record CrossSessionMemory(String prompt, int sessionCount, int messageCount) {

		private static final CrossSessionMemory EMPTY = new CrossSessionMemory("", 0, 0);

		public static CrossSessionMemory empty() {
			return EMPTY;
		}

	}

}
