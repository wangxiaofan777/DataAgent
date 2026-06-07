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

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentRuntimeStreamEventConsumer {

	private final AgentRuntimeStreamEventQueue eventQueue;

	private final AgentRuntimeSseConnectionRegistry connectionRegistry;

	private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "agent-runtime-stream-event-consumer");
		thread.setDaemon(true);
		return thread;
	});

	private volatile boolean running;

	@PostConstruct
	public void start() {
		running = true;
		executor.submit(this::consumeLoop);
	}

	@PreDestroy
	public void stop() {
		running = false;
		executor.shutdownNow();
	}

	private void consumeLoop() {
		while (running) {
			try {
				handle(eventQueue.take());
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				if (running) {
					log.warn("Agent runtime stream event consumer interrupted.", ex);
				}
				return;
			}
			catch (RuntimeException ex) {
				log.error("Failed to consume agent runtime stream event.", ex);
			}
		}
	}

	private void handle(AgentRuntimeStreamEvent event) {
		if (event == null) {
			return;
		}
		if (event.getType() == AgentRuntimeStreamEventType.CANCELLED) {
			connectionRegistry.complete(event.getThreadId(), event.getRuntimeRequestId());
			return;
		}
		connectionRegistry.emit(event);
		if (event.isTerminal()) {
			connectionRegistry.complete(event.getThreadId(), event.getRuntimeRequestId());
		}
	}

}
