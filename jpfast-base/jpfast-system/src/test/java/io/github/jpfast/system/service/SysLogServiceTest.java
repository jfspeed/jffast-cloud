package io.github.jpfast.system.service;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;

import io.github.jpfast.system.entity.SysLog;
import io.github.jpfast.system.mapper.SysLogMapper;
import io.github.jpfast.system.mapper.SysUserMapper;

/**
 * SysLogService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysLogServiceTest {

    @Mock
    private SysLogMapper baseMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @InjectMocks
    private SysLogService service;

    @BeforeEach
    void injectBaseMapper() {
        ReflectionTestUtils.setField(service, "baseMapper", baseMapper);
        TableInfoHelper.initTableInfo(new org.apache.ibatis.builder.MapperBuilderAssistant(new MybatisConfiguration(), ""), SysLog.class);
    }

    @Nested
    @DisplayName("cleanLogs：清理旧日志")
    class CleanLogs {

        @Test
        @DisplayName("应删除指定天数前的日志")
        void shouldDeleteOldLogs() {
            when(baseMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(5);

            service.cleanLogs(30);

            verify(baseMapper).delete(any(LambdaQueryWrapper.class));
        }
    }
}