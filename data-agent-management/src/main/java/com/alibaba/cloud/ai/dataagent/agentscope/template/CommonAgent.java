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
package com.alibaba.cloud.ai.dataagent.agentscope.template;

import com.alibaba.cloud.ai.dataagent.constant.AgentRuntimeConstant;
import com.alibaba.cloud.ai.dataagent.agentscope.runtime.AgentRuntimeRequestMetadata;
import com.alibaba.cloud.ai.dataagent.prompt.PromptLoader;
import com.alibaba.cloud.ai.dataagent.properties.AgentScopeRuntimeProperties;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.hook.Hook;
import io.agentscope.core.memory.AgentStateMemoryView;
import io.agentscope.core.memory.LongTermMemory;
import io.agentscope.core.memory.LongTermMemoryMode;
import io.agentscope.core.memory.LongTermMemoryTools;
import io.agentscope.core.memory.StaticLongTermMemoryHook;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.state.SessionKey;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.harness.agent.HarnessAgent;
import io.agentscope.harness.agent.memory.compaction.CompactionConfig;
import java.nio.file.Path;
import java.util.ArrayList;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@SuppressWarnings({ "deprecation", "removal" })
public class CommonAgent implements ManagedAgent {

	public static final String AGENT_TYPE = "commonagent";

	private static final String SYSTEM_PROMPT = PromptLoader.loadPrompt(AGENT_TYPE, "md");

	private final AgentScopeRuntimeProperties runtimeProperties;

	@Override
	public String getAgentType() {
		return AGENT_TYPE;
	}

	@Override
	public Msg run(AgentRunContext context) {
		Objects.requireNonNull(context, "AgentRunContext must not be null");
		Objects.requireNonNull(context.model(), "AgentScope model must not be null");
		AgentRuntimeExtensions extensions = context.extensions();
		RuntimeContext runtimeContext = buildRuntimeContext(context, extensions);
		Msg inputMessage = Msg.builder()
			.name("user")
			.role(MsgRole.USER)
			.textContent(defaultUserPrompt(context.userPrompt()))
			.build();
		if (runtimeProperties.getHarness().isEnabled()) {
			return runHarnessAgent(context, extensions, inputMessage, runtimeContext);
		}
		return runReActAgent(context, extensions, inputMessage, runtimeContext);
	}

	private Msg runReActAgent(AgentRunContext context, AgentRuntimeExtensions extensions, Msg inputMessage,
			RuntimeContext runtimeContext) {
		AtomicReference<ReActAgent> agentRef = new AtomicReference<>();
		Toolkit toolkit = prepareToolkitWithLongTermMemoryTools(extensions);
		List<Hook> hooks = prepareHooksWithLongTermMemory(extensions, agentRef);
		ReActAgent.Builder builder = ReActAgent.builder()
			.name(AGENT_TYPE)
			.sysPrompt(defaultSystemPrompt(context.systemPrompt(), extensions.skillInstructions(),
					extensions.crossSessionMemoryPrompt()))
			.model(context.model())
			.maxIters(AgentRuntimeConstant.REACT_AGENT_DEFAULT_MAX_ITERS)
			.modelExecutionConfig(AgentRuntimeConstant.DEFAULT_MODEL_EXECUTION_CONFIG)
			.toolExecutionConfig(AgentRuntimeConstant.DEFAULT_TOOL_EXECUTION_CONFIG);
		if (toolkit != null) {
			builder.toolkit(toolkit);
		}
		if (extensions.session() != null) {
			builder.session(extensions.session());
		}
		if (extensions.sessionKey() != null) {
			builder.sessionKey(extensions.sessionKey());
		}
		if (extensions.skillBox() != null) {
			builder.skillBox(extensions.skillBox());
		}
		if (!hooks.isEmpty()) {
			builder.hooks(hooks);
		}
		ReActAgent agent = builder.build();
		agentRef.set(agent);
		try {
			return agent.call(List.of(inputMessage), runtimeContext).block(resolveTimeout(context.timeout()));
		}
		finally {
			agent.close();
		}
	}

