中文 | [English](./ADVANCED_FEATURES-en.md)

# 高级功能使用

本文档介绍 DataAgent 的高级功能和自定义配置选项。

## 🔑 访问 API（API Key 调用）

> **注意**: 当前版本仅提供 API Key 生成、重置、删除与开关的管理能力，**尚未在后端对 `X-API-Key` 做权限校验**；需要鉴权的生产场景请自行在后端拦截器中补充校验逻辑后再对外开放。

### API Key 管理

1. 在智能体详情左侧菜单进入"访问 API"
2. 为智能体生成 Key，并根据需要启用/禁用
3. 调用会话接口时在请求头添加 `X-API-Key: <your_api_key>`

![访问 API Key](../img/apikey.png)

### API 调用示例

#### 创建会话

```bash
curl -X POST "http://127.0.0.1:3000/api/agent/<agentId>/sessions" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: <your_api_key>" \
  -d '{"title":"demo"}'
```

#### 发送消息

```bash
curl -X POST "http://127.0.0.1:3000/api/sessions/<sessionId>/messages" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: <your_api_key>" \
  -d '{"role":"user","content":"给我一个示例","messageType":"text"}'
```

### 实现自定义鉴权

如需在生产环境启用API Key鉴权，可以创建一个拦截器：

```java
@Component
public class ApiKeyAuthInterceptor implements HandlerInterceptor {
    
    @Autowired
    private AgentService agentService;
    
    @Override
    public boolean preHandle(HttpServletRequest request, 
                            HttpServletResponse response, 
                            Object handler) throws Exception {
        String apiKey = request.getHeader("X-API-Key");
        
        if (apiKey == null || apiKey.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
        
        // 验证API Key
        boolean isValid = agentService.validateApiKey(apiKey);
        
        if (!isValid) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        
        return true;
    }
}
```

## 🔌 MCP服务器

DataAgent 支持作为 MCP (Model Context Protocol) 服务器对外提供服务。

### 配置说明

本项目通过 **Mcp Server Boot Starter** 实现MCP服务器功能。

更多详细配置请参考官方文档：
https://springdoc.cn/spring-ai/api/mcp/mcp-server-boot-starter-docs.html#_配置属性

### 端点配置

**默认配置**:
- MCP Web 传输的自定义 SSE 端点路径：`项目地址:项目端口/sse`
- 例如：`http://localhost:8888/sse`

**自定义端点**:

可通过配置修改端点路径：

```yaml
spring:
  ai:
    mcp:
      server:
        sse-endpoint: /custom-mcp-endpoint
```

### 可用工具

#### 1. listAgentsToolCallback

查询智能体列表，支持按状态和关键词过滤。

```json
{
  "name": "listAgentsToolCallback",
  "description": "查询智能体列表，支持按状态和关键词过滤。可以根据智能体的状态（如已发布PUBLISHED、草稿DRAFT等）进行过滤，也可以通过关键词搜索智能体的名称、描述或标签。返回按创建时间降序排列的智能体列表。",
  "inputSchema": {
    "type": "object",
    "properties": {
      "agentListRequest": {
        "type": "object",
        "properties": {
          "keyword": {
            "type": "string",
            "description": "按关键词搜索智能体名称或描述"
          },
          "status": {
            "type": "string",
            "description": "按状态过滤，例如 '状态：draft-待发布，published-已发布，offline-已下线"
          }
        },
        "required": ["keyword", "status"]
      }
    },
    "required": ["agentListRequest"],
    "additionalProperties": false
  }
}
```

**使用示例**:

```json
{
  "agentListRequest": {
    "keyword": "销售",
    "status": "published"
  }
}
```

### 本地调试

使用 MCP Inspector 进行本地调试：

```bash
npx @modelcontextprotocol/inspector http://localhost:8888/mcp/connection
```

这将打开一个调试界面，可以测试MCP服务器的各项功能。
## 🔗 逻辑外键支持

### 功能概述

在实际生产环境中,许多数据库为了性能考虑不设置物理外键约束,这导致了以下问题:
- LLM 无法自动推断表间关系
- 多表 JOIN 查询准确率下降
- 复杂业务查询失败率高

DataAgent 创新性地实现了**逻辑外键配置功能**,允许用户手动定义表间关系,显著提升了多表查询的准确性。

### 业务场景

典型场景包括:
- 订单表和用户表通过 `user_id` 关联,但数据库未设置外键
- 商品表和分类表的关系未在数据库层面体现
- 历史遗留系统的表关系仅存在于业务逻辑中

### 数据模型

逻辑外键信息存储在 `logical_relation` 表中:

