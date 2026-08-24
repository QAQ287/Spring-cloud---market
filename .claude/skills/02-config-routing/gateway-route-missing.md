# 网关路由缺失

## 现象
新增Controller后，请求返回404。原因是Gateway的 `application.yml` 中没有为该路径前缀配置路由谓词。

## 检测
1. 查看Controller的 `@RequestMapping` 路径，如 `@RequestMapping("/file")`
2. 在 `gateway/src/main/resources/application.yml` 中搜索该路径前缀
3. 若不存在，则需添加

## 修复
在Gateway配置中添加路由规则：

```yaml
# ❌ 缺失——/api/file/** 无路由
- id: maket-admin
  uri: lb://maket-admin
  predicates:
    - Path=/api/admin/**
  filters:
    - StripPrefix=1

# ✅ 补齐——添加 /api/file/** 谓词
- id: maket-admin
  uri: lb://maket-admin
  predicates:
    - Path=/api/admin/**,/api/file/**
  filters:
    - StripPrefix=1
```

> 注意：`StripPrefix=1` 会去掉 `/api` 前缀，Controller收到的路径是 `/file/upload/avatar`。