	private Msg runHarnessAgent(AgentRunContext context, AgentRuntimeExtensions extensions, Msg inputMessage,
			RuntimeContext runtimeContext) {
		AtomicReference<HarnessAgent> agentRef = new AtomicReference<>();
		Toolkit toolkit = prepareToolkitWithLongTermMemoryTools(extensions);
		List<Hook> hooks = prepareHooksWithLongTermMemoryForHarness(extensions, agentRef);
		AgentScopeRuntimeProperties.Harness harnessProperties = runtimeProperties.getHarness();
		HarnessAgent.Builder builder = HarnessAgent.builder()
			.name(AGENT_TYPE)
			.agentId(resolveAgentId(context.agentId()))
			.sysPrompt(defaultSystemPrompt(context.systemPrompt(), extensions.skillInstructions(),
					extensions.crossSessionMemoryPrompt()))
			.model(context.model())
			.maxIters(AgentRuntimeConstant.REACT_AGENT_DEFAULT_MAX_ITERS)
			.modelExecutionConfig(AgentRuntimeConstant.DEFAULT_MODEL_EXECUTION_CONFIG)
			.toolExecutionConfig(AgentRuntimeConstant.DEFAULT_TOOL_EXECUTION_CONFIG)
			.toolkit(toolkit)
			.enableTaskList(harnessProperties.isTaskListEnabled())
			.enablePlanMode(harnessProperties.isPlanModeEnabled())
			.enableAgentTracingLog(harnessProperties.isAgentTracingLogEnabled())
			.maxContextTokens(harnessProperties.getMaxContextTokens());
		if (StringUtils.hasText(harnessProperties.getWorkspace())) {
			builder.workspace(Path.of(harnessProperties.getWorkspace()));
		}
		if (extensions.session() != null) {
			builder.session(extensions.session());
		}
		if (extensions.sessionKey() != null) {
			builder.sessionKey(extensions.sessionKey());
		}
		if (!hooks.isEmpty()) {
			builder.hooks(hooks);
		}
		applyHarnessFeatureFlags(builder, harnessProperties);
		applyHarnessCompaction(builder, harnessProperties.getCompaction());
		HarnessAgent agent = builder.build();
		agentRef.set(agent);
		try {
			return agent.call(List.of(inputMessage), runtimeContext).block(resolveTimeout(context.timeout()));
		}
		finally {
			agent.close();
		}
	}

	private Toolkit prepareToolkitWithLongTermMemoryTools(AgentRuntimeExtensions extensions) {
		Toolkit toolkit = extensions.toolkit();
		LongTermMemory longTermMemory = extensions.longTermMemory();
		if (toolkit != null && longTermMemory != null && usesAgentControlledMemory(extensions.longTermMemoryMode())) {
			toolkit.registerTool(new LongTermMemoryTools(longTermMemory));
		}
		return toolkit;
	}

	private List<Hook> prepareHooksWithLongTermMemory(AgentRuntimeExtensions extensions,
			AtomicReference<ReActAgent> agentRef) {
		List<Hook> hooks = new ArrayList<>(extensions.hooks());
		LongTermMemory longTermMemory = extensions.longTermMemory();
		if (longTermMemory != null && usesStaticMemory(extensions.longTermMemoryMode())) {
			hooks.add(new StaticLongTermMemoryHook(longTermMemory,
					new AgentStateMemoryView(() -> agentRef.get() == null ? null : agentRef.get().getAgentState()),
					extensions.longTermMemoryAsyncRecord()));
		}
		return hooks;
	}

	private List<Hook> prepareHooksWithLongTermMemoryForHarness(AgentRuntimeExtensions extensions,
			AtomicReference<HarnessAgent> agentRef) {
		List<Hook> hooks = new ArrayList<>(extensions.hooks());
		LongTermMemory longTermMemory = extensions.longTermMemory();
		if (longTermMemory != null && usesStaticMemory(extensions.longTermMemoryMode())) {
			hooks.add(new StaticLongTermMemoryHook(longTermMemory,
					new AgentStateMemoryView(() -> agentRef.get() == null ? null : agentRef.get().getAgentState()),
					extensions.longTermMemoryAsyncRecord()));
		}
		return hooks;
	}

	private boolean usesAgentControlledMemory(LongTermMemoryMode mode) {
		return mode == LongTermMemoryMode.AGENT_CONTROL || mode == LongTermMemoryMode.BOTH;
	}

	private boolean usesStaticMemory(LongTermMemoryMode mode) {
		return mode == LongTermMemoryMode.STATIC_CONTROL || mode == LongTermMemoryMode.BOTH;
	}