```sql
CREATE TABLE logical_relation (
  id INT PRIMARY KEY AUTO_INCREMENT,
  datasource_id INT NOT NULL,           -- 关联的数据源
  source_table_name VARCHAR(100),       -- 主表名
  source_column_name VARCHAR(100),      -- 主表字段
  target_table_name VARCHAR(100),       -- 关联表名
  target_column_name VARCHAR(100),      -- 关联表字段
  relation_type VARCHAR(20),            -- 关系类型: 1:1, 1:N, N:1
  description VARCHAR(500),             -- 业务描述
  FOREIGN KEY (datasource_id) REFERENCES datasource(id)
);
```

### 工作流程

逻辑外键的处理流程如下:

```
前端添加逻辑外键 
    ↓
Schema召回时加载逻辑外键
    ↓
过滤与召回表相关的外键
    ↓
合并物理外键和逻辑外键
    ↓
基于完整Schema生成SQL
```

### 技术实现

#### 1. 获取逻辑外键

系统在 Schema 召回阶段会自动获取相关的逻辑外键:

```java
private List<String> getLogicalForeignKeys(Integer agentId, 
        List<Document> tableDocuments) {
    
    // 1. 获取当前智能体的数据源
    AgentDatasource agentDatasource = 
        agentDatasourceService.getCurrentAgentDatasource(agentId);
    
    // 2. 提取召回的表名列表
    Set<String> recalledTableNames = tableDocuments.stream()
        .map(doc -> (String) doc.getMetadata().get("name"))
        .collect(Collectors.toSet());
    
    // 3. 查询该数据源的所有逻辑外键
    List<LogicalRelation> allLogicalRelations = 
        datasourceService.getLogicalRelations(datasourceId);
    
    // 4. 过滤只保留与召回表相关的外键
    List<String> formattedForeignKeys = allLogicalRelations.stream()
        .filter(lr -> recalledTableNames.contains(lr.getSourceTableName())
                   || recalledTableNames.contains(lr.getTargetTableName()))
        .map(lr -> String.format("%s.%s=%s.%s", 
            lr.getSourceTableName(), lr.getSourceColumnName(),
            lr.getTargetTableName(), lr.getTargetColumnName()))
        .distinct()
        .collect(Collectors.toList());
    
    return formattedForeignKeys;
}
```

**关键特性**:
- 只获取与召回表相关的逻辑外键,避免不必要的信息干扰
- 格式化为统一的外键描述格式: `table1.column1=table2.column2`
- 自动去重,避免重复定义

#### 2. 聚合外键信息

在 `TableRelationNode` 节点中,将逻辑外键合并到物理外键中:

```java
private SchemaDTO buildInitialSchema(String agentId, 
        List<Document> columnDocuments, 
        List<Document> tableDocuments,
        DbConfig agentDbConfig, 
        List<String> logicalForeignKeys) {
    
    SchemaDTO schemaDTO = new SchemaDTO();
    
    // 构建基础Schema(包含物理外键)
    schemaService.buildSchemaFromDocuments(agentId, 
        columnDocuments, tableDocuments, schemaDTO);
    
    // 将逻辑外键合并到Schema的foreignKeys字段
    if (logicalForeignKeys != null && !logicalForeignKeys.isEmpty()) {
        List<String> existingForeignKeys = schemaDTO.getForeignKeys();
        if (existingForeignKeys == null || existingForeignKeys.isEmpty()) {
            // 没有物理外键时,直接使用逻辑外键
            schemaDTO.setForeignKeys(logicalForeignKeys);
        } else {
            // 合并物理外键和逻辑外键
            List<String> allForeignKeys = new ArrayList<>(existingForeignKeys);
            allForeignKeys.addAll(logicalForeignKeys);
            schemaDTO.setForeignKeys(allForeignKeys);
        }
        log.info("Merged {} logical foreign keys into schema", 
            logicalForeignKeys.size());
    }
    
    return schemaDTO;
}
```

**设计优势**:
- 物理外键和逻辑外键统一处理,对下游透明
- 逻辑外键优先级与物理外键相同
- 完整的外键信息提升 LLM 对表关系的理解

### 使用示例

#### 配置逻辑外键

在前端数据源管理界面:

1. 选择数据源
2. 进入"逻辑外键管理"
3. 添加外键关系:
   - 源表: `orders`
   - 源字段: `user_id`
   - 目标表: `users`
   - 目标字段: `id`
   - 关系类型: `N:1`
   - 描述: "订单表关联用户表"

#### 效果对比

**未配置逻辑外键**:
```
用户问题: "查询用户张三的所有订单"
生成SQL: SELECT * FROM orders WHERE user_name = '张三'  --  错误
```

