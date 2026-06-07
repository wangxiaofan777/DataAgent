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

import java.time.Duration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AgentScopeStudioPropertiesTest {

	@Test
	void defaultsKeepStudioOptInForPublishedBackendImages() {
		AgentScopeStudioProperties properties = new AgentScopeStudioProperties();

		assertThat(properties.isEnabled()).isFalse();
		assertThat(properties.getStudioUrl()).isEqualTo("http://localhost:3000");
		assertThat(properties.getTracingUrl()).isEqualTo("http://localhost:3000/api/traces");
		assertThat(properties.getProject()).isEqualTo("DataAgent");
		assertThat(properties.getRunName()).isEqualTo("data-agent-backend");
		assertThat(properties.getInitializeTimeout()).isEqualTo(Duration.ofSeconds(10));
		assertThat(properties.isFailFast()).isFalse();
	}

}
