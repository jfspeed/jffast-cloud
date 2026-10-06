package cn.jfspeed.excel.util;

import cn.idev.excel.FastExcel;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;

/**
 * @author jffast
 */
@AutoConfiguration
@ConditionalOnClass(FastExcel.class)
public class JfFastExcelAutoConfiguration {

}
