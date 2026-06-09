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
package com.alibaba.cloud.ai.dataagent.config;

import com.alibaba.cloud.ai.dataagent.properties.AgentScopeStudioProperties;
import io.agentscope.core.studio.StudioManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@SuppressWarnings({ "deprecation", "removal" })
public class AgentScopeStudioManagerClientProvider
		implements SmartInitializingSingleton, DisposableBean {

	private final AgentScopeStudioProperties properties;

	private volatile boolean available;

	@Override
	public void afterSingletonsInstantiated() {
		if (!properties.isEnabled()) {
			log.info("AgentScope Studio integration is disabled by configuration.");
			return;
		}
		try {
			StudioManager.init()
				.studioUrl(properties.getStudioUrl())
				.tracingUrl(properties.getTracingUrl())
				.project(properties.getProject())
				.runName(properties.getRunName())
				.maxRetries(properties.getMaxRetries())
				.reconnectAttempts(properties.getReconnectAttempts())
				.initialize()
				.block(properties.getInitializeTimeout());
			available = StudioManager.isInitialized() && StudioManager.getClient() != null;
			if (available) {
				log.info("AgentScope Studio integration initialized. studioUrl={}, project={}, runName={}",
						properties.getStudioUrl(), properties.getProject(), properties.getRunName());
			}
			else {
				log.warn("AgentScope Studio initialization finished but no Studio client is available.");
			}
		}
		catch (Throwable ex) {
			available = false;
			if (properties.isFailFast()) {
				throw new IllegalStateException("Failed to initialize AgentScope Studio integration", ex);
			}
			log.warn("Failed to initialize AgentScope Studio integration. Continue without Studio hooks.", ex);
		}
	}

	public boolean isAvailable() {
		return properties.isEnabled() && available && StudioManager.getClient() != null;
	}

	@Override
	public void destroy() {
		if (properties.isEnabled() && StudioManager.isInitialized()) {
			StudioManager.shutdown();
		}
	}

}
