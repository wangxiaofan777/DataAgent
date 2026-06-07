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

import com.alibaba.cloud.ai.dataagent.observability.SessionTraceStore;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenTelemetryConfigTest {

	@Test
	void langfuseExporterRequiresCompleteConnectionSettings() {
		OpenTelemetryConfig config = new OpenTelemetryConfig();
		config.setEnabled(true);
		config.setHost("");
		config.setPublicKey("pk-lf-test");
		config.setSecretKey("sk-lf-test");

		assertThat(config.isLangfuseExporterConfigured()).isFalse();

		config.langfuseOpenTelemetry(new SessionTraceStore());
		config.shutdown();
	}

	@Test
	void langfuseHeadersIncludeIngestionVersionRequiredByLangfuseOtelEndpoint() {
		OpenTelemetryConfig config = new OpenTelemetryConfig();
		config.setPublicKey("pk-lf-test");
		config.setSecretKey("sk-lf-test");

		Map<String, String> headers = config.buildLangfuseHeaders();

		assertThat(headers).containsEntry("x-langfuse-ingestion-version", "4");
		assertThat(headers.get("Authorization")).startsWith("Basic ");
	}

}