	private void applyHarnessFeatureFlags(HarnessAgent.Builder builder,
			AgentScopeRuntimeProperties.Harness properties) {
		if (!properties.isMemoryToolsEnabled()) {
			builder.disableMemoryTools();
		}
		if (!properties.isMemoryHooksEnabled()) {
			builder.disableMemoryHooks();
		}
		if (!properties.isWorkspaceContextEnabled()) {
			builder.disableWorkspaceContext();
		}
		if (!properties.isAtPathExpansionEnabled()) {
			builder.disableAtPathExpansion();
		}
		if (!properties.isFilesystemToolsEnabled()) {
			builder.disableFilesystemTools();
		}
		if (!properties.isShellToolEnabled()) {
			builder.disableShellTool();
		}
		if (!properties.isSubagentsEnabled()) {
			builder.disableSubagents();
		}
		if (!properties.isDynamicSubagentsEnabled()) {
			builder.disableDynamicSubagents();
		}
		if (!properties.isDynamicSkillsEnabled()) {
			builder.disableDynamicSkills();
		}
		if (!properties.isDefaultWorkspaceSkillsEnabled()) {
			builder.disableDefaultWorkspaceSkills();
		}
		if (!properties.isToolsConfigEnabled()) {
			builder.disableToolsConfig();
		}
	}

	private void applyHarnessCompaction(HarnessAgent.Builder builder,
			AgentScopeRuntimeProperties.Compaction properties) {
		if (properties == null || !properties.isEnabled()) {
			return;
		}
		CompactionConfig.Builder compaction = CompactionConfig.builder()
			.triggerMessages(properties.getTriggerMessages())
			.keepMessages(properties.getKeepMessages())
			.flushBeforeCompact(properties.isFlushBeforeCompact())
			.offloadBeforeCompact(properties.isOffloadBeforeCompact());
		if (properties.getTriggerTokens() > 0) {
			compaction.triggerTokens(properties.getTriggerTokens());
		}
		if (properties.getKeepTokens() > 0) {
			compaction.keepTokens(properties.getKeepTokens());
		}
		builder.compaction(compaction.build());
	}

	private RuntimeContext buildRuntimeContext(AgentRunContext context, AgentRuntimeExtensions extensions) {
		RuntimeContext extensionContext = extensions.runtimeContext();
		RuntimeContext.Builder builder = RuntimeContext.builder()
			.sessionId(context.threadId())
			.userId(resolveRuntimeUserId(context.agentId()));
		SessionKey sessionKey = extensions.sessionKey();
		if (sessionKey != null) {
			builder.sessionKey(sessionKey);
		}
		builder.putAll(extensionContext.getExtra());
		AgentRuntimeRequestMetadata requestMetadata = extensionContext.get(AgentRuntimeRequestMetadata.class);
		if (requestMetadata != null) {
			builder.put(AgentRuntimeRequestMetadata.class, requestMetadata);
		}
		Object graphRequest = extensionContext.get("graphRequest");
		if (graphRequest != null) {
			builder.put("graphRequest", graphRequest);
		}
		extensions.attributes().forEach(builder::put);
		return builder.build();
	}

	private String resolveRuntimeUserId(String agentId) {
		String configuredUserId = runtimeProperties.getMemory().getUserId();
		if (StringUtils.hasText(configuredUserId)) {
			return configuredUserId.trim();
		}
		return resolveAgentId(agentId);
	}

	private String resolveAgentId(String agentId) {
		return StringUtils.hasText(agentId) ? agentId : AGENT_TYPE;
	}

	private String defaultSystemPrompt(String systemPrompt, String skillInstructions, String crossSessionMemoryPrompt) {
		String basePrompt = mergePrompt(SYSTEM_PROMPT, systemPrompt);
		basePrompt = mergePrompt(basePrompt, crossSessionMemoryPrompt);
		return mergePrompt(basePrompt, skillInstructions);
	}

	private String mergePrompt(String fixedPrompt, String customPrompt) {
		String left = StringUtils.hasText(fixedPrompt) ? fixedPrompt.trim() : "";
		String right = StringUtils.hasText(customPrompt) ? customPrompt.trim() : "";
		if (!StringUtils.hasText(left)) {
			return right;
		}
		if (!StringUtils.hasText(right)) {
			return left;
		}
		return left + System.lineSeparator() + System.lineSeparator() + right;
	}

	private String defaultUserPrompt(String userPrompt) {
		return userPrompt == null ? "" : userPrompt;
	}

	private Duration resolveTimeout(Duration timeout) {
		return timeout == null ? AgentRuntimeConstant.AGENT_CALL_TIMEOUT : timeout;
	}

}
