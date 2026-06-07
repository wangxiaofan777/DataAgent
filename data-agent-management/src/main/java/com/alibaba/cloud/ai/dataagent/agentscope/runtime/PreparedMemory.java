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
import org.springframework.util.StringUtils;

public record PreparedMemory(Session session, SessionKey sessionKey, boolean loadedFromNative,
		int crossSessionMemoryCount, String crossSessionMemoryPrompt) {

	private static final PreparedMemory EMPTY = new PreparedMemory(null, null, false, 0, "");

	public PreparedMemory {
		crossSessionMemoryCount = Math.max(0, crossSessionMemoryCount);
		crossSessionMemoryPrompt = StringUtils.hasText(crossSessionMemoryPrompt) ? crossSessionMemoryPrompt : "";
	}

	public static PreparedMemory empty() {
		return EMPTY;
	}

}
