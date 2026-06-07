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
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = AgentScopeStudioProperties.CONFIG_PREFIX)
public class AgentScopeStudioProperties {

	public static final String CONFIG_PREFIX = Constant.PROJECT_PROPERTIES_PREFIX + ".agentscope.studio";

	private boolean enabled = false;

	private String studioUrl = "http://localhost:3000";

	private String tracingUrl = "http://localhost:3000/api/traces";

	private String project = "DataAgent";

	private String runName = "data-agent-backend";

	private int maxRetries = 3;

	private int reconnectAttempts = 3;

	private Duration initializeTimeout = Duration.ofSeconds(10);

	private boolean failFast = false;

}
