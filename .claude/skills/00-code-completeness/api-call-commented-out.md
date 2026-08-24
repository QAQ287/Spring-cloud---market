# API调用被注释

## 现象
后端接口已实现，前端API函数也已封装，但页面中调用处被注释（`// await xxx()`），或import中未引入该函数。

## 检测
```bash
grep -rn "// await\|//.*await" src/ --include="*.vue" --include="*.ts"
```

## 修复
1. 确认 `import` 中已引入函数
2. 取消注释并按API签名传入正确参数

```typescript
// ❌ 修复前
import { login, register, sendSmsCode } from '@/api/auth'
// ...
// await resetPassword(forgotForm)
ElMessage.success('密码重置成功')

// ✅ 修复后
import { login, register, sendSmsCode, resetPassword } from '@/api/auth'
// ...
await resetPassword({
  phone: forgotForm.phone,
  code: forgotForm.code,
  newPassword: forgotForm.newPassword,
  confirmPassword: forgotForm.confirmPassword
})
ElMessage.success('密码重置成功')
```
