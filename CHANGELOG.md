# 更新日志

## [2026-04-09]

### 新增功能

- **ServerController 服务监控功能增强**
  - 为所有代码行添加中文注释
  - 提升代码可读性和维护性

- **SysOperlogController 操作日志导入功能**
  - 新增 `POST /monitor/operlog/importData` 接口
  - 支持通过 Excel 文件导入操作日志
  - 权限要求：`monitor:operlog:import`

### 相关服务更新

- **ISysOperLogService**
  - 新增 `importOperLog(List<SysOperLog> operLogList)` 接口方法

- **SysOperLogServiceImpl**
  - 实现 `importOperLog` 方法，支持批量导入操作日志

### 代码优化

- SysLogininforController 代码注释完善
- 统一使用中文注释规范

---

## 历史版本

查看完整提交历史：`git log`
