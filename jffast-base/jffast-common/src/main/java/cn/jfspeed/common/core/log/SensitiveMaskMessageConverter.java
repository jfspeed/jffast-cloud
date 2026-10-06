package cn.jfspeed.common.core.log;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import cn.jfspeed.common.core.util.SensitiveMaskUtil;

/**
 * Logback 日志消息脱敏转换器。
 *
 * <p>对日志消息中的常见敏感信息（手机号、身份证号、邮箱、密码/token/密钥等）进行正则脱敏。
 * 在 logback-spring.xml 中通过 {@code <conversionRule conversionWord="msg" converterClass="..."/>}
 * 注册后可全局生效。</p>
 *
 * @author jffast
 */
public class SensitiveMaskMessageConverter extends MessageConverter {

    @Override
    public String convert(ILoggingEvent event) {
        String original = super.convert(event);
        return SensitiveMaskUtil.maskText(original);
    }
}
