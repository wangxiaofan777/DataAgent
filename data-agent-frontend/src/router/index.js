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

import { createRouter, createWebHistory } from 'vue-router';
import { ElMessage } from 'element-plus';
import routes from '@/router/routes';
import modelConfigService from '@/services/modelConfig';

// 创建路由实例
const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    // 路由切换时滚动到顶部
    if (savedPosition) {
      return savedPosition;
    } else {
      return { top: 0 };
    }
  },
});

let hasShownWarning = false;

const checkModelConfigReady = async path => {
  if (path === '/model-config') {
    return;
  }
  try {
    const result = await modelConfigService.checkReady();

    if (result.ready) {
      hasShownWarning = false;
      return;
    }

    const missingModels = [];
    if (!result.chatModelReady) {
      missingModels.push('聊天模型');
    }
    if (!result.embeddingModelReady) {
      missingModels.push('嵌入模型');
    }

    if (!hasShownWarning) {
      ElMessage.warning({
        message: `检测到尚未配置${missingModels.join('和')}，部分运行能力可能不可用，可稍后到模型配置页补齐。`,
        duration: 5000,
      });
      hasShownWarning = true;
    }
  } catch (error) {
    console.warn('检查模型配置失败，继续访问当前页面:', error);
    if (!hasShownWarning) {
      ElMessage.warning({
        message: '暂时无法检查模型配置状态，当前页面已继续打开。',
        duration: 5000,
      });
      hasShownWarning = true;
    }
  }
};

// 全局路由守卫
router.beforeEach(async (to, from, next) => {
  // 设置页面标题
  if (to.meta?.title) {
    document.title = `${to.meta.title} - Spring AI Alibaba Data Agent`;
  } else {
    document.title = 'Spring AI Alibaba Data Agent';
  }

  console.log(`导航到: ${to.path} (${to.name})`);
  next();
  checkModelConfigReady(to.path);
});

router.afterEach((to, from) => {
  // 路由切换后的处理
  console.log(`导航完成: ${to.path} ${from.path}`);
});

export default router;
