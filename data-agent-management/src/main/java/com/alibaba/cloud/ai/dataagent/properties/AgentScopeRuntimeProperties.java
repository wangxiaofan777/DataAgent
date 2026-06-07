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

import com.alibaba.cloud.ai.dataagent.constant.Constant;
import io.agentscope.core.memory.LongTermMemoryMode;
import io.agentscope.core.memory.mem0.Mem0ApiType;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = AgentScopeRuntimeProperties.CONFIG_PREFIX)
public class AgentScopeRuntimeProperties {

	public static final String CONFIG_PREFIX = Constant.PROJECT_PROPERTIES_PREFIX + ".agentscope.runtime";

	private Memory memory = new Memory();

	private Harness harness = new Harness();

	@Getter
	@Setter
	public static class Memory {

		/**
		 * 是否启用 AgentScope 2.x session/state 记忆。
		 */
		private boolean enabled = true;

		/**
		 * 是否使用当前 MySQL chat_message 存储 AgentScope 原生 session state。
		 */
		private boolean nativeSessionEnabled = true;

		/**
		 * RuntimeContext 的 userId。为空时使用 agentId，避免不同 Agent 混用 workspace memory。
		 */
		private String userId;

		private CrossSession crossSession = new CrossSession();

		private LongTerm longTerm = new LongTerm();

	}

	@Getter
	@Setter
	public static class CrossSession {

		/**
		 * 是否把同一 Agent 其他会话的历史上下文注入系统提示词。
		 */
		private boolean enabled = true;

		private int maxSessions = 3;

		private int maxMessagesPerSession = 6;

		private int maxCharacters = 4000;

	}

	@Getter
	@Setter
	@SuppressWarnings({ "deprecation", "removal" })
	public static class LongTerm {

		private boolean enabled = false;

		private Provider provider = Provider.NONE;

		private LongTermMemoryMode mode = LongTermMemoryMode.BOTH;

		private boolean asyncRecord = true;

		private Duration timeout = Duration.ofSeconds(60);

		private String apiBaseUrl;

		private String apiKey;

		private Mem0ApiType mem0ApiType = Mem0ApiType.SELF_HOSTED;

		private String userId;

		private String runName;

		private String memoryLibraryId;

		private String projectId;

		private String profileSchema;

		private Integer topK;

		private Double minScore;

		private Boolean enableRerank;

		private Boolean enableJudge;

		private Boolean enableRewrite;

	}

	public enum Provider {

		NONE,

		MEM0,

		REME,

		BAILIAN

	}

	@Getter
	@Setter
	public static class Harness {

		private boolean enabled = true;

		private String workspace = "./.agentscope/workspace";

		private boolean planModeEnabled = true;

		private boolean taskListEnabled = true;

		private boolean memoryToolsEnabled = true;

		private boolean memoryHooksEnabled = true;

		private boolean workspaceContextEnabled = true;

		private boolean atPathExpansionEnabled = false;

		private boolean filesystemToolsEnabled = false;

		private boolean shellToolEnabled = false;

		private boolean subagentsEnabled = false;

		private boolean dynamicSubagentsEnabled = false;

		private boolean dynamicSkillsEnabled = false;

		private boolean defaultWorkspaceSkillsEnabled = false;

		private boolean toolsConfigEnabled = false;

		private boolean agentTracingLogEnabled = true;

		private int maxContextTokens = 8000;

		private Compaction compaction = new Compaction();

	}

	@Getter
	@Setter
	public static class Compaction {

		private boolean enabled = true;

		private int triggerMessages = 40;

		private int triggerTokens = 0;

		private int keepMessages = 12;

		private int keepTokens = 0;

		private boolean flushBeforeCompact = true;

		private boolean offloadBeforeCompact = true;

	}

}
