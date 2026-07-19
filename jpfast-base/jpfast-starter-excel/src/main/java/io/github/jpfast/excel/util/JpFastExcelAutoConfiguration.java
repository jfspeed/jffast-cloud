package io.github.jpfast.excel.util;

import cn.idev.excel.FastExcel;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;

@AutoConfiguration
@ConditionalOnClass(FastExcel.class)
public class JpFastExcelAutoConfiguration {

}
