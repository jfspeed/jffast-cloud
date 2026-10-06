package cn.jfspeed.common.core.base;


/**
 * @author jffast
 */
public interface BaseConstant {
    String ROLE_SUPER_ADMIN = "super_admin";
    String ROLE_ID_SUPER_ADMIN = "1";
    Long ROLE_ID_SUPER_ADMIN_LONG = 1L;
    String SUPER_ADMIN = "admin";
    String ROLE_ADMIN = "admin";
    String ROLE_COMMON = "common";
    String UNKNOWN_EXCEPTION = "系统异常，请联系管理员";
    String PARENT_ID_STR = "0";
    Long PARENT_ID = 0L;
    String PARENT_VIEW = "ParentView";

    /**
     * 初始密码默认值（仅兜底）。生产/交付务必用环境变量 {@code JFFAST_INIT_PASSWORD}
     * 或配置 {@code jffast.system.init-password} 覆盖，见 {@code JfFastSystemProperties}。
     */
    String INIT_PASSWORD = "A@123456";

    Integer DELETED_NO = 0;
    Integer DELETED_YES = 1;
    String TENANT_DEFAULT = "default";

    String CACHE_PREFIX = "jffast:";
    String CACHE_ROLE_PERM_LIST = CACHE_PREFIX + "roleBtnPermList:";
    String CACHE_ALL_MENU_ID_LIST = CACHE_PREFIX + "getAllMenuIdList:";
    String CACHE_VER_CODE = CACHE_PREFIX + "login:verCode:";
    String CACHE_ERROR_COUNT = CACHE_PREFIX + "login:errorCount:";
    String CACHE_CAPTCHA_CHARS = CACHE_PREFIX + "captcha:chars";
    String TOKEN_HEADER = "token";

    String DATA_SCOPE_DEPT_ID = "bmid";
    String DATA_SCOPE_DEPT_NAME = "bmmc";
    String DATA_SCOPE_DEPT_PARENT_ID = "bmjzbmid";
    String DATA_SCOPE_DEPT_PARENT_NAME = "bmJzbmmc";
    String DATA_SCOPE_SELF = "self";
    String DATA_SCOPE_CUSTOM_ID = "zdyid";
    String DATA_SCOPE_CUSTOM_NAME = "zdymc";
}
