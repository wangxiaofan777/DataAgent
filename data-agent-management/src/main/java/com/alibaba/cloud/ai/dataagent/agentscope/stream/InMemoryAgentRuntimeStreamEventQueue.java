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
package com.alibaba.cloud.ai.dataagent.agentscope.stream;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "data-agent.agentscope.stream.queue", name = "type", havingValue = "memory",
		matchIfMissing = true)
public class InMemoryAgentRuntimeStreamEventQueue implements AgentRuntimeStreamEventQueue {

	private final BlockingQueue<AgentRuntimeStreamEvent> queue = new LinkedBlockingQueue<>();

	@Override
	public void publish(AgentRuntimeStreamEvent event) {
		if (event != null) {
			queue.offer(event);
		}
	}

	@Override
	public AgentRuntimeStreamEvent take() throws InterruptedException {
		return queue.take();
	}

}
