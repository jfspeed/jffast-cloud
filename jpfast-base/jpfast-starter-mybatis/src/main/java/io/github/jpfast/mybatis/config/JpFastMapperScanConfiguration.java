package io.github.jpfast.mybatis.config;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;

@AutoConfiguration
@AutoConfigureBefore(JpFastMybatisAutoConfiguration.class)
@MapperScan(basePackages = "io.github.jpfast", annotationClass = Mapper.class)
public class JpFastMapperScanConfiguration {
}
