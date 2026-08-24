# 前端import遗漏

## 现象
Vue组件 `<script setup>` 中使用了 `watch`、`useRoute`、Element Plus图标等，但未在 `import` 声明中引入。编译时 Vue 报 `ReferenceError: xxx is not defined`。

## 检测
检查 `<script setup>` 顶部 `import` 语句，确认模板和逻辑中用到的每个函数/组件都有对应导入。

## 修复
补齐缺失的导入：

```typescript
// ❌ 用到了 watch 和 useRoute 但未导入
import { ref, computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'

// ✅ 补齐
import { ref, computed, onMounted, reactive, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Present } from '@element-plus/icons-vue'
```

## 常见遗漏清单
| 使用的功能 | 需要导入 |
|---|---|
| `watch` | `from 'vue'` |
| `useRoute` | `from 'vue-router'` |
| Element图标（如 `Present`、`Camera`） | `from '@element-plus/icons-vue'` |
| 自定义API函数 | `from '@/api/xxx'` |
