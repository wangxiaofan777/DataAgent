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
import io.agentscope.core.memory.LongTermMemory;
import io.agentscope.core.memory.bailian.BailianLongTermMemory;
import io.agentscope.core.memory.mem0.Mem0LongTermMemory;
import io.agentscope.core.memory.reme.ReMeLongTermMemory;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@SuppressWarnings({ "deprecation", "removal" })
public class AgentScopeLongTermMemoryFactory {

	private final AgentScopeRuntimeProperties runtimeProperties;

	public LongTermMemory create(AgentRequest request) {
		AgentScopeRuntimeProperties.Memory memory = runtimeProperties.getMemory();
		AgentScopeRuntimeProperties.LongTerm properties = memory.getLongTerm();
		if (!memory.isEnabled() || properties == null || !properties.isEnabled()
				|| properties.getProvider() == AgentScopeRuntimeProperties.Provider.NONE) {
			return null;
		}
		return switch (properties.getProvider()) {
			case MEM0 -> createMem0Memory(request, properties);
			case REME -> createReMeMemory(request, properties);
			case BAILIAN -> createBailianMemory(request, properties);
			case NONE -> null;
		};
	}

	private LongTermMemory createMem0Memory(AgentRequest request, AgentScopeRuntimeProperties.LongTerm properties) {
		requireText(properties.getApiBaseUrl(), "AgentScope Mem0 long-term memory requires api-base-url");
		return Mem0LongTermMemory.builder()
			.agentName(resolveAgentId(request))
			.userId(resolveUserId(request, properties.getUserId()))
			.runName(resolveRunName(request, properties.getRunName()))
			.apiBaseUrl(properties.getApiBaseUrl())
			.apiKey(properties.getApiKey())
			.apiType(properties.getMem0ApiType())
			.timeout(properties.getTimeout())
			.metadata(metadata(request))
			.build();
	}

	private LongTermMemory createReMeMemory(AgentRequest request, AgentScopeRuntimeProperties.LongTerm properties) {
		requireText(properties.getApiBaseUrl(), "AgentScope ReMe long-term memory requires api-base-url");
		return ReMeLongTermMemory.builder()
			.userId(resolveUserId(request, properties.getUserId()))
			.apiBaseUrl(properties.getApiBaseUrl())
			.timeout(properties.getTimeout())
			.build();
	}

	private LongTermMemory createBailianMemory(AgentRequest request, AgentScopeRuntimeProperties.LongTerm properties) {
		requireText(properties.getApiKey(), "AgentScope Bailian long-term memory requires api-key");
		BailianLongTermMemory.Builder builder = BailianLongTermMemory.builder()
			.apiKey(properties.getApiKey())
			.userId(resolveUserId(request, properties.getUserId()))
			.memoryLibraryId(properties.getMemoryLibraryId())
			.projectId(properties.getProjectId())
			.profileSchema(properties.getProfileSchema())
			.metadata(metadata(request));
		if (StringUtils.hasText(properties.getApiBaseUrl())) {
			builder.apiBaseUrl(properties.getApiBaseUrl());
		}
		if (properties.getTopK() != null) {
			builder.topK(properties.getTopK());
		}
		if (properties.getMinScore() != null) {
			builder.minScore(properties.getMinScore());
		}
		if (properties.getEnableRerank() != null) {
			builder.enableRerank(properties.getEnableRerank());
		}
		if (properties.getEnableJudge() != null) {
			builder.enableJudge(properties.getEnableJudge());
		}
		if (properties.getEnableRewrite() != null) {
			builder.enableRewrite(properties.getEnableRewrite());
		}
		return builder.build();
	}

	private String resolveAgentId(AgentRequest request) {
		if (request != null && StringUtils.hasText(request.getAgentId())) {
			return request.getAgentId();
		}
		return "default-agent";
	}

	private String resolveUserId(AgentRequest request, String configuredUserId) {
		if (StringUtils.hasText(configuredUserId)) {
			return configuredUserId.trim();
		}
		return resolveAgentId(request);
	}

	private String resolveRunName(AgentRequest request, String configuredRunName) {
		if (StringUtils.hasText(configuredRunName)) {
			return configuredRunName.trim();
		}
		return request != null && StringUtils.hasText(request.getThreadId()) ? request.getThreadId() : "default-run";
	}

	private Map<String, Object> metadata(AgentRequest request) {
		Map<String, Object> metadata = new LinkedHashMap<>();
		if (request != null && StringUtils.hasText(request.getAgentId())) {
			metadata.put("agentId", request.getAgentId());
		}
		if (request != null && StringUtils.hasText(request.getThreadId())) {
			metadata.put("threadId", request.getThreadId());
		}
		return metadata;
	}

	private void requireText(String value, String message) {
		if (!StringUtils.hasText(value)) {
			throw new IllegalStateException(message);
		}
	}

}
