package io.github.jpfast.common.data.util.generator;

import io.github.jpfast.common.core.util.IdUtils;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author zhaoyahui
 * @date 2025/10/4 10:20
 * @desc 自定义ID生成*
 */
@Slf4j
@Component
public class CustomIdGenerator  implements IdentifierGenerator {

    @Override
    public synchronized Long nextId(Object entity) {
        return IdUtils.snowflakeShort();
    }

}
