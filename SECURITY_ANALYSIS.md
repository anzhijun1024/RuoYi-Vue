# RuoYi-Vue 安全漏洞分析报告

> 分析日期：2026-04-10
> 项目版本：3.9.2
> 分析人：Claude Code 安全分析

---

## 漏洞概览

| 严重等级 | 漏洞数量 |
|---------|---------|
| 高危 | 2 |
| 中高危 | 3 |
| 中危 | 4 |
| 低危 | 2 |

---

## 高危漏洞

### 1. SQL 注入漏洞 (CVE-XXXX-XXXX)

**漏洞位置：**
- `ruoyi-system/src/main/resources/mapper/system/SysUserMapper.xml:86`
- `ruoyi-system/src/main/resources/mapper/system/SysDeptMapper.xml:46`
- 其他多个 Mapper 文件

**漏洞描述：**
在 MyBatis Mapper XML 中使用了 `${params.dataScope}` 进行动态 SQL 拼接。`${}` 语法是直接字符串替换，存在 SQL 注入风险。

```xml
<!-- SysUserMapper.xml:86 -->
<!-- 数据范围过滤 -->
${params.dataScope}
```

**攻击示例：**
攻击者可以通过修改 `params.dataScope` 参数注入恶意 SQL：
```
1=1; DROP TABLE sys_user;--
```

**修复建议：**
1. 使用 `#{}` 参数化查询替代 `${}`
2. 如果必须使用动态 SQL，对输入进行严格的 whitelist 校验
3. 在 `DataScopeAspect` 中增加 SQL 注入检测和过滤

---

### 2. JWT Secret 硬编码 (CVE-XXXX-XXXX)

**漏洞位置：**
- `ruoyi-admin/src/main/resources/application.yml:100`

**漏洞描述：**
JWT 令牌的 secret 使用了硬编码的简单字符串 `abcdefghijklmnopqrstuvwxyz`，且在配置文件中明文存储。

```yaml
# application.yml:100
token:
  secret: abcdefghijklmnopqrstuvwxyz
```

**风险分析：**
- 如果攻击者获取到源码，可以伪造任意用户的 JWT token
- secret 长度不足且无特殊字符，暴力破解难度低
- 配置项暴露在配置文件中，容易被泄露

**修复建议：**
1. 将 secret 配置到环境变量中，不直接写在配置文件中
2. 使用至少 512 位的随机密钥
3. 生产环境强制要求修改默认 secret

---

## 中高危漏洞

### 3. XSS 过滤器绕过

**漏洞位置：**
- `ruoyi-common/src/main/java/com/ruoyi/common/filter/XssFilter.java:63`

**漏洞描述：**
XSS 过滤器对 GET 和 DELETE 请求不过滤，攻击者可以通过 URL 参数注入恶意脚本。

```java
// XssFilter.java:63
if (method == null || HttpMethod.GET.matches(method) || HttpMethod.DELETE.matches(method))
{
    return true;  // 不过滤
}
```

**攻击示例：**
```
GET /system/user/list?userName=<script>alert('xss')</script>
```

**修复建议：**
1. 对所有 HTTP 方法统一进行 XSS 过滤
2. 仅对不需要转义的场景（如富文本编辑）排除过滤

---

### 4. 任意文件下载漏洞

**漏洞位置：**
- `ruoyi-admin/src/main/java/com/ruoyi/web/controller/common/CommonController.java:46`

**漏洞描述：**
`fileDownload` 和 `resourceDownload` 方法虽然有 `checkAllowDownload` 检查，但检查可能不充分，存在目录遍历风险。

```java
// CommonController.java:54-55
String realFileName = System.currentTimeMillis() + fileName.substring(fileName.indexOf("_") + 1);
String filePath = RuoYiConfig.getDownloadPath() + fileName;
```

**攻击示例：**
```
GET /common/download?fileName=../../../etc/passwd
```

**修复建议：**
1. 使用 ` Paths.get(baseDir).resolve(fileName).normalize()` 进行路径规范化
2. 验证规范化后的路径是否在允许的目录内
3. 禁止文件名包含 `..` 或绝对路径

---

### 5. CORS 配置不安全

**漏洞位置：**
- `ruoyi-generator/src/main/java/com/ruoyi/generator/controller/GenController.java:257`

**漏洞描述：**
代码生成接口配置了过于宽松的 CORS 策略，允许任意来源访问。

```java
// GenController.java:257
response.addHeader("Access-Control-Allow-Origin", "*");
```

