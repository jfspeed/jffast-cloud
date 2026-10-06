package cn.jfspeed.common.core.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * @author jffast
 */
@Data
@Schema(title = "键值对")
public class KvResponse<K, V> implements Serializable {
    @Schema(title = "键")
    private K key;
    @Schema(title = "值")
    private V value;

    public KvResponse() {
    }

    public KvResponse(K key, V value) {
        this.key = key;
        this.value = value;
    }
}
