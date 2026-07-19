package io.github.jpfast.job.domain;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobTargetInfo {

    private String invokeTarget;

    private String name;

    private List<String> paramNames;

    private String beanName;

    private String methodName;
}
