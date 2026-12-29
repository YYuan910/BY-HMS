# bycd-api-commons 通用模块

北苑承单（医院预约挂号）微服务项目的**公共依赖包**，被 auth 与各 provider 共同引用。
只放"多个服务都要用"的东西，不放任何业务代码。

## 一、包里有什么

```
com.bycd
├── result                        统一返回
│   ├── ResultData                统一响应体 {code, message, data, timestamp}
│   ├── ReturnCodeEnum            业务返回码（200/400/…/5203 号源已约满…）
│   └── PageResult                统一分页结构
├── exception                     统一异常
│   ├── BusinessException         业务异常（可预期错误，直接 throw）
│   ├── GlobalExceptionHandler    全局异常处理：业务异常/校验/405/兜底
│   ├── FeignExceptionHandler     下游服务调用失败（仅引用 openfeign 的服务生效）
│   └── SentinelBlockExceptionHandler  限流降级（仅引用 sentinel 的服务生效）
├── apis                          服务间 Feign 契约
│   ├── UserFeignApi / UserFeignApiFallback             → bycd-provider-user
│   ├── DoctorFeignApi / DoctorFeignApiFallback         → bycd-provider-doctor
│   ├── HospitalFeignApi / HospitalFeignApiFallback     → bycd-provider-hospital
│   └── AppointmentFeignApi / AppointmentFeignApiFallback → bycd-provider-appointment
├── dto                           跨服务共享的 DTO（不含密码等敏感字段）
│   ├── UserDTO  DoctorDTO  HospitalDTO  AppointmentDTO
├── util
│   └── ResultDataUtils           Feign 返回结果取值，失败自动抛 BusinessException
└── config                        自动生效的通用配置
    ├── BycdFeignAutoConfiguration   把 satoken 透传给下游服务
    ├── BycdJacksonAutoConfiguration LocalDateTime 格式化 / 可选 Long→String
    └── BycdMybatisAutoConfiguration createTime、updateTime 自动填充
```

## 二、依赖说明

`commons` 里的 `spring-boot-starter-web`、`openfeign`、`sentinel`、`mybatis-plus`、`knife4j`
都是 `optional`，**不会**向下传递给使用方：

- 各 provider 本来就已经单独声明了这些依赖，不受影响；
- 网关（WebFlux）**不要**引 commons，否则 MVC 相关能力会和 WebFlux 冲突；
- 参数校验（`spring-boot-starter-validation`）是普通依赖，会传递给使用方，DTO 上的
  `@NotBlank/@NotNull` 才能生效。

## 三、接入步骤

1）根 `pom.xml` 的 `dependencyManagement` 已统一管理版本，业务模块只需：

```xml
<dependency>
    <groupId>com.bycd</groupId>
    <artifactId>bycd-api-commons</artifactId>
</dependency>
```

2）需要调用其它服务的 provider，在启动类加扫描范围（`com.bycd` 根包下也可以不写）：

```java
@EnableFeignClients(basePackages = "com.bycd.apis")
```

3）让 Feign 降级生效（provider 的 `application.yml`）：

```yaml
feign:
  sentinel:
    enabled: true
```

## 四、用法示例

### 1. Controller 统一返回

```java
@GetMapping("/{id}")
public ResultData<DoctorDTO> detail(@PathVariable Long id) {
    return ResultData.ok(doctorService.getDetail(id));
}
```

### 2. 业务异常（不用 try-catch）

```java
if (schedule.getRemainCount() <= 0) {
    throw new BusinessException(ReturnCodeEnum.APPOINTMENT_SOLD_OUT);
}
```

前端收到：HTTP 200 + `{"code":"5203","message":"该号源已约满"}`。

### 3. 分页

```java
IPage<Doctor> page = doctorService.page(new Page<>(current, size), wrapper);
return ResultData.ok(PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize()));
```

### 4. 服务间调用

```java
DoctorDTO doctor = ResultDataUtils.getData(doctorFeignApi.getById(doctorId));
if (doctor == null) {
    throw new BusinessException(ReturnCodeEnum.DOCTOR_NOT_FOUND);
}
```

### 5. 自动填充

```java
@TableField(fill = FieldFill.INSERT)
private LocalDateTime createTime;

@TableField(fill = FieldFill.INSERT_UPDATE)
private LocalDateTime updateTime;
```

## 五、必须遵守的约定

1. **服务名**：Feign 的 `name` 必须等于对方 `spring.application.name`
   （`bycd-provider-user`、`bycd-provider-doctor`、`bycd-provider-hospital`、`bycd-provider-appointment`）。

2. **路径前缀**：各 provider 的 Controller 统一加服务前缀：

   ```java
   @RequestMapping("/user")     // 用户服务
   @RequestMapping("/doctor")   // 医生服务
   @RequestMapping("/hospital") // 医院服务
   @RequestMapping("/appointment") // 预约服务
   ```

   网关路由（`/user/**`、`/doctor/**`…）**不再做 StripPrefix**，转发后路径与 Controller 完全一致；
   Feign 走 Nacos 直连，也使用同一套路径。两者不要改成不同的两种风格。

3. **状态码**：新增业务码请写进 `ReturnCodeEnum`，按区间分类：
   `5000-5099` 通用业务、`5100-5199` 医院/医生、`5200-5299` 预约、`5300-5399` 评价/消息。

## 六、可选配置

```yaml
bycd:
  feign:
    token-header: satoken      # 与 sa-token.token-name 保持一致
  jackson:
    date-time-format: yyyy-MM-dd HH:mm:ss
    long-to-string: true       # 雪花ID时打开，防止前端精度丢失
```
