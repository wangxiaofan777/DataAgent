<!--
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
-->
<template>
  <div class="observability-page">
    <section class="hero-panel">
      <div>
        <p class="eyebrow">Observability</p>
        <h1>观测中心</h1>
        <p class="description">
          在本地 Docker 测试栈中查看 AgentScope Studio 调试过程，并跳转到 Langfuse 查看
          OpenTelemetry Trace。
        </p>
      </div>
      <div class="hero-actions">
        <a class="action-button primary" href="/studio/" target="_blank" rel="noreferrer">
          打开 Studio
        </a>
        <a class="action-button" :href="langfuseUrl" target="_blank" rel="noreferrer">
          打开 Langfuse
        </a>
      </div>
    </section>

    <section class="status-grid">
      <article class="status-card">
        <span class="label">AgentScope Studio</span>
        <strong>/studio/</strong>
        <p>用于交互式观察 Agent 消息、调试执行过程。需要启动 observability profile。</p>
      </article>
      <article class="status-card">
        <span class="label">Langfuse</span>
        <strong>{{ langfuseUrl }}</strong>
        <p>用于查看 OpenTelemetry 链路、延迟和调用细节。默认本地账号来自 compose 初始化配置。</p>
      </article>
    </section>

    <section class="studio-frame-card">
      <div class="frame-header">
        <div>
          <h2>AgentScope Studio</h2>
          <p>如果这里显示 502，请先启动 `docker compose --profile observability up --build`。</p>
        </div>
      </div>
      <iframe title="AgentScope Studio" src="/studio/" />
    </section>
  </div>
</template>

<script>
  export default {
    name: 'ObservabilityCenter',
    setup() {
      const { protocol, hostname } = window.location;
      const langfuseUrl = `${protocol}//${hostname}:3100`;

      return {
        langfuseUrl,
      };
    },
  };
</script>

<style scoped>
  .observability-page {
    padding: 2rem;
    min-height: calc(100vh - 4rem);
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.14), transparent 32rem),
      linear-gradient(135deg, #f8fafc 0%, #eef2ff 100%);
  }

  .hero-panel {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 2rem;
    padding: 2rem;
    border: 1px solid rgba(148, 163, 184, 0.3);
    border-radius: 24px;
    background: rgba(255, 255, 255, 0.86);
    box-shadow: 0 18px 60px rgba(15, 23, 42, 0.08);
  }

  .eyebrow {
    margin: 0 0 0.5rem;
    color: #2563eb;
    font-size: 0.78rem;
    font-weight: 700;
    letter-spacing: 0.14em;
    text-transform: uppercase;
  }

  h1 {
    margin: 0;
    color: #0f172a;
    font-size: 2rem;
  }

  .description {
    max-width: 48rem;
    margin: 0.75rem 0 0;
    color: #475569;
    line-height: 1.7;
  }

  .hero-actions {
    display: flex;
    gap: 0.75rem;
    flex-wrap: wrap;
  }

  .action-button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 7.5rem;
    padding: 0.75rem 1rem;
    border-radius: 999px;
    border: 1px solid #cbd5e1;
    color: #334155;
    background: white;
    text-decoration: none;
    font-weight: 700;
  }

  .action-button.primary {
    border-color: #2563eb;
    color: white;
    background: #2563eb;
  }

  .status-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 1rem;
    margin: 1rem 0;
  }

  .status-card,
  .studio-frame-card {
    border: 1px solid rgba(148, 163, 184, 0.3);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.9);
    box-shadow: 0 12px 36px rgba(15, 23, 42, 0.06);
  }

  .status-card {
    padding: 1.25rem;
  }

  .label {
    display: block;
    margin-bottom: 0.4rem;
    color: #64748b;
    font-size: 0.82rem;
    font-weight: 700;
  }

  .status-card strong {
    color: #0f172a;
    word-break: break-all;
  }

  .status-card p,
  .frame-header p {
    margin: 0.6rem 0 0;
    color: #64748b;
    line-height: 1.6;
  }

  .studio-frame-card {
    overflow: hidden;
  }

  .frame-header {
    padding: 1.25rem 1.5rem;
    border-bottom: 1px solid #e2e8f0;
  }

  .frame-header h2 {
    margin: 0;
    color: #0f172a;
    font-size: 1.2rem;
  }

  iframe {
    width: 100%;
    height: 720px;
    display: block;
    border: 0;
    background: white;
  }

  @media (max-width: 768px) {
    .observability-page {
      padding: 1rem;
    }

    .hero-panel {
      align-items: flex-start;
      flex-direction: column;
      padding: 1.25rem;
    }

    .status-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