**配置逻辑外键后**:
```
用户问题: "查询用户张三的所有订单"
生成SQL:  -- ✅ 正确
SELECT o.* 
FROM orders o
JOIN users u ON o.user_id = u.id
WHERE u.name = '张三'
```

### 最佳实践

1. **优先配置高频关联**: 先配置业务中最常用的表关联关系
2. **添加描述信息**: 详细的关系描述有助于 LLM 理解业务语义
3. **定期维护**: 随着业务变化及时更新逻辑外键配置
4. **关系类型准确**: 正确标注 1:1、1:N、N:1 关系,提升推理准确性

### 注意事项

- 逻辑外键配置仅用于 Schema 增强,不会影响实际数据库结构
- 错误的逻辑外键配置可能导致生成错误的 SQL
- 建议与数据库管理员确认表关系的准确性

## 🐍 Python 执行环境配置

### 执行器类型

系统支持三种Python执行器：

1. **Docker Executor** (推荐)
2. **Local Executor**
3. **AI Simulation Executor**

### Docker 执行器配置

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        code-executor:
          type: docker
          docker:
            image: continuumio/anaconda3:latest
            timeout: 300000  # 5分钟超时
            memory-limit: 512m
            cpu-limit: 1.0
```

### Local 执行器配置

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        code-executor:
          type: local
          local:
            python-path: /usr/bin/python3
            timeout: 300000
            work-dir: /tmp/dataagent
```

### AI 模拟执行器

用于测试环境，不实际执行Python代码，而是通过AI模拟执行结果：

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        code-executor:
          type: ai-simulation
```

## ⚙️ 高级配置选项

### LLM 服务类型

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        llm-service-type: STREAM  # STREAM 或 BLOCK
```

- `STREAM`: 流式输出，适合实时交互
- `BLOCK`: 阻塞式输出，等待完整结果

### 多轮对话配置

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        multi-turn:
          enabled: true
          max-history: 10  # 最大历史轮数
          context-window: 4096  # 上下文窗口大小
```

### 计划执行配置

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        plan-executor:
          max-retry: 3  # 最大重试次数
          timeout: 600000  # 10分钟超时
```

<a id="observability"></a>

## 📊 可观测性 Trace AgentScope Studio 与 Langfuse

DataAgent 通过 AgentScope tracing 和 OpenTelemetry 记录智能体运行链路。默认会在后端保留最近会话的本地 Trace；如果配置 Langfuse，则同时通过 OTLP HTTP 上报到 Langfuse；如果启动 AgentScope Studio，则可以在独立 Studio 页面中查看更完整的 AgentScope 调试视图。

### 功能概述

- **本地 Trace 查看**：聊天页面输入框左侧的 `Trace` 按钮会打开“最近一次 Trace”弹窗，展示 traceId、span 数、耗时、状态、span 属性和消息视图。
- **请求链路排查**：用于定位一次问答中模型调用、工具调用、SQL 生成、数据源访问等环节的耗时和错误。
- **AgentScope Studio**：通过 `observability` profile 启动 Studio 前端，访问 http://localhost:5173，或在 DataAgent 的“观测中心”页面内嵌访问。
- **Langfuse**：通过 OpenTelemetry OTLP HTTP 将 trace 上报到 Langfuse，适合做跨会话、跨环境的 LLM 可观测性分析。
- **可选依赖**：Studio 和 Langfuse 都是可选组件。未启动时，DataAgent 前端和后端仍可正常使用，本地 Trace 仍会保留最近一次会话数据。

### 本地 Trace 按钮

在智能体运行页面发起一次问答后，点击输入框左侧的 `Trace`：

1. 前端请求 `GET /api/sessions/{sessionId}/trace`。
2. 后端从 `SessionTraceStore` 读取当前会话最近一次完成的 trace。
3. 弹窗展示 span 列表、span 详情、属性、消息视图和错误状态。

如果提示“当前会话还没有最近一次 trace”，通常表示该会话还没有完成过问答，或后端尚未收到可观测性 span。

### Docker Compose 启动观测组件

普通启动不会拉起 Studio 和 Langfuse：

```bash
./docker-file/scripts/local-package-compose.sh
```

