package io.github.jpfast.system.enums;

import io.github.jpfast.common.core.domain.dto.KvResponse;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * @author zhaoyahui
 * @date 2024/1/23 16:51
 * @desc  菜单类型枚举
 */
@Getter
public enum MenuTypeEnum {

    CERTIFICATE("M", "目录"),
    RELATIONSHIP("C", "菜单"),
    RELATIONTOIN("F", "按钮");
    private final String code;
    private final String desc;
    MenuTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 获取枚举列表
     * @return
     */
    public static List<KvResponse<String,String>> getList(){
        List<KvResponse<String,String>> list = new ArrayList<>();
        for (MenuTypeEnum value : MenuTypeEnum.values()) {
             list.add(
                    new KvResponse<>(value.getCode(),value.getDesc())
            );
        }
        return list;
    }

}
