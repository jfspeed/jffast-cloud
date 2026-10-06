package cn.jfspeed.system.domain.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * @author jffast
 */
@Data
public class SaveLocalRequest {
    @NotBlank(message = "表名不能为空")
    private String tableName;
    private String packageName;
    private String author;
    private Boolean overwrite;
    private Boolean includeDto;
    private List<String> types;
    private String genType;
    private String parentField;
    private String nameField;
    private String childTableName;
    private String childForeignKey;
    private String childPackageName;
    private String moduleName;
}
