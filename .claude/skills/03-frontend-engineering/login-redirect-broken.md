# 登录后不回原页面

## 现象
用户从商品详情页点击"加入购物车"→跳转登录→登录成功后固定跳到首页 `/`，需手动重新导航到目标页。

## 检测
检查 `Login.vue` 的 `handleLogin` 中是否有 `router.push('/')` 写死，而非根据 `route.query.redirect` 跳转。

## 修复
分两步：

**第1步**——路由守卫传递目标路径：
```typescript
// router/index.ts
if ((to.meta.requireAuth || isAuthRoute) && !token) {
  NProgress.done()
  next({ path: '/login', query: { redirect: to.fullPath } })  // 传递原目标
  return
}
```

**第2步**——登录成功后读取redirect参数：
```typescript
// Login.vue
const route = useRoute()
// ...
const res = await login(loginForm)
userStore.setToken(res.data.token)
userStore.setUserInfo(res.data.userInfo)
ElMessage.success('登录成功')
router.push(route.query.redirect as string || '/')  // 跳回原页面，无则首页
```
