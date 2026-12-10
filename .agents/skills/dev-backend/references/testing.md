# 后端测试执行细节

## 位置与命名

- 测试与被测类同模块：`backend/serva-core/src/test/java/...`；
- 命名 `XxxCoreServiceImplTest`；
- 方法名 `should<行为><条件>`，中文 Javadoc 写场景。

## 依赖

`serva-core` 已引入 `spring-boot-starter-test`（test scope），包含 JUnit 5、Mockito、AssertJ。

## Mock 边界

- Mock `XxxDb`、`ServaFile`、外部网关；
- 直接构造 DTO/Entity/PageData；
- 不启动 Spring 容器；
- 不 Mock JDBC/MyBatis。

## 典型测试

```java
@ExtendWith(MockitoExtension.class)
class NoteCoreServiceImplTest {

    @Mock
    private NoteDb noteDb;

    private NoteCoreServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NoteCoreServiceImpl(noteDb);
    }

    @Test
    void shouldRejectOtherUsersNote() {
        NoteEntity entity = new NoteEntity();
        entity.setId(1L);
        entity.setUserId(99L);
        when(noteDb.queryById(1L)).thenReturn(entity);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.queryById(100L, 1L));

        assertEquals("12001", ex.getCode());
    }
}
```

## 执行

```bash
mvn -f backend/pom.xml test
mvn -f backend/pom.xml -pl serva-core -am test
mvn -f backend/pom.xml -pl serva-core -am test -Dtest=AuthCoreServiceImplTest
```

## 证据

- 保留 `Tests run: X, Failures: 0, Errors: 0` 原始输出；
- 失败先定位根因，不跳过、不注释测试；
- 不把「未运行」写成「已通过」。
