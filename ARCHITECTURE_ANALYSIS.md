# RuoYi-Vue 架构分析报告

> 分析日期：2026-04-10
> 项目版本：3.9.2
> 分析人：Claude Code 架构分析

---

## 目录

1. [系统架构图](#1-系统架构图)
2. [模块依赖关系](#2-模块依赖关系)
3. [核心模块功能说明](#3-核心模块功能说明)
4. [关键代码路径标注](#4-关键代码路径标注)
5. [请求处理流程](#5-请求处理流程)
6. [扩展点识别](#6-扩展点识别)
7. [技术栈总结](#7-技术栈总结)

---

## 1. 系统架构图

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              RuoYi-Vue 架构分层                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                     Presentation Layer (展现层)                         │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ Controller   │  │  Swagger UI  │  │   静态资源    │               │   │
│  │  │ (REST API)   │  │   API Docs   │  │  /profile   │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    ↓                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Security Layer (安全层)                            │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ JWT Filter   │  │ XSS Filter   │  │ CORS Filter  │               │   │
│  │  │ Token认证    │  │ XSS防护      │  │ 跨域处理      │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │Spring Security│ │ DataScope    │  │ RateLimiter  │               │   │
│  │  │ 权限控制      │  │ 数据权限      │  │ 限流          │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    ↓                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      Service Layer (服务层)                          │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ SysLogin     │  │ SysUser      │  │ SysRole      │               │   │
│  │  │ 登录服务      │  │ 用户服务      │  │ 角色服务      │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ SysMenu      │  │ SysConfig    │  │ SysDept      │               │   │
│  │  │ 菜单服务      │  │ 配置服务      │  │ 部门服务      │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    ↓                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Persistence Layer (持久层)                         │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ MyBatis      │  │ Dynamic DS    │  │ Redis Cache  │               │   │
│  │  │ ORM框架      │  │ 动态数据源    │  │ 缓存服务      │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    ↓                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Infrastructure Layer (基础设施层)                   │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ MySQL        │  │   Redis      │  │  文件存储     │               │   │
│  │  │ 主数据存储    │  │ Session缓存  │  │ Local/OSS    │               │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. 模块依赖关系

```
                          ┌─────────────┐
                          │  ruoyi-admin │ ◄── 启动模块，Web层
                          │   (war/jar)  │
                          └───────┬─────┘
                                  │
          ┌───────────────────────┼───────────────────────┐
          │                       │                       │
          ▼                       ▼                       ▼
   ┌─────────────┐         ┌─────────────┐         ┌─────────────┐
   │ruoyi-framework│        │ruoyi-system │         │ruoyi-generator│
   │   核心框架   │◄────────│   系统模块   │         │  代码生成   │
   └───────┬─────┘         └───────┬─────┘         └───────┬─────┘
           │                       │                       │
           │         ┌─────────────┼───────────────────────┘
           │         │             │
           ▼         ▼             ▼
   ┌─────────────────────────────────────┐
   │            ruoyi-common             │
   │     通用工具、注解、异常、工具类      │
   └─────────────────────────────────────┘
                      │
                      ▼
   ┌─────────────────────────────────────┐
   │            ruoyi-quartz             │
   │           定时任务模块              │
   └─────────────────────────────────────┘
```

### 模块职责说明

| 模块 | 职责 | 打包方式 |
|-----|------|---------|
| `ruoyi-admin` | Web层，控制器，Swagger配置 | war/jar |
| `ruoyi-framework` | 核心框架，安全认证，AOP，日志 | jar |
| `ruoyi-system` | 系统业务逻辑，用户/角色/菜单/部门等 | jar |
| `ruoyi-generator` | 代码生成器，数据库逆向 | jar |
| `ruoyi-common` | 通用工具类，注解，异常类 | jar |
| `ruoyi-quartz` | 定时任务调度 | jar |

---

## 3. 核心模块功能说明

### 3.1 ruoyi-admin (Web层)

**职责：** 接收HTTP请求，路由到对应服务

**关键组件：**

| 组件 | 路径 | 功能 |
|-----|------|------|
| `RuoYiApplication` | `ruoyi-admin/src/main/java/com/ruoyi/RuoYiApplication.java` | Spring Boot启动入口 |
| `SysLoginController` | `ruoyi-admin/.../controller/system/SysLoginController.java` | 登录/获取用户信息/路由 |
| `SysUserController` | `ruoyi-admin/.../controller/system/SysUserController.java` | 用户CRUD操作 |
| `SysRoleController` | `ruoyi-admin/.../controller/system/SysRoleController.java` | 角色CRUD操作 |
| `CaptchaController` | `ruoyi-admin/.../controller/common/CaptchaController.java` | 验证码生成 |
| `CommonController` | `ruoyi-admin/.../controller/common/CommonController.java` | 文件上传下载 |
| `SwaggerConfig` | `ruoyi-admin/.../core/config/SwaggerConfig.java` | API文档配置 |

---

### 3.2 ruoyi-framework (核心框架)

**职责：** 安全认证、权限管理、数据权限、AOP、日志、异常处理

#### 3.2.1 安全认证架构

```
┌─────────────────────────────────────────────────────────────┐
│                    Security 认证流程                         │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│   Request ──► CorsFilter ──► JwtAuthenticationTokenFilter   │
│                              │                              │
│                              ▼                              │
│                      TokenService.getLoginUser()            │
│                              │                              │
│                              ▼                              │
│                   从Redis获取 LoginUser                      │
│                              │                              │
│                              ▼                              │
│                  SecurityContextHolder.setAuthentication     │
│                              │                              │
│                              ▼                              │
│                   ┌──────────────────┐                      │
│                   │    Controller    │                      │
│                   │  @PreAuthorize  │                      │
│                   │  @ss.hasPermi() │                      │
│                   └──────────────────┘                      │
│                              │                              │
│                              ▼                              │
│                   PermissionService.hasPermi()             │
│                              │                              │
│                              ▼                              │
│                   权限校验通过 / 抛出403                    │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

#### 3.2.2 关键配置类

| 配置类 | 路径 | 功能 |
|-------|------|------|
| `SecurityConfig` | `ruoyi-framework/.../config/SecurityConfig.java` | Spring Security配置 |
| `TokenService` | `ruoyi-framework/.../web/service/TokenService.java` | JWT Token管理 |
| `SysLoginService` | `ruoyi-framework/.../web/service/SysLoginService.java` | 登录逻辑 |
| `PermissionService` | `ruoyi-framework/.../web/service/PermissionService.java` | 权限校验(ss) |
| `SysPermissionService` | `ruoyi-framework/.../web/service/SysPermissionService.java` | 角色权限 |
| `RedisConfig` | `ruoyi-framework/.../config/RedisConfig.java` | Redis序列化配置 |

#### 3.2.3 AOP切面

| 切面类 | 路径 | 功能 |
|-------|------|------|
| `LogAspect` | `ruoyi-framework/.../aspectj/LogAspect.java` | 操作日志记录 |
| `DataScopeAspect` | `ruoyi-framework/.../aspectj/DataScopeAspect.java` | 数据权限过滤 |
| `RateLimiterAspect` | `ruoyi-framework/.../aspectj/RateLimiterAspect.java` | 接口限流 |
| `DataSourceAspect` | `ruoyi-framework/.../aspectj/DataSourceAspect.java` | 动态数据源切换 |

---

### 3.3 ruoyi-system (业务逻辑层)

**职责：** 系统业务逻辑处理

#### 3.3.1 Service层

| 服务接口 | 路径 | 功能 |
|---------|------|------|
| `ISysUserService` | `ruoyi-system/.../service/ISysUserService.java` | 用户管理 |
| `ISysRoleService` | `ruoyi-system/.../service/ISysRoleService.java` | 角色管理 |
| `ISysMenuService` | `ruoyi-system/.../service/ISysMenuService.java` | 菜单管理 |
| `ISysDeptService` | `ruoyi-system/.../service/ISysDeptService.java` | 部门管理 |
| `ISysConfigService` | `ruoyi-system/.../service/ISysConfigService.java` | 配置管理 |

#### 3.3.2 Mapper层 (MyBatis)

| Mapper | 路径 | 功能 |
|-------|------|------|
| `SysUserMapper.xml` | `ruoyi-system/.../resources/mapper/system/SysUserMapper.xml` | 用户表映射 |
| `SysRoleMapper.xml` | `ruoyi-system/.../resources/mapper/system/SysRoleMapper.xml` | 角色表映射 |
| `SysMenuMapper.xml` | `ruoyi-system/.../resources/mapper/system/SysMenuMapper.xml` | 菜单表映射 |
| `SysDeptMapper.xml` | `ruoyi-system/.../resources/mapper/system/SysDeptMapper.xml` | 部门表映射 |

---

### 3.4 ruoyi-common (通用模块)

**职责：** 提供通用工具类、注解、异常类

#### 3.4.1 注解体系

| 注解 | 路径 | 功能 |
|-----|------|------|
| `@Log` | `ruoyi-common/.../annotation/Log.java` | 操作日志记录 |
| `@DataScope` | `ruoyi-common/.../annotation/DataScope.java` | 数据权限过滤 |
| `@RateLimiter` | `ruoyi-common/.../annotation/RateLimiter.java` | 接口限流 |
| `@RepeatSubmit` | `ruoyi-common/.../annotation/RepeatSubmit.java` | 防重复提交 |
| `@Anonymous` | `ruoyi-common/.../annotation/Anonymous.java` | 匿名访问标记 |
| `@Sensitive` | `ruoyi-common/.../annotation/Sensitive.java` | 敏感数据脱敏 |

#### 3.4.2 核心工具类

| 工具类 | 路径 | 功能 |
|-------|------|------|
| `SecurityUtils` | `ruoyi-common/.../utils/SecurityUtils.java` | 安全工具 |
| `StringUtils` | `ruoyi-common/.../utils/StringUtils.java` | 字符串工具 |
| `FileUtils` | `ruoyi-common/.../utils/file/FileUtils.java` | 文件操作 |
| `FileUploadUtils` | `ruoyi-common/.../utils/file/FileUploadUtils.java` | 文件上传 |
| `ServletUtils` | `ruoyi-common/.../utils/ServletUtils.java` | Servlet工具 |
| `IpUtils` | `ruoyi-common/.../utils/ip/IpUtils.java` | IP地址工具 |
| `SqlUtil` | `ruoyi-common/.../utils/sql/SqlUtil.java` | SQL工具 |

#### 3.4.3 过滤器

| 过滤器 | 路径 | 功能 |
|-------|------|------|
| `XssFilter` | `ruoyi-common/.../filter/XssFilter.java` | XSS攻击防护 |
| `RepeatableFilter` | `ruoyi-common/.../filter/RepeatableFilter.java` | 请求body可重复读 |
| `RefererFilter` | `ruoyi-common/.../filter/RefererFilter.java` |防盗链 |

---

### 3.5 ruoyi-quartz (定时任务)

**职责：** 定时任务调度

| 组件 | 路径 | 功能 |
|-----|------|------|
| `ScheduleConfig` | `ruoyi-quartz/.../config/ScheduleConfig.java` | Quartz配置 |
| `SysJobController` | `ruoyi-quartz/.../controller/SysJobController.java` | 定时任务管理 |
| `AbstractQuartzJob` | `ruoyi-quartz/.../util/AbstractQuartzJob.java` | 任务基类 |
| `ScheduleUtils` | `ruoyi-quartz/.../util/ScheduleUtils.java` | 调度工具 |

---

### 3.6 ruoyi-generator (代码生成)

**职责：** 数据库逆向生成代码

| 组件 | 路径 | 功能 |
|-----|------|------|
| `GenController` | `ruoyi-generator/.../controller/GenController.java` | 代码生成API |
| `GenConfig` | `ruoyi-generator/.../config/GenConfig.java` | 生成配置 |

---

## 4. 关键代码路径标注

### 4.1 用户登录流程

```
1. 请求入口
   └── SysLoginController.login()
       └── ruoyi-admin/.../controller/system/SysLoginController.java:57

2. 登录服务
   └── SysLoginService.login()
       └── ruoyi-framework/.../web/service/SysLoginService.java:63

3. 验证码校验
   └── SysLoginService.validateCaptcha()
       └── ruoyi-framework/.../web/service/SysLoginService.java:110

4. Spring Security认证
   └── UserDetailsServiceImpl.loadUserByUsername()
       └── ruoyi-framework/.../web/service/UserDetailsServiceImpl.java

5. 密码校验
   └── SysPasswordService.login()
       └── ruoyi-framework/.../web/service/SysPasswordService.java

6. Token生成
   └── TokenService.createToken()
       └── ruoyi-framework/.../web/service/TokenService.java:114

7. Redis存储
   └── RedisCache.setCacheObject()
       └── ruoyi-common/.../core/redis/RedisCache.java
```

### 4.2 请求权限校验流程

```
1. JWT Token过滤器
   └── JwtAuthenticationTokenFilter.doFilterInternal()
       └── ruoyi-framework/.../security/filter/JwtAuthenticationTokenFilter.java:31

2. Token解析
   └── TokenService.parseToken()
       └── ruoyi-framework/.../web/service/TokenService.java:192

3. 获取登录用户
   └── TokenService.getLoginUser()
       └── ruoyi-framework/.../web/service/TokenService.java:62

4. 权限注解校验
   └── @PreAuthorize("@ss.hasPermi('xxx')")
       └── SysPermissionService.hasPermi()
           └── ruoyi-framework/.../web/service/SysPermissionService.java:27

5. 数据权限过滤
   └── @DataScope(deptAlias="d", userAlias="u")
       └── DataScopeAspect.doBefore()
           └── ruoyi-framework/.../aspectj/DataScopeAspect.java:36
```

### 4.3 数据权限过滤流程

```
DataScopeAspect.handleDataScope()
      │
      ▼
检查用户角色类型
      │
      ├── DATA_SCOPE_ALL (全部数据权限)
      │     └── 跳过过滤，返回全部数据
      │
      ├── DATA_SCOPE_CUSTOM (自定义数据权限)
      │     └── SQL: dept_id IN (SELECT dept_id FROM sys_role_dept WHERE role_id = ?)
      │
      ├── DATA_SCOPE_DEPT (本部门数据权限)
      │     └── SQL: dept_id = #{user.deptId}
      │
      ├── DATA_SCOPE_DEPT_AND_CHILD (本部门及以下数据权限)
      │     └── SQL: dept_id IN (SELECT dept_id FROM sys_dept WHERE find_in_set(?, ancestors))
      │
      └── DATA_SCOPE_SELF (仅本人数据权限)
            └── SQL: user_id = #{user.userId}

最终拼接: params.dataScope = " AND (" + sqlString + ")"
      │
      ▼
注入到 Mapper XML: ${params.dataScope}
```

### 4.4 操作日志记录流程

```
@Log(title="用户管理", businessType=BusinessType.INSERT)
      │
      ▼
LogAspect.doBefore() ─── 记录开始时间
      │
      ▼
Controller执行...
      │
      ▼
@AfterReturning ──── 成功记录
      │
      ▼
@AfterThrowing ──── 异常记录
      │
      ▼
handleLog() ──── 组装日志对象
      │
      ▼
AsyncManager.execute(AsyncFactory.recordOper(operLog))
      │
      ▼
异步写入 sys_oper_log 表
```

---

## 5. 请求处理流程

### 5.1 完整请求生命周期

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          HTTP Request Lifecycle                          │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  Client Request                                                           │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 1. CorsFilter (跨域处理)                     │                         │
│  │    ruoyi-framework/.../config/SecurityConfig │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 2. JwtAuthenticationTokenFilter (Token认证)   │                         │
│  │    ruoyi-framework/.../security/filter/      │                         │
│  │         JwtAuthenticationTokenFilter.java     │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 3. XssFilter (XSS过滤)                       │                         │
│  │    ruoyi-common/.../filter/XssFilter.java   │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 4. RepeatableFilter (请求体可重复读)          │                         │
│  │    ruoyi-common/.../filter/RepeatableFilter  │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 5. LogAspect (操作日志) @Before              │                         │
│  │    ruoyi-framework/.../aspectj/LogAspect     │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 6. Controller (业务处理)                     │                         │
│  │    └── @PreAuthorize("@ss.hasPermi(...)")   │                         │
│  │    └── @DataScope(...)                       │                         │
│  │    └── @Log(...)                             │                         │
│  │    └── @RateLimiter(...)                     │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 7. Service (业务逻辑)                        │                         │
│  │    └── 数据权限自动注入                       │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 8. Mapper (数据访问)                         │                         │
│  │    └── MyBatis Dynamic SQL                   │                         │
│  │    └── ${params.dataScope} 注入              │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  ┌─────────────────────────────────────────────┐                         │
│  │ 9. LogAspect (操作日志) @AfterReturning      │                         │
│  │    └── 异步记录操作日志                       │                         │
│  └─────────────────────────────────────────────┘                         │
│       │                                                                   │
│       ▼                                                                   │
│  Response                                                                │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 6. 扩展点识别

### 6.1 扩展点总览

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           扩展点架构图                                   │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│   ┌─────────────────────────────────────────────────────────────────┐    │
│   │                      扩展点分类                                   │    │
│   ├─────────────────────────────────────────────────────────────────┤    │
│   │                                                                  │    │
│   │   ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │    │
│   │   │  认证扩展     │  │  权限扩展     │  │  数据扩展     │         │    │
│   │   ├──────────────┤  ├──────────────┤  ├──────────────┤         │    │
│   │   │ UserDetails │  │ Permission   │  │ DataScope    │         │    │
│   │   │ Service     │  │ Service      │  │ Aspect       │         │    │
│   │   │ 多方式认证   │  │ 权限校验     │  │ 数据权限     │         │    │
│   │   └──────────────┘  └──────────────┘  └──────────────┘         │    │
│   │                                                                  │    │
│   │   ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │    │
│   │   │  日志扩展     │  │  缓存扩展     │  │  数据源扩展   │         │    │
│   │   ├──────────────┤  ├──────────────┤  ├──────────────┤         │    │
│   │   │ LogAspect   │  │ RedisConfig  │  │ Dynamic      │         │    │
│   │   │ 操作日志     │  │ 缓存策略     │  │ DataSource   │         │    │
│   │   └──────────────┘  └──────────────┘  └──────────────┘         │    │
│   │                                                                  │    │
│   │   ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │    │
│   │   │  定时任务扩展 │  │  代码生成扩展 │  │  安全过滤扩展 │         │    │
│   │   ├──────────────┤  ├──────────────┤  ├──────────────┤         │    │
│   │   │ Quartz      │  │ GenConfig    │  │ XssFilter    │         │    │
│   │   │ 任务调度    │  │ 模板自定义   │  │ 自定义规则   │         │    │
│   │   └──────────────┘  └──────────────┘  └──────────────┘         │    │
│   │                                                                  │    │
│   └─────────────────────────────────────────────────────────────────┘    │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### 6.2 详细扩展点

#### 扩展点 1: 多方式登录认证

**当前实现：** 用户名+密码认证
**扩展位置：** `ruoyi-framework/.../web/service/UserDetailsServiceImpl.java`

```java
// 当前实现
@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    @Override
    public UserDetails loadUserByUsername(String username) {
        // 从数据库查询用户
    }
}

// 扩展方式：实现多种认证方式
// 1. 手机号+验证码登录
// 2. 邮箱+验证码登录
// 3. SSO单点登录
// 4. LDAP/AD认证
// 5. OAuth2社交登录
```

**扩展接口：**
- `org.springframework.security.core.userdetails.UserDetailsService`
- `org.springframework.security.authentication.AuthenticationProvider`

---

#### 扩展点 2: 权限校验规则

**当前实现：** 基于角色的权限控制 (RBAC)
**扩展位置：** `ruoyi-framework/.../web/service/PermissionService.java`

```java
// 当前: @ss.hasPermi("system:user:add")
// 扩展方式：
// 1. 机构级别权限
// 2. 数据级别权限
// 3. 时间范围权限
// 4. IP地址白名单权限
// 5. 设备类型权限
```

**扩展接口：**
- `org.springframework.security.access.PermissionEvaluator`
- 自定义 `@RequiresPermissions` 注解

---

#### 扩展点 3: 数据权限过滤

**当前实现：** 五种数据范围
**扩展位置：** `ruoyi-framework/.../aspectj/DataScopeAspect.java`

```java
// 当前支持的数据范围
DATA_SCOPE_ALL           // 全部数据
DATA_SCOPE_CUSTOM       // 自定义数据
DATA_SCOPE_DEPT         // 本部门数据
DATA_SCOPE_DEPT_AND_CHILD  // 本部门及以下
DATA_SCOPE_SELF         // 仅本人数据

// 扩展方式：
// 1. 项目级别数据权限
// 2. 客户级别数据权限
// 3. 区域级别数据权限
```

**扩展接口：**
- `@DataScope` 注解自定义
- `DataScopeAspect.dataScopeFilter()` 方法扩展

---

#### 扩展点 4: 登录日志与审计

**当前实现：** 基础登录日志
**扩展位置：** `ruoyi-framework/.../manager/factory/AsyncFactory.java`

```java
// 扩展方式：
// 1. 登录失败告警通知
// 2. 异地登录检测
// 3. 登录行为分析
// 4. 敏感操作二次确认
// 5. 操作风险评分
```

**扩展接口：**
- `AsyncManager.execute(AsyncFactory.recordLogininfor())`
- 自定义 `AbstractAsyncFactory`

---

#### 扩展点 5: 缓存策略

**当前实现：** Redis缓存
**扩展位置：** `ruoyi-framework/.../config/RedisConfig.java`

```java
// 当前: RedisTemplate
// 扩展方式：
// 1. Redis Cluster 支持
// 2. Redis Sentinel 支持
// 3. 本地缓存 + Redis 二级缓存
// 4. 缓存预热
// 5. 分布式锁扩展
```

**扩展接口：**
- `org.springframework.data.redis.core.RedisTemplate`
- `org.springframework.cache.CacheManager`

---

#### 扩展点 6: 数据源切换

**当前实现：** 动态数据源
**扩展位置：** `ruoyi-framework/.../datasource/DynamicDataSource.java`

```java
// 当前: 主从数据源
// 扩展方式：
// 1. 多数据源路由
// 2. 分库分表支持
// 3. 读写分离
// 4. 跨库查询
```

**扩展接口：**
- `org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource`
- `@DataSource` 注解切换

---

#### 扩展点 7: 定时任务

**当前实现：** Quartz单机
**扩展位置：** `ruoyi-quartz/.../util/AbstractQuartzJob.java`

```java
// 当前: 本地Quartz
// 扩展方式：
// 1. 分布式定时任务
// 2. 任务执行日志
// 3. 任务失败重试
// 4. 任务超时控制
// 5. 任务编排
```

**扩展接口：**
- `org.quartz.Job`
- `org.springframework.scheduling.annotation.Scheduled`

---

#### 扩展点 8: 文件存储

**当前实现：** 本地存储
**扩展位置：** `ruoyi-common/.../utils/file/FileUploadUtils.java`

```java
// 当前: 本地文件存储
// 扩展方式：
// 1. 阿里云OSS
// 2. 腾讯云COS
// 3. MinIO
// 4. S3兼容存储
// 5. FastDFS分布式存储
```

**扩展接口：**
- `com.ruoyi.common.utils.file.FileUtils`
- 自定义 `FileStorageService`

---

#### 扩展点 9: API文档

**当前实现：** SpringDoc OpenAPI 3.0
**扩展位置：** `ruoyi-admin/.../core/config/SwaggerConfig.java`

```java
// 扩展方式：
// 1. 自定义API分组
// 2. API版本管理
// 3. 接口性能统计
// 4. 接口使用文档
```

---

#### 扩展点 10: 异常处理

**当前实现：** 全局异常处理
**扩展位置：** `ruoyi-framework/.../web/exception/GlobalExceptionHandler.java`

```java
// 扩展方式：
// 1. 业务异常自定义
// 2. 异常国际化
// 3. 异常告警通知
// 4. 异常日志分析
```

---

## 7. 技术栈总结

### 7.1 核心技术框架

| 框架 | 版本 | 用途 |
|-----|------|------|
| Spring Boot | 4.0.3 | 基础框架 |
| Spring Security | 6.x | 安全认证 |
| MyBatis | 4.0.1 | ORM框架 |
| PageHelper | 2.1.1 | 分页插件 |
| Druid | 1.2.28 | 数据库连接池 |
| Redis | - | 缓存/Session |
| JWT (jjwt) | 0.9.1 | Token生成 |
| Quartz | - | 定时任务 |
| SpringDoc | 3.0.2 | API文档 |
| Kaptcha | 2.3.3 | 验证码 |
| POI | 4.1.2 | Excel处理 |
| Fastjson2 | 2.0.61 | JSON处理 |

### 7.2 设计模式应用

| 模式 | 应用场景 |
|-----|---------|
| AOP | 日志记录、权限校验、数据权限、限流 |
| 动态代理 | Spring Security权限校验 |
| 模板方法 | Quartz任务执行 |
| 策略模式 | 数据权限过滤 |
| 工厂模式 | 异步管理器 |
| 单例模式 | 缓存管理 |
| 门面模式 | BaseController |

### 7.3 安全机制

```
┌─────────────────────────────────────────┐
│              安全防护体系                 │
├─────────────────────────────────────────┤
│  ✓ JWT Token认证                        │
│  ✓ Spring Security权限控制               │
│  ✓ 自定义@ss权限注解                     │
│  ✓ 数据权限@DataScope                   │
│  ✓ XSS攻击防护                          │
│  ✓ CSRF防护(已禁用Session)              │
│  ✓ 防盗链Referer                        │
│  ✓ 敏感数据脱敏@Sensitive               │
│  ✓ 接口限流@RateLimiter                 │
│  ✓ 防重复提交@RepeatSubmit              │
│  ✓ 密码加密(BCrypt)                    │
│  ✓ 登录失败锁定                         │
│  ✓ IP黑名单                             │
│  ✓ 操作日志审计                         │
└─────────────────────────────────────────┘
```

---

## 附录：关键文件索引

### Controller层
- `RuoYiApplication.java` - 启动类
- `SysLoginController.java` - 登录控制器
- `SysUserController.java` - 用户控制器
- `SysRoleController.java` - 角色控制器
- `SysMenuController.java` - 菜单控制器
- `CaptchaController.java` - 验证码控制器
- `CommonController.java` - 通用控制器

### Framework层
- `SecurityConfig.java` - 安全配置
- `TokenService.java` - Token服务
- `SysLoginService.java` - 登录服务
- `PermissionService.java` - 权限服务(ss)
- `SysPermissionService.java` - 角色权限服务
- `JwtAuthenticationTokenFilter.java` - JWT过滤器
- `LogAspect.java` - 日志切面
- `DataScopeAspect.java` - 数据权限切面

### Common层
- `BaseController.java` - 控制器基类
- `SecurityUtils.java` - 安全工具
- `@Log` - 操作日志注解
- `@DataScope` - 数据权限注解
- `@RateLimiter` - 限流注解
- `@Anonymous` - 匿名访问注解

### System层
- `ISysUserService.java` - 用户服务接口
- `ISysRoleService.java` - 角色服务接口
- `ISysMenuService.java` - 菜单服务接口
- `SysUserMapper.xml` - 用户Mapper

---

> 报告生成时间：2026-04-10
> 分析工具：Claude Code