Windows PowerShell 及观测栈 profile 示例见 [Docker Compose 本地启动说明](DOCKER_COMPOSE.md#平台与脚本)。

如需本地观测栈，启用 `observability` profile：

```bash
COMPOSE_PROFILES=observability \
AGENTSCOPE_STUDIO_ENABLED=true \
LANGFUSE_ENABLED=true \
./docker-file/scripts/local-package-compose.sh
```

Windows PowerShell 启动命令与 `$env:COMPOSE_PROFILES` 观测栈示例见 [Docker Compose 本地启动说明 - 脚本参数](DOCKER_COMPOSE.md#脚本参数)。

更多 profile 和队列组件启动方式见 [Docker Compose 本地启动说明](DOCKER_COMPOSE.md)。

启动后常用地址：

| 组件 | 地址 | 用途 |
|------|------|------|
| DataAgent Web | http://localhost:3000 | 主业务页面和观测中心 |
| AgentScope Studio | http://localhost:5173 | AgentScope 调试前端 |
| Langfuse | http://localhost:3100 | LLM trace 和指标分析 |

Langfuse 本地默认账号：

| 项 | 默认值 |
|----|--------|
| Email | `admin@dataagent.local` |
| Password | `dataagent-local` |
| Public Key | `pk-lf-dataagent-local` |
| Secret Key | `sk-lf-dataagent-local` |

### 配置方式

在 `application.yml` 中配置 Langfuse 和 AgentScope 可观测性：

```yaml
spring:
  ai:
    alibaba:
      data-agent:
        langfuse:
          enabled: ${LANGFUSE_ENABLED:false}
          host: ${LANGFUSE_HOST:}
          public-key: ${LANGFUSE_PUBLIC_KEY:}
          secret-key: ${LANGFUSE_SECRET_KEY:}
        agentscope:
          observability:
            enabled: ${AGENTSCOPE_OBSERVABILITY_ENABLED:true}
            use-langfuse-tracer: ${AGENTSCOPE_OBSERVABILITY_USE_LANGFUSE_TRACER:true}
          studio:
            enabled: ${AGENTSCOPE_STUDIO_ENABLED:false}
            studio-url: ${AGENTSCOPE_STUDIO_URL:http://localhost:3000}
            tracing-url: ${AGENTSCOPE_STUDIO_TRACING_URL:http://localhost:3000/api/traces}
            project: ${AGENTSCOPE_STUDIO_PROJECT:DataAgent}
            run-name: ${AGENTSCOPE_STUDIO_RUN_NAME:data-agent-backend}
```

常用环境变量：

```bash
export AGENTSCOPE_OBSERVABILITY_ENABLED=true
export AGENTSCOPE_OBSERVABILITY_USE_LANGFUSE_TRACER=true
export AGENTSCOPE_STUDIO_ENABLED=true
export AGENTSCOPE_STUDIO_URL=http://agentscope-studio:3000
export AGENTSCOPE_STUDIO_TRACING_URL=http://agentscope-studio:3000/api/traces
export LANGFUSE_ENABLED=true
export LANGFUSE_HOST=http://langfuse-web:3000
export LANGFUSE_PUBLIC_KEY=pk-lf-dataagent-local
export LANGFUSE_SECRET_KEY=sk-lf-dataagent-local
```

> 配置参数详情请参考 [开发者指南 - 可观测性配置](DEVELOPER_GUIDE.md#11-可观测性配置-observability)。

### 禁用外部观测上报

如果只需要本地 Trace，不需要 Langfuse 上报：

```bash
export AGENTSCOPE_OBSERVABILITY_ENABLED=true
export AGENTSCOPE_OBSERVABILITY_USE_LANGFUSE_TRACER=false
export LANGFUSE_ENABLED=false
```

如果完全关闭 AgentScope 可观测性：

```bash
export AGENTSCOPE_OBSERVABILITY_ENABLED=false
export LANGFUSE_ENABLED=false
export AGENTSCOPE_STUDIO_ENABLED=false
```

### 排障

- 前端 nginx 报 `host not found in upstream "agentscope-studio"`：Studio 是可选服务，确认 `docker-file/config/nginx.conf` 使用请求时解析的 `/studio/` 配置，并重启 `frontend` 容器。
- `Trace` 弹窗为空：先完成一次问答，再点击 `Trace`；如果仍为空，检查后端日志中 AgentScope tracing 是否初始化。
- Langfuse 没有数据：确认 `LANGFUSE_ENABLED=true`，并且 `LANGFUSE_HOST`、`LANGFUSE_PUBLIC_KEY`、`LANGFUSE_SECRET_KEY` 同时存在。
- 只启动默认 compose 时无法打开 Studio：这是预期行为，需要使用 `--profile observability` 启动。

## 📚 相关文档

- [快速开始](QUICK_START.md) - 基础配置和安装
- [架构设计](ARCHITECTURE.md) - 系统架构和技术实现
- [开发者文档](DEVELOPER_GUIDE.md) - 贡献指南