**风险分析：**
- 允许跨域访问敏感代码生成功能
- 攻击者可利用此漏洞进行跨站请求伪造（CSRF）攻击

**修复建议：**
1. 根据 `referer` 配置动态设置 CORS 源
2. 仅允许受信任的域名列表
3. 考虑使用 token 验证替代 CORS 信任

---

## 中危漏洞

### 6. 敏感信息泄露

**漏洞位置：**
- `ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/SysLoginController.java:72-92`

**漏洞描述：**
`getInfo` 接口返回了包含敏感信息的用户对象，包括密码最后修改时间等。

```java
ajax.put("isDefaultModifyPwd", initPasswordIsModify(user.getPwdUpdateDate()));
ajax.put("isPasswordExpired", passwordIsExpiration(user.getPwdUpdateDate()));
```

**修复建议：**
1. 不要在响应中包含任何与密码相关的信息
2. 使用专门的 DTO 对象进行响应，不返回完整实体

---

### 7. 验证码机制不完善

**漏洞位置：**
- `ruoyi-admin/src/main/java/com/ruoyi/web/controller/common/CaptchaController.java`

**漏洞描述：**
验证码缺少失败次数限制，攻击者可以无限次尝试进行暴力破解。

**修复建议：**
1. 增加验证码错误次数限制（如 5 次错误后锁定）
2. 增加验证码失败后的冷却时间
3. 引入验证码失败率检测，异常时自动增强验证

---

### 8. IP 黑名单绕过风险

**漏洞位置：**
- `ruoyi-framework/src/main/java/com/ruoyi/framework/web/service/SysLoginService.java:159`

**漏洞描述：**
IP 黑名单使用字符串匹配，可能被 IP 伪装或代理绕过。

```java
if (IpUtils.isMatchedIp(blackStr, IpUtils.getIpAddr()))
```

**修复建议：**
1. 使用更严格的 IP 验证机制
2. 考虑使用专门的 WAF 设备进行 IP 管理
3. 增加 IP 信誉库集成

---

### 9. Swagger UI 暴露风险

**漏洞位置：**
- `ruoyi-admin/src/main/resources/application.yml:119-131`

**漏洞描述：**
Swagger UI 在生产环境仍然可用，可能泄露 API 结构信息。

```yaml
springdoc:
  swagger-ui:
    enabled: true
```

**修复建议：**
1. 生产环境禁用 Swagger
2. 使用 `@Profile` 注解仅在开发环境启用
3. 添加 Swagger 访问密码保护

---

## 低危漏洞

### 10. 密码强度要求不足

**漏洞位置：**
- `ruoyi-framework/src/main/java/com/ruoyi/framework/web/service/SysLoginService.java:145-150`

**漏洞描述：**
密码长度要求仅为 6-20 位，没有复杂度要求。

```java
if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
        || password.length() > UserConstants.PASSWORD_MAX_LENGTH)
```

**修复建议：**
1. 增加大写字母、小写字母、数字、特殊字符的组合要求
2. 禁止常见弱密码
3. 增加密码历史记录，防止重复使用

---

### 11. Token 过期时间过长

**漏洞位置：**
- `ruoyi-admin/src/main/resources/application.yml:102`

**漏洞描述：**
默认 Token 过期时间为 30 分钟，如果 token 泄露，攻击者有较长的时间窗口。

```yaml
token:
  expireTime: 30
```

**修复建议：**
1. 缩短 token 有效期到 15 分钟
2. 实现 token 刷新机制
3. 提供用户主动注销所有会话的功能

---

## 修复优先级建议

| 优先级 | 漏洞编号 | 漏洞名称 |
|-------|---------|---------|
| P0 | #1 | SQL 注入漏洞 |
| P0 | #2 | JWT Secret 硬编码 |
| P1 | #4 | 任意文件下载漏洞 |
| P1 | #3 | XSS 过滤器绕过 |
| P2 | #5 | CORS 配置不安全 |
| P2 | #6-9 | 其他中危漏洞 |

---

## 总结

RuoYi-Vue 3.9.2 版本存在多个安全漏洞，其中 SQL 注入和 JWT Secret 硬编码为高危漏洞，需要优先修复。建议：

1. **立即行动**：修复 SQL 注入和更换 JWT secret
2. **短期计划**：修复中高危漏洞（XSS、文件下载、CORS）
3. **长期优化**：完善安全机制，增加安全审计

建议使用专业安全扫描工具（如 SonarQube、Checkmarx）对代码进行深入扫描，并定期进行渗透测试。
