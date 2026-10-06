package cn.jfspeed.common.core.util.generator;

import cn.jfspeed.common.core.util.ULID;
import com.github.yitter.idgen.YitIdHelper;

/**
 * @author jffast
 */
public class IdUtils {

    public static String ulid() {
        return ULID.ulidStr();
    }

    public static String snowflakeShortStr() {
        return YitIdHelper.nextId() + "";
    }
    public static Long snowflakeShort() {
        return YitIdHelper.nextId();
    }

}