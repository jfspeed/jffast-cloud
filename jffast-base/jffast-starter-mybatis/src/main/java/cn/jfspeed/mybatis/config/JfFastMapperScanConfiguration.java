package cn.jfspeed.mybatis.config;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;

/**
 * @author jffast
 */
@AutoConfiguration
@AutoConfigureBefore(JfFastMybatisAutoConfiguration.class)
@MapperScan(basePackages = "cn.jfspeed", annotationClass = Mapper.class)
public class JfFastMapperScanConfiguration {
}
