package io.github.jpfast.oauth2.client.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.jpfast.oauth2.client.entity.OAuth2ClientConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OAuth2ClientConfigMapper extends BaseMapper<OAuth2ClientConfig> {
}
