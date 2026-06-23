package io.github.jpfast.demo.service;

import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.demo.mapper.DemoMapper;
import io.github.jpfast.demo.entity.DemoEntity;
import org.springframework.stereotype.Service;

@Service
public class DemoService extends BaseService<DemoMapper, DemoEntity> {
}
